package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.core.ui.theme.StashThemeMode
import gomeng.dev.stashplayer.core.ui.theme.resolveStashDarkTheme
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashSwitch
import gomeng.dev.stashplayer.feature.settings.PlaybackSettingsContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlayerSettingsSheet(
    files: PlayerDeviceFiles,
    settings: StashSettingsRepository,
    notices: PlayerNoticeState,
    subtitleContent: @Composable () -> Unit,
) {
    val sheet = files.panel ?: return
    val captions = sheet == PlayerSettingsPanel.Subtitles
    val scope = rememberCoroutineScope()
    val playbackScroll = rememberScrollState()
    val subtitleScroll = rememberScrollState()
    var nested by remember { mutableStateOf(false) }
    fun back() {
        files.panel = if (nested && captions) PlayerSettingsPanel.Playback else null
        nested = false
    }
    ModalBottomSheet(
        onDismissRequest = ::back,
        containerColor = MiuixTheme.colorScheme.background,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(if (captions) subtitleScroll else playbackScroll)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (captions && nested) {
                    TextButton(stashString(R.string.settings_back_button), onClick = ::back)
                }
                Text(
                    stashString(if (captions) R.string.settings_search_subtitles else R.string.playback_player_settings),
                    fontSize = 21.sp, fontWeight = FontWeight.Bold,
                )
            }
            if (captions) {
                TextButton(
                    stashString(R.string.playback_caption_open) + "   ·   VTT / SRT",
                    modifier = Modifier.fillMaxWidth(), onClick = files.openCaptions,
                )
                if (files.captions != null) {
                    TextButton(stashString(R.string.playback_caption_clear), modifier = Modifier.fillMaxWidth(), onClick = {
                        files.captions = null
                        files.panel = null
                    })
                }
                subtitleContent()
            } else {
                val theme by settings.themeMode.collectAsStateWithLifecycle(initialValue = StashThemeMode.default)
                val dark = resolveStashDarkTheme(theme, isSystemInDarkTheme())
                Row(
                    Modifier.fillMaxWidth().toggleable(dark, role = Role.Switch) { enabled ->
                        scope.launch {
                            try {
                                settings.setThemeMode(if (enabled) StashThemeMode.DARK else StashThemeMode.LIGHT)
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                notices.show(stashString(R.string.player_v5_save_error))
                            }
                        }
                    }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stashString(R.string.playback_night_mode), Modifier.weight(1f))
                    StashSwitch(checked = dark, onCheckedChange = null)
                }
                PlaybackSettingsContent(onOpenSubtitles = {
                    nested = true
                    files.panel = PlayerSettingsPanel.Subtitles
                })
            }
        }
    }
}
