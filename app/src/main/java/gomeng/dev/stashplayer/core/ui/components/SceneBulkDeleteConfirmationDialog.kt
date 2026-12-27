package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import java.io.IOException
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SceneBulkDeleteConfirmationDialog(
    state: SceneBulkDeleteConfirmationState,
    onDeleteFileChange: (Boolean) -> Unit,
    onDeleteGeneratedChange: (Boolean) -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    if (!state.isVisible) return

    val context = LocalContext.current.applicationContext
    val repository = context.stashSettings
    // Snapshot the opt-in once per delete request; later setting changes cannot confirm an open dialog.
    val skipConfirmation by produceState<Boolean?>(initialValue = null, repository) {
        value = try {
            repository.skipSceneDeleteConfirmation.first()
        } catch (_: IOException) {
            false
        }
    }
    if (skipConfirmation == null) return
    // Accessibility actions and taps can both reach the old button before the next frame.
    // Consume the choice synchronously, including a dismissal that races with confirmation.
    var decided by remember(state.sceneIds) { mutableStateOf(false) }
    val confirm = {
        if (!decided && state.canDelete) {
            decided = true
            onDelete()
        }
    }
    val cancel = {
        if (!decided && !state.isDeleting) {
            decided = true
            onCancel()
        }
    }
    if (skipConfirmation == true) {
        val latestOnDelete by rememberUpdatedState(confirm)
        LaunchedEffect(state.sceneIds) { latestOnDelete() }
        return
    }

    StashDialog(
        onDismissRequest = cancel,
        title = { Text(stashString(R.string.auto_kr_0289)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stashString(R.string.auto_kr_0290, state.selectedCount),
                    style = MiuixTheme.textStyles.body1,
                )
                Text(
                    text = stashString(R.string.auto_kr_0291),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.error,
                )
                Text(
                    text = stashString(R.string.auto_kr_0292),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                DeleteOptionRow(
                    checked = state.deleteOptions.deleteFile,
                    enabled = !state.isDeleting,
                    text = stashString(R.string.auto_kr_0293),
                    onCheckedChange = onDeleteFileChange,
                )
                DeleteOptionRow(
                    checked = state.deleteOptions.deleteGenerated,
                    enabled = !state.isDeleting,
                    text = stashString(R.string.auto_kr_0294),
                    onCheckedChange = onDeleteGeneratedChange,
                )
            }
        },
        dismissButton = {
            StashTextAction(onClick = cancel, enabled = !decided && !state.isDeleting) {
                Text(stashString(R.string.auto_kr_0296))
            }
        },
        confirmButton = {
            StashAction(onClick = confirm, enabled = !decided && state.canDelete) {
                Text(if (state.isDeleting) stashString(R.string.auto_kr_0297) else stashString(R.string.auto_kr_0081))
            }
        },
    )
}

@Composable
private fun DeleteOptionRow(
    checked: Boolean,
    enabled: Boolean,
    text: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox) { next ->
                onCheckedChange(next)
                haptic.performHapticFeedback(if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Checkbox(
            state = androidx.compose.ui.state.ToggleableState(checked),
            onClick = null,
            modifier = Modifier.clearAndSetSemantics {},
            enabled = enabled,
        )
        Text(text)
    }
}
