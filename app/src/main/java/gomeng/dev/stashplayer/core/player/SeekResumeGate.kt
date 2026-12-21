package gomeng.dev.stashplayer.core.player

/** A new instance replaces the previous request when the user seeks again. */
internal class SeekResumeGate(private val requestedAtMs: Long) {
    private var frameRendered = false

    fun onFrame(renderTimeMs: Long) {
        if (renderTimeMs >= requestedAtMs) frameRendered = true
    }

    fun canResume(playerReady: Boolean, waitForVideo: Boolean, timedOut: Boolean = false): Boolean =
        playerReady && (!waitForVideo || frameRendered || timedOut)
}

internal fun hasPlaybackIntent(isPlaying: Boolean, playWhenReady: Boolean, pendingResume: Boolean): Boolean =
    isPlaying || playWhenReady || pendingResume
