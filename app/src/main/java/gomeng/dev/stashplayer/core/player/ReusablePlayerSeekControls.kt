package gomeng.dev.stashplayer.core.player

data class ReusablePlayerSeekRowState(
    val currentLabel: String,
    val endLabel: String,
    val sliderFraction: Float,
    val sliderEnabled: Boolean,
)

fun defaultPlayerFullscreenSeekBarVisualPolicy(): PlayerFullscreenSeekBarVisualPolicy =
    PlayerFullscreenSeekBarVisualPolicy(
        touchTargetHeightDp = 48,
        restingTrackHeightDp = 2,
        activeTrackHeightDp = 4,
        thumbDiameterDp = 8,
    )

fun buildReusablePlayerSeekRowState(
    displayedPositionMs: Long,
    durationMs: Long,
    sliderFraction: Float,
    sliderEnabled: Boolean,
    showRemaining: Boolean = true,
): ReusablePlayerSeekRowState {
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val safePositionMs = displayedPositionMs.coerceIn(0L, safeDurationMs)
    val remainingMs = (safeDurationMs - safePositionMs).coerceAtLeast(0L)
    return ReusablePlayerSeekRowState(
        currentLabel = formatPlayerPosition(safePositionMs),
        endLabel = if (showRemaining) "-${formatPlayerPosition(remainingMs)}" else formatPlayerPosition(safeDurationMs),
        sliderFraction = sliderFraction.coerceIn(0f, 1f),
        sliderEnabled = sliderEnabled && safeDurationMs > 0L,
    )
}
