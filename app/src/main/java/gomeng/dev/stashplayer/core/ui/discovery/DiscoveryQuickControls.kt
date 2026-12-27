package gomeng.dev.stashplayer.core.ui.discovery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.stashDiscoveryPrimaryQuickControlLabels
import gomeng.dev.stashplayer.core.model.stashScenesToolbarRandomActionLabel
import gomeng.dev.stashplayer.core.ui.components.StashUnifiedFilterButton
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashMenu
import gomeng.dev.stashplayer.design.StashMenuItem
import gomeng.dev.stashplayer.design.StashOutlineAction
import top.yukonga.miuix.kmp.basic.Text

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> DiscoveryQuickControls(
    horizontalPadding: Dp,
    isConfigured: Boolean,
    sortValue: String,
    sortOptions: List<T>,
    sortOptionLabel: (T) -> String,
    onSelectSort: (T) -> Unit,
    videoFilter: StashVideoFilterState,
    savedFilterCount: Int,
    onOpenFilter: () -> Unit,
    onToggleRandomShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    sortDirectionLabel: String? = null,
    onToggleSortDirection: (() -> Unit)? = null,
    pageSizeValue: String? = null,
    pageSizeOptions: List<Int> = emptyList(),
    onSelectPageSize: ((Int) -> Unit)? = null,
) {
    val primaryLabels = stashDiscoveryPrimaryQuickControlLabels()
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DiscoveryToolbarDropdown(
            label = primaryLabels[0],
            value = sortValue,
            enabled = isConfigured,
            options = sortOptions,
            optionLabel = sortOptionLabel,
            onSelect = onSelectSort,
        )
        if (sortDirectionLabel != null && onToggleSortDirection != null) {
            StashOutlineAction(
                onClick = onToggleSortDirection,
                enabled = isConfigured,
            ) {
                Text(sortDirectionLabel)
            }
        }
        StashUnifiedFilterButton(
            enabled = isConfigured,
            videoFilter = videoFilter,
            savedFilterCount = savedFilterCount,
            onClick = onOpenFilter,
        )
        StashOutlineAction(
            onClick = onToggleRandomShuffle,
            enabled = isConfigured,
        ) {
            Text(stashScenesToolbarRandomActionLabel(videoFilter.randomShuffle))
        }
        if (pageSizeValue != null && onSelectPageSize != null && pageSizeOptions.isNotEmpty()) {
            DiscoveryToolbarDropdown(
                label = stashString(R.string.auto_kr_0074),
                value = pageSizeValue,
                enabled = isConfigured,
                options = pageSizeOptions,
                optionLabel = { stashString(R.string.auto_kr_0398, it) },
                onSelect = onSelectPageSize,
            )
        }
    }
}

@Composable
private fun <T> DiscoveryToolbarDropdown(
    label: String,
    value: String,
    enabled: Boolean,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        StashOutlineAction(
            onClick = { expanded = true },
            enabled = enabled,
        ) {
            Text("$label: $value")
        }
        StashMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                StashMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}
