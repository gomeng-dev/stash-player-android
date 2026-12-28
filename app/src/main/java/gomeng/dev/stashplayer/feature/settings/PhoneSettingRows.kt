package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.design.StashSwitch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PhoneSettingCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth(), cornerRadius = 21.dp, content = content)
}

@Composable
internal fun PhoneSettingHeader(@StringRes title: Int, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(title),
        modifier = modifier.padding(start = 10.dp, top = 6.dp).semantics { heading() },
        style = MiuixTheme.textStyles.title4,
        color = MiuixTheme.colorScheme.onSurfaceSecondary,
    )
}

@Composable
internal fun PhoneSettingSwitch(
    @StringRes title: Int,
    checked: Boolean,
    modifier: Modifier = Modifier,
    @StringRes description: Int? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onCheckedChange: (Boolean) -> Unit,
) {
    PhoneSettingRow(
        title, description, icon, enabled,
        modifier.settingTarget(title).toggleable(
            value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange,
        ),
    ) {
        StashSwitch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun PhoneSettingAction(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    value: String? = null,
    @StringRes description: Int? = null,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    PhoneSettingRow(
        title, description, icon, enabled,
        modifier.settingTarget(title).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        val color = if (enabled) MiuixTheme.colorScheme.onSurfaceSecondary else MiuixTheme.colorScheme.disabledOnSurface
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!value.isNullOrBlank()) {
                Text(
                    value, Modifier.widthIn(max = 124.dp), color = color, style = MiuixTheme.textStyles.body1,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(19.dp), tint = color)
        }
    }
}

@Composable
private fun PhoneSettingRow(
    @StringRes title: Int,
    @StringRes description: Int?,
    icon: ImageVector?,
    enabled: Boolean,
    modifier: Modifier,
    trailing: @Composable () -> Unit,
) {
    val width = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    val compact = width < 370.dp
    val foreground = if (enabled) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSurface
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = if (width >= 600.dp) 66.dp else 60.dp)
            .padding(horizontal = if (compact) 13.dp else 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = foreground)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(title), color = foreground, style = MiuixTheme.textStyles.main, fontWeight = FontWeight.Medium)
            if (description != null) {
                Text(
                    stringResource(description),
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    style = MiuixTheme.textStyles.body2,
                )
            }
        }
        trailing()
    }
}

/** A 40dp choice on a 48dp target. Both grow when the label wraps or the user enlarges text. */
@Composable
internal fun PhoneSettingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .sizeIn(minWidth = 50.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp)
            .background(
                if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = when {
                !enabled -> colors.disabledOnSurface
                selected -> colors.onPrimaryContainer
                else -> colors.onSurface
            },
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

/** The selected value and the callback both use the original label resource, never an option index. */
@Composable
internal fun PhoneSettingChoice(
    @StringRes title: Int,
    labels: List<Int>,
    @StringRes selected: Int,
    modifier: Modifier = Modifier,
    @StringRes description: Int? = null,
    optionDescriptions: List<Int> = emptyList(),
    enabled: Boolean = true,
    onSelect: (Int) -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().settingTarget(title).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(title), modifier = Modifier.semantics { heading() },
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            style = MiuixTheme.textStyles.body1, fontWeight = FontWeight.Medium,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            labels.forEach { label ->
                PhoneSettingChip(
                    label = stringResource(label),
                    modifier = Modifier.settingTarget(label),
                    selected = label == selected,
                    enabled = enabled,
                    // The active label can lag a tap while the parent saves its last selection.
                    onClick = { onSelect(label) },
                )
            }
        }
        val hint = optionDescriptions.getOrNull(labels.indexOf(selected)) ?: description
        if (hint != null) {
            Text(stringResource(hint), color = MiuixTheme.colorScheme.onSurfaceSecondary, style = MiuixTheme.textStyles.body2)
        }
    }
}
