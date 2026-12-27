package gomeng.dev.stashplayer.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.net.UnknownHostException

internal class LocalNetworkAccess(
    val granted: Boolean,
    val denied: Boolean,
    val request: () -> Unit,
    val openSettings: () -> Unit,
) {
    suspend fun blocked(endpoint: String): Boolean = !granted && needsLocalNetworkPermission(endpoint) { host ->
        withTimeoutOrNull(2500L) {
            runInterruptible(Dispatchers.IO) {
                try {
                    InetAddress.getAllByName(host).toList()
                } catch (_: UnknownHostException) {
                    emptyList()
                } catch (_: SecurityException) {
                    emptyList()
                }
            }
        }.orEmpty()
    }
}

private fun Context.mayUseLan() = Build.VERSION.SDK_INT < 37 ||
    checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

@Composable
internal fun rememberLocalNetworkAccess(): LocalNetworkAccess {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.mayUseLan()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        denied = !result
    }
    LifecycleResumeEffect(context) {
        granted = context.mayUseLan()
        if (granted) denied = false
        onPauseOrDispose { }
    }
    return remember(context, granted, denied, launcher) {
        LocalNetworkAccess(
            granted = granted,
            denied = denied,
            request = {
                if (Build.VERSION.SDK_INT >= 37) launcher.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            },
            openSettings = {
                val uri = Uri.fromParts("package", context.packageName, null)
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            },
        )
    }
}
