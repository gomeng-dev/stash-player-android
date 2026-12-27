package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.model.DEFAULT_STASH_SHORTS_PAGE_SIZE
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.appendDistinctShortsPage
import gomeng.dev.stashplayer.core.model.buildShortsRecommendationSignals
import gomeng.dev.stashplayer.core.model.buildShortsVideoFilter
import gomeng.dev.stashplayer.core.model.localizedSummary
import gomeng.dev.stashplayer.core.model.mergeLikedAnchorHybridScores
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.rankShortsCandidates
import gomeng.dev.stashplayer.core.model.rerankShortsTail
import gomeng.dev.stashplayer.core.model.withoutDeletedShortsScenes
import gomeng.dev.stashplayer.core.network.GraphQlStashStreamResolver
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.buildSimilarScenesRepository
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun ShortsRoute(
    isFoldLikeLayout: Boolean,
    initialScene: SceneCardModel? = null,
    onScenesDeleted: (Set<String>) -> Unit = {},
    active: Boolean = true,
    externalSheetVisible: Boolean = false,
    onOpenSettings: () -> Unit = {},
) {
    val context = LocalContext.current
    val settingsRepository = context.stashSettings
    val localRepository = LocalStashSession.current.library
    val profile = LocalStashSession.current.active
    val shortsMaxDurationSeconds by settingsRepository.shortsMaxDurationSeconds.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    val activeProfile = profile
    val scope = rememberCoroutineScope()
    var seed by remember(initialScene) { mutableIntStateOf(nextStashRandomSortSeed()) }
    var firstScene by remember(initialScene) { mutableStateOf(initialScene) }
    var sheet by remember { mutableStateOf<ShortsSheet?>(null) }
    val host = LocalSnackbarHostState.current
    fun notifyMessage(message: String) {
        scope.launch {
            host.newestSnackbarData()?.dismiss()
            host.showSnackbar(message)
        }
    }
    fun notify(resource: Int) = notifyMessage(stashString(resource))
    val backgroundPlayback by settingsRepository.backgroundPlaybackEnabled.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_BACKGROUND_PLAYBACK_ENABLED,
    )
    val files = key(activeProfile, localRepository.storage.id) { rememberDeviceShorts(activeProfile, ::notifyMessage) }
    val movies = files.clips
    if (movies != null) {
        DeviceShorts(
            movies = movies,
            files = files,
            settings = settingsRepository,
            maxSeconds = shortsMaxDurationSeconds,
            backgroundPlayback = backgroundPlayback,
            active = active && !externalSheetVisible,
            foldLayout = isFoldLikeLayout,
            notify = ::notify,
        )
        return
    }
    val shortsInteractions by localRepository.shortsInteractions.collectAsStateWithLifecycle(initialValue = emptyList())
    val favoriteSceneIds by localRepository.favoriteSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val watchLaterSceneIds by localRepository.watchLaterSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val writeScope = (context.applicationContext as StashPlayerApp).applicationScope
    fun savePreference(save: suspend () -> Unit) {
        writeScope.launch {
            try {
                save()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                notify(R.string.player_v5_save_error)
            }
        }
    }
    val videoFilter = remember(seed, shortsMaxDurationSeconds) {
        buildShortsVideoFilter(seed = seed, maxDurationSeconds = shortsMaxDurationSeconds)
    }
    var likedAnchorHybridScores by remember(activeProfile) { mutableStateOf<Map<String, Double>>(emptyMap()) }
    val recommendationSignals = remember(
        shortsInteractions,
        favoriteSceneIds,
        watchLaterSceneIds,
        likedAnchorHybridScores,
    ) {
        buildShortsRecommendationSignals(
            interactions = shortsInteractions,
            favoriteSceneIds = favoriteSceneIds,
            watchLaterSceneIds = watchLaterSceneIds,
            likedAnchorHybridScores = likedAnchorHybridScores,
        )
    }
    var feedState by remember(activeProfile, seed, shortsMaxDurationSeconds) { mutableStateOf(ShortsFeedState()) }
    var requestSerial by remember(activeProfile, seed, shortsMaxDurationSeconds) { mutableLongStateOf(0L) }
    var pagerScrollRequests by remember(activeProfile, seed, shortsMaxDurationSeconds) { mutableIntStateOf(-1) }
    var deleteConfirmation by remember { mutableStateOf(SceneBulkDeleteConfirmationState.Hidden) }
    val client = remember(activeProfile) { activeProfile?.let(::StashGraphQlClient) }
    val feedback = remember(client, localRepository, host) {
        ShortsFeedback(writeScope, localRepository, client, ::notify)
    }
    var pageLoad by remember(activeProfile, seed, shortsMaxDurationSeconds) { mutableStateOf<Job?>(null) }
    DisposableEffect(activeProfile, seed, shortsMaxDurationSeconds) {
        onDispose { pageLoad?.cancel() }
    }
    val similarScenesRepository = remember(activeProfile) {
        activeProfile?.let { serverProfile ->
            buildSimilarScenesRepository(StashGraphQlClient(serverProfile), serverProfile)
        }
    }
    val pool = remember(activeProfile, localRepository.storage.id, seed, shortsMaxDurationSeconds) {
        activeProfile?.let { serverProfile ->
            val graphQlClient = StashGraphQlClient(serverProfile)
            ShortsPlaybackControllerPool(
                context = context.applicationContext,
                resolver = GraphQlStashStreamResolver(graphQlClient, serverProfile),
                profile = serverProfile,
                onPlaybackEnded = ended@{ sceneId ->
                    val index = feedState.activeIndex
                    if (feedState.items.getOrNull(index)?.scene?.id != sceneId) return@ended
                    if (index + 1 < feedState.items.size || feedState.hasMore) pagerScrollRequests = index + 1
                },
                onRecord = { scene, outcome, watched, progress ->
                    writeScope.launch {
                        try {
                            localRepository.recordShortsInteraction(scene, outcome, watched, progress)
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            notify(R.string.playback_record_error)
                        }
                    }
                },
            )
        }
    }

    fun loadShortsPage(page: Int, reset: Boolean = false) {
        val activeClient = client ?: return
        if (feedState.status == ShortsFeedStatus.Loading && !reset) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        feedState = if (reset) ShortsFeedState().loading() else feedState.loading()
        pageLoad?.cancel()
        pageLoad = scope.launch {
            runCatching {
                activeClient.findSceneCardsPage(
                    perPage = DEFAULT_STASH_SHORTS_PAGE_SIZE,
                    page = page,
                    sort = "updated_at",
                    videoFilter = videoFilter,
                )
            }.onSuccess { result ->
                if (requestSerial != requestId) return@onSuccess
                feedState = if (page == 1) {
                    val ranked = rankShortsCandidates(
                        candidates = result.scenes,
                        signals = recommendationSignals,
                        seed = seed,
                    )
                    val requested = firstScene
                    firstScene = null
                    val items = if (requested == null) ranked else {
                        listOf(ShortsFeedItem(requested)) + ranked.filterNot { it.scene.id == requested.id }
                    }
                    feedState.withFirstPage(
                        scenes = result.scenes,
                        totalCount = result.totalCount,
                        perPage = DEFAULT_STASH_SHORTS_PAGE_SIZE,
                    ).copy(
                        items = items,
                        status = if (items.isEmpty()) ShortsFeedStatus.Empty else ShortsFeedStatus.Ready,
                    )
                } else {
                    val appended = appendDistinctShortsPage(feedState.items, result.scenes)
                    val appendedState = feedState.copy(
                        items = appended,
                        nextPage = page + 1,
                        hasMore = page * DEFAULT_STASH_SHORTS_PAGE_SIZE < result.totalCount,
                        status = if (appended.isEmpty()) ShortsFeedStatus.Empty else ShortsFeedStatus.Ready,
                        errorMessage = null,
                    )
                    rerankShortsTail(appendedState, recommendationSignals, seed = seed)
                }
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                if (requestSerial != requestId) return@onFailure
                feedState = feedState.failed(
                    redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty()),
                )
            }
        }
    }

    LaunchedEffect(activeProfile, seed, shortsMaxDurationSeconds) {
        if (activeProfile != null) {
            loadShortsPage(page = 1, reset = true)
        }
    }

    val likedAnchorSceneIds = remember(shortsInteractions) {
        shortsInteractions
            .filter { it.explicitFeedback == ShortsExplicitFeedback.Liked }
            .sortedByDescending { it.updatedAt }
            .map { it.sceneId }
            .distinct()
            .take(3)
    }

    LaunchedEffect(similarScenesRepository, likedAnchorSceneIds) {
        val repository = similarScenesRepository
        if (repository == null || likedAnchorSceneIds.isEmpty()) {
            likedAnchorHybridScores = emptyMap()
            return@LaunchedEffect
        }
        val recommendations = likedAnchorSceneIds.mapNotNull { sceneId ->
            repository.getSimilarScenes(sceneId = sceneId, limit = 24).getOrNull()
        }
        likedAnchorHybridScores = mergeLikedAnchorHybridScores(
            likedSceneIds = likedAnchorSceneIds.toSet(),
            recommendationsByLikedScene = recommendations,
        )
    }

    LaunchedEffect(recommendationSignals, seed, feedState.items.size, feedback.versions) {
        if (feedState.items.isNotEmpty()) {
            val interactionByScene = shortsInteractions.associateBy { it.sceneId }
            val withFeedback = feedState.items.map { item ->
                val saved = interactionByScene[item.scene.id]?.explicitFeedback ?: ShortsExplicitFeedback.None
                feedback.merge(item, saved)
            }
            feedState = rerankShortsTail(
                feedState = feedState.copy(items = withFeedback),
                signals = recommendationSignals,
                seed = seed,
            )
        }
    }

    BindShortsPool(
        pool, backgroundPlayback,
        obscured = !active || externalSheetVisible || sheet != null || files.busy ||
            deleteConfirmation != SceneBulkDeleteConfirmationState.Hidden,
    )
    Box(Modifier.fillMaxSize()) {
        ShortsToolbar(
            loadingMore = feedState.items.isNotEmpty() && feedState.status == ShortsFeedStatus.Loading,
            modifier = Modifier.align(Alignment.TopEnd).zIndex(1f),
            onOpen = { sheet = it },
        )
        sheet?.let { page ->
            ShortsTools(
                sheet = page,
                feed = feedState,
                prepared = feedState.items.filter { pool?.controllerFor(it.scene.id) != null }.map { it.scene.id }.toSet(),
                history = shortsInteractions,
                tags = feedback.tagUpdates,
                background = backgroundPlayback,
                maxDuration = shortsMaxDurationSeconds,
                onBackgroundChange = { savePreference { settingsRepository.setBackgroundPlaybackEnabled(it) } },
                onDurationChange = { savePreference { settingsRepository.setShortsMaxDurationSeconds(it) } },
                onShow = { sheet = it },
                onPlay = { pagerScrollRequests = it },
                onShuffle = { seed = nextStashRandomSortSeed() },
                onLoadMore = { loadShortsPage(feedState.nextPage) },
                onOpenDevice = files.open,
            )
        }
        when {
            activeProfile == null -> ShortsMessageSurface(
                title = stashString(R.string.shorts_requires_server_title),
                message = stashString(R.string.shorts_requires_server_message),
                isFoldLikeLayout = isFoldLikeLayout,
                actionLabel = stashString(R.string.auto_kr_0270),
                onAction = onOpenSettings,
            )
            feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Loading -> {
                ShortsMessageSurface(
                    title = stashString(R.string.shorts_loading_title),
                    message = stashString(R.string.shorts_loading_message),
                    isFoldLikeLayout = isFoldLikeLayout,
                    loading = true,
                )
            }
            feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Empty -> {
                ShortsMessageSurface(
                    title = stashString(R.string.shorts_empty_title),
                    message = stashString(R.string.playback_shorts_empty, shortsMaxDurationSeconds),
                    isFoldLikeLayout = isFoldLikeLayout,
                    actionLabel = stashString(R.string.shorts_retry_action),
                    onAction = { loadShortsPage(page = 1, reset = true) },
                )
            }
            feedState.items.isEmpty() && feedState.status == ShortsFeedStatus.Error -> {
                ShortsMessageSurface(
                    title = stashString(R.string.shorts_error_title),
                    message = feedState.errorMessage ?: stashString(R.string.shorts_error_message),
                    isFoldLikeLayout = isFoldLikeLayout,
                    actionLabel = stashString(R.string.shorts_retry_action),
                    onAction = { loadShortsPage(page = 1, reset = true) },
                )
            }
            else -> {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    if (pool != null) {
                        ShortsPager(
                            feed = feedState,
                            profile = activeProfile,
                            pool = pool,
                            requestedPage = pagerScrollRequests,
                            onRequest = { pagerScrollRequests = it },
                            onSettled = { feedState = feedState.copy(activeIndex = it) },
                            onFeedback = feedback::toggle,
                            onRemove = { deleteConfirmation = deleteConfirmation.request(listOf(it)) },
                            onLoadNext = { loadShortsPage(feedState.nextPage) },
                        )
                    }
                    if (feedState.status == ShortsFeedStatus.Error) {
                        top.yukonga.miuix.kmp.basic.TextButton(
                            text = stashString(R.string.playback_shorts_next_error) + "  ·  " + stashString(R.string.shorts_retry_action),
                            onClick = { loadShortsPage(page = feedState.nextPage) },
                            modifier = Modifier.align(Alignment.TopCenter).padding(top = 78.dp),
                        )
                    }
                    SceneBulkDeleteConfirmationDialog(
                        state = deleteConfirmation,
                        onDeleteFileChange = { deleteConfirmation = deleteConfirmation.withDeleteFile(it) },
                        onDeleteGeneratedChange = { deleteConfirmation = deleteConfirmation.withDeleteGenerated(it) },
                        onCancel = {
                            deleteConfirmation = deleteConfirmation.dismiss()
                        },
                        onDelete = {
                            val sceneId = deleteConfirmation.sceneIds.singleOrNull() ?: return@SceneBulkDeleteConfirmationDialog
                            val activeClient = client ?: return@SceneBulkDeleteConfirmationDialog
                            val deleteOptions = deleteConfirmation.deleteOptions
                            deleteConfirmation = deleteConfirmation.deleting()
                            scope.launch {
                                val result = runCatching {
                                    activeClient.deleteScenes(listOf(sceneId), deleteOptions)
                                }.getOrElse { throwable ->
                                    if (throwable is CancellationException) throw throwable
                                    notify(R.string.shorts_delete_failed_message)
                                    deleteConfirmation = deleteConfirmation.dismiss()
                                    return@launch
                                }
                                if (sceneId in result.deletedSceneIds) {
                                    feedback.forget(sceneId)
                                    pool?.clear(sceneId, discarded = true)
                                    onScenesDeleted(result.deletedSceneIds)
                                    feedState = feedState.withoutDeletedShortsScenes(result)
                                    try {
                                        localRepository.removeScenesFromLocalSnapshots(result.deletedSceneIds)
                                        scope.launch { host.showSnackbar(result.localizedSummary) }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        notify(R.string.playback_local_cleanup_error)
                                    }
                                } else {
                                    notify(R.string.shorts_delete_failed_message)
                                }
                                deleteConfirmation = deleteConfirmation.dismiss()
                            }
                        },
                    )
                }
            }
        }
    }
}
