package gomeng.dev.stashplayer.feature.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropOriginal
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.local.LocalSavedGalleryFilter
import gomeng.dev.stashplayer.core.local.LocalSavedImageFilter
import gomeng.dev.stashplayer.core.local.appliedFilterState
import gomeng.dev.stashplayer.core.model.ContentScalePolicy
import gomeng.dev.stashplayer.core.model.GalleryAppreciationModeState
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryFileInfoModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryImageOCounterAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoDetailLabels
import gomeng.dev.stashplayer.core.model.GalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowTrigger
import gomeng.dev.stashplayer.core.model.GalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoZoomState
import gomeng.dev.stashplayer.core.model.GallerySelectionState
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashImageFilterCategory
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.clearStashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.clearStashImageFilterCategory
import gomeng.dev.stashplayer.core.model.defaultStashDiscoveryPageSizeOptions
import gomeng.dev.stashplayer.core.model.galleryFileInfoLabels
import gomeng.dev.stashplayer.core.model.galleryImageLinkedGalleryLabels
import gomeng.dev.stashplayer.core.model.galleryImageMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryImagePerformerLabels
import gomeng.dev.stashplayer.core.model.galleryMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryPhotoDetailRows
import gomeng.dev.stashplayer.core.model.galleryPhotoPageChangeHudBottomPaddingDp
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerChromePolicy
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerOCounterToolbarActions
import gomeng.dev.stashplayer.core.model.galleryPhotoViewerPagerSwipeEnabled
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomOnDoubleTap
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomShouldHandleTransform
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomTransform
import gomeng.dev.stashplayer.core.model.galleryPreviewSnippet
import gomeng.dev.stashplayer.core.model.galleryRatingLabel
import gomeng.dev.stashplayer.core.model.galleryRelationshipChipLabels
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities
import gomeng.dev.stashplayer.core.model.optimisticGalleryImageOCounter
import gomeng.dev.stashplayer.core.model.quickSavedGalleryFilterName
import gomeng.dev.stashplayer.core.model.quickSavedImageFilterName
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoTapAction
import gomeng.dev.stashplayer.core.model.shouldAutoHideGalleryPhotoChrome
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentGalleryFilterAfterChange
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentImageFilterAfterChange
import gomeng.dev.stashplayer.core.model.shouldRevealGalleryPhotoChromeAfterTap
import gomeng.dev.stashplayer.core.model.shouldShowGalleryPhotoPageChangeHud
import gomeng.dev.stashplayer.core.model.shouldStartGalleryImageMutation
import gomeng.dev.stashplayer.core.model.stashGalleryDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGalleryImageDisplayModes
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridColumnCount
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridLayoutPolicy
import gomeng.dev.stashplayer.core.model.stashGallerySortOptions
import gomeng.dev.stashplayer.core.model.stashGalleryTopLevelHeaderPolicy
import gomeng.dev.stashplayer.core.model.stashImageSortOptions
import gomeng.dev.stashplayer.core.model.switchStashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.targetImageIndex
import gomeng.dev.stashplayer.core.model.toContentScalePolicy
import gomeng.dev.stashplayer.core.model.toggleGalleryPhotoDisplayMode
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.buildStashThumbnailRequestSpec
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.ImageViewerTransportVisualPolicy
import gomeng.dev.stashplayer.core.player.PlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.PlayerRatingState
import gomeng.dev.stashplayer.core.player.buildImageViewerTransportButtonVisualStyles
import gomeng.dev.stashplayer.core.ui.components.StashEntityFilterSheet
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.StashGallerySavedFilterSheet
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.StashImageSavedFilterSheet
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.stashGridPinch
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashMediaCard
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadge
import gomeng.dev.stashplayer.core.ui.designsystem.StashMetadataBadgeModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashScreenHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashSpacing
import gomeng.dev.stashplayer.core.ui.designsystem.stashThumbnailClip
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import gomeng.dev.stashplayer.core.ui.discovery.StashGalleryToolbar
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.player.PlayerOverlayTransportControls
import gomeng.dev.stashplayer.feature.player.PlayerRatingControls
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private const val GALLERY_GRID_DEFAULT_PAGE_SIZE = 24
private const val GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE = 60
private const val GALLERY_SEARCH_DEBOUNCE_MS = 500L
private const val GALLERY_PHOTO_CHROME_AUTO_HIDE_MS = 3_000L
private const val GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS = 1_500L
private const val GALLERY_PHOTO_TRANSIENT_HUD_MS = 1_300L
private const val GALLERY_ENTITY_SELECTOR_PAGE_SIZE = 40

internal enum class GalleryEntityFilterKind {
    Tags,
    Studios,
    Performers,
    Scenes,
    ParentFolders,
}

internal enum class ImageEntityFilterKind {
    Tags,
    PerformerTags,
    Studios,
    Performers,
    Galleries,
}

private fun ImageEntityFilterKind.selectedFrom(filter: StashImageFilterState): List<StashSelectedEntity> = when (this) {
    ImageEntityFilterKind.Tags -> filter.tags
    ImageEntityFilterKind.PerformerTags -> filter.performerTags
    ImageEntityFilterKind.Studios -> filter.studios
    ImageEntityFilterKind.Performers -> filter.performers
    ImageEntityFilterKind.Galleries -> filter.galleries
}

private fun ImageEntityFilterKind.withSelected(
    filter: StashImageFilterState,
    selected: List<StashSelectedEntity>,
): StashImageFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        ImageEntityFilterKind.Tags -> filter.copy(tags = normalized)
        ImageEntityFilterKind.PerformerTags -> filter.copy(performerTags = normalized)
        ImageEntityFilterKind.Studios -> filter.copy(studios = normalized)
        ImageEntityFilterKind.Performers -> filter.copy(performers = normalized)
        ImageEntityFilterKind.Galleries -> filter.copy(galleries = normalized)
    }
}

private fun GalleryEntityFilterKind.selectedFrom(filter: StashGalleryFilterState): List<StashSelectedEntity> = when (this) {
    GalleryEntityFilterKind.Tags -> filter.tags
    GalleryEntityFilterKind.Studios -> filter.studios
    GalleryEntityFilterKind.Performers -> filter.performers
    GalleryEntityFilterKind.Scenes -> filter.scenes
    GalleryEntityFilterKind.ParentFolders -> filter.parentFolders
}

private fun GalleryEntityFilterKind.withSelected(
    filter: StashGalleryFilterState,
    selected: List<StashSelectedEntity>,
): StashGalleryFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        GalleryEntityFilterKind.Tags -> filter.copy(tags = normalized)
        GalleryEntityFilterKind.Studios -> filter.copy(studios = normalized)
        GalleryEntityFilterKind.Performers -> filter.copy(performers = normalized)
        GalleryEntityFilterKind.Scenes -> filter.copy(scenes = normalized)
        GalleryEntityFilterKind.ParentFolders -> filter.copy(parentFolders = normalized)
    }
}

private fun List<StashSelectedEntity>.toggleGalleryEntity(entity: StashSelectedEntity): List<StashSelectedEntity> {
    val normalizedEntity = listOf(entity).normalizedGalleryEntities().firstOrNull() ?: return this.normalizedGalleryEntities()
    return if (any { it.id == normalizedEntity.id }) {
        filterNot { it.id == normalizedEntity.id }
    } else {
        (this + normalizedEntity).normalizedGalleryEntities()
    }
}

@Composable
private fun ImageEntityFilterKind.title(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_title)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_title)
}

@Composable
private fun ImageEntityFilterKind.searchLabel(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_search)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_search)
}

@Composable
private fun ImageEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_button_performer_tags, count)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_button_galleries, count)
}

@Composable
private fun GalleryEntityFilterKind.title(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_title)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_title)
}

@Composable
private fun GalleryEntityFilterKind.searchLabel(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_search)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_search)
}

@Composable
private fun GalleryEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_button_scenes, count)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_button_parent_folders, count)
}

internal data class GalleryRouteResetLoadKey(
    val profileRevision: Int,
    val browseMode: StashGalleryBrowseMode,
    val query: String,
    val sortOption: Any,
    val sortDirection: Any,
    val filterIdentity: Any,
    val randomSeed: Int?,
    val pageSize: Int,
    val reloadToken: Long,
)

internal data class GalleryDetailRouteResetLoadKey(
    val profileRevision: Int,
    val galleryId: String,
    val pageSize: Int,
    val reloadToken: Long,
)

internal class GalleryRouteStateViewModel : ViewModel() {
    var photoSource by mutableStateOf<GalleryPhotoSource?>(null)
    var galleryInputText by mutableStateOf("")
    var imageInputText by mutableStateOf("")
    var browseMode by mutableStateOf(StashGalleryBrowseMode.Galleries)
    var reloadToken by mutableLongStateOf(0L)
    var imageReloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var imageRequestSerial by mutableLongStateOf(0L)
    var pageState by mutableStateOf(StashGalleryGridPageState.initial().copy(pageSize = GALLERY_GRID_DEFAULT_PAGE_SIZE))
    var imagePageState by mutableStateOf(StashGalleryGlobalImageGridPageState.initial().copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE))
    var galleryToolbarPreferencesRestored by mutableStateOf(false)
    var imageToolbarPreferencesRestored by mutableStateOf(false)
    var galleryBrowseModeRestored by mutableStateOf(false)
    var activeEntityFilter by mutableStateOf<GalleryEntityFilterKind?>(null)
    var activeImageEntityFilter by mutableStateOf<ImageEntityFilterKind?>(null)
    var entitySearchQuery by mutableStateOf("")
    var entityOptions by mutableStateOf(emptyList<StashSelectedEntity>())
    var entityDraft by mutableStateOf(emptyList<StashSelectedEntity>())
    var entityOptionsLoading by mutableStateOf(false)
    var showSavedFilterSheet by mutableStateOf(false)
    var showSavedImageFilterSheet by mutableStateOf(false)
    var savedGalleryFilterName by mutableStateOf("")
    var savedImageFilterName by mutableStateOf("")
    var gallerySelectionState by mutableStateOf(GallerySelectionState())
    var previousVisibleGalleryIds by mutableStateOf(emptyList<String>())
    var lastGalleryResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)
    var lastImageResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
        if (imagePageState.isLoading) imagePageState = imagePageState.copy(isLoading = false)
    }
}

internal class GalleryDetailRouteStateViewModel : ViewModel() {
    var photoSource by mutableStateOf<GalleryPhotoSource?>(null)
    private var activeGalleryId: String? = null
    var reloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var detailGridFirstVisibleItemIndex by mutableStateOf(0)
    var detailGridFirstVisibleItemScrollOffset by mutableStateOf(0)
    var pageState by mutableStateOf(
        StashGalleryImageGridPageState.initial("").copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE),
    )
    var lastDetailResetLoadKey by mutableStateOf<GalleryDetailRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
    }

    fun ensureGallery(galleryId: String) {
        if (activeGalleryId == galleryId) return
        activeGalleryId = galleryId
        photoSource = null
        reloadToken = 0L
        requestSerial += 1L
        detailGridFirstVisibleItemIndex = 0
        detailGridFirstVisibleItemScrollOffset = 0
        lastDetailResetLoadKey = null
        pageState = StashGalleryImageGridPageState.initial(galleryId)
            .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
    }

    fun updateDetailGridScroll(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int) {
        detailGridFirstVisibleItemIndex = firstVisibleItemIndex
        detailGridFirstVisibleItemScrollOffset = firstVisibleItemScrollOffset
    }
}

@Composable
fun GalleryRoute(
    isFoldLikeLayout: Boolean,
    onOpenGallery: (String) -> Unit,
    onOpenPhoto: (GalleryPhotoSession) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val routeState: GalleryRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localLibraryRepository = LocalStashSession.current.library
    val profile = LocalStashSession.current.active
    val galleryToolbarPreferences by settingsRepository.galleryToolbarPreferences.collectAsState(initial = null)
    val imageToolbarPreferences by settingsRepository.imageToolbarPreferences.collectAsState(initial = null)
    val persistedGalleryBrowseMode by settingsRepository.galleryBrowseMode.collectAsState(initial = null)
    val recentSearchTerms by remember(localLibraryRepository) {
        localLibraryRepository.recentSearchTerms.catch { if (it is IOException) emit(emptyList()) else throw it }
    }.collectAsState(initial = emptyList())
    val savedGalleryFilters by localLibraryRepository.savedGalleryFilters.collectAsState(initial = emptyList())
    val recentGalleryFilters by localLibraryRepository.recentGalleryFilters.collectAsState(initial = emptyList())
    val savedImageFilters by localLibraryRepository.savedImageFilters.collectAsState(initial = emptyList())
    val recentImageFilters by localLibraryRepository.recentImageFilters.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var galleryInputText by routeState::galleryInputText
    var imageInputText by routeState::imageInputText
    var browseMode by routeState::browseMode
    var reloadToken by routeState::reloadToken
    var imageReloadToken by routeState::imageReloadToken
    var requestSerial by routeState::requestSerial
    var imageRequestSerial by routeState::imageRequestSerial
    var pageState by routeState::pageState
    var imagePageState by routeState::imagePageState
    var galleryToolbarPreferencesRestored by routeState::galleryToolbarPreferencesRestored
    var imageToolbarPreferencesRestored by routeState::imageToolbarPreferencesRestored
    var galleryBrowseModeRestored by routeState::galleryBrowseModeRestored
    var activeEntityFilter by routeState::activeEntityFilter
    var activeImageEntityFilter by routeState::activeImageEntityFilter
    var entitySearchQuery by routeState::entitySearchQuery
    var entityOptions by routeState::entityOptions
    var entityDraft by routeState::entityDraft
    var entityOptionsLoading by routeState::entityOptionsLoading
    var failedLookup by remember(profile, activeEntityFilter, activeImageEntityFilter) { mutableStateOf(false) }
    var retryLookup by remember { mutableLongStateOf(0L) }
    var showSavedFilterSheet by routeState::showSavedFilterSheet
    var showSavedImageFilterSheet by routeState::showSavedImageFilterSheet
    var savedGalleryFilterName by routeState::savedGalleryFilterName
    var savedImageFilterName by routeState::savedImageFilterName
    var gallerySelectionState by routeState::gallerySelectionState
    var previousVisibleGalleryIds by routeState::previousVisibleGalleryIds
    val visibleGalleryIds = pageState.galleries.map { it.id }

    fun openGallerySelectionRequest(galleryId: String, nextSelectionState: GallerySelectionState) {
        gallerySelectionState = nextSelectionState
        onOpenGallery(galleryId)
    }

    fun selectBrowseMode(targetMode: StashGalleryBrowseMode, persistSelection: Boolean = true) {
        if (targetMode != browseMode) {
            // An unfinished request from the hidden tab cannot replace a later search.
            requestSerial += 1L
            imageRequestSerial += 1L
            routeState.clearTransientLoading()
        }
        val result = switchStashGalleryBrowseMode(
            currentMode = browseMode,
            targetMode = targetMode,
            galleryState = pageState,
            imageState = imagePageState,
            gallerySelectionState = gallerySelectionState,
        )
        browseMode = result.mode
        pageState = result.galleryState
        imagePageState = result.imageState
        gallerySelectionState = result.gallerySelectionState
        if (persistSelection) {
            scope.launch { settingsRepository.setGalleryBrowseMode(result.mode) }
        }
    }

    BackHandler(enabled = gallerySelectionState.isActive) {
        gallerySelectionState = gallerySelectionState.clear()
    }

    fun applyGalleryFilter(updatedFilter: StashGalleryFilterState) {
        val previousFilter = pageState.galleryFilter
        if (shouldPromoteRecentGalleryFilterAfterChange(previousFilter, updatedFilter)) {
            scope.launch { localLibraryRepository.saveRecentGalleryFilter(updatedFilter) }
        }
        gallerySelectionState = gallerySelectionState.clear()
        requestSerial += 1L
        pageState = pageState.withGalleryFilter(updatedFilter)
    }

    fun applySavedGalleryFilter(savedFilter: LocalSavedGalleryFilter) {
        applyGalleryFilter(savedFilter.appliedFilterState())
        savedGalleryFilterName = savedFilter.name
    }

    fun applyImageFilter(updatedFilter: StashImageFilterState) {
        val previousFilter = imagePageState.imageFilter
        if (shouldPromoteRecentImageFilterAfterChange(previousFilter, updatedFilter)) {
            scope.launch { localLibraryRepository.saveRecentImageFilter(updatedFilter) }
        }
        imageRequestSerial += 1L
        imagePageState = imagePageState.withImageFilter(updatedFilter)
    }

    fun applySavedImageFilter(savedFilter: LocalSavedImageFilter) {
        applyImageFilter(savedFilter.appliedFilterState())
        savedImageFilterName = savedFilter.name
    }

    fun openImageEntityFilter(kind: ImageEntityFilterKind) {
        activeEntityFilter = null
        entityDraft = kind.selectedFrom(imagePageState.imageFilter).normalizedGalleryEntities()
        entityOptions = entityDraft
        entitySearchQuery = ""
        activeImageEntityFilter = kind
    }

    fun applyImageEntityFilter(kind: ImageEntityFilterKind, selected: List<StashSelectedEntity>) {
        applyImageFilter(kind.withSelected(imagePageState.imageFilter, selected))
        activeImageEntityFilter = null
    }

    fun persistGalleryToolbarPreferences(updatedPageState: StashGalleryGridPageState) {
        scope.launch { settingsRepository.setGalleryToolbarPreferences(updatedPageState.toolbarPreferences) }
    }

    fun applyGalleryToolbarPageState(updatedPageState: StashGalleryGridPageState) {
        pageState = updatedPageState
        persistGalleryToolbarPreferences(updatedPageState)
    }

    fun applyImageToolbarPageState(updatedPageState: StashGalleryGlobalImageGridPageState) {
        imagePageState = updatedPageState
        scope.launch { settingsRepository.setImageToolbarPreferences(updatedPageState.toolbarPreferences) }
    }

    fun saveCurrentGalleryFilter(name: String, filterState: StashGalleryFilterState, overwriteExisting: Boolean = true) {
        scope.launch {
            val saved = localLibraryRepository.saveGalleryFilter(
                name = name,
                filterState = filterState,
                overwriteExisting = overwriteExisting,
            )
            savedGalleryFilterName = saved.name
            applyGalleryFilter(saved.appliedFilterState())
        }
    }

    fun saveCurrentImageFilter(name: String, filterState: StashImageFilterState, overwriteExisting: Boolean = true) {
        scope.launch {
            val saved = localLibraryRepository.saveImageFilter(
                name = name,
                filterState = filterState,
                overwriteExisting = overwriteExisting,
            )
            savedImageFilterName = saved.name
            applyImageFilter(saved.appliedFilterState())
        }
    }

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && pageState.isLoading) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        val activeQuery = pageState.query
        val activePageSize = pageState.pageSize
        val activeSortOption = pageState.sortOption
        val activeSort = pageState.serverSort
        val activeDirection = pageState.sortDirection
        val activeRandomSeed = pageState.randomSeed
        val activeGalleryFilter = pageState.galleryFilter
        pageState = if (reset) {
            pageState.copy(
                galleries = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            ).loading()
        } else {
            pageState.loading()
        }
        scope.launch {
            runCatching {
                StashGraphQlClient(activeProfile).findGalleryCardsPage(
                    perPage = activePageSize,
                    page = page,
                    query = activeQuery.ifBlank { null },
                    sort = activeSort,
                    direction = activeDirection,
                    galleryFilter = activeGalleryFilter,
                )
            }.onSuccess { result ->
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.query != activeQuery ||
                    pageState.pageSize != activePageSize ||
                    pageState.sortOption != activeSortOption ||
                    pageState.sortDirection != activeDirection ||
                    pageState.randomSeed != activeRandomSeed ||
                    pageState.galleryFilter != activeGalleryFilter
                ) {
                    return@onSuccess
                }
                pageState = if (page == 1) {
                    pageState.withFirstPage(result.galleries, result.totalCount, activePageSize)
                } else {
                    pageState.withNextPage(result.galleries, result.totalCount, activePageSize)
                }
            }.onFailure { throwable ->
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.query != activeQuery ||
                    pageState.pageSize != activePageSize ||
                    pageState.sortOption != activeSortOption ||
                    pageState.sortDirection != activeDirection ||
                    pageState.randomSeed != activeRandomSeed ||
                    pageState.galleryFilter != activeGalleryFilter
                ) {
                    return@onFailure
                }
                pageState = pageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_load_failed_message)),
                )
            }
        }
    }

    fun loadGlobalImagesPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && imagePageState.isLoading) return
        val requestId = imageRequestSerial + 1L
        imageRequestSerial = requestId
        val activeQuery = imagePageState.query
        val activePageSize = imagePageState.pageSize
        val activeSortOption = imagePageState.sortOption
        val activeSort = imagePageState.serverSort
        val activeDirection = imagePageState.serverDirection
        val activeSortDirection = imagePageState.sortDirection
        val activeImageFilter = imagePageState.imageFilter
        val activeImageFilterIdentity = activeImageFilter.identityKey
        val activeRandomSeed = imagePageState.randomSeed
        imagePageState = if (reset) {
            imagePageState.copy(
                images = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            ).loading()
        } else {
            imagePageState.loading()
        }
        val source = routeState.photoSource?.takeUnless { reset } ?: GalleryPhotoSource(activePageSize) { number ->
            StashGraphQlClient(activeProfile).findImagesPage(
                perPage = activePageSize,
                page = number,
                query = activeQuery.ifBlank { null },
                sort = activeSort,
                direction = activeDirection,
                imageFilter = activeImageFilter,
            )
        }.also { routeState.photoSource = it }
        scope.launch {
            runCatching {
                source.load(page)
            }.onSuccess { result ->
                if (
                    imageRequestSerial != requestId ||
                    profile != activeProfile ||
                    imagePageState.query != activeQuery ||
                    imagePageState.pageSize != activePageSize ||
                    imagePageState.sortOption != activeSortOption ||
                    imagePageState.sortDirection != activeSortDirection ||
                    imagePageState.serverSort != activeSort ||
                    imagePageState.serverDirection != activeDirection ||
                    imagePageState.imageFilter.identityKey != activeImageFilterIdentity ||
                    imagePageState.randomSeed != activeRandomSeed
                ) {
                    return@onSuccess
                }
                imagePageState = imagePageState.withWindow(result)
            }.onFailure { throwable ->
                if (
                    imageRequestSerial != requestId ||
                    profile != activeProfile ||
                    imagePageState.query != activeQuery ||
                    imagePageState.pageSize != activePageSize ||
                    imagePageState.sortOption != activeSortOption ||
                    imagePageState.sortDirection != activeSortDirection ||
                    imagePageState.serverSort != activeSort ||
                    imagePageState.serverDirection != activeDirection ||
                    imagePageState.imageFilter.identityKey != activeImageFilterIdentity ||
                    imagePageState.randomSeed != activeRandomSeed
                ) {
                    return@onFailure
                }
                imagePageState = imagePageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_global_images_load_failed_message)),
                )
            }
        }
    }

    val imageWindow = routeState.photoSource?.window
    LaunchedEffect(imageWindow) {
        if (browseMode == StashGalleryBrowseMode.Images && imageWindow != null &&
            !imagePageState.isLoading && imagePageState.totalCount != null
        ) {
            imagePageState = imagePageState.withWindow(imageWindow)
        }
    }

    fun search(text: String) {
        val query = normalizeStashDiscoveryQuery(text)
        if (browseMode == StashGalleryBrowseMode.Images) {
            if (query != imagePageState.query) {
                imageRequestSerial += 1L
                imagePageState = imagePageState.withQuery(query)
            }
        } else if (query != pageState.query) {
            requestSerial += 1L
            gallerySelectionState = gallerySelectionState.clear()
            pageState = pageState.withQuery(query)
        }
    }

    val searchInput = if (browseMode == StashGalleryBrowseMode.Images) imageInputText else galleryInputText
    LaunchedEffect(browseMode, searchInput) {
        delay(GALLERY_SEARCH_DEBOUNCE_MS)
        search(searchInput)
    }

    LaunchedEffect(visibleGalleryIds) {
        gallerySelectionState = gallerySelectionState.clearIfResultIdentityChanged(
            previousGalleryIds = previousVisibleGalleryIds,
            currentGalleryIds = visibleGalleryIds,
        )
        previousVisibleGalleryIds = visibleGalleryIds
    }

    LaunchedEffect(galleryToolbarPreferences) {
        val preferences = galleryToolbarPreferences ?: return@LaunchedEffect
        if (!galleryToolbarPreferencesRestored) {
            pageState = pageState.withToolbarPreferences(preferences)
            galleryToolbarPreferencesRestored = true
        }
    }

    LaunchedEffect(imageToolbarPreferences) {
        val preferences = imageToolbarPreferences ?: return@LaunchedEffect
        if (!imageToolbarPreferencesRestored) {
            imagePageState = imagePageState.withToolbarPreferences(preferences)
            imageToolbarPreferencesRestored = true
        }
    }

    LaunchedEffect(persistedGalleryBrowseMode) {
        val restoredMode = persistedGalleryBrowseMode ?: return@LaunchedEffect
        if (!galleryBrowseModeRestored) {
            selectBrowseMode(restoredMode, persistSelection = false)
            galleryBrowseModeRestored = true
        }
    }

    LaunchedEffect(profile, browseMode, galleryBrowseModeRestored, pageState.query, pageState.sortOption, pageState.sortDirection, pageState.randomSeed, pageState.galleryFilter, pageState.pageSize, reloadToken, galleryToolbarPreferencesRestored) {
        if (profile == null) {
            pageState = pageState.copy(
                galleries = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            )
        } else if (!galleryToolbarPreferencesRestored || !galleryBrowseModeRestored) {
            return@LaunchedEffect
        } else if (browseMode != StashGalleryBrowseMode.Galleries) {
            return@LaunchedEffect
        } else {
            val resetLoadKey = GalleryRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                browseMode = browseMode,
                query = pageState.query,
                sortOption = pageState.sortOption,
                sortDirection = pageState.sortDirection,
                filterIdentity = pageState.galleryFilter,
                randomSeed = pageState.randomSeed,
                pageSize = pageState.pageSize,
                reloadToken = reloadToken,
            )
            if (routeState.lastGalleryResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastGalleryResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    LaunchedEffect(profile, browseMode, galleryBrowseModeRestored, imageToolbarPreferencesRestored, imagePageState.query, imagePageState.sortOption, imagePageState.sortDirection, imagePageState.imageFilter.identityKey, imagePageState.randomSeed, imagePageState.pageSize, imageReloadToken) {
        if (profile == null) {
            imagePageState = imagePageState.copy(
                images = emptyList(),
                nextPage = 1,
                hasMore = true,
                isLoading = false,
                error = null,
                totalCount = null,
            )
        } else if (!galleryBrowseModeRestored || !imageToolbarPreferencesRestored) {
            return@LaunchedEffect
        } else if (browseMode == StashGalleryBrowseMode.Images) {
            val resetLoadKey = GalleryRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                browseMode = browseMode,
                query = imagePageState.query,
                sortOption = imagePageState.sortOption,
                sortDirection = imagePageState.sortDirection,
                filterIdentity = imagePageState.imageFilter.identityKey,
                randomSeed = imagePageState.randomSeed,
                pageSize = imagePageState.pageSize,
                reloadToken = imageReloadToken,
            )
            if (routeState.lastImageResetLoadKey != resetLoadKey || imagePageState.totalCount == null) {
                routeState.lastImageResetLoadKey = resetLoadKey
                loadGlobalImagesPage(page = 1, reset = true)
            }
        }
    }

    LaunchedEffect(profile, activeEntityFilter, entitySearchQuery, retryLookup) {
        val kind = activeEntityFilter ?: return@LaunchedEffect
        val activeProfile = profile ?: return@LaunchedEffect
        val activeQuery = entitySearchQuery
        if (kind == GalleryEntityFilterKind.ParentFolders) {
            entityOptionsLoading = false
            entityOptions = emptyList()
            return@LaunchedEffect
        }
        entityOptionsLoading = true
        runCatching {
            val client = StashGraphQlClient(activeProfile)
            when (kind) {
                GalleryEntityFilterKind.Tags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                GalleryEntityFilterKind.Studios -> client.findStudios(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.Performers -> client.findPerformers(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.Scenes -> client.findSceneEntities(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                GalleryEntityFilterKind.ParentFolders -> emptyList()
            }
        }.onSuccess { options ->
            if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = (entityDraft + options).normalizedGalleryEntities()
            }
        }.onFailure {
            if (it is CancellationException) throw it
            if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
                failedLookup = true
                entityOptions = entityDraft.normalizedGalleryEntities()
            }
        }
        if (profile == activeProfile && activeEntityFilter == kind && entitySearchQuery == activeQuery) {
            entityOptionsLoading = false
        }
    }

    LaunchedEffect(profile, activeImageEntityFilter, entitySearchQuery, retryLookup) {
        val kind = activeImageEntityFilter ?: return@LaunchedEffect
        val activeProfile = profile ?: return@LaunchedEffect
        val activeQuery = entitySearchQuery
        entityOptionsLoading = true
        runCatching {
            val client = StashGraphQlClient(activeProfile)
            when (kind) {
                ImageEntityFilterKind.Tags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                ImageEntityFilterKind.PerformerTags -> client.findTags(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                ).map { tag -> StashSelectedEntity(id = tag.id, name = tag.name) }
                ImageEntityFilterKind.Studios -> client.findStudios(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                ImageEntityFilterKind.Performers -> client.findPerformers(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                )
                ImageEntityFilterKind.Galleries -> client.findGalleryCardsPage(
                    perPage = GALLERY_ENTITY_SELECTOR_PAGE_SIZE,
                    query = activeQuery,
                    sort = "title",
                    direction = StashSortDirection.Asc,
                ).galleries.map { gallery -> StashSelectedEntity(id = gallery.id, name = gallery.title) }
            }
        }.onSuccess { options ->
            if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
                entityOptions = (entityDraft + options).normalizedGalleryEntities()
            }
        }.onFailure {
            if (it is CancellationException) throw it
            if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
                failedLookup = true
                entityOptions = entityDraft.normalizedGalleryEntities()
            }
        }
        if (profile == activeProfile && activeImageEntityFilter == kind && entitySearchQuery == activeQuery) {
            entityOptionsLoading = false
        }
    }

    fun openEntityFilter(kind: GalleryEntityFilterKind) {
        activeImageEntityFilter = null
        entityDraft = kind.selectedFrom(pageState.galleryFilter).normalizedGalleryEntities()
        entityOptions = entityDraft
        entitySearchQuery = ""
        activeEntityFilter = kind
    }

    fun applyEntityFilter(kind: GalleryEntityFilterKind, selected: List<StashSelectedEntity>) {
        applyGalleryFilter(kind.withSelected(pageState.galleryFilter, selected))
        activeEntityFilter = null
    }

    GalleryContent(
        isFoldLikeLayout = isFoldLikeLayout,
        browseMode = browseMode,
        onSelectBrowseMode = { mode -> selectBrowseMode(mode) },
        inputText = searchInput,
        recentSearches = recentSearchTerms.map { it.query },
        onSubmitSearch = { text ->
            if (browseMode == StashGalleryBrowseMode.Images) imageInputText = text else galleryInputText = text
            search(text)
            if (text.isNotBlank() && profile != null) scope.launch {
                try {
                    localLibraryRepository.recordSearchTerm(text)
                } catch (_: IOException) {
                    // Search remains available even if the recent terms cannot be saved.
                }
            }
        },
        onInputTextChange = { text ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageInputText = text
            } else {
                galleryInputText = text
            }
        },
        onClearInput = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageInputText = ""
                imageRequestSerial += 1L
                imagePageState = imagePageState.withQuery("")
            } else {
                galleryInputText = ""
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                pageState = pageState.withQuery("")
            }
        },
        pageState = pageState,
        imagePageState = imagePageState,
        gallerySelectionState = gallerySelectionState,
        serverProfile = profile,
        modifier = modifier,
        onRetry = {
            if (pageState.galleries.isEmpty()) {
                reloadToken++
            } else if (!pageState.isLoading) {
                loadPage(pageState.nextPage)
            }
        },
        onRetryImages = {
            if (imagePageState.images.isEmpty()) {
                imageReloadToken++
            } else if (!imagePageState.isLoading) {
                loadGlobalImagesPage(imagePageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loadPage(pageState.nextPage)
            }
        },
        onLoadMoreImages = {
            if (!imagePageState.isLoading && imagePageState.hasMore) {
                loadGlobalImagesPage(imagePageState.nextPage)
            }
        },
        onOpenGallery = { gallery ->
            val tapResult = gallerySelectionState.handleCardTap(gallery.id)
            gallerySelectionState = tapResult.state
            if (tapResult.shouldOpenGallery) {
                onOpenGallery(gallery.id)
            }
        },
        onOpenImage = { index ->
            val source = routeState.photoSource
            if (profile != null && source != null && source.window[index] != null) {
                onOpenPhoto(GalleryPhotoSession(source, profile, index) {
                    routeState.photoSource === source && routeState.browseMode == StashGalleryBrowseMode.Images
                })
            }
        },
        onLongPressGallery = { gallery ->
            gallerySelectionState = gallerySelectionState.selectFromLongPress(gallery.id)
        },
        onOpenSettings = onOpenSettings,
        onSelectSort = { sortOption ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.forSort(sortOption))
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.forSort(sortOption))
            }
        },
        onToggleSortDirection = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(
                    imagePageState.withSortDirection(
                        if (imagePageState.sortDirection == StashSortDirection.Desc) {
                            StashSortDirection.Asc
                        } else {
                            StashSortDirection.Desc
                        },
                    ),
                )
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(
                    pageState.withSortDirection(
                        if (pageState.sortDirection == StashSortDirection.Desc) {
                            StashSortDirection.Asc
                        } else {
                            StashSortDirection.Desc
                        },
                    ),
                )
            }
        },
        onRandomAction = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.withRandomSeed())
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.withRandomSeed())
            }
        },
        onSelectPageSize = { pageSize ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageRequestSerial += 1L
                applyImageToolbarPageState(imagePageState.withPageSize(pageSize))
            } else {
                requestSerial += 1L
                gallerySelectionState = gallerySelectionState.clear()
                applyGalleryToolbarPageState(pageState.withPageSize(pageSize))
            }
        },
        onSelectDisplayMode = { displayMode ->
            if (browseMode == StashGalleryBrowseMode.Images) {
                applyImageToolbarPageState(imagePageState.withDisplayMode(displayMode))
            } else {
                applyGalleryToolbarPageState(pageState.withDisplayMode(displayMode))
            }
        },
        onClearSelection = { gallerySelectionState = gallerySelectionState.clear() },
        onSelectVisibleGalleries = {
            gallerySelectionState = gallerySelectionState.selectVisibleGalleries(visibleGalleryIds)
        },
        onInvertVisibleSelection = {
            gallerySelectionState = gallerySelectionState.invertVisibleSelection(visibleGalleryIds)
        },
        onOpenSelectedGallery = {
            gallerySelectionState.selectedOpenRequest(pageState.galleries)?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenFirstVisibleGallery = {
            gallerySelectionState.toolbarOpenFirstRequest(pageState.galleries)?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenRandomVisibleGallery = {
            gallerySelectionState.randomOpenRequest(pageState.galleries, Random.nextInt())?.let { request ->
                openGallerySelectionRequest(request.galleryId, request.nextSelectionState)
            }
        },
        onOpenEntityFilter = ::openEntityFilter,
        onOpenImageEntityFilter = ::openImageEntityFilter,
        onOpenSavedFilters = {
            savedGalleryFilterName = pageState.galleryFilter.quickSavedGalleryFilterName()
            showSavedFilterSheet = true
        },
        onOpenSavedImageFilters = {
            savedImageFilterName = imagePageState.imageFilter.quickSavedImageFilterName()
            showSavedImageFilterSheet = true
        },
        onClearFilterCategory = { category ->
            applyGalleryFilter(clearStashGalleryFilterCategory(pageState.galleryFilter, category))
        },
        onClearImageFilterCategory = { category ->
            applyImageFilter(clearStashImageFilterCategory(imagePageState.imageFilter, category))
        },
        onOpenLinkedGallery = onOpenGallery,
    )

    activeEntityFilter?.let { kind ->
        StashEntityFilterSheet(
            title = kind.title(),
            searchLabel = kind.searchLabel(),
            selectedEntities = entityDraft,
            availableEntities = entityOptions,
            searchQuery = entitySearchQuery,
            isLoading = entityOptionsLoading,
            onSearchQueryChange = { entitySearchQuery = it },
            onToggleEntity = { entity -> entityDraft = entityDraft.toggleGalleryEntity(entity) },
            onReset = { entityDraft = emptyList() },
            onApply = { applyEntityFilter(kind, entityDraft) },
            onDismiss = { activeEntityFilter = null },
            allowTypedOption = kind == GalleryEntityFilterKind.ParentFolders,
        )
    }

    activeImageEntityFilter?.let { kind ->
        StashEntityFilterSheet(
            title = kind.title(),
            searchLabel = kind.searchLabel(),
            selectedEntities = entityDraft,
            availableEntities = entityOptions,
            searchQuery = entitySearchQuery,
            isLoading = entityOptionsLoading,
            onSearchQueryChange = { entitySearchQuery = it },
            onToggleEntity = { entity -> entityDraft = entityDraft.toggleGalleryEntity(entity) },
            onReset = { entityDraft = emptyList() },
            onApply = { applyImageEntityFilter(kind, entityDraft) },
            onDismiss = { activeImageEntityFilter = null },
            allowTypedOption = false,
        )
    }

    if (failedLookup) {
        AlertDialog(
            onDismissRequest = { failedLookup = false },
            title = { Text(stringResource(R.string.gallery_v5_filter_error)) },
            confirmButton = {
                TextButton(onClick = { failedLookup = false; retryLookup++ }) {
                    Text(stringResource(R.string.gallery_v5_retry))
                }
            },
            dismissButton = {
                TextButton(onClick = { failedLookup = false }) {
                    Text(stringResource(R.string.gallery_photo_viewer_close_action))
                }
            },
        )
    }

    if (showSavedFilterSheet) {
        StashGallerySavedFilterSheet(
            savedFilters = savedGalleryFilters,
            recentFilters = recentGalleryFilters,
            currentFilter = pageState.galleryFilter,
            savedFilterName = savedGalleryFilterName,
            onSavedFilterNameChange = { savedGalleryFilterName = it },
            onApplyRecentFilter = { filter -> applyGalleryFilter(filter) },
            onApplySavedFilter = ::applySavedGalleryFilter,
            onSaveCurrentFilter = { name, filter -> saveCurrentGalleryFilter(name, filter, overwriteExisting = true) },
            onQuickSaveCurrentFilter = { name, filter -> saveCurrentGalleryFilter(name, filter, overwriteExisting = false) },
            onDeleteSavedFilter = { savedFilter -> scope.launch { localLibraryRepository.deleteSavedGalleryFilter(savedFilter.id) } },
            onDismiss = { showSavedFilterSheet = false },
        )
    }

    if (showSavedImageFilterSheet) {
        StashImageSavedFilterSheet(
            savedFilters = savedImageFilters,
            recentFilters = recentImageFilters,
            currentFilter = imagePageState.imageFilter,
            savedFilterName = savedImageFilterName,
            onSavedFilterNameChange = { savedImageFilterName = it },
            onApplyRecentFilter = { filter -> applyImageFilter(filter) },
            onApplySavedFilter = ::applySavedImageFilter,
            onSaveCurrentFilter = { name, filter -> saveCurrentImageFilter(name, filter, overwriteExisting = true) },
            onQuickSaveCurrentFilter = { name, filter -> saveCurrentImageFilter(name, filter, overwriteExisting = false) },
            onDeleteSavedFilter = { savedFilter -> scope.launch { localLibraryRepository.deleteSavedImageFilter(savedFilter.id) } },
            onDismiss = { showSavedImageFilterSheet = false },
        )
    }
}

@Composable
fun GalleryDetailRoute(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    onNavigateBack: () -> Unit,
    onOpenPhoto: (GalleryPhotoSession) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = LocalStashSession.current.active
    val routeState: GalleryDetailRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    LaunchedEffect(galleryId) {
        routeState.ensureGallery(galleryId)
    }
    val scope = rememberCoroutineScope()
    var reloadToken by routeState::reloadToken
    var requestSerial by routeState::requestSerial
    var pageState by routeState::pageState
    val detailGridFirstVisibleItemIndex = routeState.detailGridFirstVisibleItemIndex
    val detailGridFirstVisibleItemScrollOffset = routeState.detailGridFirstVisibleItemScrollOffset

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && pageState.isLoading) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        val activePageSize = pageState.pageSize
        pageState = if (reset) {
            StashGalleryImageGridPageState.initial(galleryId)
                .copy(
                    pageSize = activePageSize,
                    gallery = pageState.gallery,
                    galleryDetail = pageState.galleryDetail,
                )
                .loading()
        } else {
            pageState.loading()
        }
        val source = routeState.photoSource?.takeUnless { reset } ?: GalleryPhotoSource(activePageSize) { number ->
            StashGraphQlClient(activeProfile).findGalleryImagesPage(
                galleryId = galleryId,
                perPage = activePageSize,
                page = number,
                sort = "title",
                direction = StashSortDirection.Asc,
            )
        }.also { routeState.photoSource = it }
        scope.launch {
            runCatching {
                val detail = if (page == 1) StashGraphQlClient(activeProfile).findGalleryDetail(galleryId) else pageState.galleryDetail
                detail to source.load(page)
            }.onSuccess { (detail, result) ->
                if (requestSerial != requestId || profile != activeProfile) {
                    return@onSuccess
                }
                pageState = pageState.withGalleryDetail(detail).withWindow(result)
            }.onFailure { throwable ->
                if (requestSerial != requestId || profile != activeProfile) {
                    return@onFailure
                }
                pageState = pageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_detail_load_failed_message)),
                )
            }
        }
    }

    LaunchedEffect(galleryId, profile, reloadToken) {
        if (profile == null) {
            routeState.lastDetailResetLoadKey = null
            pageState = StashGalleryImageGridPageState.initial(galleryId)
                .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
        } else {
            val resetLoadKey = GalleryDetailRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                galleryId = galleryId,
                pageSize = pageState.pageSize,
                reloadToken = reloadToken,
            )
            if (routeState.lastDetailResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastDetailResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    val detailWindow = routeState.photoSource?.window
    LaunchedEffect(detailWindow) {
        if (detailWindow != null && !pageState.isLoading && pageState.totalCount != null) {
            pageState = pageState.withWindow(detailWindow)
        }
    }

    GalleryDetailContent(
        galleryId = galleryId,
        isFoldLikeLayout = isFoldLikeLayout,
        pageState = pageState,
        serverProfile = profile,
        initialGridFirstVisibleItemIndex = detailGridFirstVisibleItemIndex,
        initialGridFirstVisibleItemScrollOffset = detailGridFirstVisibleItemScrollOffset,
        modifier = modifier,
        onGridScrollPositionChange = { index, offset -> routeState.updateDetailGridScroll(index, offset) },
        onNavigateBack = onNavigateBack,
        onRetry = {
            if (pageState.images.isEmpty()) {
                reloadToken++
            } else if (!pageState.isLoading) {
                loadPage(pageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loadPage(pageState.nextPage)
            }
        },
        onOpenPhoto = { index ->
            val source = routeState.photoSource
            if (source != null && profile != null && index in 0 until source.window.total) {
                onOpenPhoto(GalleryPhotoSession(source, profile, index, galleryId) {
                    routeState.photoSource === source
                })
            }
        },
        onOpenScene = onOpenScene,
        onOpenGallery = onOpenGallery,
        onOpenSettings = onOpenSettings,
    )
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun GalleryPhotoViewerOverlay(
    session: GalleryPhotoSession,
    serverProfile: StashServerProfile?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenLinkedGallery: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val persistedGalleryPhotoDisplayMode by settingsRepository.galleryPhotoDisplayMode.collectAsState(initial = null)
    if (serverProfile == null || serverProfile != session.profile || !session.isCurrent()) {
        LaunchedEffect(session) { onDismiss() }
        return
    }
    val window = session.source.window
    val pagerState = rememberPagerState(initialPage = session.initialIndex) { window.total }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val resumed = lifecycleState == Lifecycle.State.RESUMED
    val dragging by pagerState.interactionSource.collectIsDraggedAsState()
    val (interval, setInterval) = galleryPreference("slideshow_seconds", 3, slideIntervals)
    var linkedAlbumsOpen by remember { mutableStateOf(false) }
    var failedPage by remember { mutableStateOf<Int?>(null) }
    var refreshingImageId by remember { mutableStateOf<String?>(null) }
    val decoded = remember(session) { mutableStateMapOf<String, Boolean>() }
    val retries = remember(session) { mutableStateMapOf<String, Int>() }
    var lastPhoto by remember { mutableStateOf<GalleryImageModel?>(null) }
    val scope = rememberCoroutineScope()
    val client = remember(serverProfile) { StashGraphQlClient(serverProfile) }
    var chromeVisible by remember { mutableStateOf(true) }
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var appreciationModeEnabled by remember { mutableStateOf(false) }
    var tapNavigationEnabled by remember { mutableStateOf(true) }
    var bottomToolsExpanded by rememberSaveable { mutableStateOf(false) }
    var slideshowPlaying by remember { mutableStateOf(false) }
    var photoDisplayMode by remember { mutableStateOf(GalleryPhotoDisplayMode.FitToScreen) }
    var photoDisplayModeRestored by remember { mutableStateOf(false) }
    var boundaryFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var transientHudVisible by remember { mutableStateOf(false) }
    var suppressNextPageChangeHud by remember { mutableStateOf(false) }
    var chromeIdleGeneration by remember { mutableLongStateOf(0L) }
    var ratingStates by remember(session) { mutableStateOf<Map<String, PlayerRatingState>>(emptyMap()) }
    var pendingCounter by remember { mutableStateOf<Pair<String, Int>?>(null) }
    var viewerViewportSize by remember { mutableStateOf(IntSize.Zero) }
    val zoomStates = remember(session) { mutableStateMapOf<String, GalleryPhotoZoomState>() }
    val activeImageId = window[pagerState.currentPage]?.id
    val activeZoomState = activeImageId?.let { zoomStates[it] } ?: GalleryPhotoZoomState()
    val pagerSwipeEnabled = galleryPhotoViewerPagerSwipeEnabled(activeZoomState)
    val policy = window.pagePolicy(pagerState.currentPage, chromeVisible)
    val activeImage = policy.image
    val activeLinks = remember(activeImage) {
        activeImage?.linkedGalleries.orEmpty().filter { it.id.isNotBlank() }.distinctBy { it.id }
    }
    val neededPage = window.requestAt(policy.currentIndex)
    val pageError = failedPage != null && neededPage == failedPage
    val imageError = activeImage != null && (activeImage.bestViewerImageUrl.isNullOrBlank() || decoded[activeImage.id] == false)
    val imageReady = activeImage != null && decoded[activeImage.id] == true
    val refreshing = activeImage != null && activeImage.id == refreshingImageId
    val activeRatingState = activeImage?.let { image -> ratingStates[image.id] ?: PlayerRatingState(image.rating100) }
    val activeOCounter = pendingCounter?.takeIf { it.first == activeImageId }?.second ?: activeImage?.oCounter ?: 0
    val photoContentScale = when (photoDisplayMode.toContentScalePolicy()) {
        ContentScalePolicy.Fit -> ContentScale.Fit
        ContentScalePolicy.None -> ContentScale.None
    }
    val appreciationState = GalleryAppreciationModeState(
        enabled = appreciationModeEnabled,
        tapNavigationEnabled = tapNavigationEnabled,
        chromeVisible = chromeVisible,
        modalOpen = detailsDialogOpen || linkedAlbumsOpen || bottomToolsExpanded || pageError || imageError,
    )
    val viewerChromePolicy = galleryPhotoViewerChromePolicy(appreciationState)
    val firstImageFeedback = stringResource(R.string.gallery_photo_viewer_first_image_feedback)
    val lastImageFeedback = stringResource(R.string.gallery_photo_viewer_last_image_feedback)

    LaunchedEffect(persistedGalleryPhotoDisplayMode) {
        val restoredMode = persistedGalleryPhotoDisplayMode ?: return@LaunchedEffect
        if (!photoDisplayModeRestored) {
            photoDisplayMode = restoredMode
            photoDisplayModeRestored = true
        }
    }

    fun refreshChrome(show: Boolean = true) {
        chromeVisible = show
        chromeIdleGeneration += 1L
    }

    fun showTransientHud() {
        transientHudVisible = true
        chromeIdleGeneration += 1L
    }

    fun updateViewerImage(imageId: String, transform: (GalleryImageModel) -> GalleryImageModel) {
        session.source.update(imageId, transform)
    }

    fun openLinkedGallery(id: String) {
        slideshowPlaying = false
        linkedAlbumsOpen = false
        if (id == session.galleryId) onDismiss() else onOpenLinkedGallery(id)
    }

    LaunchedEffect(session, neededPage, failedPage, resumed) {
        if (!resumed || neededPage == null || failedPage == neededPage) return@LaunchedEffect
        try {
            session.source.load(neededPage)
            failedPage = null
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            failedPage = neededPage
        }
    }

    LaunchedEffect(pageError, imageError, resumed, dragging) {
        if (pageError || imageError || !resumed || dragging) slideshowPlaying = false
        if (pageError || imageError) {
            bottomToolsExpanded = false
            refreshChrome()
        }
    }

    LaunchedEffect(imageReady, activeImage, pagerState.settledPage) {
        if (imageReady && pagerState.settledPage == policy.currentIndex) lastPhoto = activeImage
    }

    fun pauseSlideshowForManualNavigation() {
        val action = resolveGalleryPhotoSlideshowAction(
            playing = slideshowPlaying,
            currentIndex = policy.currentIndex,
            totalCount = policy.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.ManualNavigation,
        )
        if (action is GalleryPhotoSlideshowAction.PauseForManualNavigation) {
            slideshowPlaying = false
        }
    }

    fun selectImageRatingStep(ratingStep: Int) {
        val image = activeImage ?: return
        val currentState = activeRatingState ?: PlayerRatingState(image.rating100)
        if (image.id.isBlank() || currentState.isUpdating || ratingStep == currentState.ratingStep) return
        val optimistic = currentState.optimisticallySelectRatingStep(ratingStep)
        ratingStates = ratingStates + (image.id to optimistic)
        refreshChrome()
        scope.launch {
            val result = try {
                if (client.updateImageRating(image.id, optimistic.rating100)) {
                    updateViewerImage(image.id) { it.copy(rating100 = optimistic.rating100) }
                    optimistic.completeUpdate()
                } else {
                    optimistic.failUpdate(stashString(R.string.gallery_photo_viewer_rating_save_failed))
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                optimistic.failUpdate(stashString(R.string.gallery_photo_viewer_rating_save_failed))
            }
            ratingStates = ratingStates + (image.id to result)
        }
    }

    fun mutateImageOCounter(action: GalleryImageOCounterAction) {
        val image = activeImage ?: return
        if (!shouldStartGalleryImageMutation(inFlight = pendingCounter != null, imageId = image.id)) return
        pendingCounter = image.id to optimisticGalleryImageOCounter(image.oCounter, action)
        refreshChrome()
        scope.launch {
            try {
                val count = when (action) {
                    GalleryImageOCounterAction.Increment -> client.incrementImageO(image.id)
                    GalleryImageOCounterAction.Decrement -> client.decrementImageO(image.id)
                    GalleryImageOCounterAction.Reset -> client.resetImageO(image.id)
                }
                updateViewerImage(image.id) { it.copy(oCounter = count) }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                boundaryFeedbackMessage = stashString(R.string.gallery_v5_counter_error)
            } finally {
                pendingCounter = null
            }
        }
    }

    fun navigateToPhotoIndex(targetIndex: Int) {
        if (targetIndex !in 0 until window.total) return
        pauseSlideshowForManualNavigation()
        boundaryFeedbackMessage = null
        refreshChrome(show = true)
        showTransientHud()
        bottomToolsExpanded = false
        zoomStates.clear()
        scope.launch {
            if (kotlin.math.abs(targetIndex - pagerState.currentPage) <= 1) {
                pagerState.animateScrollToPage(targetIndex)
            } else {
                pagerState.scrollToPage(targetIndex)
            }
        }
    }

    LaunchedEffect(
        appreciationModeEnabled,
        chromeVisible,
        activeZoomState,
        boundaryFeedbackMessage,
        appreciationState.modalOpen,
        chromeIdleGeneration,
    ) {
        val canAutoHide = shouldAutoHideGalleryPhotoChrome(
            state = appreciationState,
            zoomState = activeZoomState,
            idleElapsedMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            autoHideDelayMs = GALLERY_PHOTO_CHROME_AUTO_HIDE_MS,
            boundaryFeedbackVisible = boundaryFeedbackMessage != null,
        )
        if (canAutoHide) {
            delay(GALLERY_PHOTO_CHROME_AUTO_HIDE_MS)
            chromeVisible = false
            transientHudVisible = false
        }
    }

    LaunchedEffect(boundaryFeedbackMessage) {
        if (boundaryFeedbackMessage != null) {
            delay(GALLERY_PHOTO_BOUNDARY_FEEDBACK_MS)
            boundaryFeedbackMessage = null
            chromeIdleGeneration += 1L
        }
    }

    LaunchedEffect(transientHudVisible, policy.indexLabel) {
        if (transientHudVisible) {
            delay(GALLERY_PHOTO_TRANSIENT_HUD_MS)
            transientHudVisible = false
        }
    }

    LaunchedEffect(chromeVisible, appreciationModeEnabled, detailsDialogOpen) {
        if (!chromeVisible || appreciationModeEnabled || detailsDialogOpen) {
            bottomToolsExpanded = false
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        zoomStates.clear()
        bottomToolsExpanded = false
        boundaryFeedbackMessage = null
        if (shouldShowGalleryPhotoPageChangeHud(appreciationState, suppressNextPageChangeHud)) {
            showTransientHud()
        } else {
            transientHudVisible = false
        }
        suppressNextPageChangeHud = false
    }

    val readyToAdvance = resumed && imageReady && !pageError && !imageError &&
        !pagerState.isScrollInProgress && !appreciationState.modalOpen
    LaunchedEffect(slideshowPlaying, policy.currentIndex, policy.totalCount, interval, readyToAdvance) {
        if (!slideshowPlaying || !readyToAdvance) return@LaunchedEffect
        delay(interval * 1_000L)
        when (val action = resolveGalleryPhotoSlideshowAction(
            playing = slideshowPlaying,
            currentIndex = policy.currentIndex,
            totalCount = policy.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.Timer,
        )) {
            is GalleryPhotoSlideshowAction.AdvanceTo -> {
                suppressNextPageChangeHud = true
                scope.launch { pagerState.animateScrollToPage(action.index) }
            }
            GalleryPhotoSlideshowAction.PauseAtBoundary -> {
                slideshowPlaying = false
                boundaryFeedbackMessage = lastImageFeedback
            }
            else -> Unit
        }
    }

    val ahead = window[policy.currentIndex + 1]?.bestViewerImageUrl
    DisposableEffect(ahead, serverProfile, viewerViewportSize, resumed) {
        val spec = ahead?.takeIf { resumed && viewerViewportSize.width > 0 && viewerViewportSize.height > 0 }
            ?.let { buildStashThumbnailRequestSpec(it, serverProfile) }
        val preload = spec?.let {
            val request = ImageRequest.Builder(context)
                .data(it.url)
                .size(viewerViewportSize.width, viewerViewportSize.height)
                .apply { it.requestHeaders.forEach { (name, value) -> setHeader(name, value) } }
                .build()
            context.imageLoader.enqueue(request)
        }
        onDispose { preload?.dispose() }
    }

    BackHandler {
        if (bottomToolsExpanded) bottomToolsExpanded = false else onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { viewerViewportSize = it }
            .background(Color.Black),
    ) {
        if (window.total == 0) {
            Text(
                text = stringResource(R.string.gallery_photo_viewer_empty_message),
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = pagerSwipeEnabled,
                key = { page -> window[page]?.id ?: page },
            ) { page ->
                val image = window[page]
                if (image == null) {
                    val fallback = rememberStashThumbnailModel(lastPhoto?.bestViewerImageUrl, serverProfile)
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (fallback != null) {
                            AsyncImage(model = fallback, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = photoContentScale)
                        }
                        if (!pageError) {
                            Text(
                                stringResource(R.string.gallery_v5_loading, page + 1),
                                Modifier.background(Color.Black.copy(alpha = 0.76f), RoundedCornerShape(20.dp))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                color = Color.White,
                            )
                        }
                    }
                    return@HorizontalPager
                }
                val viewerModel = rememberStashThumbnailModel(image.bestViewerImageUrl, serverProfile)
                DisposableEffect(image.id) {
                    onDispose { decoded.remove(image.id) }
                }
                var viewportSize by remember(image.id) { mutableStateOf(IntSize.Zero) }
                val zoomState = zoomStates[image.id] ?: GalleryPhotoZoomState()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(image.id, viewportSize) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                do {
                                    val event = awaitPointerEvent()
                                    val pointerCount = event.changes.count { it.pressed }
                                    val currentZoomState = zoomStates[image.id] ?: GalleryPhotoZoomState()
                                    if (galleryPhotoZoomShouldHandleTransform(pointerCount, currentZoomState)) {
                                        val activeChanges = event.changes.filter { it.pressed && it.previousPressed }
                                        val currentCentroid = activeChanges
                                            .map { it.position }
                                            .averageOffset()
                                        val previousCentroid = activeChanges
                                            .map { it.previousPosition }
                                            .averageOffset()
                                        val zoomChange = if (activeChanges.size > 1) {
                                            val currentDistance = activeChanges
                                                .map { (it.position - currentCentroid).getDistance() }
                                                .average()
                                                .toFloat()
                                            val previousDistance = activeChanges
                                                .map { (it.previousPosition - previousCentroid).getDistance() }
                                                .average()
                                                .toFloat()
                                            if (previousDistance > 0f) currentDistance / previousDistance else 1f
                                        } else {
                                            1f
                                        }
                                        val pan = if (activeChanges.isNotEmpty()) {
                                            currentCentroid - previousCentroid
                                        } else {
                                            Offset.Zero
                                        }
                                        val nextZoomState = galleryPhotoZoomTransform(
                                            state = currentZoomState,
                                            zoomChange = zoomChange,
                                            panX = pan.x,
                                            panY = pan.y,
                                            viewportWidth = viewportSize.width.toFloat(),
                                            viewportHeight = viewportSize.height.toFloat(),
                                        )
                                        zoomStates[image.id] = nextZoomState
                                        event.changes.forEach { change ->
                                            if (change.pressed) {
                                                change.consume()
                                            }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .pointerInput(
                            image.id,
                            page,
                            viewportSize,
                            appreciationModeEnabled,
                            tapNavigationEnabled,
                            chromeVisible,
                        ) {
                            detectTapGestures(
                                onTap = { tapOffset ->
                                    val appreciationTapState = GalleryAppreciationModeState(
                                        enabled = appreciationModeEnabled,
                                        tapNavigationEnabled = tapNavigationEnabled,
                                        chromeVisible = chromeVisible,
                                    )
                                    val action = resolveGalleryPhotoTapAction(
                                        state = appreciationTapState,
                                        tapX = tapOffset.x,
                                        viewportWidth = viewportSize.width.toFloat(),
                                        zoomState = zoomStates[image.id] ?: GalleryPhotoZoomState(),
                                        hasPrevious = page > 0,
                                        hasNext = page + 1 < window.total,
                                    )
                                    val revealChrome = shouldRevealGalleryPhotoChromeAfterTap(
                                        state = appreciationTapState,
                                        action = action,
                                    )
                                    when (action) {
                                        GalleryPhotoTapAction.ToggleChrome -> {
                                            boundaryFeedbackMessage = null
                                            refreshChrome(show = !chromeVisible)
                                        }
                                        GalleryPhotoTapAction.PreviousImage -> {
                                            pauseSlideshowForManualNavigation()
                                            boundaryFeedbackMessage = null
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                showTransientHud()
                                            } else {
                                                suppressNextPageChangeHud = true
                                            }
                                            scope.launch {
                                                try {
                                                    pagerState.animateScrollToPage(page - 1)
                                                } finally {
                                                    if (pagerState.currentPage == page) {
                                                        suppressNextPageChangeHud = false
                                                    }
                                                }
                                            }
                                        }
                                        GalleryPhotoTapAction.NextImage -> {
                                            pauseSlideshowForManualNavigation()
                                            boundaryFeedbackMessage = null
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                showTransientHud()
                                            } else {
                                                suppressNextPageChangeHud = true
                                            }
                                            scope.launch {
                                                try {
                                                    pagerState.animateScrollToPage(page + 1)
                                                } finally {
                                                    if (pagerState.currentPage == page) {
                                                        suppressNextPageChangeHud = false
                                                    }
                                                }
                                            }
                                        }
                                        GalleryPhotoTapAction.PreviousBoundaryNoOp -> {
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                boundaryFeedbackMessage = firstImageFeedback
                                                showTransientHud()
                                            } else {
                                                boundaryFeedbackMessage = null
                                            }
                                        }
                                        GalleryPhotoTapAction.NextBoundaryNoOp -> {
                                            if (revealChrome) {
                                                refreshChrome(show = true)
                                                boundaryFeedbackMessage = lastImageFeedback
                                                showTransientHud()
                                            } else {
                                                boundaryFeedbackMessage = null
                                            }
                                        }
                                        GalleryPhotoTapAction.Ignore -> Unit
                                    }
                                },
                                onDoubleTap = {
                                    zoomStates[image.id] = galleryPhotoZoomOnDoubleTap(
                                        zoomStates[image.id] ?: GalleryPhotoZoomState(),
                                    )
                                    boundaryFeedbackMessage = null
                                    refreshChrome(show = true)
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (viewerModel != null) {
                        key(retries[image.id]) {
                            AsyncImage(
                                model = viewerModel,
                                contentDescription = image.title,
                                modifier = Modifier.fillMaxSize().graphicsLayer {
                                    scaleX = zoomState.scale
                                    scaleY = zoomState.scale
                                    translationX = zoomState.offsetX
                                    translationY = zoomState.offsetY
                                },
                                contentScale = photoContentScale,
                                onSuccess = { decoded[image.id] = true },
                                onError = { decoded[image.id] = false },
                            )
                        }
                    }
                }
            }
        }
        if (refreshing) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        } else if (pageError || imageError) {
            GalleryViewerRetry(
                text = stringResource(if (pageError) R.string.gallery_v5_page_error else R.string.gallery_v5_image_error),
                modifier = Modifier.align(Alignment.Center).padding(16.dp),
            ) {
                if (pageError) {
                    failedPage = null
                } else if (activeImage != null) {
                    val id = activeImage.id
                    decoded.remove(id)
                    if (activeImage.bestViewerImageUrl.isNullOrBlank()) {
                        refreshingImageId = id
                        scope.launch {
                            try {
                                session.source.refreshImage(id)
                            } catch (cancel: CancellationException) {
                                throw cancel
                            } catch (_: Exception) {
                                decoded[id] = false
                            } finally {
                                if (refreshingImageId == id) refreshingImageId = null
                            }
                        }
                    } else {
                        retries[id] = (retries[id] ?: 0) + 1
                    }
                }
            }
        }
        val hudMessage = policy.indexLabel.takeIf { transientHudVisible && !policy.chromeVisible && boundaryFeedbackMessage == null }
        if (hudMessage != null) {
            Text(
                text = hudMessage,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = galleryPhotoPageChangeHudBottomPaddingDp().dp)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }

        if (policy.chromeVisible && viewerChromePolicy.showTopChrome) {
            Row(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent)))
                    .statusBarsPadding().padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.gallery_photo_viewer_close_content_description), tint = Color.White)
                }
                Text(
                    text = if (viewerChromePolicy.showPersistentMetadataChrome) activeImage?.title.orEmpty() else "",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (viewerChromePolicy.showAppreciationModeToggleInTopChrome) {
                    IconButton(onClick = {
                        appreciationModeEnabled = true
                        refreshChrome()
                    }) {
                        Icon(Icons.Outlined.Visibility, stringResource(R.string.gallery_photo_viewer_appreciation_mode_content_description), tint = Color.White)
                    }
                }
                IconButton(
                    onClick = {
                        slideshowPlaying = false
                        detailsDialogOpen = true
                        refreshChrome()
                    },
                    enabled = activeImage != null,
                ) {
                    Icon(Icons.Outlined.Info, stringResource(R.string.gallery_photo_viewer_details_content_description), tint = Color.White)
                }
            }
        }

        if (policy.chromeVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val transportState = PlayerOverlayTransportUiState(
                    visible = true,
                    previousContentDescription = stringResource(R.string.gallery_photo_viewer_previous_content_description),
                    playPauseContentDescription = if (slideshowPlaying) {
                        stringResource(R.string.gallery_photo_viewer_slideshow_pause)
                    } else {
                        stringResource(R.string.gallery_photo_viewer_slideshow_play)
                    },
                    nextContentDescription = stringResource(R.string.gallery_photo_viewer_next_content_description),
                    previousEnabled = policy.hasPrevious,
                    playPauseEnabled = policy.totalCount > 1 && !imageError && !pageError && activeImage != null,
                    nextEnabled = policy.hasNext,
                )
                if (!bottomToolsExpanded && !appreciationModeEnabled && policy.totalCount > 1) {
                    GalleryFilmstrip(window, policy.currentIndex, serverProfile, ::navigateToPhotoIndex)
                }
                if (bottomToolsExpanded) {
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 240.dp)
                            .background(Color(0xF122242A), RoundedCornerShape(22.dp))
                            .verticalScroll(rememberScrollState()).padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            StashSecondaryButton(
                                text = stringResource(
                                    if (appreciationModeEnabled) R.string.gallery_photo_viewer_appreciation_mode_on
                                    else R.string.gallery_photo_viewer_appreciation_mode_off,
                                ),
                                onClick = {
                                    appreciationModeEnabled = !appreciationModeEnabled
                                    refreshChrome()
                                },
                                selected = appreciationModeEnabled,
                                contentDescription = stringResource(R.string.gallery_photo_viewer_appreciation_mode_content_description),
                            )
                            StashSecondaryButton(
                                text = stringResource(
                                    if (tapNavigationEnabled) R.string.gallery_photo_viewer_tap_navigation_on
                                    else R.string.gallery_photo_viewer_tap_navigation_off,
                                ),
                                onClick = { tapNavigationEnabled = !tapNavigationEnabled },
                                enabled = appreciationModeEnabled,
                                selected = appreciationModeEnabled && tapNavigationEnabled,
                                contentDescription = stringResource(R.string.gallery_photo_viewer_tap_navigation_content_description),
                            )
                            if (appreciationModeEnabled) {
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Outlined.Close, stringResource(R.string.gallery_photo_viewer_close_content_description), tint = Color.White)
                                }
                            }
                        }
                        GalleryInterval(interval, setInterval)
                        if (viewerChromePolicy.showEditingControls && activeRatingState != null) {
                            PlayerRatingControls(
                                ratingStep = activeRatingState.ratingStep,
                                ratingMessage = activeRatingState.message,
                                ratingUpdating = activeRatingState.isUpdating,
                                onSelectRatingStep = ::selectImageRatingStep,
                            )
                        }
                        if (viewerChromePolicy.showEditingControls) {
                            Row(
                                Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.gallery_image_o_counter_label, activeOCounter),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                                galleryPhotoViewerOCounterToolbarActions().forEach { action ->
                                    StashSecondaryButton(
                                        text = stringResource(R.string.gallery_photo_viewer_o_increment),
                                        onClick = { mutateImageOCounter(action) },
                                        enabled = activeImage != null && pendingCounter == null,
                                        contentDescription = stringResource(R.string.gallery_photo_viewer_o_increment_content_description),
                                    )
                                }
                                if (viewerChromePolicy.showLinkedGalleryShortcut && activeLinks.isNotEmpty()) {
                                    val only = activeLinks.singleOrNull()
                                    StashSecondaryButton(
                                        text = if (only != null) only.title.ifBlank { only.id }
                                        else stringResource(R.string.gallery_v5_choose_album, activeLinks.size),
                                        onClick = {
                                            slideshowPlaying = false
                                            if (only == null) linkedAlbumsOpen = true else openLinkedGallery(only.id)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val update = toggleGalleryPhotoDisplayMode(photoDisplayMode, activeZoomState)
                            photoDisplayMode = update.displayMode
                            scope.launch { settingsRepository.setGalleryPhotoDisplayMode(update.displayMode) }
                            activeImageId?.let { zoomStates[it] = update.zoomState }
                            refreshChrome()
                        },
                    ) {
                        Icon(
                            if (photoDisplayMode == GalleryPhotoDisplayMode.FitToScreen) Icons.Outlined.CropOriginal else Icons.Outlined.FitScreen,
                            stringResource(
                                if (photoDisplayMode == GalleryPhotoDisplayMode.FitToScreen) R.string.gallery_photo_viewer_original_mode
                                else R.string.gallery_photo_viewer_fit_mode,
                            ),
                            tint = Color.White,
                        )
                    }
                    PlayerOverlayTransportControls(
                        state = transportState,
                        isPlaying = slideshowPlaying,
                        onPreviousTransport = { navigateToPhotoIndex(policy.currentIndex - 1) },
                        onPlayPause = {
                            if (!slideshowPlaying && !policy.hasNext) {
                                boundaryFeedbackMessage = lastImageFeedback
                            } else {
                                bottomToolsExpanded = false
                                slideshowPlaying = !slideshowPlaying
                                refreshChrome()
                            }
                        },
                        onNextTransport = { navigateToPhotoIndex(policy.currentIndex + 1) },
                        visualStyles = buildImageViewerTransportButtonVisualStyles(
                            previousEnabled = transportState.previousEnabled,
                            playPauseEnabled = transportState.playPauseEnabled,
                            nextEnabled = transportState.nextEnabled,
                        ),
                        containerAlpha = ImageViewerTransportVisualPolicy.ContainerAlpha,
                        buttonSpacingDp = ImageViewerTransportVisualPolicy.ButtonSpacingDp,
                    )
                    IconButton(
                        onClick = {
                            bottomToolsExpanded = !bottomToolsExpanded
                            refreshChrome(show = true)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.gallery_photo_viewer_more_tools_content_description),
                            tint = Color.White,
                        )
                    }
                }
                Text(
                    if (slideshowPlaying) policy.indexLabel + " · " + stringResource(R.string.gallery_v5_seconds, interval)
                    else policy.indexLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }
        }
        boundaryFeedbackMessage?.let { feedback ->
            Text(
                feedback,
                Modifier.align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (linkedAlbumsOpen) {
            GalleryAlbumPicker(activeLinks, serverProfile, ::openLinkedGallery, onDismiss = { linkedAlbumsOpen = false })
        }
        if (detailsDialogOpen) {
            activeImage?.let { image ->
                GalleryPhotoDetailDialog(
                    image = image,
                    onDismiss = { detailsDialogOpen = false },
                )
            }
        }
    }
}

@Composable
private fun GalleryPhotoDetailDialog(
    image: GalleryImageModel,
    onDismiss: () -> Unit,
) {
    val resources = LocalContext.current.resources
    val labels = GalleryPhotoDetailLabels(
        title = stringResource(R.string.gallery_photo_detail_title_label),
        id = stringResource(R.string.gallery_photo_detail_id_label),
        dimensions = stringResource(R.string.gallery_photo_detail_dimensions_label),
        fileSize = stringResource(R.string.gallery_photo_detail_file_size_label),
        fileName = stringResource(R.string.gallery_photo_detail_file_name_label),
        path = stringResource(R.string.gallery_photo_detail_path_label),
        date = stringResource(R.string.gallery_photo_detail_date_label),
        studio = stringResource(R.string.gallery_photo_detail_studio_label),
        rating = stringResource(R.string.gallery_photo_detail_rating_label),
        oCounter = stringResource(R.string.gallery_photo_detail_o_counter_label),
        organized = stringResource(R.string.gallery_photo_detail_organized_label),
        photographer = stringResource(R.string.gallery_photo_detail_photographer_label),
        performers = stringResource(R.string.gallery_photo_detail_performers_label),
        tags = stringResource(R.string.gallery_photo_detail_tags_label),
        linkedGalleries = stringResource(R.string.gallery_photo_detail_linked_galleries_label),
        details = stringResource(R.string.gallery_photo_detail_details_label),
    )
    val rows = image.galleryPhotoDetailRows(
        labels = labels,
        oCounterLabel = { count -> resources.getString(R.string.gallery_image_o_counter_label, count) },
        organizedLabel = stringResource(R.string.gallery_image_organized_label),
        unorganizedLabel = stringResource(R.string.gallery_image_unorganized_label),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.gallery_photo_viewer_details_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = row.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = row.value,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.gallery_photo_viewer_details_dismiss))
            }
        },
    )
}

@Composable
private fun GalleryContent(
    isFoldLikeLayout: Boolean,
    browseMode: StashGalleryBrowseMode,
    onSelectBrowseMode: (StashGalleryBrowseMode) -> Unit,
    inputText: String,
    recentSearches: List<String>,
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
    val horizontalPadding = if (isFoldLikeLayout) 32.dp else 16.dp
    val gridGap = 6.dp
    val bottomContentPadding = 96.dp
    val layoutPolicy = stashGalleryGridLayoutPolicy(pageState.displayMode, isFoldLikeLayout)
    val (albumColumns, setAlbumColumns) = galleryPreference("albums_${pageState.displayMode.name}", layoutPolicy.columns.coerceIn(2, 4))
    val columns = if (pageState.displayMode == StashGalleryDisplayMode.List) 1 else albumColumns
    val thumbnailHeight = layoutPolicy.thumbnailHeightDp.dp
    val galleries = pageState.galleries
    val images = imagePageState.images
    val imageLayoutPolicy = stashGalleryImageGridLayoutPolicy(imagePageState.displayMode, isFoldLikeLayout)
    val (imageColumns, setImageColumns) = galleryPreference("photos_${imagePageState.displayMode.name}", imageLayoutPolicy.columns.coerceIn(2, 4))
    val headerPolicy = stashGalleryTopLevelHeaderPolicy()
    val galleryGridState = rememberLazyGridState()
    val imageGridState = rememberLazyGridState()
    val isImageMode = browseMode == StashGalleryBrowseMode.Images
    val visibleCount = if (isImageMode) images.size else galleries.size
    val totalCount = if (isImageMode) imagePageState.totalCount else pageState.totalCount
    var searchOpen by rememberSaveable(browseMode) { mutableStateOf(inputText.isNotBlank()) }
    val isSearching = searchOpen || inputText.isNotBlank()
    var selectionLayout by remember { mutableStateOf(false) }
    if (selectionLayout) {
        GallerySheet(stringResource(R.string.gallery_v5_columns), { selectionLayout = false }) {
            StashGridDensity(albumColumns, setAlbumColumns)
        }
    }
    BackHandler(enabled = isSearching && !gallerySelectionState.isActive) {
        searchOpen = false
        if (inputText.isNotBlank()) onClearInput()
    }
    val sort = if (isImageMode) imagePageState.sortOption else pageState.sortOption
    val sorts = if (isImageMode) stashImageSortOptions() else stashGallerySortOptions()
    val direction = if (isImageMode) imagePageState.sortDirection else pageState.sortDirection
    val pageSize = if (isImageMode) imagePageState.pageSize else pageState.pageSize
    val displayMode = if (isImageMode) imagePageState.displayMode else pageState.displayMode
    val displayModes = if (isImageMode) stashGalleryImageDisplayModes() else stashGalleryDisplayModes()

    Column(
        modifier = modifier.fillMaxSize().padding(top = StashSpacing.SectionGap),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StashScreenHeader(
            title = if (headerPolicy.showTitle) stringResource(R.string.gallery_screen_title) else "",
            subtitle = if (headerPolicy.showSubtitle) "" else null,
            modifier = Modifier.padding(horizontal = horizontalPadding),
            trailing = {
                if (gallerySelectionState.isActive && columns > 1) {
                    IconButton(onClick = { selectionLayout = true }) {
                        Icon(Icons.Outlined.GridView, stringResource(R.string.gallery_v5_layout))
                    }
                }
                IconButton(onClick = {
                    when {
                        serverProfile == null -> onOpenSettings()
                        isSearching -> {
                            searchOpen = false
                            if (inputText.isNotBlank()) onClearInput()
                        }
                        else -> searchOpen = true
                    }
                }) {
                    Icon(
                        if (isSearching) Icons.AutoMirrored.Outlined.ArrowBack else Icons.Outlined.Search,
                        stringResource(if (isSearching) R.string.settings_back_button else R.string.gallery_v5_search),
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
        if (isSearching && serverProfile != null) {
            val suggestions = remember(inputText, recentSearches, galleries, images, browseMode) {
                gallerySuggestions(
                    inputText,
                    recentSearches,
                    if (isImageMode) emptyList() else galleries,
                    if (isImageMode) images else emptyList(),
                )
            }
            key(browseMode) {
                StashDiscoverySearchInput(
                    value = inputText,
                    enabled = true,
                    onValueChange = onInputTextChange,
                    onSubmit = onSubmitSearch,
                    onClear = onClearInput,
                    suggestions = suggestions.map { (text, type) -> text to stringResource(type) },
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
            }
        }

        if (!isImageMode && gallerySelectionState.selectedCount > 0) {
            StashGalleryToolbar(
                horizontalPadding = horizontalPadding,
                isConfigured = serverProfile != null,
                sortOption = sort,
                sortOptions = sorts,
                sortDirection = direction,
                pageSize = pageSize,
                pageSizeOptions = defaultStashDiscoveryPageSizeOptions(),
                displayMode = displayMode,
                displayModeOptions = displayModes,
                visibleCount = visibleCount,
                selectionCount = gallerySelectionState.selectedCount,
                onClearSelection = onClearSelection,
                onSelectAll = onSelectVisibleGalleries,
                onInvertSelection = onInvertVisibleSelection,
                onOpenSelection = onOpenSelectedGallery,
                onOpenRandomSelection = onOpenRandomVisibleGallery,
                onSelectSort = onSelectSort,
                onToggleSortDirection = onToggleSortDirection,
                onRandomAction = onRandomAction,
                onSelectPageSize = onSelectPageSize,
                onSelectDisplayMode = onSelectDisplayMode,
            )
        } else if (serverProfile != null) {
            key(browseMode) {
                GalleryOptionsBar(
                    count = stringResource(
                        if (isImageMode) R.string.gallery_global_images_result_count_label else R.string.gallery_result_count_label,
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
            if (chips.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = horizontalPadding),
                    horizontalArrangement = Arrangement.spacedBy(StashSpacing.ChipGap),
                ) {
                    chips.forEach { (label, remove) ->
                        StashSecondaryButton(text = label, selected = true, onClick = remove)
                    }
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
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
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
                    verticalArrangement = Arrangement.spacedBy(gridGap),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                ) {
                    itemsIndexed(images, key = { _, image -> image.id }) { index, image ->
                        GalleryPhotoCard(
                            image = image,
                            serverProfile = serverProfile,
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
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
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
                    verticalArrangement = Arrangement.spacedBy(gridGap),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                ) {
                    items(galleries, key = { it.id }) { gallery ->
                        GalleryCard(
                            gallery = gallery,
                            serverProfile = serverProfile,
                            thumbnailHeight = thumbnailHeight,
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
private fun GalleryDetailContent(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    pageState: StashGalleryImageGridPageState,
    serverProfile: StashServerProfile?,
    initialGridFirstVisibleItemIndex: Int,
    initialGridFirstVisibleItemScrollOffset: Int,
    onGridScrollPositionChange: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = if (isFoldLikeLayout) 32.dp else 16.dp
    val gridGap = 6.dp
    val bottomContentPadding = 96.dp
    val (columns, setColumns) = galleryPreference("detail", stashGalleryImageGridColumnCount(isFoldLikeLayout).coerceIn(2, 4))
    var layoutOpen by remember(galleryId) { mutableStateOf(false) }
    if (layoutOpen) {
        GallerySheet(stringResource(R.string.gallery_v5_columns), { layoutOpen = false }) {
            StashGridDensity(columns, setColumns)
        }
    }
    val images = pageState.images
    val title = pageState.gallery?.title ?: stringResource(R.string.gallery_detail_title_fallback, galleryId)

    key(galleryId) {
        val galleryDetailGridState = rememberLazyGridState(
            initialFirstVisibleItemIndex = initialGridFirstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset = initialGridFirstVisibleItemScrollOffset,
        )
        LaunchedEffect(galleryDetailGridState) {
            snapshotFlow {
                galleryDetailGridState.firstVisibleItemIndex to galleryDetailGridState.firstVisibleItemScrollOffset
            }
                .distinctUntilChanged()
                .collect { (index, offset) -> onGridScrollPositionChange(index, offset) }
        }

        Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = StashSpacing.SectionGap),
        verticalArrangement = Arrangement.spacedBy(StashSpacing.CardGap),
    ) {
        StashScreenHeader(
            title = title,
            modifier = Modifier.padding(horizontal = horizontalPadding),
            trailing = {
                Row {
                    IconButton(onClick = { layoutOpen = true }) {
                        Icon(Icons.Outlined.GridView, stringResource(R.string.gallery_v5_layout))
                    }
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.settings_back_button))
                    }
                }
            },
        )

        if (images.isNotEmpty() || pageState.totalCount != null) {
            Text(
                text = stringResource(
                    R.string.gallery_detail_result_count_label,
                    images.size,
                    pageState.totalCount ?: images.size,
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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

            pageState.isLoading && images.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            pageState.error != null && images.isEmpty() -> StashErrorState(
                state = StashErrorStateModel(
                    title = stringResource(R.string.gallery_detail_load_failed_title),
                    message = pageState.error,
                    secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                ),
                modifier = Modifier.padding(horizontal = horizontalPadding),
                onRetry = onRetry,
                onSecondaryAction = onOpenSettings,
            )

            else -> Box(Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    state = galleryDetailGridState,
                    modifier = Modifier.fillMaxSize().stashGridPinch(columns, setColumns, galleryDetailGridState),
                    contentPadding = PaddingValues(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = bottomContentPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(gridGap),
                    horizontalArrangement = Arrangement.spacedBy(gridGap),
                ) {
                    pageState.galleryDetail?.let { detail ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            GalleryDetailReadOnlyPanels(
                                detail = detail,
                                serverProfile = serverProfile,
                                imageCount = pageState.totalCount ?: images.size,
                                onOpenScene = onOpenScene,
                                onOpenChapter = onOpenPhoto,
                            )
                        }
                    }
                    if (images.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            StashEmptyState(
                                state = StashEmptyStateModel(
                                    title = stringResource(R.string.gallery_detail_no_results_title),
                                    message = stringResource(R.string.gallery_detail_no_results_message),
                                ),
                            )
                        }
                    }
                    itemsIndexed(images, key = { _, image -> image.id }) { index, image ->
                        GalleryPhotoCard(
                            image = image,
                            serverProfile = serverProfile,
                            showCaption = columns == 2,
                            onOpenLinkedGallery = onOpenGallery,
                            onClick = { onOpenPhoto(index) },
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GalleryImageFooter(
                            pageState = pageState,
                            onRetry = onRetry,
                            onLoadMore = onLoadMore,
                        )
                    }
                }
                StashFastScrollRail(
                    state = galleryDetailGridState,
                    itemCount = images.size,
                    label = { index -> images[index].let { listOfNotNull(it.date, it.title).joinToString(" · ") } },
                    firstItemIndex = if (pageState.galleryDetail != null) 1 else 0,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GalleryDetailReadOnlyPanels(
    detail: StashGalleryDetailModel,
    serverProfile: StashServerProfile,
    imageCount: Int,
    onOpenScene: (String) -> Unit,
    onOpenChapter: (Int) -> Unit,
) {
    var infoOpen by remember { mutableStateOf(false) }
    var filesOpen by remember { mutableStateOf(false) }
    val gallery = detail.gallery
    val separator = stringResource(R.string.gallery_metadata_separator)
    val summary = listOfNotNull(gallery.studio, gallery.date, gallery.galleryRatingLabel()?.let {
        stringResource(R.string.gallery_rating_label, it)
    }) + gallery.galleryRelationshipChipLabels(maxPerGroup = 3)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StashMediaCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Row(
                    Modifier.fillMaxWidth().clickable { infoOpen = true }.padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = rememberStashThumbnailModel(gallery.bestThumbnailUrl, serverProfile),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp).stashThumbnailClip().background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.gallery_detail_metadata_title), style = MaterialTheme.typography.titleSmall)
                        if (summary.isNotEmpty()) {
                            Text(
                                summary.joinToString(separator), style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(Icons.Outlined.Info, contentDescription = null)
                }
                if (detail.files.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().clickable { filesOpen = true }.heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(stringResource(R.string.gallery_detail_files_title), Modifier.weight(1f))
                        Text(detail.files.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                detail.linkedScenes.forEach { scene ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenScene(scene.id) }.heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.PlayCircle,
                            stringResource(R.string.gallery_detail_linked_scenes_title),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(scene.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (detail.chapters.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                detail.chapters.forEach { chapter ->
                    val target = chapter.targetImageIndex(imageCount)
                    StashSecondaryButton(
                        text = stringResource(R.string.gallery_detail_chapter_row, chapter.title, chapter.imageIndex + 1),
                        enabled = target != null,
                        onClick = { target?.let(onOpenChapter) },
                    )
                }
            }
        }
    }
    if (infoOpen) {
        GallerySheet(gallery.title, { infoOpen = false }) { GalleryDetailInfoPanel(detail) }
    }
    if (filesOpen) {
        GallerySheet(stringResource(R.string.gallery_detail_files_title), { filesOpen = false }) {
            detail.files.forEach { GalleryFileInfoRow(it) }
        }
    }
}

@Composable
private fun GalleryDetailInfoPanel(detail: StashGalleryDetailModel) {
    val resources = LocalContext.current.resources
    val gallery = detail.gallery
    val metadata = gallery.galleryMetadataLabels(
        imageCountLabel = { count -> resources.getString(R.string.gallery_image_count_label, count) },
        ratingLabel = { rating -> resources.getString(R.string.gallery_rating_label, rating) },
        organizedLabel = resources.getString(R.string.stash_sort_organized_label),
        tagCountLabel = { count -> resources.getString(R.string.gallery_tag_count_label, count) },
        performerCountLabel = { count -> resources.getString(R.string.gallery_performer_count_label, count) },
        sceneCountLabel = { count -> resources.getString(R.string.gallery_scene_count_label, count) },
    )
    val extraMetadata = listOfNotNull(
        detail.fileCount?.let { count -> resources.getString(R.string.gallery_file_count_label, count) },
        detail.code?.let { code -> resources.getString(R.string.gallery_code_label, code) },
        detail.photographer?.let { photographer -> resources.getString(R.string.gallery_photographer_label, photographer) },
    )
    GalleryReadOnlySectionCard(title = stringResource(R.string.gallery_detail_metadata_title)) {
        if (metadata.isNotEmpty() || extraMetadata.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                (metadata + extraMetadata).forEach { label ->
                    StashMetadataBadge(StashMetadataBadgeModel(label = label))
                }
            }
        }
        gallery.details?.takeIf { it.isNotBlank() }?.let { details ->
            Text(
                text = details,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val chips = gallery.galleryRelationshipChipLabels(maxPerGroup = 8)
        if (chips.isNotEmpty()) {
            Text(
                text = chips.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun GalleryFileInfoRow(file: GalleryFileInfoModel) {
    val resources = LocalContext.current.resources
    val labels = file.galleryFileInfoLabels(
        fileNameLabel = { name -> resources.getString(R.string.gallery_file_name_label, name) },
        fileSizeLabel = { size -> resources.getString(R.string.gallery_file_size_label, size) },
    )
    if (labels.isEmpty()) return
    Text(
        text = labels.joinToString(separator = stringResource(R.string.gallery_metadata_separator)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GalleryReadOnlySectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    StashMediaCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
            content()
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GalleryPhotoCard(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    showCaption: Boolean,
    onOpenLinkedGallery: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDetails by remember(image.id) { mutableStateOf(false) }
    val links = image.linkedGalleries.filter { it.id.isNotBlank() }.distinctBy { it.id }
    val thumbnail = rememberStashThumbnailModel(image.thumbnailUrl ?: image.previewUrl ?: image.imageUrl, serverProfile)
    StashMediaCard(
        modifier = modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = { showDetails = true },
            onLongClickLabel = stringResource(R.string.gallery_v5_picture_details),
        ),
    ) {
        Column {
            Box(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).stashThumbnailClip()
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                if (links.isNotEmpty()) {
                    IconButton(
                        onClick = { showDetails = true },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            stringResource(R.string.gallery_v5_picture_details),
                            modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            tint = Color.White,
                        )
                    }
                }
            }
            if (showCaption) {
                Text(
                    image.title, Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    if (showDetails) {
        val resources = LocalContext.current.resources
        val metadata = image.galleryImageMetadataLabels(
            oCounterLabel = { count -> resources.getString(R.string.gallery_image_o_counter_label, count) },
            organizedLabel = stringResource(R.string.stash_sort_organized_label),
        )
        val performers = image.galleryImagePerformerLabels(limit = 3)
        val albums = image.galleryImageLinkedGalleryLabels(limit = 3)
        GallerySheet(image.title, { showDetails = false }) {
            val separator = stringResource(R.string.gallery_metadata_separator)
            if (metadata.isNotEmpty()) Text(metadata.joinToString(separator))
            if (performers.isNotEmpty()) Text(stringResource(R.string.gallery_image_card_performers_label, performers.joinToString(separator)))
            if (albums.isNotEmpty()) Text(stringResource(R.string.gallery_image_card_linked_galleries_label, albums.joinToString(separator)))
            links.forEach { gallery ->
                StashSecondaryButton(
                    text = gallery.title.ifBlank { gallery.id },
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        showDetails = false
                        onOpenLinkedGallery(gallery.id)
                    },
                )
            }
        }
    }
}

@Composable
private fun GalleryImageFooter(
    pageState: StashGalleryImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> CircularProgressIndicator()
            pageState.error != null -> StashSecondaryButton(
                text = stringResource(R.string.auto_kr_0031),
                onClick = onRetry,
            )
            pageState.hasMore -> StashSecondaryButton(
                text = stringResource(R.string.gallery_detail_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_detail_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GalleryGlobalImageFooter(
    pageState: StashGalleryGlobalImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> CircularProgressIndicator()
            pageState.error != null -> StashSecondaryButton(
                text = stringResource(R.string.auto_kr_0031),
                onClick = onRetry,
            )
            pageState.hasMore -> StashSecondaryButton(
                text = stringResource(R.string.gallery_global_images_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_global_images_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GalleryCard(
    gallery: GalleryCardModel,
    serverProfile: StashServerProfile,
    thumbnailHeight: androidx.compose.ui.unit.Dp,
    displayMode: StashGalleryDisplayMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    val imageCountText = gallery.imageCount?.let { count -> resources.getString(R.string.gallery_image_count_label, count) }
    val metadata = gallery.galleryMetadataLabels(
        imageCountLabel = { count -> resources.getString(R.string.gallery_image_count_label, count) },
        ratingLabel = { rating -> resources.getString(R.string.gallery_rating_label, rating) },
        organizedLabel = resources.getString(R.string.stash_sort_organized_label),
        tagCountLabel = { count -> resources.getString(R.string.gallery_tag_count_label, count) },
        performerCountLabel = { count -> resources.getString(R.string.gallery_performer_count_label, count) },
        sceneCountLabel = { count -> resources.getString(R.string.gallery_scene_count_label, count) },
    )
    val metadataText = metadata.joinToString(separator = stringResource(R.string.gallery_metadata_separator))
    val snippet = gallery.galleryPreviewSnippet()
    StashMediaCard(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        when (displayMode) {
            StashGalleryDisplayMode.List -> Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .width(132.dp)
                        .height(thumbnailHeight),
                )
                GalleryCardTextColumn(
                    gallery = gallery,
                    metadataText = metadataText,
                    snippet = snippet,
                    relationshipChipLabels = gallery.galleryRelationshipChipLabels(maxPerGroup = 2),
                    titleMaxLines = 2,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp, top = 10.dp, bottom = 10.dp),
                )
            }

            StashGalleryDisplayMode.Wall -> Box {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.54f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = gallery.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (metadataText.isNotBlank()) {
                        Text(
                            text = metadataText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            StashGalleryDisplayMode.Grid -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GalleryThumbnailBox(
                    gallery = gallery,
                    serverProfile = serverProfile,
                    imageCountText = imageCountText,
                    isSelected = isSelected,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f),
                )
                GalleryCardTextColumn(
                    gallery = gallery,
                    metadataText = metadataText,
                    snippet = null,
                    relationshipChipLabels = emptyList(),
                    titleMaxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun GalleryThumbnailBox(
    gallery: GalleryCardModel,
    serverProfile: StashServerProfile,
    imageCountText: String?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .stashThumbnailClip()
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        val thumbnailModel = rememberStashThumbnailModel(gallery.bestThumbnailUrl, serverProfile)
        if (thumbnailModel != null) {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = stringResource(R.string.gallery_card_thumbnail_content_description, gallery.title),
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
        }
        imageCountText?.let { label ->
            StashMetadataBadge(
                badge = StashMetadataBadgeModel(
                    label = label,
                    contentDescription = label,
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            )
            StashMetadataBadge(
                badge = StashMetadataBadgeModel(
                    label = stringResource(R.string.auto_kr_0298),
                    contentDescription = stringResource(R.string.auto_kr_0298),
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            )
        }
    }
}

@Composable
private fun GalleryCardTextColumn(
    gallery: GalleryCardModel,
    metadataText: String,
    snippet: String?,
    relationshipChipLabels: List<String>,
    titleMaxLines: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = gallery.title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = titleMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        if (metadataText.isNotBlank()) {
            Text(
                text = metadataText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        snippet?.let { details ->
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (relationshipChipLabels.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                relationshipChipLabels.forEach { label ->
                    StashMetadataBadge(
                        badge = StashMetadataBadgeModel(
                            label = label,
                            contentDescription = label,
                        ),
                    )
                }
            }
        }
    }
}

private fun List<Offset>.averageOffset(): Offset {
    if (isEmpty()) return Offset.Zero
    val x = sumOf { it.x.toDouble() }.toFloat() / size
    val y = sumOf { it.y.toDouble() }.toFloat() / size
    return Offset(x, y)
}

@Composable
private fun GalleryFooter(
    pageState: StashGalleryGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> CircularProgressIndicator()
            pageState.error != null -> StashSecondaryButton(
                text = stringResource(R.string.auto_kr_0031),
                onClick = onRetry,
            )
            pageState.hasMore -> StashSecondaryButton(
                text = stringResource(R.string.gallery_load_more_action),
                onClick = onLoadMore,
            )
            else -> Text(
                text = stringResource(R.string.gallery_end_of_results_label),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
