package gomeng.dev.stashplayer.core.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import gomeng.dev.stashplayer.MainActivity
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Main-thread owner shared by navigation, the background service and Shorts. */
class PlaybackSessionStore(context: Context, private val scope: CoroutineScope) {
    private val app = context.applicationContext
    private val reports = PlaybackReports(scope)
    private val active = MutableStateFlow<PlaybackSession?>(null)
    internal val current = active.asStateFlow()
    private var service: StashPlaybackSessionService? = null
    private var starting = false
    private var hostVisible = true
    private var currentLibrary: String? = null
    private var connected = false
    private var shorts: ((Boolean) -> Unit)? = null
    private var shortsLibrary: String? = null
    private var deviceShorts = false
    private var shortsController: StashPlayerController? = null
    private var systemSession: MediaSession? = null

    internal fun select(
        sceneId: String?,
        profile: StashServerProfile?,
        library: StashLocalLibraryRepository,
        suspended: Boolean,
    ) {
        val previous = active.value
        currentLibrary = library.storage.id
        connected = profile != null
        if (profile == null || sceneId == null) {
            releaseCurrent()
            updateShortsAvailability()
            return
        }
        if (!suspended) shorts?.invoke(false)
        if (previous == null || previous.sceneId != sceneId || previous.profile != profile ||
            previous.library.storage.id != library.storage.id
        ) {
            releaseCurrent()
            active.value = PlaybackSession(app, scope, sceneId, profile, library, reports, ::syncService).apply {
                setHostVisibility(hostVisible)
            }
        }
        active.value?.setSuspended(suspended)
        if (suspended) updateShortsAvailability()
    }

    /** The OS can change tracks even when the activity has stopped collecting the session. */
    internal fun bindSystemQueue(
        owner: PlaybackSession,
        queue: PlayerPlaybackQueue,
        defaults: QueuePlaybackDefaults,
        onSelected: (PlayerPlaybackQueue) -> Unit,
    ) {
        if (owner !== active.value) return
        fun selectFromSystem(id: String) {
            if (owner !== active.value || !owner.serveMedia) return
            val updated = PlayerTransportController.updateCurrentScene(queue, id)
            if (!hostVisible) {
                if (service == null && !starting) return
                // Keep the running service while changing owners. A stopped activity cannot restart it.
                val next = PlaybackSession(app, scope, id, owner.profile, owner.library, reports, ::syncService)
                active.value = next
                next.setHostVisibility(visible = false, serviceReady = true)
                next.startFromSystemQueue(defaults)
                bindSystemQueue(next, updated, defaults, onSelected)
                owner.close()
            }
            onSelected(updated)
        }
        owner.controller.systemPlayer.setQueueActions(
            previous = queue.previousSceneId()?.let { { selectFromSystem(it) } },
            next = queue.nextSceneId()?.let { { selectFromSystem(it) } },
        )
    }

    internal fun attachShorts(listener: (Boolean) -> Unit, libraryId: String, deviceOnly: Boolean) {
        if (shorts !== listener) shorts?.let(::detachShorts)
        shortsLibrary = libraryId
        deviceShorts = deviceOnly
        shorts = listener
        updateShortsAvailability()
    }

    internal fun detachShorts(listener: (Boolean) -> Unit) {
        listener(false)
        if (shorts !== listener) return
        updateShortsSession(listener, null)
        shorts = null
        shortsLibrary = null
        deviceShorts = false
    }

    /** The owner token prevents a late disposal or preload from replacing the current player's notification. */
    internal fun updateShortsSession(owner: (Boolean) -> Unit, controller: StashPlayerController?) {
        if (owner !== shorts || controller === shortsController) return
        if (controller != null && active.value?.suspended == false) return
        shortsController = controller
        syncService()
    }

    private fun updateShortsAvailability() {
        val canRun = hostVisible || (shortsController != null && (service != null || starting))
        // A disconnected library can host a temporary document deck. A server deck cannot
        // outlive its account or reactivate after a delayed lifecycle event.
        val sourceAvailable = currentLibrary == shortsLibrary && (connected || deviceShorts)
        shorts?.invoke(sourceAvailable && canRun && active.value?.suspended != false)
    }

    internal fun discardDeleted(ids: Set<String>, libraryId: String? = currentLibrary) {
        if (libraryId == null || ids.isEmpty()) return
        reports.discardDeleted(libraryId, ids)
        val session = active.value?.takeIf { it.library.storage.id == libraryId } ?: return
        if (session.sceneId in ids) session.reporting.discard()
        session.recommendations.discardDeleted(ids)
    }

    internal fun restartIfCurrent(sceneId: String) {
        active.value?.takeIf { it.sceneId == sceneId }?.restart()
    }

    internal fun hostStarted() {
        hostVisible = true
        active.value?.setHostVisibility(true)
        updateShortsAvailability()
        syncService()
    }

    internal fun hostStopped(pictureInPicture: Boolean) {
        hostVisible = pictureInPicture
        active.value?.setHostVisibility(hostVisible, service != null || starting)
        updateShortsAvailability()
        active.value?.flush()
    }

    internal fun close() {
        shorts?.invoke(false)
        releaseCurrent()
    }

    private fun releaseCurrent() {
        val old = active.value ?: return
        active.value = null
        syncService()
        old.close()
    }

    internal fun bind(owner: StashPlaybackSessionService) {
        service = owner
        starting = false
        syncService()
    }

    internal fun unbind(owner: StashPlaybackSessionService) {
        if (service === owner) {
            service = null
            active.value?.setHostVisibility(hostVisible)
            updateShortsAvailability()
        }
    }

    private fun syncService() {
        val session = active.value?.takeUnless { it.suspended }
        val target = session?.controller?.systemPlayer ?: shortsController?.player
        // A paused, hidden mini keeps its decoder and position but no longer receives
        // Bluetooth/system commands. Only the audio owner has a framework session.
        if (systemSession?.player !== target) {
            service?.replaceSession(null)
            systemSession?.release()
            systemSession = target?.let { createPlaybackMediaSession(app, it) }
        }
        val media = systemSession?.takeIf { session == null || session.serveMedia }
        if (media == null) {
            service?.replaceSession(null)
            if (service != null || starting) app.stopService(Intent(app, StashPlaybackSessionService::class.java))
            service = null
            starting = false
            return
        }
        service?.let {
            it.replaceSession(media)
            return
        }
        if (starting || !hostVisible) return
        // Start while the activity is visible. Media3 promotes itself only when playback is active.
        try {
            starting = app.startService(Intent(app, StashPlaybackSessionService::class.java)) != null
        } catch (_: IllegalStateException) {
            starting = false
            StashDebugLogBuffer.record("Player", "Background playback unavailable")
        } catch (_: SecurityException) {
            starting = false
            StashDebugLogBuffer.record("Player", "Background playback unavailable")
        }
    }
}

@OptIn(UnstableApi::class)
private fun createPlaybackMediaSession(context: Context, player: Player): MediaSession =
    MediaSession.Builder(context, player)
        // A transient call only suppresses playback. Keep the pause action until the user cancels it.
        .setShowPlayButtonIfPlaybackIsSuppressed(false)
        .setId(nextPlayerMediaSessionId())
        .setSessionActivity(
            PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .build()
