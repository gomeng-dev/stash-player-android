package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.design.StashSwitch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DeleteConfirmationSetting(repository: StashSettingsRepository) {
    val skip by repository.skipSceneDeleteConfirmation.collectAsStateWithLifecycle(initialValue = null)
    val immediate = skip == true
    val save = rememberPreferenceWriter()
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PhoneSettingCard {
            PhoneSettingSwitch(
                title = R.string.settings_skip_scene_delete_confirmation,
                checked = immediate,
                description = if (immediate) R.string.renewal_preferences_delete_now
                    else R.string.renewal_preferences_delete_confirm,
                icon = Icons.Outlined.DeleteOutline,
                enabled = skip != null,
            ) { enabled -> save { repository.setSkipSceneDeleteConfirmation(enabled) } }
        }
        Text(
            stringResource(R.string.settings_skip_scene_delete_confirmation_description),
            modifier = if (immediate) {
                Modifier.fillMaxWidth().background(colors.error.copy(alpha = .09f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 13.dp, vertical = 10.dp)
            } else {
                Modifier.fillMaxWidth().padding(horizontal = 10.dp)
            },
            color = if (immediate) colors.error else colors.onSurfaceVariantSummary,
            style = MiuixTheme.textStyles.body2,
        )
    }
}

@Composable
internal fun SettingsSwitchCard(
    @StringRes title: Int,
    @StringRes description: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().settingTarget(title)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(title), style = MiuixTheme.textStyles.title3)
                Text(
                    stringResource(description),
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
            StashSwitch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
internal fun SettingsRadioGroupCard(
    @StringRes title: Int,
    @StringRes description: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().settingTarget(title)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(title), style = MiuixTheme.textStyles.title3)
            content()
        }
    }
}

@Composable
internal fun SettingsRadioRow(
    selected: Boolean,
    @StringRes label: Int,
    @StringRes description: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth().settingTarget(label)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(stringResource(label), style = MiuixTheme.textStyles.main)
        }
    }
}
