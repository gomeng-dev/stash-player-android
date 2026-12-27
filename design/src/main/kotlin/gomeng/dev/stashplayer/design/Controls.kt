package gomeng.dev.stashplayer.design

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.SwitchDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import top.yukonga.miuix.kmp.window.WindowListPopup

// MIUIX defaults the off track to secondary, which is also an accent in Stash.
internal fun uncheckedSwitchTrack(surface: Color): Color =
    if (surface.luminance() < 0.5f) Color(0xFF777B82) else Color(0xFF83868B)

@Composable
fun StashSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.switchColors(
            uncheckedTrackColor = uncheckedSwitchTrack(MiuixTheme.colorScheme.surface),
            uncheckedThumbColor = Color.White,
        ),
    )
}

@Composable
fun StashDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    text: (@Composable () -> Unit)? = null,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    val locals = windowContentLocals()
    WindowDialog(show = true, onDismissRequest = onDismissRequest) {
        CompositionLocalProvider(*locals, LocalContentColor provides MiuixTheme.colorScheme.onSurface) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.semantics { heading() }.align(Alignment.CenterHorizontally)) { title() }
                if (text != null) {
                    Box(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { text() }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (dismissButton != null) Box(Modifier.weight(1f, fill = false)) { dismissButton() }
                    Box(Modifier.weight(1f, fill = false)) { confirmButton() }
                }
            }
        }
    }
}

@Composable
fun StashMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val locals = windowContentLocals()
    WindowListPopup(
        show = expanded,
        popupModifier = modifier,
        enableWindowDim = false,
        onDismissRequest = onDismissRequest,
    ) {
        CompositionLocalProvider(*locals) { ListPopupColumn(content) }
    }
}

@Composable
fun StashMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val scheme = MiuixTheme.colorScheme
    CompositionLocalProvider(LocalContentColor provides if (enabled) scheme.onSurface else scheme.disabledOnSurface) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) { text() }
    }
}

@Composable
fun StashField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    placeholder: String = "",
    supportingText: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    onDone: (() -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
) {
    val scheme = MiuixTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val separateLabel = label.isNotEmpty() && placeholder.isNotEmpty()
        if (separateLabel) {
            Text(label, color = scheme.onSurfaceSecondary, style = MiuixTheme.textStyles.body2)
        }
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            label = placeholder.ifEmpty { label },
            useLabelAsPlaceholder = placeholder.isNotEmpty(),
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 6,
            keyboardOptions = if (onDone == null) keyboardOptions else keyboardOptions.copy(imeAction = ImeAction.Done),
            keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
            leadingIcon = leadingIcon,
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = scheme.surfaceContainerHighest,
                borderColor = if (isError) scheme.error else scheme.primary,
                labelColor = if (isError) scheme.error else scheme.onSurfaceSecondary,
            ),
        )
        if (supportingText != null) {
            val color = if (isError) scheme.error else scheme.onSurfaceSecondary
            CompositionLocalProvider(LocalContentColor provides color) { supportingText() }
        }
    }
}
