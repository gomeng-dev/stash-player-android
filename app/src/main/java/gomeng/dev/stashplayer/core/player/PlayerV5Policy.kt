package gomeng.dev.stashplayer.core.player

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal fun precisionDivisor(liftDp: Float): Int = when {
    liftDp >= 88f -> 16
    liftDp >= 40f -> 4
    else -> 1
}

internal fun precisionSeek(fraction: Float, delta: Float, liftDp: Float): Float =
    (fraction + delta / precisionDivisor(liftDp)).coerceIn(0f, 1f)

internal fun shouldOfferSeekUndo(fromMs: Long, targetMs: Long): Boolean = abs(targetMs - fromMs) >= 30_000

internal data class VideoZoom(
    val scale: Float = 1f,
    val x: Float = 0f,
    val y: Float = 0f,
) {
    /** Focal point is relative to the center of the viewport in screen pixels. */
    fun transform(
        factor: Float,
        dx: Float,
        dy: Float,
        focusX: Float,
        focusY: Float,
        width: Float,
        height: Float,
        contentAspect: Float,
        mode: AspectRatioMode,
    ): VideoZoom {
        val next = (scale * factor).coerceIn(1f, 4f)
        if (next <= 1.001f || width <= 0f || height <= 0f) return VideoZoom()
        val aspect = contentAspect.takeIf { it > 0f && it.isFinite() } ?: (width / height)
        val fittedWidth = when (mode) {
            AspectRatioMode.Fit -> min(width, height * aspect)
            AspectRatioMode.Crop -> max(width, height * aspect)
            AspectRatioMode.Stretch -> width
        }
        val fittedHeight = if (mode == AspectRatioMode.Stretch) height else fittedWidth / aspect
        val maxX = max(0f, (next * fittedWidth - width) / 2f)
        val maxY = max(0f, (next * fittedHeight - height) / 2f)
        return VideoZoom(
            scale = next,
            x = (focusX + dx + (x - focusX) * next / scale).coerceIn(-maxX, maxX),
            y = (focusY + dy + (y - focusY) * next / scale).coerceIn(-maxY, maxY),
        )
    }
}
