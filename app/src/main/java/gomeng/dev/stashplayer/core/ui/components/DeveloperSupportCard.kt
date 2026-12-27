package gomeng.dev.stashplayer.core.ui.components

import android.content.Context
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.runtime.rememberCoroutineScope
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import gomeng.dev.stashplayer.design.StashAction
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.StashPlayerApp
import java.io.IOException
import kotlinx.coroutines.launch

internal const val DEVELOPER_GOOGLE_PLAY_URL =
    "https://play.google.com/store/apps/details?id=io.gomeng.easydownloader"

@Composable
internal fun DeveloperSupportCard(
    modifier: Modifier = Modifier,
    dismissible: Boolean = false,
) {
    val context = LocalContext.current
    val host = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val dismissFailed = stringResource(R.string.developer_promo_dismiss_failed)
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.developer_promo_title),
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title2,
                )
                if (dismissible) {
                    IconButton(onClick = {
                        val application = context.applicationContext as StashPlayerApp
                        // Keep the write alive when the user immediately leaves Home.
                        application.applicationScope.launch {
                            try {
                                application.settings.dismissHomeDeveloperPromo()
                            } catch (_: IOException) {
                                scope.launch { host.showSnackbar(dismissFailed) }
                            }
                        }
                    }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.developer_promo_dismiss))
                    }
                }
            }
            Text(stringResource(R.string.developer_promo_slogan), style = MiuixTheme.textStyles.title3)
            Text(stringResource(R.string.developer_promo_disclosure), style = MiuixTheme.textStyles.body1)
            StashAction(onClick = {
                openSupportUrl(context, DEVELOPER_GOOGLE_PLAY_URL)?.let {
                    scope.launch { host.showSnackbar(it) }
                }
            }) {
                Text(stringResource(R.string.developer_promo_google_play))
            }
        }
    }
}

internal fun openSupportUrl(context: Context, url: String): String? {
    return try {
        // LocalContext may be a non-Activity createConfigurationContext for app language.
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        null
    } catch (_: ActivityNotFoundException) {
        context.getString(R.string.settings_support_link_open_failed)
    } catch (_: SecurityException) {
        context.getString(R.string.settings_support_link_open_failed)
    }
}
