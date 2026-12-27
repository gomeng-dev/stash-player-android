package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import gomeng.dev.stashplayer.design.StashAction
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashField
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.designsystem.StashBottomSheetContainer
import gomeng.dev.stashplayer.core.ui.designsystem.StashSheetHeader
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.io.IOException
import kotlinx.coroutines.launch

@Composable
internal fun PlayerIntroSkipSheet(seconds: Int, onDismiss: () -> Unit, onSave: suspend (Int) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(seconds.toString()) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val value = draft.toIntOrNull()
    val stepValue = value ?: 0
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        allowDismiss = !saving,
        sheetMaxWidth = 360.dp,
        containerColor = Color.Transparent,
    ) {
        StashBottomSheetContainer(
            modifier = Modifier.padding(horizontal = 8.dp),
            contentPadding = PaddingValues(12.dp),
        ) {
            StashSheetHeader(
                title = stashString(R.string.player_intro_skip_title),
                subtitle = stashString(R.string.player_intro_skip_hint),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(enabled = !saving && stepValue > 0, onClick = {
                    draft = (stepValue - 1).toString()
                }) {
                    Icon(Icons.Outlined.Remove, stashString(R.string.player_intro_skip_decrease))
                }
                StashField(
                    value = draft,
                    onValueChange = { if (it.length <= 10 && it.all(Char::isDigit)) draft = it },
                    modifier = Modifier.weight(1f),
                    label = stashString(R.string.player_intro_skip_seconds),
                    singleLine = true,
                    enabled = !saving,
                    isError = draft.isNotEmpty() && value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                IconButton(enabled = !saving && stepValue < Int.MAX_VALUE, onClick = {
                    draft = (stepValue + 1).toString()
                }) {
                    Icon(Icons.Outlined.Add, stashString(R.string.player_intro_skip_increase))
                }
                StashAction(enabled = !saving && value != null, onClick = {
                    val validSeconds = value ?: return@StashAction
                    if (saving) return@StashAction
                    saving = true
                    saveFailed = false
                    scope.launch {
                        try {
                            onSave(validSeconds)
                            onDismiss()
                        } catch (_: IOException) {
                            saveFailed = true
                        } finally {
                            saving = false
                        }
                    }
                }) {
                    Text(stashString(R.string.settings_save_button))
                }
            }
            if (saveFailed) {
                Text(stashString(R.string.player_intro_skip_save_failed), color = MiuixTheme.colorScheme.error)
            }
        }
    }
}
