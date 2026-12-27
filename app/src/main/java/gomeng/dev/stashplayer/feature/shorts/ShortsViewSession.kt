package gomeng.dev.stashplayer.feature.shorts

import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.resolveShortsInteractionOutcome

/** A pager change and Media3's end event can arrive in either order on the main thread. */
internal class ShortsViewSession(val sceneId: String) {
    private var finished = false
    var watchedMs = 0L
        private set

    fun played(deltaMs: Long) {
        if (!finished) watchedMs += deltaMs.coerceAtLeast(0)
    }

    fun discard() { finished = true }

    fun finish(positionMs: Long, durationMs: Long, watchedMs: Long, ended: Boolean, errored: Boolean = false): ShortsInteractionOutcome? {
        if (finished) return null
        finished = true
        return if (ended) ShortsInteractionOutcome.Completed
        else resolveShortsInteractionOutcome(positionMs, durationMs, watchedMs, replayed = false, errored = errored)
    }
}
