package gomeng.dev.stashplayer.feature.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.model.GallerySelectionState
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.clearStashGalleryFilterCategory
import gomeng.dev.stashplayer.core.model.clearStashImageFilterCategory
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities
import gomeng.dev.stashplayer.core.model.quickSavedGalleryFilterName
import gomeng.dev.stashplayer.core.model.quickSavedImageFilterName
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentGalleryFilterAfterChange
import gomeng.dev.stashplayer.core.model.shouldPromoteRecentImageFilterAfterChange
import gomeng.dev.stashplayer.core.model.switchStashGalleryBrowseMode
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import java.io.IOException
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private const val GALLERY_SEARCH_DEBOUNCE_MS = 500L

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
    val resources = LocalResources.current
    val settingsRepository = LocalContext.current.stashSettings
    val localLibraryRepository = LocalStashSession.current.library
    val profile = LocalStashSession.current.active
    val galleryToolbarPreferences by settingsRepository.galleryToolbarPreferences.collectAsStateWithLifecycle(initialValue = null)
    val imageToolbarPreferences by settingsRepository.imageToolbarPreferences.collectAsStateWithLifecycle(initialValue = null)
    val persistedGalleryBrowseMode by settingsRepository.galleryBrowseMode.collectAsStateWithLifecycle(initialValue = null)
    val recentSearchTerms by remember(localLibraryRepository) {
        localLibraryRepository.recentSearchTerms.catch { if (it is IOException) emit(emptyList()) else throw it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val loader = remember(profile, routeState, scope) { GalleryPageLoader(routeState, scope, profile) }
    DisposableEffect(loader) {
        onDispose { loader.cancel() }
    }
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
    var showSavedFilterSheet by routeState::showSavedFilterSheet
    var showSavedImageFilterSheet by routeState::showSavedImageFilterSheet
    var savedGalleryFilterName by routeState::savedGalleryFilterName
    var savedImageFilterName by routeState::savedImageFilterName
    var gallerySelectionState by routeState::gallerySelectionState
    var previousVisibleGalleryIds by routeState::previousVisibleGalleryIds
    val visibleGalleryIds = pageState.galleries.map { it.id }

    val messages = LocalSnackbarHostState.current
    fun persistPreference(write: suspend () -> Unit) {
        scope.launch {
            try {
                write()
            } catch (_: IOException) {
                messages.showSnackbar(resources.getString(R.string.gallery_renewal_save_failed))
            }
        }
    }

    fun openGallerySelectionRequest(galleryId: String, nextSelectionState: GallerySelectionState) {
        gallerySelectionState = nextSelectionState
        onOpenGallery(galleryId)
    }

    fun selectBrowseMode(targetMode: StashGalleryBrowseMode, persistSelection: Boolean = true) {
        if (targetMode != browseMode) {
            // An unfinished request from the hidden tab cannot replace a later search.
            loader.cancel()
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
            persistPreference { settingsRepository.setGalleryBrowseMode(result.mode) }
        }
    }

    BackHandler(enabled = gallerySelectionState.isActive) {
        gallerySelectionState = gallerySelectionState.clear()
    }

    fun applyGalleryFilter(updated: StashGalleryFilterState, query: String = pageState.query) {
        val previous = pageState.savedConditions()
        val snapshot = updated.copy(savedQuery = query)
        if (previous == snapshot) return
        if (shouldPromoteRecentGalleryFilterAfterChange(previous, snapshot)) {
            scope.launch {
                try {
                    localLibraryRepository.saveRecentGalleryFilter(snapshot)
                } catch (_: IOException) {
                    // A full disk should not block applying a filter.
                }
            }
        }
        gallerySelectionState = gallerySelectionState.clear()
        requestSerial += 1L
        pageState = pageState.applyConditions(snapshot)
    }

    fun applyImageFilter(updated: StashImageFilterState, query: String = imagePageState.query) {
        val previous = imagePageState.savedConditions()
        val snapshot = updated.copy(savedQuery = query)
        if (previous == snapshot) return
        if (shouldPromoteRecentImageFilterAfterChange(previous, snapshot)) {
            scope.launch {
                try {
                    localLibraryRepository.saveRecentImageFilter(snapshot)
                } catch (_: IOException) {
                    // Keep applying the request even if history cannot be written.
                }
            }
        }
        imageRequestSerial += 1L
        routeState.photoSource = null
        imagePageState = imagePageState.applyConditions(snapshot)
    }

    fun applyGalleryToolbarPageState(updatedPageState: StashGalleryGridPageState) {
        pageState = updatedPageState
        persistPreference { settingsRepository.setGalleryToolbarPreferences(updatedPageState.toolbarPreferences) }
    }

    fun applyImageToolbarPageState(updatedPageState: StashGalleryGlobalImageGridPageState) {
        imagePageState = updatedPageState
        persistPreference { settingsRepository.setImageToolbarPreferences(updatedPageState.toolbarPreferences) }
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
            applyImageFilter(imagePageState.imageFilter, query)
        } else {
            applyGalleryFilter(pageState.galleryFilter, query)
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

    val albumRequest = profile?.let { pageState.albumRequest(it, reloadToken) }
    LaunchedEffect(albumRequest, browseMode, galleryBrowseModeRestored, galleryToolbarPreferencesRestored) {
        if (albumRequest == null) {
            routeState.lastGalleryResetLoadKey = null
            pageState = pageState.copy(
                galleries = emptyList(), nextPage = 1, hasMore = true, isLoading = false, error = null, totalCount = null,
            )
        } else if (galleryToolbarPreferencesRestored && galleryBrowseModeRestored &&
            browseMode == StashGalleryBrowseMode.Galleries
        ) {
            if (routeState.lastGalleryResetLoadKey != albumRequest || pageState.totalCount == null) {
                routeState.lastGalleryResetLoadKey = albumRequest
                loader.loadAlbums(page = 1, reset = true)
            }
        }
    }
    val photoRequest = profile?.let { imagePageState.photoRequest(it, imageReloadToken) }
    LaunchedEffect(photoRequest, browseMode, galleryBrowseModeRestored, imageToolbarPreferencesRestored) {
        if (photoRequest == null) {
            routeState.lastImageResetLoadKey = null
            routeState.photoSource = null
            imagePageState = imagePageState.copy(
                images = emptyList(), nextPage = 1, hasMore = true, isLoading = false, error = null, totalCount = null,
            )
        } else if (galleryBrowseModeRestored && imageToolbarPreferencesRestored &&
            browseMode == StashGalleryBrowseMode.Images
        ) {
            if (routeState.lastImageResetLoadKey != photoRequest || imagePageState.totalCount == null) {
                routeState.lastImageResetLoadKey = photoRequest
                loader.loadPhotos(page = 1, reset = true)
            }
        }
    }

    GalleryContent(
        isFoldLikeLayout = isFoldLikeLayout,
        browseMode = browseMode,
        onSelectBrowseMode = { mode -> selectBrowseMode(mode) },
        inputText = searchInput,
        recentSearches = recentSearchTerms,
        onSearchFavoriteChange = { term ->
            scope.launch {
                try {
                    localLibraryRepository.recordSearchTerm(term.query, !term.favorite)
                } catch (_: IOException) {
                    // Keep the previous value when the device cannot save the term.
                }
            }
        },
        onClearConditions = {
            if (browseMode == StashGalleryBrowseMode.Images) {
                imageInputText = ""
                applyImageFilter(StashImageFilterState(), "")
            } else {
                galleryInputText = ""
                applyGalleryFilter(StashGalleryFilterState(), "")
            }
        },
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
            if (browseMode == StashGalleryBrowseMode.Images) imageInputText = "" else galleryInputText = ""
            search("")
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
                loader.loadAlbums(pageState.nextPage)
            }
        },
        onRetryImages = {
            if (imagePageState.images.isEmpty()) {
                imageReloadToken++
            } else if (!imagePageState.isLoading) {
                loader.loadPhotos(imagePageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loader.loadAlbums(pageState.nextPage)
            }
        },
        onLoadMoreImages = {
            if (!imagePageState.isLoading && imagePageState.hasMore) {
                loader.loadPhotos(imagePageState.nextPage)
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
        onOpenEntityFilter = { field ->
            routeState.filterDraft = GalleryFilterDraft(field, field.selectedFrom(pageState.galleryFilter).normalizedGalleryEntities())
        },
        onOpenImageEntityFilter = { field ->
            routeState.filterDraft = GalleryFilterDraft(field, field.selectedFrom(imagePageState.imageFilter).normalizedGalleryEntities())
        },
        onOpenSavedFilters = {
            savedGalleryFilterName = pageState.savedConditions().quickSavedGalleryFilterName()
            showSavedFilterSheet = true
        },
        onOpenSavedImageFilters = {
            savedImageFilterName = imagePageState.savedConditions().quickSavedImageFilterName()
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

    GalleryEntityPicker(
        state = routeState,
        profile = profile,
        onGalleryFilter = { applyGalleryFilter(it) },
        onImageFilter = { applyImageFilter(it) },
    )

    GallerySavedFilters(
        state = routeState,
        onApplyGallery = { snapshot ->
            galleryInputText = snapshot.savedQuery
            applyGalleryFilter(snapshot, snapshot.savedQuery)
        },
        onApplyPhotos = { snapshot ->
            imageInputText = snapshot.savedQuery
            applyImageFilter(snapshot, snapshot.savedQuery)
        },
    )
}
