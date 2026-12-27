package gomeng.dev.stashplayer.feature.shorts

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.STASH_SHORTS_MAX_CONFIGURABLE_DURATION_SECONDS
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.DeviceMovie
import gomeng.dev.stashplayer.core.player.readDeviceMovie
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.Text

internal class DeviceShortsFiles {
    var clips by mutableStateOf<List<DeviceMovie>?>(null)
    var busy by mutableStateOf(false)
    var open: () -> Unit = {}
}

@Composable
internal fun rememberDeviceShorts(profile: StashServerProfile?, notify: (String) -> Unit): DeviceShortsFiles {
    val state = remember(profile) { DeviceShortsFiles() }
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val report by rememberUpdatedState(notify)
    var reading by remember(profile) { mutableStateOf<Job?>(null) }
    val limit = STASH_SHORTS_MAX_CONFIGURABLE_DURATION_SECONDS
    fun invalid() {
        report(stashString(R.string.playback_device_shorts_error, limit))
        state.busy = false
    }

    // Do not persist document grants, provider paths, file names or this temporary list.
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!state.busy) return@rememberLauncherForActivityResult
        if (uris.isEmpty()) {
            state.busy = false
            return@rememberLauncherForActivityResult
        }
        reading = scope.launch {
            try {
                val unique = uris.distinct()
                val valid = unique.mapNotNull { uri ->
                    ensureActive()
                    try {
                        withTimeoutOrNull(5_000L) { context.readDeviceMovie(uri, limit) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                }
                ensureActive()
                if (valid.isEmpty()) invalid()
                else {
                    state.clips = valid
                    val omitted = unique.size - valid.size
                    if (omitted > 0) report(stashString(R.string.playback_device_skipped, omitted))
                }
            } finally {
                state.busy = false
                reading = null
            }
        }
    }
    state.open = {
        if (!state.busy) {
            state.busy = true
            try {
                chooser.launch(arrayOf("video/*"))
            } catch (_: ActivityNotFoundException) {
                invalid()
            } catch (_: SecurityException) {
                invalid()
            }
        }
    }
    if (state.busy && reading != null) {
        fun cancel() {
            reading?.cancel()
            state.busy = false
        }
        StashDialog(
            onDismissRequest = ::cancel,
            title = { Text(stashString(R.string.playback_device_loading)) },
            confirmButton = {
                StashTextAction(onClick = ::cancel) {
                    Text(stashString(R.string.settings_shorts_recommendation_reset_cancel_button))
                }
            },
        )
    }
    return state
}
