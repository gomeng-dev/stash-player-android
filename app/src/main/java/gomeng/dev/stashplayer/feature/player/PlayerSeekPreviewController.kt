package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.core.player.coerceSeekRequestPosition
import gomeng.dev.stashplayer.core.player.shouldClearPendingSeekWatch
import gomeng.dev.stashplayer.core.player.shouldFallbackAfterSeekReset

data class PlayerSeekPreviewControllerState(
    val preview: PlayerSeekPreview? = null,
    val resumeAfterPreview: Boolean = false,
    val pendingSeekTargetMs: Long? = null,
    val pendingSeekStartedAtMs: Long = 0L,
)

data class PlayerSeekPreviewUpdate(
    val state: PlayerSeekPreviewControllerState,
    val holdPlayback: Boolean = false,
    val resumeCancelledPreview: Boolean = false,
)

data class PlayerSeekReleaseUpdate(
    val state: PlayerSeekPreviewControllerState,
    val targetPositionMs: Long,
    val resumePlayback: Boolean,
    val markResumeSaveAtMs: Long,
)

sealed interface PlayerPendingSeekAction {
    data object Keep : PlayerPendingSeekAction
    data object Clear : PlayerPendingSeekAction
    data class Fallback(val targetPositionMs: Long) : PlayerPendingSeekAction
}

data class PlayerPendingSeekWatchUpdate(
    val state: PlayerSeekPreviewControllerState,
    val action: PlayerPendingSeekAction,
)

object PlayerSeekPreviewController {
    fun updatePreview(
        state: PlayerSeekPreviewControllerState,
        preview: PlayerSeekPreview?,
        playbackRequested: Boolean,
    ): PlayerSeekPreviewUpdate {
        if (preview == null) {
            return PlayerSeekPreviewUpdate(
                state = state.copy(preview = null, resumeAfterPreview = false),
                resumeCancelledPreview = state.preview != null && state.resumeAfterPreview,
            )
        }
        val starting = state.preview == null
        return PlayerSeekPreviewUpdate(
            state = state.copy(
                preview = preview,
                resumeAfterPreview = if (starting) playbackRequested else state.resumeAfterPreview,
            ),
            holdPlayback = starting && playbackRequested,
        )
    }

    fun releaseSeek(
        state: PlayerSeekPreviewControllerState,
        targetPositionMs: Long,
        durationMs: Long,
        playbackRequested: Boolean,
        nowMs: Long,
    ): PlayerSeekReleaseUpdate {
        val target = coerceSeekRequestPosition(targetPositionMs, durationMs)
        return PlayerSeekReleaseUpdate(
            state = PlayerSeekPreviewControllerState(
                pendingSeekTargetMs = target,
                pendingSeekStartedAtMs = nowMs,
            ),
            targetPositionMs = target,
            resumePlayback = if (state.preview != null) state.resumeAfterPreview else playbackRequested,
            markResumeSaveAtMs = nowMs,
        )
    }

    fun resolvePendingSeekWatch(
        state: PlayerSeekPreviewControllerState,
        currentPositionMs: Long,
        hasFallbackCandidate: Boolean,
        nowMs: Long,
        playbackConfirmed: Boolean = true,
    ): PlayerPendingSeekWatchUpdate {
        val pendingTarget = state.pendingSeekTargetMs
            ?: return PlayerPendingSeekWatchUpdate(state, PlayerPendingSeekAction.Keep)
        if (!playbackConfirmed) return PlayerPendingSeekWatchUpdate(state, PlayerPendingSeekAction.Keep)
        val elapsedSinceSeekMs = nowMs - state.pendingSeekStartedAtMs
        return when {
            shouldFallbackAfterSeekReset(
                pendingTargetMs = pendingTarget,
                elapsedSinceSeekMs = elapsedSinceSeekMs,
                currentPositionMs = currentPositionMs,
                hasFallbackCandidate = hasFallbackCandidate,
            ) -> PlayerPendingSeekWatchUpdate(
                state = state.clearPendingSeekWatch(),
                action = PlayerPendingSeekAction.Fallback(pendingTarget),
            )
            shouldClearPendingSeekWatch(
                pendingTargetMs = pendingTarget,
                elapsedSinceSeekMs = elapsedSinceSeekMs,
                currentPositionMs = currentPositionMs,
            ) -> PlayerPendingSeekWatchUpdate(
                state = state.clearPendingSeekWatch(),
                action = PlayerPendingSeekAction.Clear,
            )
            else -> PlayerPendingSeekWatchUpdate(state, PlayerPendingSeekAction.Keep)
        }
    }

    fun cleanupTransientSeekState(state: PlayerSeekPreviewControllerState): PlayerSeekPreviewControllerState =
        state.copy(
            preview = null,
            resumeAfterPreview = false,
            pendingSeekTargetMs = null,
            pendingSeekStartedAtMs = 0L,
        )

    private fun PlayerSeekPreviewControllerState.clearPendingSeekWatch(): PlayerSeekPreviewControllerState =
        copy(
            pendingSeekTargetMs = null,
            pendingSeekStartedAtMs = 0L,
        )
}
