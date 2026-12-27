package gomeng.dev.stashplayer.feature.shorts

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.STASH_SHORTS_DEFAULT_PREWARM_AHEAD_COUNT
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashStreamResolver
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.shouldPausePlayerForLifecycleStop
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class ShortsPreparedPlayback(
    val sceneId: String,
    val stream: StashStream,
    val controller: StashPlayerController,
)

internal class ShortsPlaybackIntent {
    private var current: String? = null
    private var wantsPlay = false
    var allowed = false
    var obscured = false

    fun replay(sceneId: String) {
        if (sceneId == current) wantsPlay = true
    }

    fun select(sceneId: String) {
        if (current == sceneId) return
        current = sceneId
        wantsPlay = true
    }

    fun toggle(sceneId: String): Boolean {
        if (sceneId != current) return false
        wantsPlay = !wantsPlay
        return wantsPlay
    }

    fun externalPlayback(sceneId: String, play: Boolean) {
        if (current == sceneId && allowed && !obscured) wantsPlay = play
    }

    fun shouldPlay(sceneId: String): Boolean = sceneId == current && wantsPlay && allowed && !obscured
}

internal class ShortsPlaybackControllerPool(
    private val context: Context,
    private val resolver: StashStreamResolver,
    private val profile: StashServerProfile?,
    private val onPlaybackEnded: (String) -> Unit,
    private val onRecord: (SceneCardModel, ShortsInteractionOutcome, Long, Float) -> Unit,
    private val onPlaybackError: (String, String?) -> Unit = { _, _ -> },
) {
    private val intent = ShortsPlaybackIntent()
    val deviceOnly get() = profile == null
    private var current: SceneCardModel? = null
    private var visit: ShortsViewSession? = null
    private var mediaAvailable = false
    private var muted = profile == null
    private val activeVolume get() = if (muted) 0f else 1f
    private var backgroundEnabled = false
    private var applyingIntent = false
    private var publish: ((StashPlayerController?) -> Unit)? = null
    private var released = false
    private val loads = mutableMapOf<String, Any>()
    private val prepared = mutableStateMapOf<String, ShortsPreparedPlayback>()
    private val errors = mutableStateMapOf<String, String>()
    private val listeners = linkedMapOf<String, Player.Listener>()

    fun controllerFor(sceneId: String): StashPlayerController? = prepared[sceneId]?.controller

    fun streamFor(sceneId: String): StashStream? = prepared[sceneId]?.stream

    fun errorFor(sceneId: String): String? = errors[sceneId]

    fun setMuted(value: Boolean) {
        if (value == muted) return
        muted = value
        current?.id?.takeIf { mediaAvailable && intent.shouldPlay(it) }
            ?.let(::controllerFor)?.player?.volume = activeVolume
    }

    private fun failureMessage(error: Exception): String =
        if (profile == null) stashString(R.string.playback_device_error)
        else redactStashCredentialText(error.message ?: error::class.simpleName.orEmpty())

    fun setSessionSink(sink: ((StashPlayerController?) -> Unit)?) {
        publish?.invoke(null)
        publish = sink
        syncSession()
    }

    private fun syncSession() {
        val id = current?.id
        val available = !released && mediaAvailable && backgroundEnabled && intent.allowed && !intent.obscured
        publish?.invoke(if (available && id != null && id !in errors) controllerFor(id) else null)
    }

    fun clear(sceneId: String, discarded: Boolean = false) {
        if (current?.id == sceneId) {
            if (discarded) visit?.discard() else finishVisit()
            current = null
            visit = null
            syncSession()
        }
        loads.remove(sceneId)
        val playback = prepared.remove(sceneId)
        val listener = listeners.remove(sceneId)
        if (playback != null && listener != null) {
            playback.controller.player.removeListener(listener)
        }
        playback?.controller?.release()
        errors.remove(sceneId)
    }

    fun releaseOutside(sceneIds: Set<String>) {
        loads.keys.retainAll(sceneIds)
        current?.id?.takeIf { it !in sceneIds }?.let { clear(it) }
        val staleIds = prepared.keys.filterNot { it in sceneIds }
        staleIds.forEach { clear(it) }
        errors.keys.filterNot { it in sceneIds }.forEach(errors::remove)
    }

    suspend fun ensurePrepared(scene: SceneCardModel): ShortsPreparedPlayback? {
        if (released) return null
        prepared[scene.id]?.let { return it }
        val ticket = Any()
        loads[scene.id] = ticket
        return try {
            val stream = resolver.resolve(scene.id)
            currentCoroutineContext().ensureActive()
            if (released || loads[scene.id] !== ticket || scene.id != stream.sceneId) return null
            val controller = StashPlayerController(
                context = context,
                profile = profile,
                bufferSharingPlayerCount = 1 + STASH_SHORTS_DEFAULT_PREWARM_AHEAD_COUNT,
            )
            val listener = object : Player.Listener {
                override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                    if (applyingIntent || released || controllerFor(scene.id) !== controller) return
                    if (current?.id != scene.id || !mediaAvailable || !intent.allowed || intent.obscured) {
                        if (playWhenReady) controller.pause()
                        return
                    }
                    // The system transport controls, headset and audio focus can change the
                    // player's requested state without going through the on-screen buttons.
                    intent.externalPlayback(scene.id, playWhenReady)
                    if (playWhenReady) controller.player.volume = activeVolume
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (current?.id == scene.id && controllerFor(scene.id) === controller) {
                        if (isPlaying && visit?.finished == true) visit = ShortsViewSession(scene.id, replayed = true)
                        visit?.setPlaying(isPlaying, SystemClock.elapsedRealtime())
                    }
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED && current?.id == scene.id &&
                        controllerFor(scene.id) === controller && finishVisit(ended = true)
                    ) {
                        onPlaybackEnded(scene.id)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (controllerFor(scene.id) !== controller || controller.isRecovering(error)) return
                    errors[scene.id] = failureMessage(error)
                    syncSession()
                    onPlaybackError(scene.id, errors[scene.id])
                }
            }
            controller.player.addListener(listener)
            listeners[scene.id] = listener
            val play = mediaAvailable && intent.shouldPlay(scene.id)
            val playback = ShortsPreparedPlayback(scene.id, stream, controller)
            prepared[scene.id] = playback
            errors.remove(scene.id)
            controller.player.volume = if (play) activeVolume else 0f
            controller.prepare(
                uri = stream.uri,
                title = stream.title,
                startPositionMs = 0L,
                playWhenReady = play,
                captionTracks = stream.captionTracks,
            )
            syncSession()
            playback
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (loads[scene.id] === ticket) {
                val failed = prepared.remove(scene.id)
                listeners.remove(scene.id)?.let { failed?.controller?.player?.removeListener(it) }
                syncSession()
                failed?.controller?.release()
                errors[scene.id] = failureMessage(error)
            }
            null
        } finally {
            if (loads[scene.id] === ticket) loads.remove(scene.id)
        }
    }

    fun activate(scene: SceneCardModel) {
        if (released) return
        if (current?.id != scene.id) {
            finishVisit()
            current = scene
            visit = ShortsViewSession(scene.id)
            // A warm decoder retained after a reverse swipe belongs to a new visit.
            controllerFor(scene.id)?.player?.takeIf { it.currentPosition > 0L || it.playbackState == Player.STATE_ENDED }
                ?.seekTo(0L)
            intent.select(scene.id)
            intent.replay(scene.id)
        }
        applyPlaybackIntent()
    }

    private fun finishVisit(ended: Boolean = false): Boolean {
        val scene = current ?: return false
        val step = visit ?: return false
        val player = controllerFor(scene.id)?.player
        step.setPlaying(false, SystemClock.elapsedRealtime())
        val position = player?.currentPosition?.coerceAtLeast(0L) ?: 0L
        val duration = player?.duration?.coerceAtLeast(0L) ?: 0L
        val complete = ended || player?.playbackState == Player.STATE_ENDED
        val outcome = step.finish(
            position, duration, step.watchedMs, complete,
            errored = player?.playerError != null || scene.id in errors,
        ) ?: return false
        val progress = when {
            complete -> 1f
            duration > 0L -> (position.toFloat() / duration).coerceIn(0f, 1f)
            else -> 0f
        }
        onRecord(scene, outcome, step.watchedMs, progress)
        return true
    }

    fun observeLifecycle(lifecycle: Lifecycle, backgroundPlayback: Boolean): LifecycleEventObserver {
        fun updatePlayback() {
            val state = lifecycle.currentState
            val allowed = state.isAtLeast(Lifecycle.State.STARTED) ||
                (state != Lifecycle.State.DESTROYED && !shouldPausePlayerForLifecycleStop(backgroundPlayback))
            if (released || (intent.allowed == allowed && backgroundEnabled == backgroundPlayback)) return
            backgroundEnabled = backgroundPlayback
            intent.allowed = allowed
            applyPlaybackIntent()
        }
        val observer = LifecycleEventObserver { _, _ -> updatePlayback() }
        lifecycle.addObserver(observer)
        updatePlayback()
        return observer
    }

    fun seekTo(sceneId: String, targetMs: Long) {
        if (released || current?.id != sceneId) return
        // Waiting for a first frame uses an internal pause. It is not a user pause.
        applyInternalChange { controllerFor(sceneId)?.seekTo(targetMs) }
    }

    fun toggle(sceneId: String): Boolean {
        if (sceneId != current?.id || released) return false
        val player = controllerFor(sceneId)?.player
        if (player?.playbackState == Player.STATE_ENDED) {
            finishVisit(ended = true)
            visit = ShortsViewSession(sceneId, replayed = true)
            player.seekTo(0L)
            intent.replay(sceneId)
            applyPlaybackIntent()
            return true
        }
        val playing = intent.toggle(sceneId)
        applyPlaybackIntent()
        return playing
    }

    fun setMediaAvailable(value: Boolean) {
        if (mediaAvailable == value || released) return
        mediaAvailable = value
        applyPlaybackIntent()
    }

    fun setObscured(value: Boolean) {
        if (intent.obscured == value) return
        intent.obscured = value
        applyPlaybackIntent()
    }

    fun releaseAll() {
        if (released) return
        released = true
        setSessionSink(null)
        finishVisit()
        current = null
        visit = null
        loads.clear()
        prepared.keys.toList().forEach { clear(it) }
        errors.clear()
    }

    private inline fun applyInternalChange(change: () -> Unit) {
        val previous = applyingIntent
        applyingIntent = true
        try {
            change()
        } finally {
            applyingIntent = previous
        }
    }

    private fun applyPlaybackIntent() = applyInternalChange {
        val target = current?.id?.takeIf { mediaAvailable && intent.shouldPlay(it) }
        prepared.forEach { (id, playback) ->
            if (id != target) {
                playback.controller.player.volume = 0f
                playback.controller.pause()
            }
        }
        target?.let(::controllerFor)?.let { controller ->
            controller.player.volume = activeVolume
            if (controller.player.playbackState != Player.STATE_ENDED) controller.resumePlaybackIfDesired(true)
        }
        syncSession()
    }
}
