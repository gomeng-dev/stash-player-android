package gomeng.dev.stashplayer.feature.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.feature.settings.LocalSettingTarget
import gomeng.dev.stashplayer.feature.settings.settingTarget
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ServerField(
    state: TextFieldState,
    @StringRes label: Int,
    @StringRes target: Int,
    enabled: Boolean,
    hint: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    secret: Boolean = false,
    divider: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    val title = stringResource(label)
    if (divider) HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.dividerLine)
    val field: @Composable (Modifier) -> Unit = { modifier ->
        val input = modifier.heightIn(min = 48.dp).semantics { contentDescription = title }
        val backdrop = Modifier.fillMaxWidth().heightIn(min = 41.dp)
            .background(colors.surfaceContainerHigh.copy(alpha = 0.67f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
        val style = MiuixTheme.textStyles.main.copy(color = colors.onSurface, fontSize = 15.sp)
        val brush = SolidColor(colors.primary)
        if (secret) {
            BasicSecureTextField(
                state = state,
                modifier = input,
                enabled = enabled,
                cursorBrush = brush,
                textStyle = style,
                textObfuscationMode = TextObfuscationMode.Hidden,
                decorator = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        Box(backdrop, contentAlignment = Alignment.CenterStart) { inner() }
                    }
                },
            )
        } else {
            BasicTextField(
                state = state,
                modifier = input,
                enabled = enabled,
                cursorBrush = brush,
                textStyle = style,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, autoCorrectEnabled = false),
                lineLimits = TextFieldLineLimits.SingleLine,
                decorator = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        Box(backdrop, contentAlignment = Alignment.CenterStart) {
                            if (state.text.isEmpty() && hint.isNotEmpty()) {
                                Text(hint, style = style, color = colors.onSurfaceSecondary, maxLines = 1)
                            }
                            inner()
                        }
                    }
                },
            )
        }
    }
    val row = Modifier.fillMaxWidth().settingTarget(target).heightIn(min = 57.dp)
        .padding(horizontal = 15.dp, vertical = 4.dp)
    if (LocalDensity.current.fontScale > 1.3f) {
        Column(row) {
            Text(title, style = MiuixTheme.textStyles.body2, color = colors.onSurfaceSecondary)
            field(Modifier.fillMaxWidth())
        }
    } else {
        Row(row, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, modifier = Modifier.width(75.dp), fontSize = 15.sp)
            field(Modifier.weight(1f))
        }
    }
}

@Composable
internal fun AuthenticationChoices(mode: SetupAuthMode, enabled: Boolean, select: (SetupAuthMode) -> Unit) {
    val target = LocalSettingTarget.current
    val colors = MiuixTheme.colorScheme
    val authLabel = stringResource(R.string.connection_auth)
    val group = Modifier.fillMaxWidth().selectableGroup().semantics {
        contentDescription = authLabel
    }
    FlowRow(group, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SetupAuthMode.entries.forEach { option ->
            val selected = option == mode
            val (title, label) = when (option) {
                SetupAuthMode.LinkOnly -> R.string.settings_link_auth to R.string.setup_auth_mode_link_only_label
                SetupAuthMode.ApiKey -> R.string.settings_key_auth to R.string.setup_auth_mode_api_key_label
                SetupAuthMode.Password -> R.string.settings_id_auth to R.string.setup_auth_mode_password_label
            }
            // Hidden input search hits point at the mode that reveals them, without changing credentials.
            val anchor = when {
                !selected && option == SetupAuthMode.ApiKey && target == R.string.settings_api_key_label -> target
                !selected && option == SetupAuthMode.Password &&
                    (target == R.string.setup_username_label || target == R.string.setup_password_label) -> target
                else -> label
            }
            val description = stringResource(label)
            Box(
                Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp).settingTarget(anchor)
                    .clip(CircleShape)
                    .selectable(selected, enabled = enabled, role = Role.RadioButton) { select(option) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.heightIn(min = 40.dp).background(
                        if (selected) colors.primaryContainer else colors.surface, CircleShape,
                    ).padding(horizontal = 15.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(title),
                        color = if (selected) colors.primary else colors.onSurface,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
