package gomeng.dev.stashplayer.feature.shorts

import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.resolveShortsInteractionOutcome

/** A pager change and Media3's end event can arrive in either order on the main thread. */
internal class ShortsViewSession(val sceneId: String, private val replayed: Boolean = false) {
    var finished = false
        private set
    private var startedAtMs: Long? = null

    fun setPlaying(playing: Boolean, nowMs: Long) {
        if (finished || playing == (startedAtMs != null)) return
        startedAtMs?.let { played(nowMs - it) }
        startedAtMs = if (playing) nowMs else null
    }
    var watchedMs = 0L
        private set

    fun played(deltaMs: Long) {
        if (!finished) watchedMs += deltaMs.coerceAtLeast(0)
    }

    fun discard() { finished = true }

    fun finish(positionMs: Long, durationMs: Long, watchedMs: Long, ended: Boolean, errored: Boolean = false): ShortsInteractionOutcome? {
        if (finished) return null
        if (!ended && !errored && watchedMs <= 0L && positionMs <= 0L) return null
        finished = true
        if (ended && !errored && !replayed) return ShortsInteractionOutcome.Completed
        return resolveShortsInteractionOutcome(positionMs, durationMs, watchedMs, replayed = replayed, errored = errored)
    }
}
