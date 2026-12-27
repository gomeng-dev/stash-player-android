package gomeng.dev.stashplayer.feature.player

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.player.DeviceCaptions
import gomeng.dev.stashplayer.core.player.DeviceMovie
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.readDeviceCaptions
import gomeng.dev.stashplayer.core.player.readDeviceMovie
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal enum class PlayerSettingsPanel { Subtitles, Playback }

internal class PlayerDeviceFiles {
    var panel by mutableStateOf<PlayerSettingsPanel?>(null)
    var busy by mutableStateOf(false)
    var movie by mutableStateOf<DeviceMovie?>(null)
    var captions by mutableStateOf<DeviceCaptions?>(null)
    var openMovie: () -> Unit = {}
    var openCaptions: () -> Unit = {}
    val blocked get() = busy || panel != null || movie != null
}

@Composable
internal fun rememberPlayerFiles(
    settings: StashSettingsRepository,
    notices: PlayerNoticeState,
    setDevicePreview: (Boolean) -> Unit,
): PlayerDeviceFiles {
    val state = remember { PlayerDeviceFiles() }
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val picking = remember { mutableStateOf(false) }
    var ownsSuspension by remember { mutableStateOf(false) }

    fun finish(uri: Uri?, subtitles: Boolean) {
        if (uri == null) {
            state.busy = false
            return
        }
        state.panel = null
        scope.launch {
            try {
                if (subtitles) {
                    val track = requireNotNull(withTimeoutOrNull(6_000L) { context.readDeviceCaptions(uri) })
                    settings.setSubtitleLanguage(SubtitleLanguagePreference.Auto)
                    state.captions = track
                    notices.show(stashString(R.string.playback_caption_saved, track.count))
                } else {
                    state.movie = requireNotNull(withTimeoutOrNull(6_000L) { context.readDeviceMovie(uri) })
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notices.show(stashString(if (subtitles) R.string.playback_caption_error else R.string.playback_device_error))
            } finally {
                state.busy = false
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        finish(uri, picking.value)
    }
    fun unavailable(subtitles: Boolean) {
        state.panel = null
        state.busy = false
        notices.show(stashString(if (subtitles) R.string.playback_caption_error else R.string.playback_device_error))
    }
    fun open(subtitles: Boolean) {
        if (state.busy) return
        state.busy = true
        picking.value = subtitles
        ownsSuspension = true
        setDevicePreview(true)
        try {
            launcher.launch(
                if (subtitles) arrayOf("text/*", "application/x-subrip", "application/octet-stream")
                else arrayOf("video/*"),
            )
        } catch (_: ActivityNotFoundException) {
            unavailable(subtitles)
        } catch (_: SecurityException) {
            unavailable(subtitles)
        }
    }
    state.openMovie = { open(false) }
    state.openCaptions = { open(true) }

    // A provider can cancel synchronously before Compose ever sees a busy frame.
    LaunchedEffect(ownsSuspension, lifecycle, state.movie, state.busy) {
        if (ownsSuspension && !state.busy && state.movie == null && lifecycle.isAtLeast(Lifecycle.State.STARTED)) {
            ownsSuspension = false
            setDevicePreview(false)
        }
    }
    DisposableEffect(Unit) {
        onDispose { if (ownsSuspension) setDevicePreview(false) }
    }
    return state
}

@Composable
internal fun rememberDeviceCue(controller: StashPlayerController, captions: DeviceCaptions?): String? {
    var activeLine by remember(controller, captions) { mutableStateOf<String?>(null) }
    LaunchedEffect(controller, captions) {
        if (captions == null) return@LaunchedEffect
        while (true) {
            activeLine = captions.at(controller.player.currentPosition.coerceAtLeast(0L))
            delay(if (controller.player.isPlaying) 50L else 150L)
        }
    }
    return activeLine
}
