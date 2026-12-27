package gomeng.dev.stashplayer.core.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.RecentSearchTerm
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
import gomeng.dev.stashplayer.core.model.stashScenesToolbarFilterContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarFilterLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarImmediateActionContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarRandomActionContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarRandomActionLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSavedFiltersContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSavedFiltersLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSectionFilterContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSectionFilterLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSelectionCountContentDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSelectionCountLabel
import gomeng.dev.stashplayer.core.model.stashScenesToolbarSurfaceDescription
import gomeng.dev.stashplayer.core.model.stashScenesToolbarViewModeContentDescription
import gomeng.dev.stashplayer.core.model.stashToolbarAllFiltersBadgeCount
import gomeng.dev.stashplayer.core.model.stashToolbarDateDurationPlaybackBadgeCount
import gomeng.dev.stashplayer.core.model.stashToolbarLocalLibraryBadgeCount
import gomeng.dev.stashplayer.core.model.stashToolbarRatingMediaBadgeCount
import gomeng.dev.stashplayer.core.model.stashToolbarTagFilterBadgeCount
import gomeng.dev.stashplayer.core.ui.designsystem.StashActionPill
import gomeng.dev.stashplayer.core.ui.designsystem.StashGlassSurface
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.i18n.stashString

@Composable
fun <T> StashScenesToolbar(
    horizontalPadding: Dp,
    isConfigured: Boolean,
    sortValue: String,
    sortOptions: List<T>,
    sortOptionLabel: (T) -> String,
    onSelectSort: (T) -> Unit,
    videoFilter: StashVideoFilterState,
    savedFilterCount: Int,
    onOpenSavedFilters: () -> Unit,
    onOpenFilter: () -> Unit,
    onToggleRandomShuffle: () -> Unit,
    showFilterShortcuts: Boolean = true,
    onOpenTagFilter: (() -> Unit)? = null,
    onOpenDateDurationPlaybackFilter: (() -> Unit)? = null,
    onOpenRatingMediaFormatFilter: (() -> Unit)? = null,
    onOpenLocalLibraryFilter: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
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
) {
    val isSelectionMode = selectionCount > 0
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = horizontalPadding)
            .semantics { contentDescription = stashScenesToolbarSurfaceDescription(isSelectionMode) },
    ) {
        if (isSelectionMode) {
            SelectionToolbarContents(
                visibleCount, selectionCount, onClearSelection, onSelectAll, onInvertSelection,
                onPlaySelection, onDeleteSelection,
            )
            return@Column
        }
        if (showFilterShortcuts) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VideoFilterShortcutButtons(
                    isConfigured, videoFilter, savedFilterCount, onOpenSavedFilters, onOpenTagFilter,
                    onOpenDateDurationPlaybackFilter, onOpenRatingMediaFormatFilter, onOpenLocalLibraryFilter,
                    onOpenFilter, hideCompleted, onToggleHideCompleted,
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ToolbarDropdown(
                icon = Icons.AutoMirrored.Outlined.Sort,
                label = stashString(R.string.auto_kr_0071),
                value = sortValue,
                enabled = isConfigured,
                options = sortOptions,
                optionLabel = sortOptionLabel,
                onSelect = onSelectSort,
                compact = true,
                modifier = Modifier.weight(1.15f),
            )
            if (sortDirectionLabel != null && onToggleSortDirection != null) {
                IconButton(enabled = isConfigured, onClick = onToggleSortDirection) {
                    Icon(
                        if (sortDirection == StashSortDirection.Asc) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                        contentDescription = stashScenesToolbarImmediateActionContentDescription(stashString(R.string.auto_kr_0401), sortDirectionLabel),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            if (pageSizeValue != null && onSelectPageSize != null && pageSizeOptions.isNotEmpty()) {
                ToolbarDropdown(
                    icon = Icons.AutoMirrored.Outlined.ViewList,
                    label = stashString(R.string.auto_kr_0074),
                    value = pageSizeValue,
                    enabled = isConfigured,
                    options = pageSizeOptions,
                    optionLabel = { stashString(R.string.auto_kr_0398, it) },
                    onSelect = onSelectPageSize,
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }
            IconButton(enabled = isConfigured, onClick = onToggleRandomShuffle) {
                Icon(
                    Icons.Outlined.Shuffle,
                    contentDescription = stashScenesToolbarRandomActionContentDescription(videoFilter.randomShuffle),
                    modifier = Modifier.size(20.dp),
                    tint = if (videoFilter.randomShuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(enabled = isConfigured && onToggleViewMode != null, onClick = { onToggleViewMode?.invoke() }) {
                Icon(
                    if (viewMode == StashScenesViewMode.Grid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    contentDescription = viewMode.stashScenesToolbarViewModeContentDescription(),
                    modifier = Modifier.size(22.dp),
                )
            }
            OperationsOverflowMenu(
                hideCompleted = hideCompleted,
                onToggleHideCompleted = onToggleHideCompleted,
                enabled = isConfigured,
                visibleCount = visibleCount,
                videoFilter = videoFilter,
                onPlayFirstOrSelected = onPlaySelection,
                onSelectAll = onSelectAll,
                onInvertSelection = onInvertSelection,
                onOpenSavedFilters = onOpenSavedFilters,
                onOpenFilter = onOpenFilter,
                onToggleRandomShuffle = onToggleRandomShuffle,
            )
        }
    }
}

@Composable
private fun VideoFilterShortcutButtons(
    isConfigured: Boolean,
    videoFilter: StashVideoFilterState,
    savedFilterCount: Int,
    onOpenSavedFilters: () -> Unit,
    onOpenTagFilter: (() -> Unit)?,
    onOpenDateDurationPlaybackFilter: (() -> Unit)?,
    onOpenRatingMediaFormatFilter: (() -> Unit)?,
    onOpenLocalLibraryFilter: (() -> Unit)?,
    onOpenUnifiedFilter: () -> Unit,
    hideCompleted: Boolean,
    onToggleHideCompleted: (() -> Unit)?,
) {
    ToolbarPillButton(
        icon = Icons.Outlined.Tune,
        label = stashScenesToolbarFilterLabel(videoFilter.activeFilterCount),
        contentDescription = stashScenesToolbarFilterContentDescription(videoFilter.activeFilterCount),
        enabled = isConfigured,
        selected = videoFilter.stashToolbarAllFiltersBadgeCount() > 0,
        onClick = onOpenUnifiedFilter,
    )
    if (onToggleHideCompleted != null) {
        ToolbarPillButton(
            icon = Icons.Outlined.VisibilityOff,
            label = stashString(R.string.library_hide_completed),
            contentDescription = stashString(R.string.library_hide_completed),
            enabled = isConfigured,
            selected = hideCompleted,
            onClick = onToggleHideCompleted,
        )
    }
    ToolbarPillButton(
        icon = Icons.Outlined.Bookmarks,
        label = stashScenesToolbarSavedFiltersLabel(savedFilterCount),
        contentDescription = stashScenesToolbarSavedFiltersContentDescription(savedFilterCount),
        enabled = isConfigured,
        selected = savedFilterCount > 0,
        onClick = onOpenSavedFilters,
    )
    if (onOpenTagFilter != null) {
        ToolbarPillButton(
            icon = Icons.Outlined.LocalOffer,
            label = stashScenesToolbarSectionFilterLabel(stashString(R.string.auto_kr_0066), videoFilter.stashToolbarTagFilterBadgeCount()),
            contentDescription = stashScenesToolbarSectionFilterContentDescription(stashString(R.string.auto_kr_0066), videoFilter.stashToolbarTagFilterBadgeCount()),
            enabled = isConfigured,
            selected = videoFilter.stashToolbarTagFilterBadgeCount() > 0,
            onClick = onOpenTagFilter,
        )
    }
    if (onOpenDateDurationPlaybackFilter != null) {
        ToolbarPillButton(
            icon = Icons.Outlined.Event,
            label = stashScenesToolbarSectionFilterLabel(stashString(R.string.auto_kr_0067), videoFilter.stashToolbarDateDurationPlaybackBadgeCount()),
            contentDescription = stashScenesToolbarSectionFilterContentDescription(stashString(R.string.auto_kr_0399), videoFilter.stashToolbarDateDurationPlaybackBadgeCount()),
            enabled = isConfigured,
            selected = videoFilter.stashToolbarDateDurationPlaybackBadgeCount() > 0,
            onClick = onOpenDateDurationPlaybackFilter,
        )
    }
    if (onOpenRatingMediaFormatFilter != null) {
        ToolbarPillButton(
            icon = Icons.Outlined.Star,
            label = stashScenesToolbarSectionFilterLabel(stashString(R.string.auto_kr_0068), videoFilter.stashToolbarRatingMediaBadgeCount()),
            contentDescription = stashScenesToolbarSectionFilterContentDescription(stashString(R.string.auto_kr_0068), videoFilter.stashToolbarRatingMediaBadgeCount()),
            enabled = isConfigured,
            selected = videoFilter.stashToolbarRatingMediaBadgeCount() > 0,
            onClick = onOpenRatingMediaFormatFilter,
        )
    }
    if (onOpenLocalLibraryFilter != null) {
        ToolbarPillButton(
            icon = Icons.Outlined.Favorite,
            label = stashScenesToolbarSectionFilterLabel(stashString(R.string.auto_kr_0069), videoFilter.stashToolbarLocalLibraryBadgeCount()),
            contentDescription = stashScenesToolbarSectionFilterContentDescription(stashString(R.string.auto_kr_0400), videoFilter.stashToolbarLocalLibraryBadgeCount()),
            enabled = isConfigured,
            selected = videoFilter.stashToolbarLocalLibraryBadgeCount() > 0,
            onClick = onOpenLocalLibraryFilter,
        )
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
    displayModeOptions: List<StashGalleryDisplayMode> = stashGalleryDisplayModes(),
    visibleCount: Int,
    onSelectSort: (StashGallerySortOption) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRandomAction: () -> Unit,
    onSelectPageSize: (Int) -> Unit,
    onSelectDisplayMode: (StashGalleryDisplayMode) -> Unit,
    modifier: Modifier = Modifier,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StashDiscoverySearchInput(
    value: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier,
    recentSearchTerms: List<RecentSearchTerm> = emptyList(),
    onSubmit: ((String) -> Unit)? = null,
    onFavoriteChange: (RecentSearchTerm) -> Unit = {},
    suggestions: List<Pair<String, String>> = emptyList(),
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    var editor by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    LaunchedEffect(value) {
        if (editor.text != value) editor = TextFieldValue(value, TextRange(value.length))
    }
    val menuOpen = expanded && enabled && editor.composition == null &&
        (suggestions.isNotEmpty() || recentSearchTerms.isNotEmpty())
    val entries = remember(suggestions, recentSearchTerms) {
        suggestions.map { it.first } + recentSearchTerms.map { it.query }
    }
    var cursor by remember(entries, editor.text, expanded) { mutableIntStateOf(-1) }
    val menuScroll = rememberScrollState()
    val rowHeight = with(LocalDensity.current) { 48.dp.roundToPx() }
    LaunchedEffect(cursor, menuOpen) {
        if (!menuOpen) return@LaunchedEffect
        val upper = cursor.coerceAtLeast(0) * rowHeight
        val lower = upper + rowHeight
        if (upper < menuScroll.value || cursor < 0) menuScroll.scrollTo(upper)
        else if (lower > menuScroll.value + menuScroll.viewportSize) menuScroll.scrollTo(lower - menuScroll.viewportSize)
    }
    fun submit(query: String) {
        expanded = false
        editor = TextFieldValue(query, TextRange(query.length))
        onSubmit?.invoke(query) ?: onValueChange(query)
        focusManager.clearFocus()
    }

    ExposedDropdownMenuBox(
        modifier = modifier,
        expanded = menuOpen,
        onExpandedChange = { expanded = it },
    ) {
        val updateEditor: (TextFieldValue) -> Unit = { next ->
            editor = next
            if (next.composition == null && next.text != value) {
                expanded = next.text.isNotBlank()
                onValueChange(next.text)
            }
        }
        val field = Modifier.fillMaxWidth()
            .onPreviewKeyEvent { event ->
                if (!enabled || editor.composition != null || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionDown, Key.DirectionUp -> {
                        if (entries.isEmpty()) return@onPreviewKeyEvent false
                        if (!expanded) {
                            expanded = true
                        } else {
                            cursor = if (event.key == Key.DirectionDown) {
                                (cursor + 1).coerceAtMost(entries.lastIndex)
                            } else {
                                (cursor - 1).coerceAtLeast(0)
                            }
                        }
                        true
                    }
                    Key.Enter, Key.NumPadEnter -> {
                        submit(entries.getOrNull(cursor) ?: editor.text)
                        true
                    }
                    Key.Escape -> {
                        if (!menuOpen) return@onPreviewKeyEvent false
                        expanded = false
                        true
                    }
                    else -> false
                }
            }
            .menuAnchor(MenuAnchorType.PrimaryEditable, enabled)
        val actions = KeyboardActions(onSearch = { submit(editor.text) })
        val options = KeyboardOptions(imeAction = ImeAction.Search)
        val clear: @Composable () -> Unit = {
            if (editor.text.isNotEmpty() && onClear != null) {
                IconButton(onClick = {
                    editor = TextFieldValue()
                    expanded = false
                    onClear()
                }) {
                    Icon(Icons.Outlined.Clear, contentDescription = stashString(R.string.auto_kr_0403))
                }
            }
        }
        if (compact) {
            val colors = MaterialTheme.colorScheme
            val label = stashString(R.string.auto_kr_0003)
            BasicTextField(
                value = editor,
                onValueChange = updateEditor,
                enabled = enabled,
                modifier = field.clip(CircleShape).background(colors.surfaceContainerHigh)
                    .semantics { contentDescription = label },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = options,
                keyboardActions = actions,
                decorationBox = { input ->
                    Row(
                        modifier = Modifier.heightIn(min = 48.dp).padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Outlined.Search, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                        Box(Modifier.weight(1f)) {
                            if (editor.text.isEmpty()) {
                                Text(
                                    stashString(R.string.auto_kr_0402),
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            input()
                        }
                        clear()
                    }
                },
            )
        } else {
            OutlinedTextField(
                value = editor,
                onValueChange = updateEditor,
                shape = MaterialTheme.shapes.large,
                modifier = field.widthIn(min = 220.dp),
                enabled = enabled,
                singleLine = true,
                label = { Text(stashString(R.string.auto_kr_0003)) },
                placeholder = { Text(stashString(R.string.auto_kr_0402)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = clear,
                keyboardOptions = options,
                keyboardActions = actions,
            )
        }
        ExposedDropdownMenu(
            expanded = menuOpen,
            scrollState = menuScroll,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            suggestions.forEachIndexed { index, (text, kind) ->
                DropdownMenuItem(
                    modifier = if (cursor == index) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier,
                    text = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = { Text(kind, style = MaterialTheme.typography.labelMedium) },
                    onClick = { submit(text) },
                )
            }
            recentSearchTerms.forEachIndexed { index, term ->
                DropdownMenuItem(
                    modifier = if (cursor == index + suggestions.size) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier,
                    text = { Text(term.query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = { submit(term.query) },
                    trailingIcon = {
                        IconButton(onClick = { onFavoriteChange(term) }) {
                            Icon(
                                if (term.favorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stashString(
                                    if (term.favorite) R.string.search_history_unfavorite else R.string.search_history_favorite,
                                    term.query,
                                ),
                            )
                        }
                    },
                )
            }
        }
    }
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
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val description = stashScenesToolbarDropdownContentDescription(label, value)
    Box(modifier) {
        if (compact) {
            TextButton(
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
                enabled = enabled,
                contentPadding = PaddingValues(horizontal = 2.dp),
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
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 420.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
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
            contentDescription = stashString(R.string.gallery_toolbar_operations_content_description, visibleCount),
            enabled = enabled,
            onClick = { expanded = true },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stashString(R.string.gallery_operations_open_first_action)) },
                onClick = {
                    expanded = false
                    onOpenFirst?.invoke()
                },
                enabled = onOpenFirst != null && visibleCount > 0,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.gallery_operations_open_random_action)) },
                onClick = {
                    expanded = false
                    onOpenRandom?.invoke()
                },
                enabled = onOpenRandom != null && visibleCount > 0,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0079)) },
                onClick = {
                    expanded = false
                    onSelectAll?.invoke()
                },
                enabled = onSelectAll != null && visibleCount > 0,
            )
            DropdownMenuItem(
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
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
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
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0077)) },
                onClick = {
                    expanded = false
                    onClearSelection?.invoke()
                },
                enabled = onClearSelection != null,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0079)) },
                onClick = {
                    expanded = false
                    onSelectAll?.invoke()
                },
                enabled = onSelectAll != null,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0089)) },
                onClick = {
                    expanded = false
                    onInvertSelection?.invoke()
                },
                enabled = onInvertSelection != null,
            )
            DropdownMenuItem(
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
private fun OperationsOverflowMenu(
    hideCompleted: Boolean,
    onToggleHideCompleted: (() -> Unit)?,
    enabled: Boolean,
    visibleCount: Int,
    videoFilter: StashVideoFilterState,
    onPlayFirstOrSelected: (() -> Unit)?,
    onSelectAll: (() -> Unit)?,
    onInvertSelection: (() -> Unit)?,
    onOpenSavedFilters: () -> Unit,
    onOpenFilter: () -> Unit,
    onToggleRandomShuffle: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(enabled = enabled, onClick = { expanded = true }) {
            Icon(Icons.Outlined.MoreVert, contentDescription = stashString(R.string.auto_kr_0404))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0088)) },
                onClick = {
                    expanded = false
                    onPlayFirstOrSelected?.invoke()
                },
                enabled = onPlayFirstOrSelected != null && visibleCount > 0,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.library_select_loaded, visibleCount)) },
                onClick = {
                    expanded = false
                    onSelectAll?.invoke()
                },
                enabled = onSelectAll != null && visibleCount > 0,
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0089)) },
                onClick = {
                    expanded = false
                    onInvertSelection?.invoke()
                },
                enabled = onInvertSelection != null && visibleCount > 0,
            )
            if (onToggleHideCompleted != null) {
                DropdownMenuItem(
                    text = { Text(stashString(R.string.library_hide_completed)) },
                    trailingIcon = { Switch(checked = hideCompleted, onCheckedChange = null) },
                    onClick = {
                        expanded = false
                        onToggleHideCompleted()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0090)) },
                onClick = {
                    expanded = false
                    onOpenSavedFilters()
                },
            )
            DropdownMenuItem(
                text = { Text(stashString(R.string.auto_kr_0091)) },
                onClick = {
                    expanded = false
                    onOpenFilter()
                },
            )
            DropdownMenuItem(
                text = { Text(stashScenesToolbarRandomActionLabel(videoFilter.randomShuffle)) },
                onClick = {
                    expanded = false
                    onToggleRandomShuffle()
                },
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
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(enabled = onClearSelection != null, onClick = { onClearSelection?.invoke() }) {
            Icon(Icons.Outlined.Clear, contentDescription = stashString(R.string.auto_kr_0077))
        }
        Text(
            text = stashScenesToolbarSelectionCountLabel(selectionCount),
            modifier = Modifier.semantics {
                contentDescription = stashScenesToolbarSelectionCountContentDescription(selectionCount)
            },
            style = MaterialTheme.typography.titleSmall,
        )
        TextButton(enabled = onSelectAll != null, onClick = { onSelectAll?.invoke() }) {
            Text(stashString(R.string.library_select_loaded, visibleCount))
        }
        TextButton(enabled = onInvertSelection != null, onClick = { onInvertSelection?.invoke() }) {
            Text(stashString(R.string.auto_kr_0089))
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            modifier = Modifier.weight(1f),
            enabled = onPlaySelection != null,
            onClick = { onPlaySelection?.invoke() },
        ) {
            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stashString(R.string.auto_kr_0080))
        }
        FilledTonalButton(
            modifier = Modifier.weight(1f),
            enabled = onDeleteSelection != null,
            onClick = { onDeleteSelection?.invoke() },
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ),
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(stashString(R.string.auto_kr_0081))
        }
    }
}
