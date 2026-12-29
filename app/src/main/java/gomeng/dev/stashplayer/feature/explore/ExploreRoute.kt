package gomeng.dev.stashplayer.feature.explore

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterAction
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryRandomShuffleAction
import gomeng.dev.stashplayer.core.discovery.clearStashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.dismiss
import gomeng.dev.stashplayer.core.discovery.open
import gomeng.dev.stashplayer.core.local.RecentSearchTerm
import gomeng.dev.stashplayer.core.local.applyLocalFavoriteFilter
import gomeng.dev.stashplayer.core.model.LibraryAnchor
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneSelectionState
import gomeng.dev.stashplayer.core.model.StashExplorePageState
import gomeng.dev.stashplayer.core.model.StashExploreSortOption
import gomeng.dev.stashplayer.core.model.StashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.StashSceneDeleteOptions
import gomeng.dev.stashplayer.core.model.StashScenesViewMode
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.afterBulkDelete
import gomeng.dev.stashplayer.core.model.defaultExploreControlsExpanded
import gomeng.dev.stashplayer.core.model.defaultStashExplorePageSizeOptions
import gomeng.dev.stashplayer.core.model.defaultStashExploreSortOptions
import gomeng.dev.stashplayer.core.model.initialFromPersisted
import gomeng.dev.stashplayer.core.model.localizedSummary
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.model.shouldLoadExploreResultsFromServer
import gomeng.dev.stashplayer.core.model.shouldUseLocalFavoriteExploreResults
import gomeng.dev.stashplayer.core.model.showExploreSupportingChrome
import gomeng.dev.stashplayer.core.model.toPersistedFilterState
import gomeng.dev.stashplayer.core.model.videoSearchSuggestions
import gomeng.dev.stashplayer.core.model.visibleForPlayback
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueueContinuation
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneCard
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import gomeng.dev.stashplayer.core.ui.components.StashActiveVideoFilterChipsRow
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.components.librarySceneActions
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.stashGridPinch
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import gomeng.dev.stashplayer.core.ui.discovery.StashScenesToolbar
import gomeng.dev.stashplayer.core.ui.discovery.VideoFilterPanel
import gomeng.dev.stashplayer.core.ui.discovery.VideoFilterPanelState
import gomeng.dev.stashplayer.core.ui.discovery.librarySortLabel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.feature.library.libraryGutter
import gomeng.dev.stashplayer.feature.library.withLibraryUpdates
import java.io.IOException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val SEARCH_DEBOUNCE_MS = 500L

internal data class ExploreRouteResetLoadKey(
    val profileRevision: Int,
    val query: String,
    val sortOption: StashExploreSortOption,
    val sortDirection: StashSortDirection,
    val pageSize: Int,
    val videoFilter: StashVideoFilterState,
    val reloadToken: Int,
    val sourceRevision: Int = 0,
)

internal class ExploreRouteStateViewModel : ViewModel() {
    var columns by mutableIntStateOf(2)
    var hideCompleted by mutableStateOf(false)
    var viewMode by mutableStateOf(StashScenesViewMode.Grid)
    var returnAnchors: List<LibraryAnchor> = emptyList()
    var selection by mutableStateOf(SceneSelectionState())
    var lastCriteria: ExploreCriteria? = null
    var beforeRecommendations by mutableStateOf<StashExplorePageState?>(null)
    val showingRecommendations get() = beforeRecommendations != null
    var suggestionSource: List<SceneCardModel> = emptyList()
    var composing by mutableStateOf(false)
    var inputText by mutableStateOf("")
    var pageState by mutableStateOf(StashExplorePageState.initial(defaultStashExploreSortOptions().first()))
    var didApplyPersistedExploreState by mutableStateOf(false)
    var reloadToken by mutableIntStateOf(0)
    var requestSerial by mutableLongStateOf(0L)
    val filterPanel = VideoFilterPanelState()
    var lastServerResetLoadKey by mutableStateOf<ExploreRouteResetLoadKey?>(null)
    var lastLocalFavoriteResetLoadKey by mutableStateOf<ExploreRouteResetLoadKey?>(null)

    fun changeConditions(updated: StashExplorePageState) {
        val prior = beforeRecommendations ?: pageState
        val unchanged = prior.criteria(false, false) == updated.criteria(false, false)
        if (!unchanged || showingRecommendations) requestSerial++
        // A no-op reset must retain the loaded page. Recommendation cards never belong to a
        // server query, even when the selected sort happens to match their default order.
        pageState = when {
            unchanged -> prior.copy(videoFilter = updated.videoFilter)
            showingRecommendations -> updated.withVideoFilter(updated.videoFilter)
            else -> updated
        }
        beforeRecommendations = null
    }

    fun clearTransientLoading() {
        requestSerial++
        composing = false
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
    initialRecommendations: List<SceneCardModel>? = null,
    onRecommendationsHandled: () -> Unit = {},
    requestSearchFocus: Boolean = false,
    onSearchFocusHandled: () -> Unit = {},
    deletedSceneIds: Set<String> = emptySet(),
    onManageScene: ((String) -> Unit)? = null,
    onRestartScene: ((String, List<SceneCardModel>, PlayerPlaybackQueueContinuation?) -> Unit)? = null,
) {
    val sortOptions = remember { defaultStashExploreSortOptions() }
    val pageSizeOptions = remember { defaultStashExplorePageSizeOptions() }
    val routeState: ExploreRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    val localRepository = LocalStashSession.current.library
    val profile = LocalStashSession.current.active
    val currentProfile by rememberUpdatedState(profile)
    val currentDeletedIds by rememberUpdatedState(deletedSceneIds)
    val edits = LocalEditedScenes.current
    val localFavorites by localRepository.favoriteSceneIds.collectAsStateWithLifecycle(initialValue = null)
    val favoriteSceneIds = localFavorites.orEmpty()
    val completedSceneIds by localRepository.completedSceneIds.collectAsStateWithLifecycle(initialValue = null)
    val favoriteScenes by localRepository.favoriteScenes.collectAsStateWithLifecycle(initialValue = null)
    val watchLaterSceneIds by localRepository.watchLaterSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val queueSceneIds by localRepository.queueSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val savedVideoFilters by localRepository.savedVideoFilters.collectAsStateWithLifecycle(initialValue = emptyList())
    val persistedExploreFilterState by remember(localRepository) {
        localRepository.persistedExploreFilterState.catch {
            if (it !is IOException) throw it
            emit(StashPersistedExploreFilterState())
        }
    }.collectAsStateWithLifecycle(initialValue = null)
    val recentExploreFilters by localRepository.recentExploreVideoFilters.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentSearchTerms by remember(localRepository) {
        localRepository.recentSearchTerms.catch { if (it is IOException) emit(emptyList()) else throw it }
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var inputText by routeState::inputText
    var pageState by routeState::pageState
    var didApplyPersistedExploreState by routeState::didApplyPersistedExploreState
    var reloadToken by routeState::reloadToken
    var requestSerial by routeState::requestSerial
    val snackbarHostState = LocalSnackbarHostState.current
    val exploreGridState = rememberLazyGridState()
    val exploreListState = rememberLazyListState()
    val viewport = rememberExploreViewport(
        routeState, localRepository.storage.id, exploreGridState, exploreListState,
    )

    fun loadPage(page: Int, reset: Boolean = false) {
        val active = profile ?: return
        val snapshot = pageState
        if (!shouldLoadExploreResultsFromServer(snapshot.query, snapshot.videoFilter) || routeState.showingRecommendations) return
        if (!reset && (snapshot.isLoading || !snapshot.hasMore)) return
        val requestId = ++requestSerial
        val requested = snapshot.criteria(hideCompleted = false, recommended = false)
        pageState = snapshot.loading()
        scope.launch {
            val response = runCatching {
                StashGraphQlClient(active).findSceneCardsPage(
                    perPage = snapshot.pageSize,
                    page = page,
                    query = snapshot.query.ifBlank { null },
                    sort = snapshot.sortOption.sort,
                    direction = snapshot.sortDirection,
                    videoFilter = snapshot.videoFilter,
                )
            }
            currentCoroutineContext().ensureActive()
            if (requestId != requestSerial || currentProfile != active ||
                pageState.criteria(false, routeState.showingRecommendations) != requested
            ) return@launch
            pageState = response.fold(
                onSuccess = { result ->
                    val updated = if (page == 1) {
                        pageState.withFirstPage(result.scenes, result.totalCount, snapshot.pageSize)
                    } else {
                        pageState.withNextPage(result.scenes, result.totalCount, snapshot.pageSize)
                    }
                    updated.withoutDeletedItems(currentDeletedIds)
                },
                onFailure = {
                    pageState.failed(redactStashCredentialText(it.message ?: stashString(R.string.auto_kr_0518)))
                },
            )
        }
    }

    fun closeRecommendations() {
        val previous = routeState.beforeRecommendations ?: return
        routeState.beforeRecommendations = null
        requestSerial++
        pageState = previous.withoutDeletedItems(currentDeletedIds)
        inputText = previous.query
    }

    fun applyExploreFilterAction(
        action: StashDiscoveryFilterAction,
        saveRecent: Boolean = action.shouldPromoteRecent,
    ) {
        if (action.shouldReload) {
            routeState.changeConditions(pageState.withFilterLinkOrResults(action.videoFilter))
        }
        if (saveRecent) {
            scope.launch {
                try {
                    localRepository.saveRecentExploreVideoFilter(action.videoFilter)
                } catch (_: IOException) {
                    snackbarHostState.showSnackbar(stashString(R.string.renewal_library_filter_save_failed))
                }
            }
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
            routeState.changeConditions(pageState.withQuery(query))
        }
        if (changed || explicit) saveSearchTerm(query)
    }

    LaunchedEffect(inputText, routeState.composing, didApplyPersistedExploreState) {
        if (didApplyPersistedExploreState && !routeState.composing) {
            delay(SEARCH_DEBOUNCE_MS)
            submitSearch(inputText)
        }
    }

    LaunchedEffect(persistedExploreFilterState) {
        val persisted = persistedExploreFilterState ?: return@LaunchedEffect
        if (!didApplyPersistedExploreState) {
            val restored = StashExplorePageState.initialFromPersisted(sortOptions, pageSizeOptions, persisted)
            pageState = viewport.restoreSort(restored)
            routeState.columns = persisted.columns
            routeState.hideCompleted = persisted.hideCompleted
            routeState.viewMode = if (persisted.listView) StashScenesViewMode.List else StashScenesViewMode.Grid
            inputText = restored.query
            didApplyPersistedExploreState = true
        }
    }

    LaunchedEffect(initialRecommendations, didApplyPersistedExploreState) {
        if (!didApplyPersistedExploreState) return@LaunchedEffect
        val recommendations = initialRecommendations?.distinctBy { it.id } ?: return@LaunchedEffect
        requestSerial++
        if (!routeState.showingRecommendations) routeState.beforeRecommendations = pageState.copy(isLoading = false)
        inputText = ""
        pageState = StashExplorePageState.initial(sortOptions.first())
            .withFirstPage(recommendations, recommendations.size, recommendations.size.coerceAtLeast(1))
        onRecommendationsHandled()
    }

    LaunchedEffect(deletedSceneIds) {
        pageState = pageState.withoutDeletedItems(deletedSceneIds)
        routeState.beforeRecommendations = routeState.beforeRecommendations?.withoutDeletedItems(deletedSceneIds)
    }
    val persisted = (routeState.beforeRecommendations ?: pageState).toPersistedFilterState().copy(
        columns = routeState.columns, hideCompleted = routeState.hideCompleted,
        listView = routeState.viewMode == StashScenesViewMode.List,
    )
    LaunchedEffect(didApplyPersistedExploreState, persisted) {
        if (!didApplyPersistedExploreState) return@LaunchedEffect
        try {
            localRepository.saveExploreFilterState(persisted)
        } catch (_: IOException) {
            snackbarHostState.showSnackbar(stashString(R.string.renewal_library_filter_save_failed))
        }
    }

    LaunchedEffect(
        profile,
        routeState.showingRecommendations,
        didApplyPersistedExploreState,
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
        reloadToken,
    ) {
        if (
            profile != null && !routeState.showingRecommendations && initialRecommendations == null &&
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
                videoFilter = pageState.videoFilter.copy(savedFilter = null),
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
        routeState.showingRecommendations,
        didApplyPersistedExploreState,
        pageState.query,
        pageState.sortOption,
        pageState.sortDirection,
        pageState.pageSize,
        pageState.videoFilter,
    ) {
        val favorites = favoriteScenes ?: return@LaunchedEffect
        if (!routeState.showingRecommendations && didApplyPersistedExploreState && shouldUseLocalFavoriteExploreResults(pageState.query, pageState.videoFilter)) {
            val resetLoadKey = ExploreRouteResetLoadKey(
                profileRevision = 0,
                query = pageState.query,
                sortOption = pageState.sortOption,
                sortDirection = pageState.sortDirection,
                pageSize = pageState.pageSize,
                videoFilter = pageState.videoFilter.copy(savedFilter = null),
                reloadToken = 0,
                sourceRevision = favorites.hashCode(),
            )
            if (routeState.lastLocalFavoriteResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastLocalFavoriteResetLoadKey = resetLoadKey
                requestSerial += 1L
                pageState = pageState.withLocalFavorites(favorites).withoutDeletedItems(currentDeletedIds)
            }
        }
    }

    VideoFilterPanel(
        state = routeState.filterPanel,
        videoFilter = pageState.videoFilter,
        recentFilters = recentExploreFilters,
        savedFilters = savedVideoFilters,
        onApply = ::applyExploreFilterAction,
    )

    ExploreContent(
        routeState = routeState,
        viewport = viewport,
        requestSearchFocus = requestSearchFocus,
        onSearchFocusHandled = onSearchFocusHandled,
        onManageScene = onManageScene,
        onRestartScene = onRestartScene,
        onCloseRecommendations = ::closeRecommendations,
        onResetResults = { reveal ->
            inputText = ""
            if (reveal) routeState.hideCompleted = false
            routeState.changeConditions(pageState.withQuery("").withVideoFilter(StashVideoFilterState()))
        },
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
            if (pageState.query.isNotEmpty()) routeState.changeConditions(pageState.withQuery(""))
        },
        sortOptions = sortOptions,
        pageSizeOptions = pageSizeOptions,
        pageState = remember(pageState, edits, deletedSceneIds) {
            val clean = pageState.withoutDeletedItems(deletedSceneIds)
            clean.copy(results = clean.results.withLibraryUpdates(edits, emptySet()))
        },
        exploreGridState = exploreGridState,
        exploreListState = exploreListState,
        onSelectSort = { option ->
            routeState.changeConditions(pageState.withServerSort(option))
        },
        onToggleSortDirection = {
            val nextDirection = if (pageState.sortDirection == StashSortDirection.Desc) {
                StashSortDirection.Asc
            } else {
                StashSortDirection.Desc
            }
            routeState.changeConditions(pageState.withSortDirection(nextDirection))
        },
        onSelectPageSize = { pageSize ->
            if (pageSize != pageState.pageSize) {
                routeState.changeConditions(pageState.withPageSize(pageSize))
            }
        },
        isConfigured = profile != null,
        serverProfile = profile,
        favoriteSceneIds = favoriteSceneIds,
        watchLaterSceneIds = watchLaterSceneIds,
        queueSceneIds = queueSceneIds,
        savedFilterCount = savedVideoFilters.size,
        filterPanel = routeState.filterPanel,
        onClearSection = { section ->
            if (section == StashDiscoveryFilterSection.RandomShuffle) {
                routeState.changeConditions(pageState.withoutRandomSort())
            } else applyExploreFilterAction(clearStashDiscoveryFilterSection(pageState.videoFilter, section), saveRecent = false)
        },
        onToggleRandomShuffle = {
            if (pageState.sortOption.id == "random") {
                routeState.changeConditions(pageState.withServerSort(sortOptions.first { it.id == "random" }))
            } else applyExploreFilterAction(applyStashDiscoveryRandomShuffleAction(pageState.videoFilter))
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
                    pageState = pageState.withoutDeletedItems(result.deletedSceneIds)
                    runCatching { localRepository.removeScenesFromLocalSnapshots(result.deletedSceneIds) }.onFailure {
                        currentCoroutineContext().ensureActive()
                        scope.launch { snackbarHostState.showSnackbar(stashString(R.string.renewal_library_queue_change_failed)) }
                    }
                }
                result
            }
        },
        onRetry = {
            if (pageState.totalCount == null) {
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
        onOpenScene = { sceneId, scenes ->
            // Server results and local favorites already have their seeded order, even on the last page.
            onOpenScene(
                sceneId, scenes, false,
                pageState.continuation(routeState.hideCompleted, routeState.showingRecommendations),
            )
        },
    )
}

@Composable
private fun ExploreContent(
    routeState: ExploreRouteStateViewModel,
    viewport: ExploreViewport,
    requestSearchFocus: Boolean,
    onSearchFocusHandled: () -> Unit,
    onManageScene: ((String) -> Unit)?,
    onRestartScene: ((String, List<SceneCardModel>, PlayerPlaybackQueueContinuation?) -> Unit)?,
    onCloseRecommendations: () -> Unit,
    onResetResults: (Boolean) -> Unit,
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
    filterPanel: VideoFilterPanelState,
    onClearSection: (StashDiscoveryFilterSection) -> Unit,
    onToggleRandomShuffle: () -> Unit,
    onDeleteSelectedScenes: suspend (List<String>, StashSceneDeleteOptions) -> SceneBulkDeleteResult,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenSettings: () -> Unit,
    snackbarHostState: SnackbarHostState,
    onOpenScene: (String, List<SceneCardModel>) -> Unit,
) {
    val horizontalPadding = libraryGutter(isFoldLikeLayout)
    var columns by routeState::columns
    var hideCompleted by routeState::hideCompleted
    val gridGap = when (columns) { 4 -> 7.dp; 3 -> 9.dp; else -> 12.dp }
    val rowGap = when (columns) { 4 -> 14.dp; 3 -> 16.dp; else -> 20.dp }
    val bottomContentPadding = 28.dp
    val recommended = routeState.showingRecommendations
    val criteria = pageState.criteria(hideCompleted, recommended)
    val colors = MiuixTheme.colorScheme
    val ready = routeState.didApplyPersistedExploreState && (!hideCompleted || completedSceneIds != null) && (!pageState.videoFilter.localFavoriteOnly || favoritesReady)
    val results = remember(
        ready, pageState.results, pageState.videoFilter.localFavoriteOnly, favoriteSceneIds, hideCompleted, completedSceneIds,
    ) {
        if (!ready) emptyList() else pageState.results
            .applyLocalFavoriteFilter(pageState.videoFilter.localFavoriteOnly, favoriteSceneIds)
            .visibleForPlayback(hideCompleted, completedSceneIds.orEmpty())
    }
    val titleLabel = stashString(R.string.library_title)
    val tagLabel = stashString(R.string.library_tag)
    val tagOptions = routeState.filterPanel.tags.options
    LaunchedEffect(pageState.query, results) {
        if (results.isNotEmpty() && (pageState.query.isBlank() || routeState.suggestionSource.isEmpty())) {
            routeState.suggestionSource = results
        }
    }
    val suggestions = remember(inputText, results, tagOptions, titleLabel, tagLabel) {
        if (inputText.isBlank()) emptyList() else {
            val candidates = if (results === routeState.suggestionSource) results else results + routeState.suggestionSource
            videoSearchSuggestions(inputText, candidates, titleLabel, tagLabel, tagOptions)
        }
    }
    val totalCount = pageState.totalCount
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val showSupportingChrome = showExploreSupportingChrome(isLandscape)
    var controlsExpanded by rememberSaveable { mutableStateOf(defaultExploreControlsExpanded(isLandscape)) }
    val showControls = controlsExpanded || routeState.selection.isActive
    val visibleResultIds = remember(results) { results.map { it.id } }
    var selectionState by routeState::selection
    var viewMode by routeState::viewMode
    var deleteConfirmation by remember { mutableStateOf(SceneBulkDeleteConfirmationState.Hidden) }
    val scope = rememberCoroutineScope()
    val actions = librarySceneActions(
        favoriteSceneIds, watchLaterSceneIds, queueSceneIds, snackbarHostState, onPlayNext, onManageScene,
    )
    RestoreExploreViewport(viewport, routeState, criteria, visibleResultIds, ready, onLoadMore)
    fun rememberPosition(sceneId: String? = null) {
        routeState.returnAnchors = viewport.anchors(viewMode, visibleResultIds, sceneId)
    }
    BackHandler(selectionState.isActive && !deleteConfirmation.isVisible) { selectionState = selectionState.clear() }
    LaunchedEffect(requestSearchFocus) { if (requestSearchFocus) controlsExpanded = true }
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
        onDelete = delete@{
            if (!deleteConfirmation.canDelete) return@delete
            val selectedIds = deleteConfirmation.sceneIds
            val deleteOptions = deleteConfirmation.deleteOptions
            deleteConfirmation = deleteConfirmation.deleting()
            scope.launch {
                val result = runCatching { onDeleteSelectedScenes(selectedIds, deleteOptions) }.getOrElse { throwable ->
                    currentCoroutineContext().ensureActive()
                    SceneBulkDeleteResult(
                        requestedSceneIds = selectedIds,
                        deletedSceneIds = emptySet(),
                        failedSceneIds = selectedIds.associateWith {
                            redactStashCredentialText(throwable.message ?: stashString(R.string.auto_kr_0411))
                        },
                    )
                }
                currentCoroutineContext().ensureActive()
                if (routeState.lastCriteria == criteria) selectionState = selectionState.afterBulkDelete(result)
                deleteConfirmation = deleteConfirmation.dismiss()
                snackbarHostState.showSnackbar(result.localizedSummary)
            }
        },
    )

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(
            modifier = Modifier.fillMaxSize().cancelRestoreOnInput(viewport),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = if (isLandscape) 52.dp else 68.dp)
                    .padding(start = horizontalPadding, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showSupportingChrome) {
                    Text(
                        stashString(R.string.navigation_explore_label),
                        color = colors.onSurface, fontSize = if (currentWindowSizeDp().width < 370.dp) 23.sp else 30.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-.7).sp,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                }
                if (controlsExpanded) {
                    StashDiscoverySearchInput(
                        value = inputText,
                        enabled = isConfigured && routeState.didApplyPersistedExploreState,
                        requestFocus = requestSearchFocus && (routeState.didApplyPersistedExploreState || !isConfigured),
                        onFocusHandled = onSearchFocusHandled,
                        onComposing = { routeState.composing = it },
                        onValueChange = onInputTextChange,
                        onClear = onClearInput,
                        recentSearchTerms = recentSearchTerms,
                        suggestions = suggestions,
                        onSubmit = onSubmitSearch,
                        onFavoriteChange = onSearchFavoriteChange,
                        modifier = Modifier.weight(1f),
                        compact = true,
                    )
                    LibraryIconButton(
                        ImageVector.vectorResource(R.drawable.renewal_library_settings), stashString(R.string.navigation_settings_label), onOpenSettings,
                        Modifier.padding(start = 5.dp), background = colors.surfaceContainerHigh, size = 22.dp,
                    )
                } else {
                    Text(
                        stashString(R.string.explore_show_controls),
                        Modifier.weight(1f).clickable { controlsExpanded = true }.padding(vertical = 14.dp),
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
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
                    sortValue = if (pageState.videoFilter.randomShuffle) stashString(R.string.renewal_library_sort_random)
                        else librarySortLabel(pageState.sortOption.id, pageState.sortOption.label),
                    sortOptions = sortOptions,
                    sortOptionLabel = { librarySortLabel(it.id, it.label) },
                    randomSort = pageState.sortOption.id == "random",
                    onSelectSort = onSelectSort,
                    sortDirectionLabel = directionLabel(pageState.sortDirection),
                    sortDirection = pageState.sortDirection,
                    onToggleSortDirection = onToggleSortDirection,
                    pageSizeValue = stashString(R.string.auto_kr_0414, pageState.pageSize),
                    pageSizeOptions = pageSizeOptions,
                    onSelectPageSize = onSelectPageSize,
                    videoFilter = pageState.videoFilter,
                    savedFilterCount = savedFilterCount,
                    filterPanel = filterPanel,
                    onToggleRandomShuffle = onToggleRandomShuffle,
                    viewMode = viewMode,
                    onToggleViewMode = {
                        viewMode = if (viewMode == StashScenesViewMode.Grid) StashScenesViewMode.List else StashScenesViewMode.Grid
                    },
                    activeFilters = {
                        StashActiveVideoFilterChipsRow(
                            videoFilter = pageState.videoFilter,
                            horizontalPadding = horizontalPadding,
                            onCloseRecommendations = if (recommended) onCloseRecommendations else null,
                            randomSort = pageState.sortOption.id == "random",
                            onReset = if (pageState.hasQuery || pageState.videoFilter.activeFilterCount > 0) ({ onResetResults(false) }) else null,
                            onEditSection = filterPanel::open,
                            onClearSection = onClearSection,
                        )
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
                                onOpenScene(request.startSceneId, request.scenes)
                            }
                        }
                    },
                    onDeleteSelection = if (deleteConfirmation.isVisible) null else ({
                        deleteConfirmation = deleteConfirmation.request(visibleResultIds.filter { it in selectionState.selectedSceneIds })
                    }),
                )
            }

            if (showControls && isConfigured && !selectionState.isActive) {
                val conditionCount = pageState.videoFilter.copy(savedFilter = null, randomShuffle = false).activeFilterCount +
                    (if (pageState.hasQuery) 1 else 0) + (if (hideCompleted) 1 else 0)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = horizontalPadding).padding(bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        val heading = when {
                            recommended -> R.string.home_recommended_section_title
                            conditionCount > 0 -> R.string.library_results
                            else -> R.string.library_all_videos
                        }
                        Text(
                            stashString(heading), fontSize = 19.sp, color = colors.onSurface,
                            fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (totalCount == null) pluralStringResource(R.plurals.library_loaded_count, results.size, results.size)
                            else stashString(R.string.library_page_count, results.size, totalCount),
                            color = colors.onSurfaceVariantSummary, fontSize = 14.sp, lineHeight = 23.sp,
                        )
                        if (conditionCount > 0) Text(
                            stashString(R.string.renewal_library_conditions, conditionCount), fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary, lineHeight = 23.sp,
                        )
                    }
                    if (viewMode == StashScenesViewMode.Grid) {
                        StashGridDensity(columns, onColumnsChange = {
                            if (columns != it) {
                                viewport.retainGridRow(visibleResultIds)
                                columns = it
                            }
                        })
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
                pageState.error != null && pageState.totalCount == null -> StashErrorState(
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
                            explore = true,
                            thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile),
                            actions = actions,
                            listView = viewMode == StashScenesViewMode.List,
                            columns = if (viewMode == StashScenesViewMode.Grid) columns else 2,
                            first = scene.id == visibleResultIds.firstOrNull(),
                            last = scene.id == visibleResultIds.lastOrNull(),
                            onRestart = onRestartScene?.let { restart ->
                                {
                                    rememberPosition(scene.id)
                                    restart(scene.id, results, pageState.continuation(hideCompleted, recommended))
                                }
                            },
                            isSelected = scene.id in selectionState.selectedSceneIds,
                            selecting = selectionState.isActive,
                            onSelect = {
                                selectionState = selectionState.selectFromLongPress(scene.id)
                            },
                            onClick = {
                                val tapResult = selectionState.handleCardTap(scene.id)
                                selectionState = tapResult.state
                                if (tapResult.shouldOpenScene) {
                                    rememberPosition(scene.id)
                                    onOpenScene(scene.id, results)
                                }
                            },
                        )
                    }
                    val padding = PaddingValues(start = horizontalPadding, end = horizontalPadding, bottom = bottomContentPadding)
                    val label: (Int) -> String = { index -> results[index].fastScrollLabel(pageState.sortOption.sort) }
                    val rail = Modifier.align(Alignment.CenterEnd)
                    if (viewMode == StashScenesViewMode.Grid) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            state = exploreGridState,
                            modifier = Modifier.fillMaxWidth().stashGridPinch(columns, { columns = it }, exploreGridState),
                            contentPadding = padding,
                            verticalArrangement = Arrangement.spacedBy(rowGap),
                            horizontalArrangement = Arrangement.spacedBy(gridGap),
                        ) {
                            items(results, key = { it.id }) { scene -> Card(scene) }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                ExploreFooter(pageState, results.isEmpty(), onRetry, onLoadMore) { onResetResults(true) }
                            }
                        }
                        StashFastScrollRail(exploreGridState, results.size, label, rail)
                    } else {
                        LazyColumn(
                            state = exploreListState,
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = padding,
                        ) {
                            lazyItems(results, key = { it.id }) { scene -> Card(scene) }
                            item { ExploreFooter(pageState, results.isEmpty(), onRetry, onLoadMore) { onResetResults(true) } }
                        }
                        StashFastScrollRail(exploreListState, results.size, label, rail)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreFooter(
    pageState: StashExplorePageState,
    visibleEmpty: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onReset: () -> Unit,
) {
    val muted = MiuixTheme.colorScheme.onSurfaceVariantSummary
    Column(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (visibleEmpty && !pageState.isLoading) {
            Icon(Icons.Outlined.SearchOff, null, Modifier.size(34.dp), tint = muted)
            Text(stashString(R.string.renewal_library_no_matches), fontSize = 16.sp, color = muted)
            LibraryPill(stashString(R.string.renewal_library_show_all), onReset, primary = true)
        }
        when {
            pageState.isLoading -> CircularProgressIndicator()
            pageState.error != null -> LibraryPill(stashString(R.string.renewal_library_more_retry), onRetry, Modifier.fillMaxWidth())
            pageState.hasMore -> LibraryPill(stashString(R.string.renewal_library_more_videos), onLoadMore, Modifier.fillMaxWidth())
        }
    }
}

private fun directionLabel(direction: StashSortDirection): String = when (direction) {
    StashSortDirection.Desc -> stashString(R.string.auto_kr_0422)
    StashSortDirection.Asc -> stashString(R.string.auto_kr_0423)
}
