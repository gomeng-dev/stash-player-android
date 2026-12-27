package gomeng.dev.stashplayer.core.player

import android.content.Context
import androidx.media3.common.Player
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.network.GraphQlStashStreamResolver
import gomeng.dev.stashplayer.core.network.ResolvedStashStreamCandidate
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal data class QueuePlaybackDefaults(
    val preference: StashStreamPreference,
    val resumeEnabled: Boolean,
    val introSkipSeconds: Int,
    val speed: Float,
)

internal sealed interface PlaybackSource {
    data object Loading : PlaybackSource
    data class Available(val stream: StashStream) : PlaybackSource
    data class Failure(val message: String) : PlaybackSource
}

/** The lifetime is one open scene in one account. This class never owns a View or Activity. */
internal class PlaybackSession(
    context: Context,
    parent: CoroutineScope,
    val sceneId: String,
    val profile: StashServerProfile,
    val library: StashLocalLibraryRepository,
    reports: PlaybackReports,
    private val serviceChanged: () -> Unit,
) {
    private val scope = CoroutineScope(parent.coroutineContext + SupervisorJob(parent.coroutineContext[Job]))
    val client = StashGraphQlClient(profile)
    val controller = StashPlayerController(context, profile)
    val reporting = reports.forScene(sceneId, client, library)
    val endVisit = PlaybackEndVisit()
    val recommendations by lazy(LazyThreadSafetyMode.NONE) {
        PlaybackRecommendations(scope, sceneId, buildSimilarScenesRepository(client, profile))
    }
    private val sourceState = MutableStateFlow<PlaybackSource>(PlaybackSource.Loading)
    val source = sourceState.asStateFlow()
    private var load: Job? = null
    private var metadataLoad: Job? = null
    private var pendingHistory: Job? = null
    private val sourceIntent = controller.sourceIntent
    private var restartRequested = false
    private var sourceGeneration = 0L
    private val suspension = PlaybackSuspension()
    private var blockedByHost = false
    private var blockedByDeviceFile = false
    private var closed = false
    var prepared = false
        private set
    var selectedIndex = 0
    var preference: StashStreamPreference? = null
    var preparedCandidate: String? = null
        private set
    var playlistCheckpoint: ((Long) -> Unit)? = null
    var backgroundEnabled = false
        private set
    val suspended get() = suspension.suspended
    private var openingFromSystemQueue = false
    val serveMedia get() = !closed && backgroundEnabled && !suspended && (prepared || openingFromSystemQueue)
    private var hostVisible = true
    private var backgroundServiceReady = false
    private val canPlay get() = hostVisible || (backgroundServiceReady && serveMedia)

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (closed) return
            reporting.playing(isPlaying)
            if (isPlaying) endVisit.started()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (!closed && playbackState == Player.STATE_ENDED && endVisit.ended()) flush()
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (closed) return
            if (playWhenReady && (suspended || !canPlay)) controller.pause()
            if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY) flush()
            else if (!playWhenReady) scheduleHistory()
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) scheduleHistory()
        }
    }

    private fun scheduleHistory() {
        if (closed || !prepared) return
        // Media3 also pauses internally on an exact seek. Coalesce that pause and the
        // subsequent discontinuities, including remote controls and a paused mini player.
        pendingHistory?.cancel()
        pendingHistory = scope.launch {
            delay(PLAYER_RESUME_SAVE_SEEK_DEBOUNCE_MS)
            checkpointHistory()
        }
    }

    fun checkpointHistory() {
        if (closed || !prepared) return
        val player = controller.player
        reporting.checkpoint(player.currentPosition, player.duration, player.playbackState == Player.STATE_ENDED)
    }

    init {
        controller.player.addListener(listener)
        reload()
        scope.launch {
            while (isActive) {
                delay(PLAYER_RESUME_SAVE_INTERVAL_MS)
                flush(PlayerResumeSaveReason.Periodic)
            }
        }
    }

    fun startFromSystemQueue(defaults: QueuePlaybackDefaults) {
        openingFromSystemQueue = true
        sourceIntent.afterReload = true
        setBackgroundPlayback(true)
        scope.launch {
            val result = source.first { it !is PlaybackSource.Loading }
            openingFromSystemQueue = false
            if (result !is PlaybackSource.Available || prepared) {
                serviceChanged()
                return@launch
            }
            val stream = result.stream
            preference = defaults.preference
            val candidate = PlayerStreamSelectionController.orderResolvedCandidatesForPreference(
                PlayerStreamSelectionController.resolvedCandidates(stream), stream.streamCandidates, defaults.preference,
            ).first()
            val resume = resolvePlayerResumeStartPositionMs(
                stream.startPositionMs, stream.durationSeconds, resumeEnabled = defaults.resumeEnabled,
            )
            val start = resolvePlayerOpeningPositionMs(resume, defaults.introSkipSeconds, stream.durationSeconds)
            prepare(stream, candidate, start, defaults.speed)
        }
    }

    fun reload() {
        if (closed) return
        val generation = ++sourceGeneration
        load?.cancel()
        metadataLoad?.cancel()
        if (prepared && sourceIntent.afterReload == null) {
            sourceIntent.afterReload = suspension.wantsPlayback(controller.resumeWithReplacementSource)
            controller.pause(preserveReload = true)
            flush()
        }
        sourceState.value = PlaybackSource.Loading
        load = scope.launch {
            try {
                StashDebugLogBuffer.record("Player", playerPlaybackInfoLoadStartLogMessage(sceneId))
                val stream = GraphQlStashStreamResolver(client, profile).resolve(sceneId)
                if (closed || generation != sourceGeneration || stream.sceneId != sceneId) return@launch
                StashDebugLogBuffer.record(
                    "Player",
                    playerPlaybackInfoLoadSuccessLogMessage(
                        sceneId, stream.resolvedCandidates.size,
                        !stream.thumbnailUrl.isNullOrBlank() || !stream.spriteImageUrl.isNullOrBlank(),
                    ),
                )
                preparedCandidate = null
                selectedIndex = 0
                sourceState.value = PlaybackSource.Available(stream)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (closed || generation != sourceGeneration) return@launch
                StashDebugLogBuffer.record("Player", "Playback info load failed")
                sourceState.value = PlaybackSource.Failure(
                    sanitizePlaybackErrorText(error.message) ?: stashString(R.string.auto_kr_0447),
                )
            }
        }
    }

    /** A management edit must not replace the selected stream, seek or abandon the current visit. */
    fun refreshMetadata() {
        val previous = (source.value as? PlaybackSource.Available)?.stream ?: return
        if (closed) return
        val generation = sourceGeneration
        metadataLoad?.cancel()
        metadataLoad = scope.launch {
            try {
                val fresh = GraphQlStashStreamResolver(client, profile).resolve(sceneId)
                if (!isActive || closed || generation != sourceGeneration || fresh.sceneId != sceneId) return@launch
                sourceState.value = PlaybackSource.Available(
                    previous.copy(
                        title = fresh.title,
                        tags = fresh.tags,
                        studioName = fresh.studioName,
                        thumbnailUrl = fresh.thumbnailUrl,
                        rating100 = fresh.rating100,
                        oCounter = fresh.oCounter,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                StashDebugLogBuffer.record("Player", "Scene metadata refresh failed")
            }
        }
    }

    /** A library restart can target a scene that is already playing in the mini player. */
    fun restart() {
        if (closed) return
        endVisit.consume()
        if (!prepared || source.value !is PlaybackSource.Available || controller.lastError != null) {
            restartRequested = true
            sourceIntent.afterReload = true
            if (source.value !is PlaybackSource.Loading && (prepared || source.value is PlaybackSource.Failure)) reload()
            return
        }
        reporting.markSeek()
        controller.seekTo(0L, resumePlayback = suspension.prepare(true) && canPlay)
    }

    fun prepare(
        stream: StashStream,
        candidate: ResolvedStashStreamCandidate,
        positionMs: Long,
        speed: Float,
        retry: Boolean = false,
    ) {
        if (closed || (source.value as? PlaybackSource.Available)?.stream !== stream) return
        val key = PlayerStreamSelectionController.candidateKey(candidate)
        if (!retry && prepared && key == preparedCandidate) return
        val requested = sourceIntent.prepare(prepared, suspension.wantsPlayback(controller.resumeWithReplacementSource))
        if (!prepared) controller.setPlaybackSpeed(speed)
        preparedCandidate = key
        prepared = true
        controller.clearLastError()
        val start = if (restartRequested) 0L else positionMs.coerceAtLeast(0L)
        restartRequested = false
        reporting.recordHistory(stream.toPlayerSceneCardModel(start, 0L, isInWatchLater = false))
        controller.prepare(
            uri = candidate.uri,
            title = stream.title,
            startPositionMs = start,
            playWhenReady = suspension.prepare(requested) && canPlay,
            captionTracks = stream.captionTracks,
        )
        serviceChanged()
    }

    fun setHostVisibility(visible: Boolean, serviceReady: Boolean = false) {
        if (closed) return
        hostVisible = visible
        backgroundServiceReady = serviceReady
        if (!canPlay) controller.pause()
    }

    fun setBackgroundPlayback(enabled: Boolean) {
        if (closed || backgroundEnabled == enabled) return
        backgroundEnabled = enabled
        if (!canPlay) controller.pause()
        serviceChanged()
    }

    fun setSuspended(value: Boolean) {
        blockedByHost = value
        updateSuspension()
    }

    fun setDevicePreview(value: Boolean) {
        blockedByDeviceFile = value
        updateSuspension()
    }

    private fun updateSuspension() {
        val value = blockedByHost || blockedByDeviceFile
        if (closed || suspended == value) return
        val resume = suspension.update(value, !prepared || controller.resumeWithReplacementSource)
        if (value) {
            controller.pause(preserveReload = true)
            flush()
        } else if (resume && prepared && canPlay && controller.player.playbackState != Player.STATE_ENDED) {
            controller.resumePlaybackIfDesired(true)
        }
        serviceChanged()
    }

    fun flush(reason: PlayerResumeSaveReason = PlayerResumeSaveReason.Final) {
        if (closed || !prepared) return
        if (reason == PlayerResumeSaveReason.Final) pendingHistory?.cancel()
        val player = controller.player
        if (player.duration > 0) playlistCheckpoint?.invoke(player.currentPosition.coerceIn(0L, player.duration))
        reporting.flush(player, reason)
    }

    fun close() {
        if (closed) return
        reporting.playing(false)
        flush()
        closed = true
        playlistCheckpoint = null
        scope.cancel()
        controller.player.removeListener(listener)
        controller.release()
    }
}
