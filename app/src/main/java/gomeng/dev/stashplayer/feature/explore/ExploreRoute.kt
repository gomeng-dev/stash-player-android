package gomeng.dev.stashplayer.feature.explore

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterAction
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryOpenSheet
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryTagOptionsState
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryManualFilter
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryRandomShuffleAction
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoverySavedFilter
import gomeng.dev.stashplayer.core.discovery.applyTagOptionsFailure
import gomeng.dev.stashplayer.core.discovery.applyTagOptionsSuccess
import gomeng.dev.stashplayer.core.discovery.clearStashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.dismiss
import gomeng.dev.stashplayer.core.discovery.open
import gomeng.dev.stashplayer.core.discovery.startTagOptionsRequest
import gomeng.dev.stashplayer.core.discovery.toFilterSheetVisibility
import gomeng.dev.stashplayer.core.discovery.withTagOptionsQuery
import gomeng.dev.stashplayer.core.local.RecentSearchTerm
import gomeng.dev.stashplayer.core.local.appliedFilterState
import gomeng.dev.stashplayer.core.local.applyLocalFavoriteFilter
import gomeng.dev.stashplayer.core.model.LibraryAnchor
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneSelectionState
import gomeng.dev.stashplayer.core.model.StashExplorePageState
import gomeng.dev.stashplayer.core.model.StashExploreSortOption
import gomeng.dev.stashplayer.core.model.StashSceneDeleteOptions
import gomeng.dev.stashplayer.core.model.StashScenesViewMode
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.afterBulkDelete
import gomeng.dev.stashplayer.core.model.defaultExploreControlsExpanded
import gomeng.dev.stashplayer.core.model.defaultStashExplorePageSizeOptions
import gomeng.dev.stashplayer.core.model.defaultStashExploreSortOptions
import gomeng.dev.stashplayer.core.model.initialFromPersisted
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.model.orderedLibraryAnchors
import gomeng.dev.stashplayer.core.model.resolveLibraryAnchor
import gomeng.dev.stashplayer.core.model.shouldLoadExploreResultsFromServer
import gomeng.dev.stashplayer.core.model.shouldUseLocalFavoriteExploreResults
import gomeng.dev.stashplayer.core.model.showExploreSupportingChrome
import gomeng.dev.stashplayer.core.model.toPersistedFilterState
import gomeng.dev.stashplayer.core.model.videoSearchSuggestions
import gomeng.dev.stashplayer.core.model.visibleForPlayback
import gomeng.dev.stashplayer.core.model.withoutBulkDeletedScenes
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueueContinuation
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneCard
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import gomeng.dev.stashplayer.core.ui.components.StashActiveVideoFilterChipsRow
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.librarySceneActions
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.stashGridPinch
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.core.ui.designsystem.stashDiscoveryVisualPolicy
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoveryFilterSheets
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import gomeng.dev.stashplayer.core.ui.discovery.StashScenesToolbar
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

private val SEARCH_DEBOUNCE_MS = 500L

internal data class ExploreRouteResetLoadKey(
    val profileRevision: Int,
    val query: String,
    val sortOption: StashExploreSortOption,
    val sortDirection: StashSortDirection,
    val pageSize: Int,
    val videoFilter: Any,
    val reloadToken: Int,
    val sourceRevision: Int = 0,
)

internal class ExploreRouteStateViewModel : ViewModel() {
    var columns by mutableIntStateOf(2)
    var hideCompleted by mutableStateOf(false)
    var viewMode by mutableStateOf(StashScenesViewMode.Grid)
    var returnAnchors: List<LibraryAnchor> = emptyList()
    var inputText by mutableStateOf("")
    var pageState by mutableStateOf(StashExplorePageState.initial(defaultStashExploreSortOptions().first()))
    var didApplyPersistedExploreState by mutableStateOf(false)
    var reloadToken by mutableIntStateOf(0)
    var requestSerial by mutableLongStateOf(0L)
    var openSheet by mutableStateOf<StashDiscoveryOpenSheet>(StashDiscoveryOpenSheet.None)
    var savedFilterName by mutableStateOf("")
    var tagOptionsState by mutableStateOf(StashDiscoveryTagOptionsState())
    var lastServerResetLoadKey by mutableStateOf<ExploreRouteResetLoadKey?>(null)
    var lastLocalFavoriteResetLoadKey by mutableStateOf<ExploreRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
    }
}

@Composable
fun ExploreRoute(
    isFoldLikeLayout: Boolean,
    onOpenScene: (String, List<SceneCardModel>, Boolean, PlayerPlaybackQueueContinuation?) -> Unit,
    onOpenSettings: () -> Unit,
    onPlayNext: (SceneCardModel) -> Unit = {},
    onPlaySelection: ((String, List<SceneCardModel>) -> Unit)? = null,
    onScenesDeleted: (Set<String>) -> Unit = {},
) {
    val sortOptions = remember { defaultStashExploreSortOptions() }
    val pageSizeOptions = remember { defaultStashExplorePageSizeOptions() }
    val routeState: ExploreRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localRepository = LocalStashSession.current.library
    val profile = LocalStashSession.current.active
    val localFavorites by localRepository.favoriteSceneIds.collectAsState(initial = null)
    val favoriteSceneIds = localFavorites.orEmpty()
    val completedSceneIds by localRepository.completedSceneIds.collectAsState(initial = null)
    val favoriteScenes by localRepository.favoriteScenes.collectAsState(initial = null)
    val watchLaterSceneIds by localRepository.watchLaterSceneIds.collectAsState(initial = emptySet())
    val queueSceneIds by localRepository.queueSceneIds.collectAsState(initial = emptySet())
    val savedVideoFilters by localRepository.savedVideoFilters.collectAsState(initial = emptyList())
    val persistedExploreFilterState by localRepository.persistedExploreFilterState.collectAsState(initial = null)
    val recentExploreFilters by localRepository.recentExploreVideoFilters.collectAsState(initial = emptyList())
    val recentSearchTerms by remember(localRepository) {
        localRepository.recentSearchTerms.catch { if (it is IOException) emit(emptyList()) else throw it }
    }.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var inputText by routeState::inputText
    var pageState by routeState::pageState
    var didApplyPersistedExploreState by routeState::didApplyPersistedExploreState
    var reloadToken by routeState::reloadToken
    var requestSerial by routeState::requestSerial
    var openSheet by routeState::openSheet
    val filterSheetVisibility = openSheet.toFilterSheetVisibility()
    val isTagFilterOpen = filterSheetVisibility.isTagFilterOpen
    var savedFilterName by routeState::savedFilterName
    var tagOptionsState by routeState::tagOptionsState
    val snackbarHostState = remember { SnackbarHostState() }
    val exploreGridState = rememberLazyGridState()
    val exploreListState = rememberLazyListState()

    fun loadTags(query: String) {
        val activeProfile = profile ?: return
        val started = tagOptionsState.startTagOptionsRequest(
            query = query,
            profileRevision = activeProfile.hashCode(),
        )
        tagOptionsState = started.state
        scope.launch {
            runCatching {
                StashGraphQlClient(activeProfile).findTags(query = query)
            }.onSuccess { tags ->
                val currentProfile = profile ?: return@onSuccess
                tagOptionsState = tagOptionsState.applyTagOptionsSuccess(
                    request = started.request,
                    currentProfileRevision = currentProfile.hashCode(),
                    options = tags,
                )
            }.onFailure {
                val currentProfile = profile ?: return@onFailure
                tagOptionsState = tagOptionsState.applyTagOptionsFailure(
                    request = started.request,
                    currentProfileRevision = currentProfile.hashCode(),
                    errorMessage = it.message,
                )
            }
        }
    }

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        val activeQuery = pageState.query
        if (!pageState.hasExploreIntent) return
        if (!shouldLoadExploreResultsFromServer(activeQuery, pageState.videoFilter)) return
        if (!reset && pageState.isLoading) return
        val activeSort = pageState.sortOption
        val activeDirection = pageState.sortDirection
        val activePageSize = pageState.pageSize
        val activeVideoFilter = pageState.videoFilter
        val requestId = requestSerial + 1L
        requestSerial = requestId
        pageState = if (reset) {
            StashExplorePageState.initial(activeSort)
                .copy(
                    query = activeQuery,
                    sortDirection = activeDirection,
                    pageSize = activePageSize,
                    videoFilter = activeVideoFilter,
                )
                .loading()
        } else {
            pageState.loading()
        }
        scope.launch {
            runCatching {
                StashGraphQlClient(activeProfile).findSceneCardsPage(
                    perPage = activePageSize,
                    page = page,
                    query = activeQuery.ifBlank { null },
                    sort = activeSort.sort,
                    direction = activeDirection,
                    videoFilter = activeVideoFilter,
                )
            }.onSuccess { result ->
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.sortOption != activeSort ||
                    pageState.sortDirection != activeDirection ||
                    pageState.pageSize != activePageSize ||
                    pageState.videoFilter != activeVideoFilter ||
                    pageState.query != activeQuery
                ) {
                    return@onSuccess
                }
                pageState = if (page == 1) {
                    StashExplorePageState.initial(activeSort)
                        .copy(
                            query = activeQuery,
                            sortDirection = activeDirection,
                            pageSize = activePageSize,
                            videoFilter = activeVideoFilter,
                        )
                        .withFirstPage(result.scenes, result.totalCount, activePageSize)
                } else {
                    pageState.withNextPage(result.scenes, result.totalCount, activePageSize)
                }
            }.onFailure {
                if (
                    requestSerial != requestId ||
                    profile != activeProfile ||
                    pageState.sortOption != activeSort ||
                    pageState.sortDirection != activeDirection ||
                    pageState.pageSize != activePageSize ||
                    pageState.videoFilter != activeVideoFilter ||
                    pageState.query != activeQuery
                ) {
                    return@onFailure
                }
                pageState = pageState.failed(it.message ?: stashString(R.string.auto_kr_0518))
            }
        }
    }

    fun applyExploreFilterAction(
        action: StashDiscoveryFilterAction,
        saveRecent: Boolean = action.shouldPromoteRecent,
    ) {
        if (action.shouldReload) {
            requestSerial += 1L
            pageState = pageState.withVideoFilter(action.videoFilter)
        }
        if (saveRecent) {
            scope.launch { localRepository.saveRecentExploreVideoFilter(action.videoFilter) }
        }
    }

    fun saveSearchTerm(query: String, favorite: Boolean? = null) {
        if (query.isBlank()) return
        scope.launch {
            try {
                localRepository.recordSearchTerm(query, favorite)
            } catch (_: IOException) {
                snackbarHostState.showSnackbar(stashString(R.string.search_history_write_failed))
            }
        }
    }

    fun submitSearch(text: String, explicit: Boolean = false) {
        val query = normalizeStashDiscoveryQuery(text)
        val changed = query != pageState.query
        if (changed) {
            requestSerial += 1L
            pageState = pageState.withQuery(query)
        }
        if (changed || explicit) saveSearchTerm(query)
    }

    LaunchedEffect(inputText, didApplyPersistedExploreState) {
        if (didApplyPersistedExploreState) {
            delay(SEARCH_DEBOUNCE_MS)
            submitSearch(inputText)
        }
    }

    LaunchedEffect(persistedExploreFilterState) {
        val persisted = persistedExploreFilterState ?: return@LaunchedEffect
        if (!didApplyPersistedExploreState) {
            val restored = StashExplorePageState.initialFromPersisted(sortOptions, pageSizeOptions, persisted)
            pageState = restored
            routeState.columns = persisted.columns
            routeState.hideCompleted = persisted.hideCompleted
            routeState.viewMode = if (persisted.listView) StashScenesViewMode.List else StashScenesViewMode.Grid
            inputText = restored.query
            didApplyPersistedExploreState = true
        }
    }

    LaunchedEffect(
        didApplyPersistedExploreState,
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
        routeState.columns,
        routeState.hideCompleted,
        routeState.viewMode,
    ) {
        if (didApplyPersistedExploreState) {
            localRepository.saveExploreFilterState(
                pageState.toPersistedFilterState().copy(
                    columns = routeState.columns,
                    hideCompleted = routeState.hideCompleted,
                    listView = routeState.viewMode == StashScenesViewMode.List,
                ),
            )
        }
    }

    LaunchedEffect(
        profile,
        didApplyPersistedExploreState,
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
        reloadToken,
    ) {
        if (
            profile != null &&
            didApplyPersistedExploreState &&
            pageState.hasExploreIntent &&
            shouldLoadExploreResultsFromServer(pageState.query, pageState.videoFilter)
        ) {
            val resetLoadKey = ExploreRouteResetLoadKey(
                profileRevision = profile.hashCode(),
                query = pageState.query,
                sortOption = pageState.sortOption,
                sortDirection = pageState.sortDirection,
                pageSize = pageState.pageSize,
                videoFilter = pageState.videoFilter,
                reloadToken = reloadToken,
            )
            if (routeState.lastServerResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastServerResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    LaunchedEffect(
        favoriteScenes,
        didApplyPersistedExploreState,
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
    ) {
        val favorites = favoriteScenes ?: return@LaunchedEffect
        if (didApplyPersistedExploreState && shouldUseLocalFavoriteExploreResults(pageState.query, pageState.videoFilter)) {
            val resetLoadKey = ExploreRouteResetLoadKey(
                profileRevision = 0,
                query = pageState.query,
                sortOption = pageState.sortOption,
                sortDirection = pageState.sortDirection,
                pageSize = pageState.pageSize,
                videoFilter = pageState.videoFilter,
                reloadToken = 0,
                sourceRevision = favorites.hashCode(),
            )
            if (routeState.lastLocalFavoriteResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastLocalFavoriteResetLoadKey = resetLoadKey
                requestSerial += 1L
                pageState = pageState.withLocalFavorites(favorites)
            }
        }
    }

    LaunchedEffect(isTagFilterOpen, tagOptionsState.query, profile) {
        if (isTagFilterOpen && profile != null) {
            delay(250L)
            loadTags(tagOptionsState.query)
        }
    }

    StashDiscoveryFilterSheets(
        openSheet = openSheet,
        videoFilter = pageState.videoFilter,
        recentFilters = recentExploreFilters,
        savedFilters = savedVideoFilters,
        savedFilterName = savedFilterName,
        tagOptionsState = tagOptionsState,
        onSavedFilterNameChange = { savedFilterName = it },
        onApplyFilterAction = ::applyExploreFilterAction,
        onOpenSheet = { target -> openSheet = openSheet.open(target) },
        onDismiss = { openSheet = openSheet.dismiss() },
        onSaveCurrentFilter = { name, filterToSave ->
            scope.launch {
                val saved = localRepository.saveVideoFilter(name, filterToSave)
                savedFilterName = ""
                applyExploreFilterAction(
                    applyStashDiscoverySavedFilter(pageState.videoFilter, saved.appliedFilterState()),
                    saveRecent = false,
                )
            }
        },
        onQuickSaveCurrentFilter = { name, filterToSave ->
            scope.launch {
                val saved = localRepository.saveVideoFilter(
                    name = name,
                    filterState = filterToSave,
                    overwriteExisting = false,
                )
                applyExploreFilterAction(
                    applyStashDiscoverySavedFilter(pageState.videoFilter, saved.appliedFilterState()),
                    saveRecent = false,
                )
            }
        },
        onDeleteSavedFilter = { saved ->
            scope.launch {
                localRepository.deleteSavedVideoFilter(saved.id)
                if (pageState.videoFilter.savedFilter?.id == saved.id) {
                    applyExploreFilterAction(
                        clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.SavedFilter),
                        saveRecent = false,
                    )
                }
            }
        },
        onTagQueryChange = { tagOptionsState = tagOptionsState.withTagOptionsQuery(it) },
        onRetryTags = { loadTags(tagOptionsState.query) },
        onToggleLocalFavoriteOnly = {
            val updated = pageState.videoFilter.copy(localFavoriteOnly = !pageState.videoFilter.localFavoriteOnly)
            applyExploreFilterAction(applyStashDiscoveryManualFilter(pageState.videoFilter, updated), saveRecent = false)
        },
        onClearSavedFilter = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.SavedFilter), saveRecent = false)
        },
    )

    ExploreContent(
        routeState = routeState,
        completedSceneIds = completedSceneIds,
        favoritesReady = localFavorites != null,
        onPlayNext = onPlayNext,
        onPlaySelection = onPlaySelection ?: { id, scenes -> onOpenScene(id, scenes, false, null) },
        isFoldLikeLayout = isFoldLikeLayout,
        inputText = inputText,
        onInputTextChange = { inputText = it },
        recentSearchTerms = recentSearchTerms,
        onSubmitSearch = { query ->
            inputText = query
            submitSearch(query, explicit = true)
        },
        onSearchFavoriteChange = { term -> saveSearchTerm(term.query, !term.favorite) },
        onClearInput = {
            inputText = ""
            requestSerial += 1L
            pageState = pageState.withQuery("")
        },
        sortOptions = sortOptions,
        pageSizeOptions = pageSizeOptions,
        pageState = pageState,
        exploreGridState = exploreGridState,
        exploreListState = exploreListState,
        onSelectSort = { option ->
            if (option != pageState.sortOption) {
                requestSerial += 1L
                pageState = pageState.forSort(option)
            }
        },
        onToggleSortDirection = {
            val nextDirection = if (pageState.sortDirection == StashSortDirection.Desc) {
                StashSortDirection.Asc
            } else {
                StashSortDirection.Desc
            }
            requestSerial += 1L
            pageState = pageState.withSortDirection(nextDirection)
        },
        onSelectPageSize = { pageSize ->
            if (pageSize != pageState.pageSize) {
                requestSerial += 1L
                pageState = pageState.withPageSize(pageSize)
            }
        },
        isConfigured = profile != null,
        serverProfile = profile,
        favoriteSceneIds = favoriteSceneIds,
        watchLaterSceneIds = watchLaterSceneIds,
        queueSceneIds = queueSceneIds,
        savedFilterCount = savedVideoFilters.size,
        onOpenSavedFilters = { openSheet = openSheet.open(StashDiscoveryOpenSheet.SavedFilters) },
        onOpenUnifiedFilter = { openSheet = openSheet.open(StashDiscoveryOpenSheet.UnifiedFilterPanel) },
        onOpenTagFilter = { openSheet = openSheet.open(StashDiscoveryOpenSheet.Tags) },
        onOpenDateDurationPlaybackFilter = { openSheet = openSheet.open(StashDiscoveryOpenSheet.DateDurationPlayback) },
        onOpenRatingMediaFormatFilter = { openSheet = openSheet.open(StashDiscoveryOpenSheet.RatingMedia) },
        onOpenLocalLibraryFilter = { openSheet = openSheet.open(StashDiscoveryOpenSheet.LocalLibrary) },
        onClearTags = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.Tags), saveRecent = false)
        },
        onClearDateRange = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.DateRange), saveRecent = false)
        },
        onClearDurationRange = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.DurationRange), saveRecent = false)
        },
        onClearOCounter = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.OCounter), saveRecent = false)
        },
        onClearPlaybackState = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.PlaybackState), saveRecent = false)
        },
        onClearRatingRange = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.RatingRange), saveRecent = false)
        },
        onClearMediaFormat = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.MediaFormat), saveRecent = false)
        },
        onClearLocalFavoriteOnly = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.LocalFavorite), saveRecent = false)
        },
        onClearSavedFilter = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.SavedFilter), saveRecent = false)
        },
        onClearRandomShuffle = {
            applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, StashDiscoveryFilterSection.RandomShuffle), saveRecent = false)
        },
        onToggleRandomShuffle = {
            applyExploreFilterAction(applyStashDiscoveryRandomShuffleAction(pageState.videoFilter))
        },
        onDeleteSelectedScenes = { sceneIds, deleteOptions ->
            val activeProfile = profile
            if (activeProfile == null) {
                SceneBulkDeleteResult(
                    requestedSceneIds = sceneIds,
                    deletedSceneIds = emptySet(),
                    failedSceneIds = sceneIds.associateWith { stashString(R.string.auto_kr_0410) },
                )
            } else {
                val result = StashGraphQlClient(activeProfile).deleteScenes(sceneIds, deleteOptions)
                if (result.deletedSceneIds.isNotEmpty()) {
                    onScenesDeleted(result.deletedSceneIds)
                    localRepository.removeScenesFromLocalSnapshots(result.deletedSceneIds)
                    pageState = pageState.copy(
                        results = pageState.results.withoutBulkDeletedScenes(result),
                        totalCount = pageState.totalCount?.let { (it - result.deletedSceneIds.size).coerceAtLeast(0) },
                    )
                }
                result
            }
        },
        onRetry = {
            if (pageState.results.isEmpty()) {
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
        onOpenSettings = onOpenSettings,
        snackbarHostState = snackbarHostState,
        onOpenScene = { sceneId, scenes, randomShuffle ->
            onOpenScene(
                sceneId,
                scenes,
                randomShuffle,
                if (pageState.query.isBlank()) {
                    PlayerPlaybackQueueContinuation.Browse(
                        sort = pageState.sortOption.sort,
                        direction = pageState.sortDirection,
                        videoFilter = pageState.videoFilter,
                        nextPage = pageState.nextPage,
                        pageSize = pageState.pageSize,
                        hasMore = pageState.hasMore,
                        hideCompleted = routeState.hideCompleted,
                    )
                } else {
                    PlayerPlaybackQueueContinuation.Explore(
                        query = pageState.query,
                        sort = pageState.sortOption.sort,
                        direction = pageState.sortDirection,
                        videoFilter = pageState.videoFilter,
                        nextPage = pageState.nextPage,
                        pageSize = pageState.pageSize,
                        hasMore = pageState.hasMore,
                        hideCompleted = routeState.hideCompleted,
                    )
                },
            )
        },
    )
}

@Composable
private fun ExploreContent(
    routeState: ExploreRouteStateViewModel,
    completedSceneIds: Set<String>?,
    favoritesReady: Boolean,
    onPlayNext: (SceneCardModel) -> Unit,
    onPlaySelection: (String, List<SceneCardModel>) -> Unit,
    isFoldLikeLayout: Boolean,
    inputText: String,
    onInputTextChange: (String) -> Unit,
    recentSearchTerms: List<RecentSearchTerm>,
    onSubmitSearch: (String) -> Unit,
    onSearchFavoriteChange: (RecentSearchTerm) -> Unit,
    onClearInput: () -> Unit,
    sortOptions: List<StashExploreSortOption>,
    pageSizeOptions: List<Int>,
    pageState: StashExplorePageState,
    exploreGridState: LazyGridState,
    exploreListState: LazyListState,
    onSelectSort: (StashExploreSortOption) -> Unit,
    onToggleSortDirection: () -> Unit,
    onSelectPageSize: (Int) -> Unit,
    isConfigured: Boolean,
    serverProfile: StashServerProfile?,
    favoriteSceneIds: Set<String>,
    watchLaterSceneIds: Set<String>,
    queueSceneIds: Set<String>,
    savedFilterCount: Int,
    onOpenSavedFilters: () -> Unit,
    onOpenUnifiedFilter: () -> Unit,
    onOpenTagFilter: () -> Unit,
    onOpenDateDurationPlaybackFilter: () -> Unit,
    onOpenRatingMediaFormatFilter: () -> Unit,
    onOpenLocalLibraryFilter: () -> Unit,
    onClearTags: () -> Unit,
    onClearDateRange: () -> Unit,
    onClearDurationRange: () -> Unit,
    onClearOCounter: () -> Unit,
    onClearPlaybackState: () -> Unit,
    onClearRatingRange: () -> Unit,
    onClearMediaFormat: () -> Unit,
    onClearLocalFavoriteOnly: () -> Unit,
    onClearSavedFilter: () -> Unit,
    onClearRandomShuffle: () -> Unit,
    onToggleRandomShuffle: () -> Unit,
    onDeleteSelectedScenes: suspend (List<String>, StashSceneDeleteOptions) -> SceneBulkDeleteResult,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenSettings: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenScene: (String, List<SceneCardModel>, Boolean) -> Unit,
) {
    val visualPolicy = stashDiscoveryVisualPolicy()
    val horizontalPadding = if (isFoldLikeLayout) {
        visualPolicy.expandedHorizontalPaddingDp.dp
    } else {
        visualPolicy.compactHorizontalPaddingDp.dp
    }
    val gridGap = visualPolicy.gridItemGapDp.dp
    val bottomContentPadding = visualPolicy.gridBottomPaddingDp.dp
    var columns by routeState::columns
    var hideCompleted by routeState::hideCompleted
    val ready = (!hideCompleted || completedSceneIds != null) && (!pageState.videoFilter.localFavoriteOnly || favoritesReady)
    val results = remember(
        ready, pageState.results, pageState.videoFilter.localFavoriteOnly, favoriteSceneIds, hideCompleted, completedSceneIds,
    ) {
        if (!ready) emptyList() else pageState.results
            .applyLocalFavoriteFilter(pageState.videoFilter.localFavoriteOnly, favoriteSceneIds)
            .visibleForPlayback(hideCompleted, completedSceneIds.orEmpty())
    }
    val titleLabel = stashString(R.string.library_title)
    val tagLabel = stashString(R.string.library_tag)
    val tagOptions = routeState.tagOptionsState.options
    val suggestions = remember(inputText, results, tagOptions, titleLabel, tagLabel) {
        videoSearchSuggestions(inputText, results, titleLabel, tagLabel, tagOptions)
    }
    val totalCount = pageState.totalCount
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val showSupportingChrome = showExploreSupportingChrome(isLandscape)
    var controlsExpanded by rememberSaveable { mutableStateOf(defaultExploreControlsExpanded(isLandscape)) }
    val showControls = controlsExpanded
    val visibleResultIds = remember(results) { results.map { it.id } }
    var selectionState by remember { mutableStateOf(SceneSelectionState()) }
    var viewMode by routeState::viewMode
    var deleteConfirmation by remember { mutableStateOf(SceneBulkDeleteConfirmationState.Hidden) }
    val scope = rememberCoroutineScope()
    val pendingReturn = remember { routeState.returnAnchors }
    val actions = librarySceneActions(favoriteSceneIds, watchLaterSceneIds, queueSceneIds, snackbarHostState, onPlayNext)

    fun rememberPosition(sceneId: String? = null) {
        val positions = if (viewMode == StashScenesViewMode.Grid) {
            exploreGridState.layoutInfo.visibleItemsInfo.mapNotNull {
                val id = visibleResultIds.getOrNull(it.index) ?: return@mapNotNull null
                LibraryAnchor(id, it.index, it.offset.y)
            }
        } else {
            exploreListState.layoutInfo.visibleItemsInfo.mapNotNull {
                val id = visibleResultIds.getOrNull(it.index) ?: return@mapNotNull null
                LibraryAnchor(id, it.index, it.offset)
            }
        }
        routeState.returnAnchors = orderedLibraryAnchors(positions, sceneId)
    }

    LaunchedEffect(ready, visibleResultIds, pendingReturn) {
        if (!ready || pendingReturn.isEmpty() || routeState.returnAnchors != pendingReturn) return@LaunchedEffect
        val target = resolveLibraryAnchor(pendingReturn, visibleResultIds) ?: return@LaunchedEffect
        routeState.returnAnchors = emptyList()
        if (viewMode == StashScenesViewMode.Grid) {
            if (!exploreGridState.isScrollInProgress) exploreGridState.scrollToItem(target.index, -target.offset)
        } else {
            if (!exploreListState.isScrollInProgress) exploreListState.scrollToItem(target.index, -target.offset)
        }
    }

    BackHandler(selectionState.isActive) { selectionState = selectionState.clear() }
    var initialized by remember { mutableStateOf(false) }

    LaunchedEffect(
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
        hideCompleted,
    ) {
        if (initialized) {
            routeState.returnAnchors = emptyList()
            exploreGridState.requestScrollToItem(0)
            exploreListState.requestScrollToItem(0)
        }
        initialized = true
        selectionState = selectionState.clear()
    }

    LaunchedEffect(visibleResultIds, ready, pageState.isLoading, pageState.error) {
        if (ready) {
            selectionState = selectionState.reconcileLoadedResults(
                visibleIds = visibleResultIds,
                transient = pageState.isLoading || pageState.error != null,
            )
        }
    }

    SceneBulkDeleteConfirmationDialog(
        state = deleteConfirmation,
        onDeleteFileChange = { deleteConfirmation = deleteConfirmation.withDeleteFile(it) },
        onDeleteGeneratedChange = { deleteConfirmation = deleteConfirmation.withDeleteGenerated(it) },
        onCancel = { deleteConfirmation = deleteConfirmation.dismiss() },
        onDelete = {
            val selectedIds = deleteConfirmation.sceneIds
            val deleteOptions = deleteConfirmation.deleteOptions
            deleteConfirmation = deleteConfirmation.deleting()
            scope.launch {
                val result = runCatching { onDeleteSelectedScenes(selectedIds, deleteOptions) }.getOrElse { throwable ->
                    SceneBulkDeleteResult(
                        requestedSceneIds = selectedIds,
                        deletedSceneIds = emptySet(),
                        failedSceneIds = selectedIds.associateWith {
                            redactStashCredentialText(throwable.message ?: stashString(R.string.auto_kr_0411))
                        },
                    )
                }
                selectionState = selectionState.afterBulkDelete(result)
                deleteConfirmation = deleteConfirmation.dismiss()
                snackbarHostState.showSnackbar(result.koreanSummary)
            }
        },
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = horizontalPadding, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showSupportingChrome) {
                    Text(
                        stashString(R.string.navigation_explore_label),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
                if (showControls && !selectionState.isActive) {
                    StashDiscoverySearchInput(
                        value = inputText,
                        enabled = isConfigured,
                        onValueChange = onInputTextChange,
                        onClear = onClearInput,
                        recentSearchTerms = recentSearchTerms,
                        suggestions = suggestions,
                        onSubmit = onSubmitSearch,
                        onFavoriteChange = onSearchFavoriteChange,
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                IconButton(onClick = { controlsExpanded = !controlsExpanded }) {
                    Icon(
                        imageVector = if (controlsExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stashString(if (controlsExpanded) R.string.explore_hide_controls else R.string.explore_show_controls),
                    )
                }
            }

            if (showControls) {
                StashScenesToolbar(
                    horizontalPadding = horizontalPadding,
                    isConfigured = isConfigured,
                    hideCompleted = hideCompleted,
                    onToggleHideCompleted = { hideCompleted = !hideCompleted },
                    sortValue = pageState.sortOption.label,
                    sortOptions = sortOptions,
                    sortOptionLabel = { it.label },
                    onSelectSort = onSelectSort,
                    sortDirectionLabel = directionLabel(pageState.sortDirection),
                    sortDirection = pageState.sortDirection,
                    onToggleSortDirection = onToggleSortDirection,
                    pageSizeValue = stashString(R.string.auto_kr_0414, pageState.pageSize),
                    pageSizeOptions = pageSizeOptions,
                    onSelectPageSize = onSelectPageSize,
                    videoFilter = pageState.videoFilter,
                    savedFilterCount = savedFilterCount,
                    onOpenSavedFilters = onOpenSavedFilters,
                    onOpenFilter = onOpenUnifiedFilter,
                    onOpenTagFilter = onOpenTagFilter,
                    onOpenDateDurationPlaybackFilter = onOpenDateDurationPlaybackFilter,
                    onOpenRatingMediaFormatFilter = onOpenRatingMediaFormatFilter,
                    onOpenLocalLibraryFilter = onOpenLocalLibraryFilter,
                    onToggleRandomShuffle = onToggleRandomShuffle,
                    viewMode = viewMode,
                    onToggleViewMode = {
                        viewMode = if (viewMode == StashScenesViewMode.Grid) StashScenesViewMode.List else StashScenesViewMode.Grid
                    },
                    selectionCount = selectionState.selectedCount,
                    visibleCount = results.size,
                    onClearSelection = { selectionState = selectionState.clear() },
                    onSelectAll = { selectionState = selectionState.selectVisibleScenes(visibleResultIds) },
                    onInvertSelection = { selectionState = selectionState.invertVisibleSelection(visibleResultIds) },
                    onPlaySelection = {
                        selectionState.toolbarPlaybackRequest(results)?.let { request ->
                            rememberPosition()
                            val selectionOnly = selectionState.isActive
                            selectionState = request.nextSelectionState
                            if (selectionOnly) {
                                onPlaySelection(request.startSceneId, request.scenes)
                            } else {
                                onOpenScene(request.startSceneId, request.scenes, pageState.videoFilter.randomShuffle)
                            }
                        }
                    },
                    onDeleteSelection = { deleteConfirmation = deleteConfirmation.request(selectionState.selectedSceneIds) },
                )
            }

            if (showControls && !selectionState.isActive) StashActiveVideoFilterChipsRow(
                videoFilter = pageState.videoFilter,
                horizontalPadding = horizontalPadding,
                onTagClick = onOpenTagFilter,
                onClearTags = onClearTags,
                onDateDurationPlaybackClick = onOpenDateDurationPlaybackFilter,
                onClearDateRange = onClearDateRange,
                onClearDurationRange = onClearDurationRange,
                onClearOCounter = onClearOCounter,
                onClearPlaybackState = onClearPlaybackState,
                onRatingMediaFormatClick = onOpenRatingMediaFormatFilter,
                onClearRatingRange = onClearRatingRange,
                onClearMediaFormat = onClearMediaFormat,
                onLocalLibraryClick = onOpenLocalLibraryFilter,
                onClearLocalFavoriteOnly = onClearLocalFavoriteOnly,
                onClearSavedFilter = onClearSavedFilter,
                onRandomShuffleClick = onToggleRandomShuffle,
                onClearRandomShuffle = onClearRandomShuffle,
            )

            if (showControls && isConfigured) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val heading = if (pageState.activeFilterCount > 0 || hideCompleted) {
                            R.string.library_results
                        } else {
                            R.string.library_all_videos
                        }
                        Text(
                            stashString(heading),
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (hideCompleted || pageState.videoFilter.localFavoriteOnly || totalCount == null) {
                                stashString(R.string.library_loaded_count, results.size)
                            } else {
                                stashString(R.string.library_page_count, results.size, totalCount)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (viewMode == StashScenesViewMode.Grid) {
                        StashGridDensity(columns, onColumnsChange = { columns = it })
                    }
                }
            }

            when {
                !isConfigured -> StashEmptyState(
                    state = StashEmptyStateModel(
                        title = stashString(R.string.auto_kr_0415),
                        message = stashString(R.string.explore_requires_server_message),
                        primaryActionLabel = stashString(R.string.auto_kr_0270),
                    ),
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    onPrimaryAction = onOpenSettings,
                )
                !pageState.hasExploreIntent -> StashEmptyState(
                    state = StashEmptyStateModel(
                        title = stashString(R.string.explore_empty_prompt_title),
                        message = stashString(R.string.explore_empty_prompt_message),
                    ),
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                )
                !ready || (pageState.isLoading && results.isEmpty()) -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                pageState.error != null && results.isEmpty() -> StashErrorState(
                    state = StashErrorStateModel(
                        title = stashString(R.string.explore_load_failed_title),
                        message = pageState.error,
                        secondaryActionLabel = stashString(R.string.auto_kr_0270),
                    ),
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    onRetry = onRetry,
                    onSecondaryAction = onOpenSettings,
                )
                else -> Box(Modifier.fillMaxSize()) {
                    @Composable
                    fun Card(scene: SceneCardModel) {
                        LibrarySceneCard(
                            scene = scene,
                            thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile),
                            actions = actions,
                            listView = viewMode == StashScenesViewMode.List,
                            compact = viewMode == StashScenesViewMode.Grid && columns >= 3 && !isFoldLikeLayout,
                            isSelected = scene.id in selectionState.selectedSceneIds,
                            selecting = selectionState.isActive,
                            onSelect = {
                                controlsExpanded = true
                                selectionState = selectionState.selectFromLongPress(scene.id)
                            },
                            onClick = {
                                val tapResult = selectionState.handleCardTap(scene.id)
                                selectionState = tapResult.state
                                if (tapResult.shouldOpenScene) {
                                    rememberPosition(scene.id)
                                    onOpenScene(scene.id, results, pageState.videoFilter.randomShuffle)
                                }
                            },
                        )
                    }
                    val padding = PaddingValues(start = horizontalPadding, end = horizontalPadding, bottom = bottomContentPadding)
                    val label: (Int) -> String = { index ->
                        val scene = results[index]
                        when (pageState.sortOption.sort) {
                            "duration" -> scene.durationText.ifBlank { scene.title }
                            "studio" -> scene.studio.ifBlank { scene.title }
                            else -> scene.title
                        }
                    }
                    val rail = Modifier.align(Alignment.CenterEnd)
                    if (viewMode == StashScenesViewMode.Grid) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = exploreGridState,
                            modifier = Modifier.fillMaxWidth().stashGridPinch(columns, { columns = it }, exploreGridState),
                            contentPadding = padding,
                            verticalArrangement = Arrangement.spacedBy(gridGap),
                            horizontalArrangement = Arrangement.spacedBy(gridGap),
                        ) {
                            items(results, key = { it.id }) { scene -> Card(scene) }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                ExploreFooter(pageState, results.isEmpty(), onRetry, onLoadMore)
                            }
                        }
                        StashFastScrollRail(exploreGridState, results.size, label, rail)
                    } else {
                        LazyColumn(
                            state = exploreListState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = padding,
                            verticalArrangement = Arrangement.spacedBy(gridGap),
                        ) {
                            lazyItems(results, key = { it.id }) { scene -> Card(scene) }
                            item { ExploreFooter(pageState, results.isEmpty(), onRetry, onLoadMore) }
                        }
                        StashFastScrollRail(exploreListState, results.size, label, rail)
                    }
                }
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ExploreFooter(
    pageState: StashExplorePageState,
    visibleEmpty: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            pageState.isLoading -> CircularProgressIndicator()
            pageState.error != null -> StashSecondaryButton(text = stashString(R.string.auto_kr_0031), onClick = onRetry)
            pageState.hasMore -> StashSecondaryButton(text = stashString(R.string.auto_kr_0418), onClick = onLoadMore)
            visibleEmpty && pageState.results.isNotEmpty() -> Text(stashString(R.string.library_empty_filtered))
            visibleEmpty -> StashEmptyState(
                state = StashEmptyStateModel(
                    title = stashString(R.string.explore_no_results_title),
                    message = stashString(R.string.explore_no_results_message),
                ),
            )
            else -> Text(stashString(R.string.auto_kr_0528), style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun directionLabel(direction: StashSortDirection): String = when (direction) {
    StashSortDirection.Desc -> stashString(R.string.auto_kr_0422)
    StashSortDirection.Asc -> stashString(R.string.auto_kr_0423)
}
