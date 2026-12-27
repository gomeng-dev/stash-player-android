package gomeng.dev.stashplayer.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import java.io.IOException
import kotlinx.coroutines.launch

@Composable
internal fun rememberPreferenceWriter(
    onFailure: () -> Unit = {},
): (suspend () -> Unit) -> Unit {
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHostState.current
    val failure = stringResource(R.string.renewal_preferences_write_error)
    return { write ->
        scope.launch {
            try {
                write()
            } catch (_: IOException) {
                onFailure()
                snackbar.showSnackbar(failure)
            }
        }
    }
}
