package gomeng.dev.stashplayer.feature.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.RecentSearchTerm
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GallerySelectionState
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashImageFilterCategory
import gomeng.dev.stashplayer.core.model.stashGalleryDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGalleryImageDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGallerySortOptions
import gomeng.dev.stashplayer.core.model.stashGalleryTopLevelHeaderPolicy
import gomeng.dev.stashplayer.core.model.stashImageSortOptions
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.stashGridPinch
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import gomeng.dev.stashplayer.feature.library.LibraryHeader
import gomeng.dev.stashplayer.feature.library.libraryGutter
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryContent(
    isFoldLikeLayout: Boolean,
    browseMode: StashGalleryBrowseMode,
    onSelectBrowseMode: (StashGalleryBrowseMode) -> Unit,
    inputText: String,
    recentSearches: List<RecentSearchTerm>,
    onSearchFavoriteChange: (RecentSearchTerm) -> Unit,
    onClearConditions: () -> Unit,
    onSubmitSearch: (String) -> Unit,
    onInputTextChange: (String) -> Unit,
    onClearInput: () -> Unit,
    pageState: StashGalleryGridPageState,
    imagePageState: StashGalleryGlobalImageGridPageState,
    gallerySelectionState: GallerySelectionState,
    serverProfile: StashServerProfile?,
    onRetry: () -> Unit,
    onRetryImages: () -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreImages: () -> Unit,
    onOpenGallery: (GalleryCardModel) -> Unit,
    onOpenImage: (Int) -> Unit,
    onLongPressGallery: (GalleryCardModel) -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSort: (StashGallerySortOption) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRandomAction: () -> Unit,
    onSelectPageSize: (Int) -> Unit,
    onSelectDisplayMode: (StashGalleryDisplayMode) -> Unit,
    onClearSelection: () -> Unit,
    onSelectVisibleGalleries: () -> Unit,
    onInvertVisibleSelection: () -> Unit,
    onOpenSelectedGallery: () -> Unit,
    onOpenFirstVisibleGallery: () -> Unit,
    onOpenRandomVisibleGallery: () -> Unit,
    onOpenEntityFilter: (GalleryEntityFilterKind) -> Unit,
    onOpenImageEntityFilter: (ImageEntityFilterKind) -> Unit,
    onOpenSavedFilters: () -> Unit,
    onOpenSavedImageFilters: () -> Unit,
    onClearFilterCategory: (StashGalleryFilterCategory) -> Unit,
    onClearImageFilterCategory: (StashImageFilterCategory) -> Unit,
    onOpenLinkedGallery: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageWall = imagePageState.displayMode == StashGalleryDisplayMode.Wall
    val bookWall = pageState.displayMode == StashGalleryDisplayMode.Wall
    val bookList = pageState.displayMode == StashGalleryDisplayMode.List
    val horizontalPadding = if (isFoldLikeLayout) 32.dp else libraryGutter(false)
    val bottomContentPadding = 96.dp
    val layoutPolicy = stashGalleryGridLayoutPolicy(pageState.displayMode, isFoldLikeLayout)
    val (albumColumns, setAlbumColumns) = galleryPreference("albums_${pageState.displayMode.name}", layoutPolicy.columns.coerceIn(2, 4))
    val columns = if (pageState.displayMode == StashGalleryDisplayMode.List) 1 else albumColumns
    val galleries = pageState.galleries
    val images = imagePageState.images
    val imageLayoutPolicy = stashGalleryImageGridLayoutPolicy(imagePageState.displayMode, isFoldLikeLayout)
    val (imageColumns, setImageColumns) = galleryPreference("photos_${imagePageState.displayMode.name}", imageLayoutPolicy.columns.coerceIn(2, 4))
    val headerPolicy = stashGalleryTopLevelHeaderPolicy()
    val galleryGridState = rememberLazyGridState()
    val imageGridState = rememberLazyGridState()
    val isImageMode = browseMode == StashGalleryBrowseMode.Images
    val activeGrid = if (isImageMode) imageGridState else galleryGridState
    val collapseOffset = with(LocalDensity.current) { 32.dp.roundToPx() }
    val scrolled by remember(activeGrid, collapseOffset) {
        derivedStateOf { activeGrid.firstVisibleItemIndex > 0 || activeGrid.firstVisibleItemScrollOffset > collapseOffset }
    }
    val visibleCount = if (isImageMode) images.size else galleries.size
    val totalCount = if (isImageMode) imagePageState.totalCount else pageState.totalCount
    var searchOpen by rememberSaveable(browseMode) { mutableStateOf(false) }
    val query = if (isImageMode) imagePageState.query else pageState.query
    val filtered = query.isNotBlank() || if (isImageMode) !imagePageState.imageFilter.isEmpty else !pageState.galleryFilter.isEmpty
    var selectionLayout by remember { mutableStateOf(false) }
    if (selectionLayout) {
        GallerySheet(stringResource(R.string.gallery_v5_columns), { selectionLayout = false }, showDone = true) {
            StashGridDensity(albumColumns, setAlbumColumns)
        }
    }
    BackHandler(enabled = searchOpen && !gallerySelectionState.isActive) {
        searchOpen = false
    }
    val sort = if (isImageMode) imagePageState.sortOption else pageState.sortOption
    val sorts = if (isImageMode) stashImageSortOptions() else stashGallerySortOptions()
    val direction = if (isImageMode) imagePageState.sortDirection else pageState.sortDirection
    val pageSize = if (isImageMode) imagePageState.pageSize else pageState.pageSize
    val displayMode = if (isImageMode) imagePageState.displayMode else pageState.displayMode
    val displayModes = if (isImageMode) stashGalleryImageDisplayModes() else stashGalleryDisplayModes()

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LibraryHeader(
            inset = horizontalPadding,
            title = if (headerPolicy.showTitle) stringResource(R.string.gallery_screen_title) else "",
            scrolled = scrolled,
            onOpenSettings = onOpenSettings,
            onOpenSearch = if (serverProfile == null) null else ({ searchOpen = !searchOpen }),
            searchOpen = searchOpen,
            searchLabel = stringResource(R.string.gallery_v5_search),
            beforeSearch = {
                if (gallerySelectionState.isActive && columns > 1) {
                    LibraryIconButton(
                        Icons.Outlined.GridView,
                        stringResource(R.string.gallery_v5_layout),
                        onClick = { selectionLayout = true },
                        background = MiuixTheme.colorScheme.surfaceContainerHigh,
                    )
                }
            },
        )
        GallerySegments(
            labels = listOf(stringResource(R.string.gallery_v5_albums), stringResource(R.string.gallery_v5_photos)),
            selected = if (isImageMode) 1 else 0,
            onChoose = { onSelectBrowseMode(if (it == 0) StashGalleryBrowseMode.Galleries else StashGalleryBrowseMode.Images) },
            modifier = Modifier.padding(horizontal = horizontalPadding),
        )
        if (searchOpen && serverProfile != null) {
            val suggestions = remember(inputText, recentSearches, galleries, images, browseMode) {
                gallerySuggestions(
                    inputText,
                    recentSearches.map { it.query },
                    if (isImageMode) emptyList() else galleries,
                    if (isImageMode) images else emptyList(),
                )
            }
            key(browseMode) {
                StashDiscoverySearchInput(
                    value = inputText,
                    enabled = true,
                    onValueChange = onInputTextChange,
                    onSubmit = { text ->
                        onSubmitSearch(text)
                        searchOpen = false
                    },
                    recentSearchTerms = recentSearches.take(5),
                    onFavoriteChange = onSearchFavoriteChange,
                    requestFocus = true,
                    onClear = onClearInput,
                    suggestions = suggestions.map { (text, type) -> text to stringResource(type) },
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }
        }

        if (!isImageMode && gallerySelectionState.selectedCount > 0) {
            GallerySelectionBar(
                selected = gallerySelectionState.selectedCount,
                onClear = onClearSelection,
                onSelectAll = onSelectVisibleGalleries,
                onInvert = onInvertVisibleSelection,
                onOpen = onOpenSelectedGallery,
                onRandom = onOpenRandomVisibleGallery,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        } else if (serverProfile != null) {
            key(browseMode) {
                GalleryOptionsBar(
                    count = stringResource(
                        R.string.gallery_global_images_result_count_label,
                        visibleCount,
                        totalCount ?: visibleCount,
                    ),
                    visible = visibleCount,
                    columns = if (isImageMode) imageColumns else columns,
                    onColumns = if (isImageMode) setImageColumns else setAlbumColumns,
                    mode = displayMode,
                    modes = displayModes,
                    onMode = onSelectDisplayMode,
                    pageSize = pageSize,
                    onPageSize = onSelectPageSize,
                    sort = sort,
                    sorts = sorts,
                    onSort = onSelectSort,
                    direction = direction,
                    onDirection = onToggleSortDirection,
                    onRandom = onRandomAction,
                    onSaved = if (isImageMode) onOpenSavedImageFilters else onOpenSavedFilters,
                    actions = if (isImageMode) emptyList() else listOf(
                        R.string.gallery_operations_open_first_action to onOpenFirstVisibleGallery,
                        R.string.gallery_operations_open_random_action to onOpenRandomVisibleGallery,
                        R.string.auto_kr_0079 to onSelectVisibleGalleries,
                        R.string.auto_kr_0089 to onInvertVisibleSelection,
                    ),
                    modifier = Modifier.padding(start = horizontalPadding, end = 8.dp),
                ) { close ->
                    if (isImageMode) {
                        ImageEntityFilterKind.entries.forEach { kind ->
                            val count = kind.selectedFrom(imagePageState.imageFilter).size
                            StashSecondaryButton(
                                text = kind.buttonLabel(count),
                                modifier = Modifier.fillMaxWidth(),
                                selected = count > 0,
                                onClick = { close(); onOpenImageEntityFilter(kind) },
                            )
                        }
                    } else {
                        GalleryEntityFilterKind.entries.forEach { kind ->
                            val count = kind.selectedFrom(pageState.galleryFilter).size
                            StashSecondaryButton(
                                text = kind.buttonLabel(count),
                                modifier = Modifier.fillMaxWidth(),
                                selected = count > 0,
                                onClick = { close(); onOpenEntityFilter(kind) },
                            )
                        }
                    }
                }
            }
            val chips = if (isImageMode) {
                imagePageState.imageFilter.activeFilterChips().map { chip ->
                    chip.label to { onClearImageFilterCategory(chip.category) }
                }
            } else {
                pageState.galleryFilter.activeFilterChips().map { chip ->
                    chip.label to { onClearFilterCategory(chip.category) }
                }
            }
            if (query.isNotBlank() || chips.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                ) {
                    if (query.isNotBlank()) GalleryCondition(query, onClearInput)
                    chips.forEach { (label, remove) -> GalleryCondition(label, remove) }
                }
            }
        }

        when {
            serverProfile == null -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_requires_server_title),
                    message = stringResource(R.string.gallery_requires_server_message),
                    primaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onPrimaryAction = onOpenSettings,
            )

            browseMode == StashGalleryBrowseMode.Images && imagePageState.isLoading && visibleCount == 0 -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = stringResource(R.string.gallery_global_images_loading_label),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
            }

            browseMode == StashGalleryBrowseMode.Images && imagePageState.error != null && visibleCount == 0 -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_global_images_load_failed_title),
                    message = imagePageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onRetry = onRetryImages,
                onSecondaryAction = onOpenSettings,
            )

            browseMode == StashGalleryBrowseMode.Images && visibleCount == 0 -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_global_images_no_results_title),
                    message = stringResource(R.string.gallery_global_images_no_results_message),
                    primaryActionLabel = if (filtered) stringResource(R.string.gallery_renewal_clear_conditions) else null,
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onPrimaryAction = if (filtered) onClearConditions else null,
            )

            browseMode == StashGalleryBrowseMode.Images -> Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(imageColumns),
                    state = imageGridState,
                    modifier = Modifier.fillMaxSize().stashGridPinch(imageColumns, setImageColumns, imageGridState),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (imageWall) 3.dp else 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (imageWall) 3.dp else 8.dp),
                ) {
                    itemsIndexed(images, key = { _, image -> image.id }) { index, image ->
                        GalleryPhotoCard(
                            image = image,
                            serverProfile = serverProfile,
                            columns = imageColumns,
                            showCaption = imagePageState.displayMode != StashGalleryDisplayMode.Wall,
                            onOpenLinkedGallery = onOpenLinkedGallery,
                            onClick = { onOpenImage(index) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GalleryGlobalImageFooter(
                            pageState = imagePageState,
                            onRetry = onRetryImages,
                            onLoadMore = onLoadMoreImages,
                        )
                    }
                }
                StashFastScrollRail(
                    state = imageGridState,
                    itemCount = images.size,
                    label = { index -> images[index].let { listOfNotNull(it.date, it.title).joinToString(" · ") } },
                    firstItemIndex = 0,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            pageState.isLoading && galleries.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            pageState.error != null && galleries.isEmpty() -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_load_failed_title),
                    message = pageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onRetry = onRetry,
                onSecondaryAction = onOpenSettings,
            )

            galleries.isEmpty() -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stringResource(R.string.gallery_no_results_title),
                    message = stringResource(R.string.gallery_no_results_message),
                    primaryActionLabel = if (filtered) stringResource(R.string.gallery_renewal_clear_conditions) else null,
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onPrimaryAction = if (filtered) onClearConditions else null,
            )

            else -> Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = galleryGridState,
                    modifier = if (columns == 1) Modifier.fillMaxSize() else Modifier.fillMaxSize().stashGridPinch(columns, setAlbumColumns, galleryGridState),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (bookWall) 12.dp else if (bookList) 10.dp else 22.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (bookWall) 5.dp else 12.dp),
                ) {
                    items(galleries, key = { it.id }) { gallery ->
                        GalleryCard(
                            gallery = gallery,
                            serverProfile = serverProfile,
                            columns = columns,
                            displayMode = pageState.displayMode,
                            isSelected = gallery.id in gallerySelectionState.selectedGalleryIds,
                            onClick = { onOpenGallery(gallery) },
                            onLongClick = { onLongPressGallery(gallery) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GalleryFooter(
                            pageState = pageState,
                            onRetry = onRetry,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
                StashFastScrollRail(
                    state = galleryGridState,
                    itemCount = galleries.size,
                    label = { index -> galleries[index].title },
                    firstItemIndex = 0,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
private fun GalleryCondition(label: String, onRemove: () -> Unit) {
    val removeLabel = stringResource(R.string.gallery_renewal_remove_condition, label)
    Row(
        Modifier.widthIn(max = 260.dp).heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp)).background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
            .clickable(role = Role.Button, onClick = onRemove)
            .semantics { contentDescription = removeLabel }
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label, Modifier.weight(1f, fill = false),
            style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.primary,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Icon(Icons.Outlined.Close, null, Modifier.size(15.dp), tint = MiuixTheme.colorScheme.primary)
    }
}
