package gomeng.dev.stashplayer.core.player

/** A new instance replaces the previous request when the user seeks again. */
internal class SeekResumeGate(private val requestedAtMs: Long) {
    private var frameRendered = false

    fun onFrame(renderTimeMs: Long) {
        if (renderTimeMs >= requestedAtMs) frameRendered = true
    }

    // A missing surface can be intentional during background playback. Never use the
    // grace period as evidence that a visible player has rendered its new frame.
    fun canResume(
        playerReady: Boolean,
        waitForVideo: Boolean,
        timedOut: Boolean = false,
        visibleVideo: Boolean = true,
    ): Boolean = playerReady && (!waitForVideo || frameRendered || (timedOut && !visibleVideo))
}

internal fun hasPlaybackIntent(isPlaying: Boolean, playWhenReady: Boolean, pendingResume: Boolean): Boolean =
    isPlaying || playWhenReady || pendingResume
