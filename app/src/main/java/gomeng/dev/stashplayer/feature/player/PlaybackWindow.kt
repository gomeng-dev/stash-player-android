package gomeng.dev.stashplayer.feature.player

import android.app.Activity
import android.util.Rational
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import gomeng.dev.stashplayer.core.player.PlayerPictureInPictureAspectRatio

/** Actual edge-to-edge app window, including split-screen and freeform resizing. */
@Composable
internal fun playerWindowSize(): DpSize {
    val pixels = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(pixels.width.toDp(), pixels.height.toDp()) }
}

@Composable
internal fun PlayerSystemBarsEffect(
    activity: Activity?,
    hideSystemBars: Boolean,
) {
    DisposableEffect(activity, hideSystemBars) {
        val window = activity?.window
        val decorView = window?.decorView
        val controller = if (window != null && decorView != null) {
            WindowInsetsControllerCompat(window, decorView)
        } else {
            null
        }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hideSystemBars) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}


internal fun PlayerPictureInPictureAspectRatio.toAndroidRational(): Rational =
    Rational(width, height)
