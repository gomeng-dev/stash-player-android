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

/** An ended playback can advance once, even if the player UI is reattached. */
internal class PlaybackEndVisit {
    private var ended = false
    var armed = false
        private set
    var consumed = false
        private set

    fun started() {
        ended = false
        consumed = false
        armed = true
    }

    fun ended(): Boolean {
        if (ended) return false
        ended = true
        return true
    }

    fun consume(): Boolean {
        if (consumed || !ended || !armed) return false
        consumed = true
        return true
    }
}
