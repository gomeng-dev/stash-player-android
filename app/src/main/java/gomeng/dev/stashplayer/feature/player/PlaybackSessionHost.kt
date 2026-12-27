package gomeng.dev.stashplayer.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.findHostActivity
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.core.network.StashServerProfile

/** One host above the destinations. Watch, fullscreen, PiP and mini only replace the surface. */
@Composable
internal fun PlaybackSessionHost(sceneId: String?, suspended: Boolean, profile: StashServerProfile?) {
    val context = LocalContext.current
    val app = context.applicationContext as StashPlayerApp
    val sessions = app.playbackSessions
    val library = LocalStashSession.current.library
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val activity = context.findHostActivity() ?: LocalView.current.context.findHostActivity()
    SideEffect {
        sessions.select(sceneId, profile, library, suspended)
    }
    DisposableEffect(lifecycle, sessions) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> sessions.hostStarted()
                Lifecycle.Event.ON_PAUSE -> sessions.current.value?.flush()
                Lifecycle.Event.ON_STOP -> if (activity?.isChangingConfigurations != true) {
                    sessions.hostStopped(activity?.isInPictureInPictureMode == true)
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (activity?.isChangingConfigurations != true) sessions.close()
        }
    }
}
