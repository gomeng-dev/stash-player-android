package gomeng.dev.stashplayer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.buildShortsRecommendationSignals
import gomeng.dev.stashplayer.core.model.rankShortsCandidates
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueueContinuation
import gomeng.dev.stashplayer.core.ui.components.DeveloperSupportCard
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneActions
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneCard
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.components.librarySceneActions
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.feature.library.LibraryHeader
import gomeng.dev.stashplayer.feature.library.LibraryHeading
import gomeng.dev.stashplayer.feature.library.libraryGutter
import gomeng.dev.stashplayer.feature.library.withLibraryUpdates
import gomeng.dev.stashplayer.feature.queue.buildQueuePlaybackRequest
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class HomeShelf(
    val id: String,
    val title: String,
    val scenes: List<SceneCardModel>,
    val resume: Boolean = false,
    val destination: HomeHubSectionId? = null,
)

@Composable
fun HomeRoute(
    isFoldLikeLayout: Boolean,
    onOpenScene: (String, List<SceneCardModel>, Boolean) -> Unit,
    onResumeScene: (String, List<SceneCardModel>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenShorts: () -> Unit,
    onOpenWatchLater: () -> Unit = onOpenQueue,
    onOpenSearch: () -> Unit = onOpenExplore,
    onOpenRecommendations: (List<SceneCardModel>) -> Unit = { onOpenExplore() },
    deletedSceneIds: Set<String> = emptySet(),
    onManageScene: ((String) -> Unit)? = null,
    onRestartScene: ((String, List<SceneCardModel>, PlayerPlaybackQueueContinuation?) -> Unit)? = null,
    onPlayNext: (SceneCardModel) -> Unit = {},
    onOpenShort: (SceneCardModel) -> Unit = { onOpenShorts() },
) {
    val context = LocalContext.current
    val settings = context.stashSettings
    val session = LocalStashSession.current
    val library = session.library
    val profile = session.active
    val edits = LocalEditedScenes.current
    val showPromo by settings.homeDeveloperPromoVisible.collectAsStateWithLifecycle(initialValue = null)
    val maxShortSeconds by settings.shortsMaxDurationSeconds.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    val queueSource by library.queueScenes.collectAsStateWithLifecycle(initialValue = null)
    val laterSource by library.watchLaterScenes.collectAsStateWithLifecycle(initialValue = null)
    val favoritesSource by library.favoriteScenes.collectAsStateWithLifecycle(initialValue = null)
    val historySource by library.playbackHistoryScenes.collectAsStateWithLifecycle(initialValue = null)
    val queue = remember(queueSource, edits, deletedSceneIds) { queueSource.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val later = remember(laterSource, edits, deletedSceneIds) { laterSource.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val favorites = remember(favoritesSource, edits, deletedSceneIds) { favoritesSource.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val history = remember(historySource, edits, deletedSceneIds) { historySource.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val interactionSource by library.shortsInteractions.collectAsStateWithLifecycle(initialValue = null)
    val interactions = interactionSource.orEmpty()
    val libraryReady = queueSource != null && laterSource != null && favoritesSource != null &&
        historySource != null && interactionSource != null && showPromo != null
    val (state, feed) = rememberHomeFeed(
        profile, favorites, interactions, maxShortSeconds, deletedSceneIds, libraryReady,
    )
    val snackbar = LocalSnackbarHostState.current
    val actions = librarySceneActions(
        remember(favorites) { favorites.map { it.id }.toSet() },
        remember(later) { later.map { it.id }.toSet() },
        remember(queue) { queue.map { it.id }.toSet() },
        snackbar, onPlayNext, onManageScene,
    )
    val shorts = remember(feed.shorts, interactions, actions.favoriteIds, actions.laterIds, state.seed) {
        val signals = buildShortsRecommendationSignals(interactions, actions.favoriteIds, actions.laterIds)
        rankShortsCandidates(feed.shorts.distinctBy { it.id }, signals, state.seed)
            .filterNot { it.explicitFeedback == ShortsExplicitFeedback.NotInterested }
            .take(3).map { it.scene }
    }
    val hero = remember(history, queue, later, feed.sections, favorites, deletedSceneIds) {
        selectHomeHeroScene(
            playbackHistoryScenes = history,
            queueScenes = queue,
            watchLaterScenes = later,
            serverScenes = feed.sections.flatMap { it.scenes },
            favoriteScenes = favorites,
        )
    }
    val shelves = remember(feed.sections, feed.recommended, queue, later, favorites, deletedSceneIds) {
        buildList {
            fun addLocal(id: HomeHubSectionId, scenes: List<SceneCardModel>) {
                if (scenes.isNotEmpty()) add(HomeShelf(id.name, homePreviewSectionTitle(id), scenes, destination = id))
            }
            addLocal(HomeHubSectionId.Recommended, feed.recommended)
            addLocal(HomeHubSectionId.Queue, queue)
            addLocal(HomeHubSectionId.WatchLater, later)
            addLocal(HomeHubSectionId.Favorites, favorites)
            for ((spec, scenes) in feed.sections) {
                val title = when (spec.id) {
                    "recently-released-scenes" -> stashString(R.string.renewal_library_recent_release)
                    "recently-added-scenes" -> stashString(R.string.renewal_library_recent_added)
                    "recently-updated-scenes" -> stashString(R.string.renewal_library_recent_updated)
                    else -> spec.title
                }
                add(HomeShelf(spec.id, title, scenes, spec.onlyResumable))
            }
        }
    }
    fun playQueue(shuffle: Boolean) {
        val request = buildQueuePlaybackRequest(queue, shuffle) ?: return
        onOpenScene(request.selectedSceneId, request.scenes, request.randomShuffle)
    }
    fun open(scene: SceneCardModel, shelf: HomeShelf) {
        if (shelf.resume) onResumeScene(scene.id, shelf.scenes) else onOpenScene(scene.id, shelf.scenes, false)
    }

    val gutter = libraryGutter(isFoldLikeLayout)
    val width = if (isFoldLikeLayout) 208.dp else (currentWindowSizeDp().width * .44f).coerceIn(142.dp, 185.dp)
    val listState = rememberLazyListState()
    var openShelfId by remember(session.saved) { mutableStateOf<String?>(null) }
    var requestedRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(feed.refreshing, requestedRefresh) {
        if (!feed.refreshing && requestedRefresh) {
            requestedRefresh = false
            if (feed.error == null) snackbar.showSnackbar(stashString(R.string.renewal_library_refreshed))
        }
    }
    val refresh = { requestedRefresh = true; state.refresh() }
    shelves.firstOrNull { it.id == openShelfId }?.let { shelf ->
        ModalBottomSheet(onDismissRequest = { openShelfId = null }) {
            Text(
                shelf.title, Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                color = MiuixTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
            LazyColumn(contentPadding = PaddingValues(16.dp)) {
                items(shelf.scenes, key = { it.id }) { scene ->
                    LibrarySceneCard(
                        scene, rememberStashThumbnailModel(scene.thumbnailUrl, profile), actions,
                        listView = true,
                        onRestart = onRestartScene?.let { restart ->
                            { openShelfId = null; restart(scene.id, shelf.scenes, null) }
                        },
                        onClick = { openShelfId = null; open(scene, shelf) },
                    )
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background)) {
        LibraryHeader(gutter, onOpenSettings, onOpenSearch)
        // Measuring an incomplete list would clamp the restored index before Room emits its shelves.
        if (session.saved != null && !libraryReady) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
            }
            return@Column
        }
        LazyColumn(
            state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            if (session.saved == null) {
                item { HomeStatus(Modifier.padding(horizontal = gutter), onSettings = onOpenSettings) }
                return@LazyColumn
            }
            item(key = "server") {
                HomeConnection(
                    profile = profile ?: session.saved, refreshing = feed.refreshing || profile == null,
                    failed = feed.error != null, modifier = Modifier.padding(horizontal = gutter).padding(bottom = 3.dp),
                    onRefresh = refresh, onSettings = onOpenSettings,
                )
            }
            if (feed.error != null) {
                item(key = "failure") {
                    HomeStatus(Modifier.padding(horizontal = gutter), onSettings = onOpenSettings, onRetry = refresh)
                }
            } else if (feed.sectionsLoaded && feed.sections.isEmpty()) {
                item(key = "empty") {
                    HomeStatus(Modifier.padding(horizontal = gutter), onSettings = onOpenSettings, onExplore = onOpenExplore)
                }
            }
            if (hero != null) {
                item(key = "hero") {
                    HomeHero(
                        scene = hero.scene, profile = profile, resume = hero.resumesPlaybackQueue,
                        actions = actions, wide = isFoldLikeLayout,
                        modifier = Modifier.padding(horizontal = gutter),
                        onRestart = onRestartScene?.let { restart -> { restart(hero.scene.id, hero.playbackScenes, null) } },
                        onPlay = {
                            if (hero.resumesPlaybackQueue) onResumeScene(hero.scene.id, hero.playbackScenes)
                            else onOpenScene(hero.scene.id, hero.playbackScenes, false)
                        },
                    )
                }
            }
            item(key = "shortcuts") {
                HomeShortcuts(gutter, queue.size, later.size, favorites.size) { action ->
                    when (action) {
                        HomeHubAction.PlayQueue -> playQueue(false)
                        HomeHubAction.ShuffleQueue -> playQueue(true)
                        HomeHubAction.OpenQueue -> onOpenQueue()
                        HomeHubAction.OpenWatchLater -> onOpenWatchLater()
                        HomeHubAction.OpenFavorites -> onOpenFavorites()
                        HomeHubAction.OpenExplore, HomeHubAction.OpenBrowse -> onOpenExplore()
                        HomeHubAction.OpenShorts -> onOpenShorts()
                        HomeHubAction.OpenSettings -> onOpenSettings()
                        HomeHubAction.RetryServerSections -> refresh()
                    }
                }
            }
            if (shorts.isNotEmpty()) {
                item(key = "shorts") {
                    HomeShorts(shorts, profile, Modifier.padding(horizontal = gutter).padding(top = 8.dp)) {
                        onOpenShort(shorts.first())
                    }
                }
            }
            items(shelves, key = { it.id }) { shelf ->
                HomeSceneShelf(
                    shelf, gutter, width, actions, profile,
                    onSeeAll = {
                        when (shelf.destination) {
                            HomeHubSectionId.Queue -> onOpenQueue()
                            HomeHubSectionId.WatchLater -> onOpenWatchLater()
                            HomeHubSectionId.Favorites -> onOpenFavorites()
                            HomeHubSectionId.Recommended -> onOpenRecommendations(shelf.scenes)
                            else -> openShelfId = shelf.id
                        }
                    },
                    onOpen = { open(it, shelf) },
                    onRestart = onRestartScene?.let { restart -> { scene -> restart(scene.id, shelf.scenes, null) } },
                )
            }
            if (feed.refreshing && !feed.sectionsLoaded && feed.sections.isEmpty()) {
                item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
                    }
                }
            }
            if (showPromo == true) {
                item(key = "promo") {
                    DeveloperSupportCard(Modifier.padding(horizontal = gutter).padding(top = 24.dp), dismissible = true)
                }
            }
        }
    }
}

@Composable
private fun HomeSceneShelf(
    shelf: HomeShelf,
    gutter: Dp,
    cardWidth: Dp,
    actions: LibrarySceneActions,
    profile: StashServerProfile?,
    onSeeAll: () -> Unit,
    onOpen: (SceneCardModel) -> Unit,
    onRestart: ((SceneCardModel) -> Unit)?,
) {
    Column(Modifier.padding(top = 16.dp)) {
        LibraryHeading(
            shelf.title, shelf.scenes.size.toString(), Modifier.padding(horizontal = gutter).padding(bottom = 4.dp),
            action = stashString(R.string.library_see_all), actionIcon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            trailingIcon = true, onAction = onSeeAll,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = gutter),
        ) {
            items(if (shelf.destination != null) shelf.scenes.take(8) else shelf.scenes, key = { it.id }) { scene ->
                LibrarySceneCard(
                    scene, rememberStashThumbnailModel(scene.thumbnailUrl, profile), actions,
                    modifier = Modifier.width(cardWidth), shelf = true, onClick = { onOpen(scene) },
                    onRestart = onRestart?.let { restart -> { restart(scene) } },
                )
            }
        }
    }
}
