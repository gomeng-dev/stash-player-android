package gomeng.dev.stashplayer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.StashMainTabSection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.buildShortsRecommendationSignals
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.rankShortsCandidates
import gomeng.dev.stashplayer.core.model.withStashRandomShuffleSeed
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.ui.components.DeveloperSupportCard
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneActions
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneCard
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneMenu
import gomeng.dev.stashplayer.core.ui.components.librarySceneActions
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.watchLaterSceneCardActionCopy
import gomeng.dev.stashplayer.core.ui.designsystem.StashActionPill
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashGhostButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashScreenHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSectionHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSectionHeaderModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashServerStatusCard as StashDesignServerStatusCard
import gomeng.dev.stashplayer.core.ui.designsystem.stashServerStatusCardModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.queue.buildQueuePlaybackRequest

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
    onPlayNext: (SceneCardModel) -> Unit = {},
    onOpenShort: (SceneCardModel) -> Unit = { onOpenShorts() },
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localRepository = LocalStashSession.current.library
    val showDeveloperPromo by settingsRepository.homeDeveloperPromoVisible.collectAsState(initial = false)
    val profile = LocalStashSession.current.active
    val queueScenes by localRepository.queueScenes.collectAsState(initial = emptyList())
    val watchLaterScenes by localRepository.watchLaterScenes.collectAsState(initial = emptyList())
    val favoriteScenes by localRepository.favoriteScenes.collectAsState(initial = emptyList())
    val playbackHistoryScenes by localRepository.playbackHistoryScenes.collectAsState(initial = emptyList())
    val shortsInteractions by localRepository.shortsInteractions.collectAsState(initial = emptyList())
    var sections by remember(profile) { mutableStateOf<List<StashMainTabSection>>(emptyList()) }
    var recommendedScenes by remember(profile) { mutableStateOf<List<SceneCardModel>>(emptyList()) }
    val recommendationSeed = remember(profile) { nextStashRandomSortSeed() }
    var isLoading by remember(profile) { mutableStateOf(false) }
    var error by remember(profile) { mutableStateOf<String?>(null) }
    var reloadToken by remember { mutableStateOf(0) }

    LaunchedEffect(profile, reloadToken) {
        val activeProfile = profile
        if (activeProfile == null) {
            sections = emptyList()
            error = null
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        error = null
        runCatching { StashGraphQlClient(activeProfile).findMainTabSections() }
            .onSuccess { sections = it }
            .onFailure { error = homeHubErrorText(it.message ?: it::class.simpleName) ?: stashString(R.string.auto_kr_0447) }
        isLoading = false
    }

    LaunchedEffect(profile, favoriteScenes, shortsInteractions, sections, recommendationSeed) {
        val activeProfile = profile
        if (activeProfile == null) {
            recommendedScenes = emptyList()
            return@LaunchedEffect
        }
        val anchors = buildHomeRecommendationAnchors(
            favoriteScenes = favoriteScenes,
            shortsInteractions = shortsInteractions,
        )
        if (anchors.isEmpty()) {
            recommendedScenes = emptyList()
            return@LaunchedEffect
        }
        val client = StashGraphQlClient(activeProfile)
        val repository = buildSimilarScenesRepository(
            graphQlClient = client,
            stashServerProfile = activeProfile,
        )
        val hybridRecommendations = anchors
            .take(3)
            .flatMap { anchor ->
                repository.getSimilarScenes(sceneId = anchor.sceneId, limit = 12).getOrDefault(emptyList())
            }
        val libraryCandidates = runCatching {
            client.findSceneCardsPage(
                perPage = HOME_RECOMMENDATION_LIBRARY_CANDIDATE_PAGE_SIZE,
                sort = "random",
                videoFilter = StashVideoFilterState().withStashRandomShuffleSeed(recommendationSeed),
            ).scenes
        }.getOrDefault(emptyList())
        recommendedScenes = rankHomeRecommendedScenes(
            candidates = homeRecommendationCandidatePool(
                libraryCandidates = libraryCandidates,
                sectionCandidates = sections.flatMap { it.scenes },
            ),
            anchors = anchors,
            hybridRecommendations = hybridRecommendations,
        )
    }

    val hubState = buildHomeHubState(
        hasProfile = profile != null,
        serverLabel = profile?.normalizedBaseUrl().orEmpty(),
        queueCount = queueScenes.size,
        watchLaterCount = watchLaterScenes.size,
        favoriteCount = favoriteScenes.size,
        hasServerError = error != null,
    )

    fun playQueue(shuffle: Boolean) {
        val request = buildQueuePlaybackRequest(queueScenes, shuffle) ?: return
        onOpenScene(request.selectedSceneId, request.scenes, request.randomShuffle)
    }

    val snackbar = remember { SnackbarHostState() }
    val actions = librarySceneActions(
        remember(favoriteScenes) { favoriteScenes.map { it.id }.toSet() },
        remember(watchLaterScenes) { watchLaterScenes.map { it.id }.toSet() },
        remember(queueScenes) { queueScenes.map { it.id }.toSet() },
        snackbar,
        onPlayNext,
    )
    val shorts = remember(sections, recommendedScenes, shortsInteractions, actions.favoriteIds, actions.laterIds, recommendationSeed) {
        val candidates = (recommendedScenes + sections.flatMap { it.scenes }).distinctBy { it.id }
        val signals = buildShortsRecommendationSignals(shortsInteractions, actions.favoriteIds, actions.laterIds)
        rankShortsCandidates(candidates, signals, recommendationSeed)
            .filterNot { it.explicitFeedback == ShortsExplicitFeedback.NotInterested }
            .take(8)
            .map { it.scene }
    }
    HomeHubContent(
        shorts = shorts,
        onOpenShort = onOpenShort,
        snackbar = snackbar,
        actions = actions,
        onOpenWatchLater = onOpenWatchLater,
        showDeveloperPromo = showDeveloperPromo,
        isFoldLikeLayout = isFoldLikeLayout,
        hubState = hubState,
        sections = sections,
        recommendedScenes = recommendedScenes,
        serverProfile = profile,
        queueScenes = queueScenes,
        watchLaterScenes = watchLaterScenes,
        favoriteScenes = favoriteScenes,
        playbackHistoryScenes = playbackHistoryScenes,
        isRefreshing = isLoading,
        error = error,
        onRefresh = { reloadToken++ },
        onOpenScene = onOpenScene,
        onResumeScene = onResumeScene,
        onOpenSettings = onOpenSettings,
        onOpenQueue = onOpenQueue,
        onOpenFavorites = onOpenFavorites,
        onOpenExplore = onOpenExplore,
        onOpenShorts = onOpenShorts,
        onPlayQueue = { playQueue(shuffle = false) },
        onShuffleQueue = { playQueue(shuffle = true) },
    )
}

private const val HOME_RECOMMENDATION_LIBRARY_CANDIDATE_PAGE_SIZE = 100

private data class HomeShelf(
    val title: String,
    val scenes: List<SceneCardModel>,
    val resume: Boolean = false,
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun HomeHubContent(
    shorts: List<SceneCardModel>,
    onOpenShort: (SceneCardModel) -> Unit,
    snackbar: SnackbarHostState,
    actions: LibrarySceneActions,
    onOpenWatchLater: () -> Unit,
    showDeveloperPromo: Boolean,
    isFoldLikeLayout: Boolean,
    hubState: HomeHubState,
    sections: List<StashMainTabSection>,
    recommendedScenes: List<SceneCardModel>,
    serverProfile: StashServerProfile?,
    queueScenes: List<SceneCardModel>,
    watchLaterScenes: List<SceneCardModel>,
    favoriteScenes: List<SceneCardModel>,
    playbackHistoryScenes: List<SceneCardModel>,
    isRefreshing: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenScene: (String, List<SceneCardModel>, Boolean) -> Unit,
    onResumeScene: (String, List<SceneCardModel>) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenShorts: () -> Unit,
    onPlayQueue: () -> Unit,
    onShuffleQueue: () -> Unit,
) {
    val horizontalPadding = if (isFoldLikeLayout) 24.dp else 14.dp
    val cardWidth = if (isFoldLikeLayout) 212.dp else 172.dp
    var openShelf by remember(serverProfile) { mutableStateOf<HomeShelf?>(null) }
    val hasProfile = !hubState.requiresSetup
    val serverScenes = sections.flatMap { it.scenes }
    val heroSelection = selectHomeHeroScene(
        playbackHistoryScenes = playbackHistoryScenes,
        queueScenes = queueScenes,
        watchLaterScenes = watchLaterScenes,
        serverScenes = serverScenes,
        favoriteScenes = favoriteScenes,
    )
    val heroScene = heroSelection?.scene
    val heroScenes = heroSelection?.playbackScenes.orEmpty()

    openShelf?.let { shelf ->
        ModalBottomSheet(onDismissRequest = { openShelf = null }) {
            Text(shelf.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 18.dp))
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(shelf.scenes, key = { it.id }) { scene ->
                    LibrarySceneCard(
                        scene = scene,
                        thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile),
                        actions = actions,
                        listView = true,
                        onClick = {
                            if (shelf.resume) onResumeScene(scene.id, shelf.scenes)
                            else onOpenScene(scene.id, shelf.scenes, false)
                        },
                    )
                }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 92.dp, top = 14.dp),
        ) {
            item {
                StashScreenHeader(
                    title = stashString(R.string.auto_kr_0001),
                    subtitle = hubState.server.statusLabel,
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    trailing = if (hasProfile) {
                        {
                            StashGhostButton(
                                text = if (isRefreshing) stashString(R.string.auto_kr_0448) else stashString(R.string.auto_kr_0449),
                                onClick = onRefresh,
                                enabled = !isRefreshing,
                            )
                        }
                    } else {
                        null
                    },
                )
            }

            if (!hasProfile || error != null) {
                item {
                    HomeServerStatusCard(
                        state = hubState,
                        error = error,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        onRefresh = onRefresh,
                        onOpenSettings = onOpenSettings,
                    )
                }
            }

            if (hasProfile) {
                if (heroScene != null) {
                    item {
                        HomeHeroCard(
                            actions = actions,
                            resume = heroSelection.resumesPlaybackQueue,
                            scene = heroScene,
                            serverProfile = serverProfile,
                            modifier = Modifier.padding(horizontal = horizontalPadding),
                            onPlay = {
                                val scenes = heroScenes.ifEmpty { listOf(heroScene) }
                                if (heroSelection.resumesPlaybackQueue) {
                                    onResumeScene(heroScene.id, scenes)
                                } else {
                                    onOpenScene(heroScene.id, scenes, false)
                                }
                            },
                        )
                    }
                }

                item {
                    HomeQuickActionRow(
                        counts = mapOf(
                            HomeQuickActionKey.OpenQueue to queueScenes.size,
                            HomeQuickActionKey.OpenWatchLater to watchLaterScenes.size,
                            HomeQuickActionKey.OpenFavorites to favoriteScenes.size,
                        ),
                        onOpenWatchLater = onOpenWatchLater,
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        canPlayQueue = queueScenes.isNotEmpty(),
                        canShuffleQueue = queueScenes.size > 1,
                        onPlayQueue = onPlayQueue,
                        onShuffleQueue = onShuffleQueue,
                        onOpenQueue = onOpenQueue,
                        onOpenFavorites = onOpenFavorites,
                        onOpenExplore = onOpenExplore,
                        onOpenShorts = onOpenShorts,
                        onOpenSettings = onOpenSettings,
                    )
                }

                if (shorts.isNotEmpty()) item(key = "shorts") {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = stashString(R.string.navigation_shorts_label),
                            actionLabel = stashString(R.string.library_see_all),
                        ),
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        onActionClick = onOpenShorts,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(horizontal = horizontalPadding),
                    ) {
                        items(shorts, key = { it.id }) { scene ->
                            Box(
                                Modifier.width(if (isFoldLikeLayout) 146.dp else 114.dp)
                                    .aspectRatio(.7f).clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .clickable { onOpenShort(scene) },
                            ) {
                                AsyncImage(
                                    model = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile),
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize(),
                                    contentScale = ContentScale.Crop,
                                )
                                Text(
                                    scene.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .86f))))
                                        .padding(start = 10.dp, end = 10.dp, top = 24.dp, bottom = 12.dp),
                                )
                            }
                        }
                    }
                }

                val previews = listOf(
                    HomeHubSectionId.Recommended to recommendedScenes,
                    HomeHubSectionId.Queue to queueScenes,
                    HomeHubSectionId.WatchLater to watchLaterScenes,
                    HomeHubSectionId.Favorites to favoriteScenes,
                )
                for ((id, scenes) in previews) {
                    if (scenes.isNotEmpty()) item(key = "home-${id.name}") {
                        val title = homePreviewSectionTitle(id)
                        HomeScenePreviewRow(
                            title = title,
                            scenes = scenes.take(8),
                            allScenes = scenes,
                            cardWidth = cardWidth,
                            actions = actions,
                            onSeeAll = when (id) {
                                HomeHubSectionId.Queue -> onOpenQueue
                                HomeHubSectionId.WatchLater -> onOpenWatchLater
                                HomeHubSectionId.Favorites -> onOpenFavorites
                                else -> ({ openShelf = HomeShelf(title, scenes) })
                            },
                            horizontalPadding = horizontalPadding,
                            serverProfile = serverProfile,
                            onOpenScene = onOpenScene,
                        )
                    }
                }
            }

            if (isRefreshing && sections.isEmpty() && hasProfile) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (sections.isNotEmpty()) {
                item {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = stashString(R.string.auto_kr_0450),
                            subtitle = stashString(R.string.auto_kr_0451),
                        ),
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                    )
                }
            }

            items(sections, key = { it.spec.id }) { section ->
                HomeScenePreviewRow(
                    title = section.spec.title,
                    scenes = section.scenes,
                    allScenes = section.scenes,
                    cardWidth = cardWidth,
                    actions = actions,
                    onSeeAll = { openShelf = HomeShelf(section.spec.title, section.scenes, section.spec.onlyResumable) },
                    horizontalPadding = horizontalPadding,
                    serverProfile = serverProfile,
                    onOpenScene = { id, scenes, _ ->
                        if (section.spec.onlyResumable) onResumeScene(id, scenes)
                        else onOpenScene(id, scenes, false)
                    },
                )
            }
            if (showDeveloperPromo) {
                item(key = "developer_promo") {
                    DeveloperSupportCard(
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        dismissible = true,
                    )
                }
            }

            if (hasProfile && !isRefreshing && sections.isEmpty() && error == null) {
                item {
                    StashEmptyState(
                        state = StashEmptyStateModel(
                            title = stashString(R.string.auto_kr_0452),
                            message = stashString(R.string.auto_kr_0453),
                            primaryActionLabel = stashString(R.string.auto_kr_0002),
                        ),
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        onPrimaryAction = onOpenExplore,
                    )
                }
            }
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun HomeHeroCard(
    actions: LibrarySceneActions,
    resume: Boolean,
    scene: SceneCardModel,
    serverProfile: StashServerProfile?,
    modifier: Modifier = Modifier,
    onPlay: () -> Unit,
) {
    val thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile)
    val inLater = scene.id in actions.laterIds
    val cardHeight = (LocalConfiguration.current.screenWidthDp.dp * .7f).coerceIn(230.dp, 330.dp)
    Box(
        modifier = modifier.fillMaxWidth().heightIn(min = cardHeight)
            .clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .clickable(onClick = onPlay),
    ) {
        AsyncImage(
            model = thumbnailModel,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            Modifier.matchParentSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .87f)))),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val details = (scene.metadataBadges.take(2).map { it.label } + listOf(scene.studio, scene.durationText))
                .filter(String::isNotBlank).distinct().joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    details,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                scene.title,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (scene.progress > 0f) {
                LinearProgressIndicator(
                    progress = { scene.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(3.dp),
                    trackColor = Color.White.copy(alpha = .36f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onPlay) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Text(stashString(if (resume) R.string.auto_kr_0059 else R.string.auto_kr_0039))
                }
                IconButton(
                    onClick = { actions.onToggleWatchLater(scene) },
                    modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = .2f), CircleShape),
                ) {
                    Icon(
                        if (inLater) Icons.Filled.Bookmarks else Icons.Outlined.Bookmarks,
                        contentDescription = watchLaterSceneCardActionCopy(inLater).contentDescription,
                        tint = Color.White,
                    )
                }
                LibrarySceneMenu(scene, actions, overlay = true)
            }
        }
    }
}

@Composable
private fun HomeQuickActionRow(
    counts: Map<HomeQuickActionKey, Int>,
    onOpenWatchLater: () -> Unit,
    modifier: Modifier = Modifier,
    canPlayQueue: Boolean,
    canShuffleQueue: Boolean,
    onPlayQueue: () -> Unit,
    onShuffleQueue: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenShorts: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val actions = buildHomeQuickActions(
        canPlayQueue = canPlayQueue,
        canShuffleQueue = canShuffleQueue,
    ).sortedBy { if (it.key in counts) 0 else 1 }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(actions, key = { it.key }) { action ->
            val title = if (action.key == HomeQuickActionKey.OpenQueue) stashString(R.string.library_queue) else action.label
            StashActionPill(
                label = counts[action.key]?.let { "$title · $it" } ?: title,
                enabled = action.enabled,
                onClick = {
                    when (action.action) {
                        HomeHubAction.PlayQueue -> onPlayQueue()
                        HomeHubAction.ShuffleQueue -> onShuffleQueue()
                        HomeHubAction.OpenQueue -> if (action.key == HomeQuickActionKey.OpenWatchLater) {
                            onOpenWatchLater()
                        } else {
                            onOpenQueue()
                        }
                        HomeHubAction.OpenFavorites -> onOpenFavorites()
                        HomeHubAction.OpenExplore -> onOpenExplore()
                        HomeHubAction.OpenShorts -> onOpenShorts()
                        HomeHubAction.OpenBrowse -> onOpenExplore()
                        HomeHubAction.OpenSettings -> onOpenSettings()
                        HomeHubAction.RetryServerSections -> Unit
                    }
                },
                icon = {
                    Icon(
                        imageVector = homeQuickActionIcon(action),
                        modifier = Modifier.size(18.dp),
                        contentDescription = null,
                    )
                },
            )
        }
    }
}

private fun homeQuickActionIcon(action: HomeQuickActionModel): ImageVector = when (action.key) {
    HomeQuickActionKey.PlayQueue -> Icons.Outlined.PlayArrow
    HomeQuickActionKey.ShuffleQueue -> Icons.Outlined.Shuffle
    HomeQuickActionKey.OpenQueue -> Icons.AutoMirrored.Outlined.PlaylistPlay
    HomeQuickActionKey.OpenWatchLater -> Icons.Outlined.Bookmarks
    HomeQuickActionKey.OpenFavorites -> Icons.Outlined.Star
    HomeQuickActionKey.OpenExplore -> Icons.Outlined.Explore
    HomeQuickActionKey.OpenShorts -> Icons.Outlined.PlayArrow
    HomeQuickActionKey.OpenSettings -> Icons.Outlined.Settings
}

@Composable
private fun HomeServerStatusCard(
    state: HomeHubState,
    error: String?,
    modifier: Modifier = Modifier,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val model = stashServerStatusCardModel(
        statusLabel = state.server.statusLabel,
        detail = state.server.detail,
        requiresSetup = state.requiresSetup,
        hasError = error != null,
        errorMessage = error,
    )
    StashDesignServerStatusCard(
        model = model,
        onPrimaryAction = when {
            state.requiresSetup -> onOpenSettings
            error != null -> onRefresh
            else -> null
        },
        onSecondaryAction = if (error != null) onOpenSettings else null,
        modifier = modifier,
    )
}

@Composable
private fun HomeScenePreviewRow(
    title: String,
    scenes: List<SceneCardModel>,
    allScenes: List<SceneCardModel>,
    cardWidth: androidx.compose.ui.unit.Dp,
    actions: LibrarySceneActions,
    onSeeAll: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    serverProfile: StashServerProfile?,
    onOpenScene: (String, List<SceneCardModel>, Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        StashSectionHeader(
            state = StashSectionHeaderModel(
                title = title,
                itemCount = allScenes.size,
                actionLabel = stashString(R.string.library_see_all),
            ),
            modifier = Modifier.padding(horizontal = horizontalPadding),
            onActionClick = onSeeAll,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = horizontalPadding),
        ) {
            items(scenes, key = { it.id }) { scene ->
                val thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, serverProfile)
                LibrarySceneCard(
                    actions = actions,
                    scene = scene,
                    onClick = { onOpenScene(scene.id, allScenes, false) },
                    modifier = Modifier.width(cardWidth),
                    thumbnailModel = thumbnailModel,
                )
            }
        }
    }
}
