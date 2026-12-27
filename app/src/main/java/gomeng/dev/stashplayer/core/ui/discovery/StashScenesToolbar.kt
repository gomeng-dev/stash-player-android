package gomeng.dev.stashplayer.core.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashScenesViewMode
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.isRandomSort
import gomeng.dev.stashplayer.core.model.label
import gomeng.dev.stashplayer.core.model.stashGalleryDisplayModes
import gomeng.dev.stashplayer.core.model.stashScenesToolbarDropdownContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarDropdownLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarImmediateActionContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarRandomActionContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarRandomActionLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSavedFiltersContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSelectionCountContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSelectionCountLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSurfaceDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarViewModeContentDescription
import gomeng.dev.stashplayer.core.ui.components.LibraryAction
import gomeng.dev.stashplayer.core.ui.components.LibraryActionSheet
import gomeng.dev.stashplayer.core.ui.components.LibraryChip
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.designsystem.StashActionPill
import gomeng.dev.stashplayer.core.ui.designsystem.StashGlassSurface
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashMenu
import gomeng.dev.stashplayer.design.StashMenuItem
import gomeng.dev.stashplayer.design.StashSwitch
import gomeng.dev.stashplayer.design.StashTextAction
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun librarySortLabel(id: String, fallback: String): String {
    val label = when (id) {
        "updated" -> R.string.renewal_library_sort_updated
        "released" -> R.string.renewal_library_release_date
        "added" -> R.string.renewal_library_sort_added
        "plays" -> R.string.renewal_library_sort_plays
        "duration" -> R.string.renewal_library_duration
        "framerate" -> R.string.renewal_library_sort_framerate
        "interactive" -> R.string.renewal_library_sort_interactive
        "last_o_at" -> R.string.renewal_library_sort_last_o
        "last_played_at" -> R.string.renewal_library_sort_last_played
        "o_counter" -> R.string.renewal_library_o_count
        "organized" -> R.string.renewal_library_sort_organized
        "play_duration" -> R.string.renewal_library_sort_play_duration
        "resume_time" -> R.string.renewal_library_sort_resume
        "perceptual_similarity" -> R.string.renewal_library_sort_similarity
        "random" -> R.string.renewal_library_sort_random
        else -> return fallback
    }
    return stashString(label)
}

@Composable
internal fun <T> StashScenesToolbar(
    horizontalPadding: Dp,
    isConfigured: Boolean,
    sortValue: String,
    sortOptions: List<T>,
    sortOptionLabel: (T) -> String,
    randomSort: Boolean,
    onSelectSort: (T) -> Unit,
    videoFilter: StashVideoFilterState,
    savedFilterCount: Int,
    filterPanel: VideoFilterPanelState,
    onToggleRandomShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    showFilterShortcuts: Boolean = true,
    sortDirectionLabel: String? = null,
    sortDirection: StashSortDirection? = null,
    onToggleSortDirection: (() -> Unit)? = null,
    pageSizeValue: String? = null,
    pageSizeOptions: List<Int> = emptyList(),
    onSelectPageSize: ((Int) -> Unit)? = null,
    viewMode: StashScenesViewMode = StashScenesViewMode.Grid,
    onToggleViewMode: (() -> Unit)? = null,
    selectionCount: Int = 0,
    visibleCount: Int = 0,
    onClearSelection: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    onInvertSelection: (() -> Unit)? = null,
    onPlaySelection: (() -> Unit)? = null,
    onDeleteSelection: (() -> Unit)? = null,
    hideCompleted: Boolean = false,
    onToggleHideCompleted: (() -> Unit)? = null,
    activeFilters: @Composable () -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val selection = selectionCount > 0
    val screen = currentWindowSizeDp().width
    val narrow = screen < 370.dp
    val buttonWidth = if (narrow) 33.dp else 40.dp
    var menu by remember { mutableStateOf<SceneMenu?>(null) }
    val sortLabel = stashString(R.string.renewal_library_sort)
    val pageLabel = stashString(R.string.renewal_library_page)
    val moreLabel = stashString(R.string.renewal_library_more)
    val random = videoFilter.randomShuffle || randomSort
    Column(
        modifier.fillMaxWidth().semantics { contentDescription = stashScenesToolbarSurfaceDescription(selection) },
    ) {
        if (selection) {
            Box(Modifier.padding(horizontal = horizontalPadding)) {
                SelectionToolbarContents(
                    visibleCount, selectionCount, onClearSelection, onSelectAll, onInvertSelection,
                    onPlaySelection, onDeleteSelection,
                )
            }
            return@Column
        }
        if (showFilterShortcuts) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(if (narrow) 6.dp else 8.dp),
            ) {
                val count = videoFilter.copy(randomShuffle = false, savedFilter = null).activeFilterCount
                LibraryChip(
                    stashString(R.string.renewal_library_filters), { filterPanel.open() },
                    icon = Icons.Outlined.Tune, count = count.takeIf { it > 0 },
                    active = count > 0, enabled = isConfigured,
                )
                if (onToggleHideCompleted != null) LibraryChip(
                    stashString(R.string.library_hide_completed), onToggleHideCompleted,
                    icon = if (hideCompleted) Icons.Outlined.Check else Icons.Outlined.VisibilityOff,
                    active = hideCompleted, enabled = isConfigured,
                )
                val savedDescription = stashScenesToolbarSavedFiltersContentDescription(savedFilterCount)
                LibraryChip(
                    stashString(R.string.renewal_library_save_filters), filterPanel::showSaved,
                    modifier = Modifier.semantics { contentDescription = savedDescription },
                    icon = Icons.Outlined.BookmarkBorder, enabled = isConfigured,
                )
                listOf(
                    R.string.library_tag to StashDiscoveryFilterSection.Tags,
                    R.string.renewal_library_date_duration to StashDiscoveryFilterSection.DateRange,
                    R.string.renewal_library_playback_state to StashDiscoveryFilterSection.PlaybackState,
                    R.string.renewal_library_rating_media to StashDiscoveryFilterSection.RatingRange,
                    R.string.library_favorites to StashDiscoveryFilterSection.LocalFavorite,
                ).forEach { (label, section) ->
                    LibraryChip(stashString(label), { filterPanel.open(section) }, enabled = isConfigured, dropdown = true)
                }
            }
        }
        activeFilters()
        Row(Modifier.fillMaxWidth().padding(horizontal = horizontalPadding), verticalAlignment = Alignment.CenterVertically) {
            // Reserve the three trailing actions first. Only wrap when the actual labels need it.
            FlowRow(Modifier.weight(1f), itemVerticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SceneMenuButton(
                        sortLabel, sortValue, isConfigured, Modifier.weight(1f, fill = false),
                    ) { menu = SceneMenu.Sort }
                    if (sortDirectionLabel != null && onToggleSortDirection != null) {
                        LibraryIconButton(
                            if (sortDirection == StashSortDirection.Asc) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                            stashScenesToolbarImmediateActionContentDescription(stashString(R.string.auto_kr_0401), sortDirectionLabel),
                            onToggleSortDirection, Modifier.width(buttonWidth), enabled = isConfigured, size = 18.dp,
                        )
                    }
                }
                if (pageSizeValue != null && onSelectPageSize != null && pageSizeOptions.isNotEmpty()) {
                    SceneMenuButton(pageLabel, pageSizeValue, isConfigured, Modifier) { menu = SceneMenu.Page }
                }
            }
            LibraryIconButton(
                Icons.Outlined.Shuffle, stashScenesToolbarRandomActionContentDescription(random), onToggleRandomShuffle,
                Modifier.width(buttonWidth).semantics { selected = random }, enabled = isConfigured,
                tint = if (random) colors.primary else colors.onSurface,
            )
            LibraryIconButton(
                if (viewMode == StashScenesViewMode.Grid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                viewMode.stashScenesToolbarViewModeContentDescription(), { onToggleViewMode?.invoke() },
                Modifier.width(buttonWidth), enabled = isConfigured && onToggleViewMode != null,
            )
            LibraryIconButton(
                Icons.Outlined.MoreHoriz, moreLabel, { menu = SceneMenu.Actions },
                Modifier.width(buttonWidth), enabled = isConfigured,
            )
        }
    }
    when (menu) {
        SceneMenu.Sort -> LibraryActionSheet(sortLabel, { menu = null }) {
            sortOptions.forEach { option ->
                val label = sortOptionLabel(option)
                LibraryAction(label, { menu = null; onSelectSort(option) }, checked = label == sortValue)
            }
        }
        SceneMenu.Page -> LibraryActionSheet(pageLabel, { menu = null }) {
            pageSizeOptions.forEach { size ->
                val label = stashString(R.string.auto_kr_0398, size)
                LibraryAction(label, { menu = null; onSelectPageSize?.invoke(size) }, checked = label == pageSizeValue)
            }
        }
        SceneMenu.Actions -> LibraryActionSheet(moreLabel, { menu = null }) {
            if (visibleCount > 0) {
                LibraryAction(
                    stashString(R.string.renewal_library_play_all), { menu = null; onPlaySelection?.invoke() },
                    icon = Icons.Outlined.PlayArrow, enabled = onPlaySelection != null,
                )
                LibraryAction(
                    pluralStringResource(R.plurals.library_select_loaded, visibleCount, visibleCount), { menu = null; onSelectAll?.invoke() },
                    icon = Icons.Outlined.SelectAll, enabled = onSelectAll != null,
                )
                LibraryAction(
                    stashString(R.string.auto_kr_0089), { menu = null; onInvertSelection?.invoke() },
                    icon = Icons.Outlined.Check, enabled = onInvertSelection != null,
                )
            }
            LibraryAction(
                stashScenesToolbarRandomActionLabel(random), { menu = null; onToggleRandomShuffle() },
                icon = Icons.Outlined.Shuffle,
            )
            if (onToggleHideCompleted != null) {
                LibraryAction(
                    stashString(R.string.library_hide_completed), { menu = null; onToggleHideCompleted() },
                    icon = Icons.Outlined.VisibilityOff, checked = hideCompleted,
                ) {
                    StashSwitch(checked = hideCompleted, onCheckedChange = null)
                }
            }
            LibraryAction(
                stashString(R.string.renewal_library_filters), { menu = null; filterPanel.open() }, icon = Icons.Outlined.Tune,
            )
            LibraryAction(
                stashString(R.string.renewal_library_save_filters), { menu = null; filterPanel.showSaved() },
                icon = Icons.Outlined.BookmarkBorder,
            )
        }
        null -> Unit
    }
}

private enum class SceneMenu { Sort, Page, Actions }

@Composable
private fun SceneMenuButton(
    label: String,
    value: String,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val description = stashScenesToolbarDropdownContentDescription(label, value)
    Row(
        modifier.heightIn(min = 48.dp).semantics { contentDescription = description }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            value, Modifier.weight(1f, fill = false), color = colors.onSurface, fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
        Icon(Icons.Outlined.ExpandMore, null, Modifier.size(16.dp), tint = colors.onSurface)
    }
}
@Composable
fun StashGalleryToolbar(
    horizontalPadding: Dp,
    isConfigured: Boolean,
    sortOption: StashGallerySortOption,
    sortOptions: List<StashGallerySortOption>,
    sortDirection: StashSortDirection,
    pageSize: Int,
    pageSizeOptions: List<Int>,
    displayMode: StashGalleryDisplayMode,
    visibleCount: Int,
    onSelectSort: (StashGallerySortOption) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRandomAction: () -> Unit,
    onSelectPageSize: (Int) -> Unit,
    onSelectDisplayMode: (StashGalleryDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
    displayModeOptions: List<StashGalleryDisplayMode> = stashGalleryDisplayModes(),
    selectionCount: Int = 0,
    onClearSelection: (() -> Unit)? = null,
    onSelectAll: (() -> Unit)? = null,
    onInvertSelection: (() -> Unit)? = null,
    onOpenSelection: (() -> Unit)? = null,
    onOpenFirst: (() -> Unit)? = null,
    onOpenRandom: (() -> Unit)? = null,
    onOpenRandomSelection: (() -> Unit)? = null,
    showGalleryOperations: Boolean = true,
) {
    val isSelectionMode = selectionCount > 0
    StashGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .semantics { contentDescription = stashString(R.string.gallery_toolbar_content_description) },
        cornerRadius = StashRadii.Card,
        contentPadding = PaddingValues(StashSpacing.ChipGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
        ) {
            if (isSelectionMode) {
                GallerySelectionToolbarContents(
                    selectionCount = selectionCount,
                    onClearSelection = onClearSelection,
                    onSelectAll = onSelectAll,
                    onInvertSelection = onInvertSelection,
                    onOpenSelection = onOpenSelection,
                    onOpenRandomSelection = onOpenRandomSelection,
                )
            } else {
                ToolbarDropdown(
                    icon = Icons.AutoMirrored.Outlined.Sort,
                    label = stashString(R.string.auto_kr_0071),
                    value = sortOption.label,
                    enabled = isConfigured,
                    options = sortOptions,
                    optionLabel = { it.label },
                    onSelect = onSelectSort,
                )
                ToolbarPillButton(
                    icon = Icons.Outlined.SwapVert,
                    label = stashScenesToolbarDropdownLabel(stashString(R.string.auto_kr_0072), sortDirection.galleryDirectionLabel()),
                    contentDescription = stashScenesToolbarImmediateActionContentDescription(stashString(R.string.auto_kr_0401), sortDirection.galleryDirectionLabel()),
                    enabled = isConfigured,
                    onClick = onToggleSortDirection,
                )
                ToolbarPillButton(
                    icon = Icons.Outlined.Shuffle,
                    label = stashScenesToolbarRandomActionLabel(sortOption.isRandomSort()),
                    contentDescription = stashScenesToolbarRandomActionContentDescription(sortOption.isRandomSort()),
                    enabled = isConfigured,
                    selected = sortOption.isRandomSort(),
                    onClick = onRandomAction,
                )
                ToolbarDropdown(
                    icon = Icons.AutoMirrored.Outlined.ViewList,
                    label = stashString(R.string.auto_kr_0074),
                    value = stashString(R.string.auto_kr_0398, pageSize),
                    enabled = isConfigured,
                    options = pageSizeOptions,
                    optionLabel = { stashString(R.string.auto_kr_0398, it) },
                    onSelect = onSelectPageSize,
                )
                ToolbarDropdown(
                    icon = if (displayMode == StashGalleryDisplayMode.Grid) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                    label = stashString(R.string.auto_kr_0108),
                    value = displayMode.label(),
                    enabled = isConfigured,
                    options = displayModeOptions,
                    optionLabel = { it.label() },
                    onSelect = onSelectDisplayMode,
                )
                if (showGalleryOperations) {
                    GalleryOperationsOverflowMenu(
                        enabled = isConfigured,
                        visibleCount = visibleCount,
                        onOpenFirst = onOpenFirst,
                        onOpenRandom = onOpenRandom,
                        onSelectAll = onSelectAll,
                        onInvertSelection = onInvertSelection,
                    )
                }
            }
        }
    }
}

private fun StashSortDirection.galleryDirectionLabel(): String = when (this) {
    StashSortDirection.Desc -> stashString(R.string.auto_kr_0422)
    StashSortDirection.Asc -> stashString(R.string.auto_kr_0423)
}

@Composable
private fun ToolbarPillButton(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    selected: Boolean = false,
    destructive: Boolean = false,
) {
    StashActionPill(
        label = label,
        onClick = onClick,
        selected = selected,
        enabled = enabled,
        destructive = destructive,
        contentDescription = contentDescription,
        icon = {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
    )
}

@Composable
private fun CompactToolbarButton(
    icon: ImageVector,
    label: String,
    contentDescription: String? = null,
    enabled: Boolean,
    onClick: () -> Unit,
    destructive: Boolean = false,
) {
    ToolbarPillButton(
        icon = icon,
        label = label,
        contentDescription = contentDescription ?: label,
        enabled = enabled,
        destructive = destructive,
        onClick = onClick,
    )
}

@Composable
private fun <T> ToolbarDropdown(
    icon: ImageVector,
    label: String,
    value: String,
    enabled: Boolean,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val description = stashScenesToolbarDropdownContentDescription(label, value)
    Box(modifier) {
        if (compact) {
            StashTextAction(
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
                enabled = enabled,
                insideMargin = PaddingValues(horizontal = 2.dp),
                onClick = { expanded = true },
            ) {
                Text(value, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(Icons.Outlined.ExpandMore, null, Modifier.size(16.dp))
            }
        } else {
            ToolbarPillButton(
                icon = icon,
                label = stashScenesToolbarDropdownLabel(label, value),
                contentDescription = description,
                enabled = enabled,
                onClick = { expanded = true },
            )
        }
        StashMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 420.dp),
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

@Composable
private fun GalleryOperationsOverflowMenu(
    enabled: Boolean,
    visibleCount: Int,
    onOpenFirst: (() -> Unit)?,
    onOpenRandom: (() -> Unit)?,
    onSelectAll: (() -> Unit)?,
    onInvertSelection: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ToolbarPillButton(
            icon = Icons.Outlined.MoreVert,
            label = stashString(R.string.auto_kr_0075),
            contentDescription = pluralStringResource(R.plurals.gallery_toolbar_operations_content_description, visibleCount, visibleCount),
            enabled = enabled,
            onClick = { expanded = true },
        )
        StashMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            StashMenuItem(
                text = { Text(stashString(R.string.gallery_operations_open_first_action)) },
                onClick = {
                    expanded = false
                    onOpenFirst?.invoke()
                },
                enabled = onOpenFirst != null && visibleCount > 0,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.gallery_operations_open_random_action)) },
                onClick = {
                    expanded = false
                    onOpenRandom?.invoke()
                },
                enabled = onOpenRandom != null && visibleCount > 0,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.auto_kr_0079)) },
                onClick = {
                    expanded = false
                    onSelectAll?.invoke()
                },
                enabled = onSelectAll != null && visibleCount > 0,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.auto_kr_0089)) },
                onClick = {
                    expanded = false
                    onInvertSelection?.invoke()
                },
                enabled = onInvertSelection != null && visibleCount > 0,
            )
        }
    }
}

@Composable
private fun GallerySelectionToolbarContents(
    selectionCount: Int,
    onClearSelection: (() -> Unit)?,
    onSelectAll: (() -> Unit)?,
    onInvertSelection: (() -> Unit)?,
    onOpenSelection: (() -> Unit)?,
    onOpenRandomSelection: (() -> Unit)?,
) {
    CompactToolbarButton(
        icon = Icons.Outlined.Clear,
        label = stashString(R.string.auto_kr_0077),
        enabled = onClearSelection != null,
        onClick = { onClearSelection?.invoke() },
    )
    Text(
        text = stashScenesToolbarSelectionCountLabel(selectionCount),
        modifier = Modifier.semantics {
            contentDescription = stashScenesToolbarSelectionCountContentDescription(selectionCount)
        },
        style = MiuixTheme.textStyles.title4,
        color = MiuixTheme.colorScheme.onPrimaryContainer,
    )
    CompactToolbarButton(
        icon = Icons.Outlined.SelectAll,
        label = stashString(R.string.auto_kr_0079),
        enabled = onSelectAll != null,
        onClick = { onSelectAll?.invoke() },
    )
    CompactToolbarButton(
        icon = Icons.Outlined.PlayArrow,
        label = stashString(R.string.gallery_selection_open_action),
        enabled = onOpenSelection != null,
        onClick = { onOpenSelection?.invoke() },
    )
    CompactToolbarButton(
        icon = Icons.Outlined.Shuffle,
        label = stashString(R.string.gallery_selection_random_action),
        enabled = onOpenRandomSelection != null,
        onClick = { onOpenRandomSelection?.invoke() },
    )
    var expanded by remember { mutableStateOf(false) }
    Box {
        ToolbarPillButton(
            icon = Icons.Outlined.MoreVert,
            label = stashString(R.string.auto_kr_0082),
            contentDescription = stashString(R.string.auto_kr_0405),
            enabled = true,
            onClick = { expanded = true },
        )
        StashMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            StashMenuItem(
                text = { Text(stashString(R.string.auto_kr_0077)) },
                onClick = {
                    expanded = false
                    onClearSelection?.invoke()
                },
                enabled = onClearSelection != null,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.auto_kr_0079)) },
                onClick = {
                    expanded = false
                    onSelectAll?.invoke()
                },
                enabled = onSelectAll != null,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.auto_kr_0089)) },
                onClick = {
                    expanded = false
                    onInvertSelection?.invoke()
                },
                enabled = onInvertSelection != null,
            )
            StashMenuItem(
                text = { Text(stashString(R.string.gallery_selection_random_action)) },
                onClick = {
                    expanded = false
                    onOpenRandomSelection?.invoke()
                },
                enabled = onOpenRandomSelection != null,
            )
        }
    }
}

@Composable
private fun SelectionToolbarContents(
    visibleCount: Int,
    selectionCount: Int,
    onClearSelection: (() -> Unit)?,
    onSelectAll: (() -> Unit)?,
    onInvertSelection: (() -> Unit)?,
    onPlaySelection: (() -> Unit)?,
    onDeleteSelection: (() -> Unit)?,
) {
    val colors = MiuixTheme.colorScheme
    val label = stashScenesToolbarSelectionCountLabel(selectionCount)
    val countDescription = stashScenesToolbarSelectionCountContentDescription(selectionCount)
    Column(
        Modifier.fillMaxWidth().padding(bottom = 14.dp).background(colors.surface, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp).padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            LibraryIconButton(
                Icons.Outlined.Clear, stashString(R.string.auto_kr_0077), { onClearSelection?.invoke() },
                Modifier.width(35.dp), enabled = onClearSelection != null,
            )
            Text(
                label, Modifier.semantics { contentDescription = countDescription; liveRegion = LiveRegionMode.Polite },
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface,
            )
            Text(
                pluralStringResource(R.plurals.library_select_loaded, visibleCount, visibleCount),
                Modifier.clickable(enabled = onSelectAll != null, role = Role.Button) { onSelectAll?.invoke() }.padding(vertical = 14.dp),
                fontSize = 14.sp, color = colors.primary,
            )
            Text(
                stashString(R.string.renewal_library_invert),
                Modifier.clickable(enabled = onInvertSelection != null, role = Role.Button) { onInvertSelection?.invoke() }.padding(vertical = 14.dp),
                fontSize = 14.sp, color = colors.primary,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryPill(
                stashString(R.string.auto_kr_0080), { onPlaySelection?.invoke() }, Modifier.weight(1f),
                icon = Icons.Outlined.PlayArrow, primary = true, enabled = onPlaySelection != null,
            )
            LibraryPill(
                stashString(R.string.auto_kr_0081), { onDeleteSelection?.invoke() }, Modifier.weight(1f),
                icon = Icons.Outlined.Delete, destructive = true, enabled = onDeleteSelection != null,
            )
        }
    }
}
