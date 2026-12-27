package gomeng.dev.stashplayer.core.player

import android.os.SystemClock

internal class PlaybackClock(private val now: () -> Long = SystemClock::elapsedRealtime) {
    private var playedMs = 0L
    private var startedMs: Long? = null

    fun setPlaying(playing: Boolean) {
        if (playing == (startedMs != null)) return
        val time = now()
        startedMs?.let { playedMs += time - it }
        startedMs = if (playing) time else null
    }

    private fun elapsedMs() = playedMs + (startedMs?.let { now() - it } ?: 0L)
    fun seconds(): Double = elapsedMs() / 1000.0

    fun millisUntilPlayCount(): Long? {
        val remaining = (PLAYER_ADD_PLAY_MIN_PLAY_SECONDS * 1_000).toLong() - elapsedMs()
        return when {
            remaining <= 0 -> 0L
            startedMs == null -> null
            else -> remaining
        }
    }
}

/** Only the owning playback session acknowledges server writes. */
data class PlayerResumeSaveEffectState(
    val lastAttempt: PlayerResumeSaveAttempt? = null,
    val lastSeekAtMs: Long = 0L,
    val acknowledgedPlaySeconds: Double = 0.0,
)

data class PlayerResumeSaveDecision(
    val shouldSave: Boolean,
    val state: PlayerResumeSaveEffectState,
    val payload: PlayerResumeActivitySavePayload?,
)

object PlayerResumeSyncPolicy {
    fun markSeekForResumeSave(
        state: PlayerResumeSaveEffectState,
        nowMs: Long,
    ): PlayerResumeSaveEffectState = state.copy(lastSeekAtMs = nowMs)

    fun resetSeekThrottleForStreamRefresh(
        state: PlayerResumeSaveEffectState,
    ): PlayerResumeSaveEffectState = state.copy(lastSeekAtMs = 0L)

    fun resolveResumeSave(
        state: PlayerResumeSaveEffectState,
        reason: PlayerResumeSaveReason,
        playbackPrepared: Boolean,
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        accumulatedPlaySeconds: Double,
        nowMs: Long,
    ): PlayerResumeSaveDecision {
        // A delayed lifecycle flush must never move the acknowledged clock backwards.
        val unreportedSeconds = accumulatedPlaySeconds - state.acknowledgedPlaySeconds
        if (unreportedSeconds < 0.0 || nowMs < (state.lastAttempt?.attemptedAtMs ?: 0L)) {
            return PlayerResumeSaveDecision(false, state, null)
        }
        val shouldAttempt = shouldAttemptPlayerResumeSave(
            reason = reason,
            playbackPrepared = playbackPrepared,
            isPlaying = isPlaying,
            positionMs = positionMs,
            accumulatedPlaySeconds = accumulatedPlaySeconds,
            nowMs = nowMs,
            lastAttempt = state.lastAttempt,
            lastSeekAtMs = state.lastSeekAtMs,
            // Watching the same interval twice advances elapsed time even at an identical position.
            minPositionDeltaMs = if (unreportedSeconds >= 1.0) 0 else PLAYER_RESUME_SAVE_MIN_POSITION_DELTA_MS,
        )
        if (!shouldAttempt) {
            return PlayerResumeSaveDecision(
                shouldSave = false,
                state = state,
                payload = null,
            )
        }

        // Stash adds playDuration to the stored total. Commit this state only after success.
        val nextState = state.copy(
            lastAttempt = markPlayerResumeSaveAttempt(positionMs, nowMs),
            acknowledgedPlaySeconds = accumulatedPlaySeconds,
        )
        return PlayerResumeSaveDecision(
            shouldSave = true,
            state = nextState,
            payload = resolvePlayerResumeActivitySavePayload(
                positionMs = positionMs,
                durationMs = durationMs,
                accumulatedPlaySeconds = unreportedSeconds,
            ),
        )
    }
}

typealias PlayerSceneAddPlaySyncState = PlayerAddPlayGuardState

object PlayerSceneAddPlaySyncPolicy {
    fun resolveAttempt(
        state: PlayerSceneAddPlaySyncState,
        sceneId: String,
        accumulatedPlaySeconds: Double,
        nowMs: Long,
    ): PlayerAddPlayAttemptDecision = requestPlayerAddPlayAttempt(
        state = state,
        sceneId = sceneId,
        accumulatedPlaySeconds = accumulatedPlaySeconds,
        nowMs = nowMs,
    )

    fun markSucceeded(
        state: PlayerSceneAddPlaySyncState,
        sceneId: String,
        nowMs: Long,
    ): PlayerSceneAddPlaySyncState = markPlayerAddPlayAttemptSucceeded(state, sceneId, nowMs)

    fun markFailed(
        state: PlayerSceneAddPlaySyncState,
        sceneId: String,
    ): PlayerSceneAddPlaySyncState = markPlayerAddPlayAttemptFailed(state, sceneId)
}
