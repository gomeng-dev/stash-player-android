package gomeng.dev.stashplayer.core.player

/** Playback requested before a failed seek or a server reload can outlive the old stream. */
internal class PlaybackSourceIntent {
    var afterReload: Boolean? = null
    private var failedSeek = false

    fun failed(isPlaying: Boolean, playWhenReady: Boolean, pendingSeek: Boolean) {
        // Only an exact seek hides play intent behind an internal pause. Otherwise
        // Media3's current request wins, including a later focus loss or headset pause.
        failedSeek = pendingSeek && !isPlaying && !playWhenReady
    }

    fun pause(preserveReload: Boolean = false) {
        failedSeek = false
        if (!preserveReload && afterReload != null) afterReload = false
    }

    fun replacement(requested: Boolean) = requested || failedSeek

    fun prepare(prepared: Boolean, requested: Boolean): Boolean {
        val resume = afterReload ?: (!prepared || requested)
        afterReload = null
        failedSeek = false
        return resume
    }
}

/** Capture play intent once while another media surface owns audio. */
internal class PlaybackSuspension {
    var suspended = false
        private set
    private var resumeWhenAvailable = false

    fun update(blocked: Boolean, requested: Boolean): Boolean {
        if (suspended == blocked) return false
        suspended = blocked
        if (blocked) {
            resumeWhenAvailable = requested
            return false
        }
        return resumeWhenAvailable.also { resumeWhenAvailable = false }
    }

    fun prepare(requested: Boolean): Boolean {
        if (!suspended) return requested
        resumeWhenAvailable = requested
        return false
    }

    fun wantsPlayback(requested: Boolean): Boolean = if (suspended) resumeWhenAvailable else requested
}

/** Session-scoped end event. Widget disposal or reattachment never starts a second countdown. */
internal class PlaybackEndVisit {
    private var ended = false
    var armed = false
        private set
    var consumed = false
        private set
    var nextId: String? = null
        private set
    var remainingMillis = COUNTDOWN_MS
        private set

    fun started() {
        if (ended) {
            ended = false
            consumed = false
            nextId = null
            remainingMillis = COUNTDOWN_MS
        }
        armed = true
    }

    fun ended(): Boolean {
        if (ended) return false
        ended = true
        return true
    }

    fun select(id: String) {
        if (id != nextId) {
            nextId = id
            remainingMillis = COUNTDOWN_MS
        }
    }

    fun tick(id: String, elapsedMillis: Long) {
        if (id == nextId && !consumed && ended) {
            remainingMillis = (remainingMillis - elapsedMillis.coerceAtLeast(0L)).coerceAtLeast(0L)
        }
    }

    fun consume(id: String? = null): Boolean {
        if (consumed || !ended || !armed || (id != null && id != nextId)) return false
        consumed = true
        return true
    }

    private companion object {
        const val COUNTDOWN_MS = 5_000L
    }
}
