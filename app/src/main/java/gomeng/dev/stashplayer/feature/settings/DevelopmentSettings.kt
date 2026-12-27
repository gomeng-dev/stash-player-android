package gomeng.dev.stashplayer.feature.settings

import androidx.compose.ui.platform.LocalResources
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ClipDescription
import android.os.Build
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DevelopmentSettingsContent() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val repository = context.stashSettings
    val overlay by repository.playerDebugOverlayEnabled.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_PLAYER_DEBUG_OVERLAY_ENABLED,
    )
    val entries by StashDebugLogBuffer.entries.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val write = rememberPreferenceWriter()
    val snackbar = LocalSnackbarHostState.current
    val colors = MiuixTheme.colorScheme
    var manualCopy by remember { mutableStateOf<String?>(null) }
    fun show(message: Int) {
        scope.launch { snackbar.showSnackbar(resources.getString(message)) }
    }

    PhoneSettingCard {
        PhoneSettingSwitch(PlayerDebugOverlaySettingCopy.title, overlay, icon = Icons.Outlined.MonitorHeart) { value ->
            write { repository.setPlayerDebugOverlayEnabled(value) }
        }
    }
    Row(
        Modifier.fillMaxWidth().settingTarget(DebugLogSettingCopy.title).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.settings_log_title), Modifier.weight(1f), style = MiuixTheme.textStyles.title4)
        Text("${minOf(entries.size, 30)} / ${entries.size}", style = MiuixTheme.textStyles.body2, color = colors.onSurfaceSecondary)
    }
    PhoneSettingCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (entries.isEmpty()) {
                Text(stringResource(DebugLogSettingCopy.empty), style = MiuixTheme.textStyles.body2, color = colors.onSurfaceSecondary)
            } else {
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        entries.take(30).forEach { entry ->
                            Text(
                                remember(entry) { entry.formatForCopy() },
                                style = MiuixTheme.textStyles.body2.copy(
                                    fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StashTextAction(
            onClick = {
                val text = StashDebugLogBuffer.copyText()
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(resources.getString(R.string.settings_debug_log_clipboard_label), text)
                    if (Build.VERSION.SDK_INT >= 33) {
                        clip.description.extras = PersistableBundle().apply {
                            putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                        }
                    }
                    clipboard.setPrimaryClip(clip)
                    show(R.string.settings_debug_log_copy_complete)
                } catch (_: RuntimeException) {
                    manualCopy = text
                }
            },
            modifier = Modifier.weight(1f).settingTarget(DebugLogSettingCopy.copy),
            enabled = entries.isNotEmpty(),
        ) { Text(stringResource(R.string.settings_log_copy_all)) }
        StashTextAction(
            onClick = {
                if (StashDebugLogBuffer.clear()) {
                    manualCopy = null
                    show(R.string.settings_debug_log_clear_complete)
                } else {
                    show(R.string.settings_debug_log_clear_failed)
                }
            },
            modifier = Modifier.weight(1f).settingTarget(DebugLogSettingCopy.clear),
            enabled = entries.isNotEmpty(),
        ) { Text(stringResource(DebugLogSettingCopy.clear)) }
    }
    manualCopy?.let { text ->
        StashDialog(
            onDismissRequest = { manualCopy = null },
            title = { Text(stringResource(R.string.settings_log_copy_manually)) },
            text = { SelectionContainer { Text(text) } },
            confirmButton = {
                StashTextAction({ manualCopy = null }) { Text(stringResource(R.string.renewal_close)) }
            },
        )
    }
}
