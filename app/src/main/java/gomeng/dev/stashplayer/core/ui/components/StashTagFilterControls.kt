package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashVideoFilterCategory
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.ui.designsystem.StashActiveFilterChipAction
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.StashVisibilityFilterChip
import gomeng.dev.stashplayer.core.ui.designsystem.stashActiveFilterChipActionModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashField
import gomeng.dev.stashplayer.design.StashOutlineAction
import gomeng.dev.stashplayer.design.StashTextAction
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StashActiveVideoFilterChipsRow(
    videoFilter: StashVideoFilterState,
    horizontalPadding: Dp,
    onEditSection: (StashDiscoveryFilterSection) -> Unit,
    onClearSection: (StashDiscoveryFilterSection) -> Unit,
    onCloseRecommendations: (() -> Unit)? = null,
    randomSort: Boolean = false,
    onReset: (() -> Unit)? = null,
) {
    if (videoFilter.isEmpty && onReset == null && onCloseRecommendations == null && !randomSort) return
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onCloseRecommendations != null) LibraryChip(
            stashString(R.string.home_recommended_section_title), onCloseRecommendations,
            active = true, dismissible = true,
        )
        if (randomSort || videoFilter.randomShuffle) LibraryChip(
            stashString(R.string.renewal_library_sort_random), { onClearSection(StashDiscoveryFilterSection.RandomShuffle) }, active = true, dismissible = true,
        )
        videoFilter.savedFilter?.let { LibraryChip(it.name, { onClearSection(StashDiscoveryFilterSection.SavedFilter) }, active = true, dismissible = true) }
        videoFilter.activeFilterChips().forEach { chip ->
            val section = when (chip.category) {
                StashVideoFilterCategory.Tag -> StashDiscoveryFilterSection.Tags
                StashVideoFilterCategory.DateRange -> StashDiscoveryFilterSection.DateRange
                StashVideoFilterCategory.DurationRange -> StashDiscoveryFilterSection.DurationRange
                StashVideoFilterCategory.OCounter -> StashDiscoveryFilterSection.OCounter
                StashVideoFilterCategory.PlaybackState -> StashDiscoveryFilterSection.PlaybackState
                StashVideoFilterCategory.Rating -> StashDiscoveryFilterSection.RatingRange
                StashVideoFilterCategory.MediaFormat -> StashDiscoveryFilterSection.MediaFormat
                StashVideoFilterCategory.LocalFavorite -> StashDiscoveryFilterSection.LocalFavorite
                StashVideoFilterCategory.RandomShuffle, StashVideoFilterCategory.SavedFilter -> return@forEach
            }
            val label = if (chip.category == StashVideoFilterCategory.Tag) {
                videoFilter.tags.joinToString(", ") { it.name }
            } else chip.label
            val editDescription = stashActiveFilterChipActionModel(label, StashActiveFilterChipAction.Edit).contentDescription
            Row(
                Modifier.padding(vertical = 4.dp).clip(CircleShape).background(colors.primary.copy(alpha = .12f)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.heightIn(min = 40.dp).widthIn(max = 230.dp)
                        .semantics { contentDescription = editDescription }
                        .clickable(role = Role.Button, onClick = { onEditSection(section) }).padding(start = 13.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(label, color = colors.primary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                LibraryIconButton(
                    Icons.Outlined.Close, stashString(R.string.renewal_library_remove_filter, label), { onClearSection(section) },
                    modifier = Modifier.size(36.dp, 40.dp), tint = colors.primary, size = 16.dp,
                )
            }
        }
        if (onReset != null) StashTextAction(onClick = onReset) {
            Text(stashString(R.string.renewal_library_reset), color = colors.primary, fontSize = 14.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StashEntityFilterSheet(
    title: String,
    searchLabel: String,
    selectedEntities: List<StashSelectedEntity>,
    availableEntities: List<StashSelectedEntity>,
    searchQuery: String,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onToggleEntity: (StashSelectedEntity) -> Unit,
    onApply: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    allowTypedOption: Boolean = false,
    searchFeedback: (@Composable () -> Unit)? = null,
) {
    val selectedIds = selectedEntities.map { it.id }.toSet()
    val typedOption = searchQuery.trim().takeIf { allowTypedOption && it.isNotBlank() }?.let { value ->
        StashSelectedEntity(id = value, name = value)
    }
    val options = buildList {
        if (typedOption != null && availableEntities.none { it.id == typedOption.id }) add(typedOption)
        addAll(availableEntities)
    }.distinctBy { it.id }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        val keyboard = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        BoxWithConstraints(modifier.fillMaxWidth().navigationBarsPadding()) {
            // Leave room for results when the keyboard or a short landscape window limits the sheet.
            val compact = maxHeight < 420.dp
            val inlineActions = compact && maxWidth >= 480.dp * LocalDensity.current.fontScale
            val gap = if (compact) 6.dp else StashSpacing.CardGap
            val actions: @Composable () -> Unit = {
                Row(
                    modifier = if (inlineActions) Modifier else Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    val button = if (inlineActions) Modifier else Modifier.weight(1f)
                    StashOutlineAction(onClick = onReset, modifier = button) {
                        Text(stashString(R.string.renewal_library_reset))
                    }
                    StashAction(onClick = onApply, modifier = button) {
                        Text(stashString(R.string.auto_kr_0316))
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = StashSpacing.CardPadding, vertical = gap),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Text(
                        title, modifier = Modifier.weight(1f), style = MiuixTheme.textStyles.title3,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    if (inlineActions) actions()
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stashString(R.string.renewal_library_close))
                    }
                }
                if (compact && !inlineActions) actions()
                StashField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = searchLabel,
                    supportingText = searchFeedback,
                    onDone = {
                        focusManager.clearFocus()
                        keyboard?.hide()
                    },
                )
                if (selectedEntities.isNotEmpty()) {
                    val selectedChips: @Composable () -> Unit = {
                        selectedEntities.forEach { entity ->
                            StashVisibilityFilterChip(
                                selected = true,
                                onClick = { onToggleEntity(entity) },
                                label = { Text("${entity.name} ×", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                    if (compact) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                        ) { selectedChips() }
                    } else {
                        FlowRow(
                            modifier = Modifier.heightIn(max = 132.dp).verticalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                            verticalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                        ) { selectedChips() }
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(128.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                        contentPadding = PaddingValues(bottom = gap),
                        horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                        verticalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                    ) {
                        items(options, key = { it.id }) { entity ->
                            StashVisibilityFilterChip(
                                selected = entity.id in selectedIds,
                                onClick = { onToggleEntity(entity) },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(entity.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }
                if (!compact) actions()
            }
        }
    }
}
