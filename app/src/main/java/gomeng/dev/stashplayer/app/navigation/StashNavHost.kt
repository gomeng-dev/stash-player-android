package gomeng.dev.stashplayer.app.navigation

import androidx.compose.ui.platform.LocalResources
import gomeng.dev.stashplayer.app.stashSettings
import android.app.Activity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.platform.LocalLayoutDirection
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.feature.player.PlaybackSessionHost
import gomeng.dev.stashplayer.app.findHostActivity
import android.content.pm.ActivityInfo
import gomeng.dev.stashplayer.core.ui.components.openSupportUrl
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.verticalScroll
import gomeng.dev.stashplayer.design.StashDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.player.applyPlayerPlaylistDeleteResult
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import gomeng.dev.stashplayer.design.StashTextAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.app.EditedScene
import gomeng.dev.stashplayer.core.local.withSceneTitle
import gomeng.dev.stashplayer.core.network.StashSceneEditor
import gomeng.dev.stashplayer.feature.management.SceneEditorSheet
import kotlinx.coroutines.CancellationException
import gomeng.dev.stashplayer.core.local.applyLocalFavoriteFilter
import gomeng.dev.stashplayer.feature.gallery.GalleryPhotoSession
import gomeng.dev.stashplayer.core.player.PlayerQueueItem
import gomeng.dev.stashplayer.core.player.buildPlayerPlaybackQueue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import kotlinx.coroutines.Job
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueueContinuation
import gomeng.dev.stashplayer.core.player.PlayerPresentationMode
import gomeng.dev.stashplayer.core.player.appendLoadedResultPlaybackQueue
import gomeng.dev.stashplayer.core.player.afterLoadedPage
import gomeng.dev.stashplayer.core.player.handOffHomeResumePlaybackQueue
import gomeng.dev.stashplayer.core.player.handOffLoadedResultPlaybackQueue
import gomeng.dev.stashplayer.core.player.shouldApplyPlayerShuffle
import gomeng.dev.stashplayer.core.player.shouldLoadMorePlayerPlaylistItems
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.AppUpdateChecker
import gomeng.dev.stashplayer.core.network.AppUpdateNotice
import gomeng.dev.stashplayer.core.network.StashLoginClient
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.passwordSessionStartupRefreshKey
import gomeng.dev.stashplayer.core.network.shouldRefreshPasswordSessionOnStartup
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.ui.theme.StashUiScale
import gomeng.dev.stashplayer.core.ui.theme.StashUiScaleProvider
import gomeng.dev.stashplayer.feature.gallery.GalleryDetailRoute
import gomeng.dev.stashplayer.feature.gallery.GalleryPhotoViewerOverlay
import gomeng.dev.stashplayer.feature.gallery.GalleryRoute
import gomeng.dev.stashplayer.feature.home.HomeRoute
import gomeng.dev.stashplayer.feature.player.PlayerRoute
import gomeng.dev.stashplayer.feature.queue.QueueRoute
import gomeng.dev.stashplayer.feature.explore.ExploreRoute
import gomeng.dev.stashplayer.feature.shorts.ShortsRoute
import gomeng.dev.stashplayer.feature.settings.AppUpdateChangelogDialog
import gomeng.dev.stashplayer.feature.settings.currentAppVersionName
import gomeng.dev.stashplayer.feature.settings.SettingsDetailRoute
import gomeng.dev.stashplayer.feature.settings.SettingsRoute
import gomeng.dev.stashplayer.feature.settings.SettingsSection
import gomeng.dev.stashplayer.feature.setup.ServerSetupRoute
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException


private val PlayingSceneSaver = listSaver<PlayingScene?, Any>(
    save = { scene -> scene?.let { listOf(it.id, it.savedQueueId.orEmpty(), it.resumePosition ?: -1L) }.orEmpty() },
    restore = { fields ->
        if (fields.size != 3) null else PlayingScene(
            fields[0] as String, (fields[1] as String).ifEmpty { null }, (fields[2] as Long).takeIf { it >= 0 },
        )
    },
)

@Composable
fun StashNavHost(
    isFoldLikeLayout: Boolean,
    uiScale: StashUiScale = StashUiScale.default,
    onSaveVerified: suspend (StashServerProfile, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val app = context.applicationContext as StashPlayerApp
    val sessions = app.playbackSessions
    val settingsRepository = context.stashSettings
    val localRepository = LocalStashSession.current.library
    val savedProfile = LocalStashSession.current.saved
    val runtimeProfile = LocalStashSession.current.active
    val playbackOrientationMode by settingsRepository.playbackOrientationMode.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_PLAYBACK_ORIENTATION_MODE,
    )
    val favoriteSceneIds by localRepository.favoriteSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val navigator = rememberNavigationStacks(hasServer = savedProfile != null)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val updateChecker = remember { AppUpdateChecker() }
    val destination = navigator.current
    val currentRoute = destination.route
    val queueState = remember(localRepository) {
        PlaybackQueueState { next ->
            // A queued write must outlive navigation or a configuration change.
            app.applicationScope.launch {
                try {
                    localRepository.savePlaybackQueue(next)
                } catch (_: IOException) {
                    StashDebugLogBuffer.record("Player", "Playback queue checkpoint failed")
                }
            }
        }
    }

    var playbackQueueContinuation by remember { mutableStateOf<PlayerPlaybackQueueContinuation?>(null) }
    var playerPresentationMode by remember { mutableStateOf(PlayerPresentationMode.WatchPage) }
    var playerLandscapeAutoFullscreen by remember { mutableStateOf(false) }
    var playerPlaybackSpeed by remember { mutableFloatStateOf(1f) }
    var refreshedPasswordSessionKey by remember { mutableStateOf<String?>(null) }
    var availableUpdateNotice by remember { mutableStateOf<AppUpdateNotice?>(null) }
    var updateChangelogNotice by remember { mutableStateOf<AppUpdateNotice?>(null) }
    var activeGalleryPhotoViewer by remember { mutableStateOf<GalleryPhotoSession?>(null) }
    var minimizedScene by rememberSaveable(stateSaver = PlayingSceneSaver) {
        mutableStateOf<PlayingScene?>(null)
    }
    var recommendedScenes by remember { mutableStateOf<List<SceneCardModel>?>(null) }
    var requestSearchFocus by rememberSaveable { mutableStateOf(false) }
    var deletedSceneIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var managedSceneId by remember { mutableStateOf<String?>(null) }
    var edits by remember { mutableStateOf<Map<String, EditedScene>>(emptyMap()) }
    var pendingNext by remember { mutableStateOf<PlayerQueueItem?>(null) }
    var undoJob by remember { mutableStateOf<Job?>(null) }
    var requestedShort by remember { mutableStateOf<SceneCardModel?>(null) }
    var queueSection by rememberSaveable { mutableStateOf<String?>(null) }
    val fullEntry = destination as? PlayingScene
    val playerScene = (fullEntry ?: minimizedScene)?.forLibrary(savedProfile?.localStorageScope())
    val mini = fullEntry == null && minimizedScene != null
    val miniSuspended = mini && (currentRoute == TopLevelDestination.Shorts.route ||
        activeGalleryPhotoViewer != null || currentRoute == SetupRoute || currentRoute == SetupResetRoute)
    val showMini = mini && !miniSuspended
    PlaybackSessionHost(sceneId = playerScene?.id, suspended = miniSuspended, profile = runtimeProfile)
    LaunchedEffect(fullEntry) {
        if (fullEntry != null) minimizedScene = null
    }
    LaunchedEffect(savedProfile) {
        if (savedProfile == null) {
            minimizedScene = null
            activeGalleryPhotoViewer = null
        }
    }
    val activeUiScale = if (isPlayerRoute(currentRoute)) StashUiScale.Default else uiScale
    val view = androidx.compose.ui.platform.LocalView.current
    val activity = remember(context, view) { context.findHostActivity() ?: view.context.findHostActivity() }
    val lightChrome = MiuixTheme.colorScheme.background.luminance() > 0.5f
    val shortsVisible = currentRoute == TopLevelDestination.Shorts.route
    val lightStatus = lightChrome && fullEntry == null && !shortsVisible && activeGalleryPhotoViewer == null
    DisposableEffect(activity, lightStatus, lightChrome, fullEntry, activeGalleryPhotoViewer) {
        activity?.window?.let { window ->
            androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = lightStatus
                isAppearanceLightNavigationBars = lightStatus
            }
        }
        onDispose { }
    }
    val pictureInPicture by gomeng.dev.stashplayer.core.player.StashPictureInPictureController.active
        .collectAsStateWithLifecycle(initialValue = activity?.isInPictureInPictureMode == true)
    AppOrientationEffect(
        activity = activity,
        request = resolveAppOrientationRequest(
            isFoldLikeLayout = isFoldLikeLayout,
            route = currentRoute,
            playerPresentationMode = playerPresentationMode,
            playbackOrientationMode = playbackOrientationMode,
        ),
    )

    LaunchedEffect(queueState) {
        queueState.restore { localRepository.persistedPlaybackQueue.first() }
    }

    LaunchedEffect(savedProfile, currentRoute) {
        if (shouldRedirectSetupWithSavedProfile(savedProfile != null, currentRoute)) {
            navigator.connected()
        }
    }

    LaunchedEffect(savedProfile, runtimeProfile) {
        val profile = savedProfile ?: return@LaunchedEffect
        if (runtimeProfile == null) return@LaunchedEffect
        if (!shouldRefreshPasswordSessionOnStartup(profile)) return@LaunchedEffect
        val refreshKey = passwordSessionStartupRefreshKey(profile)
        if (refreshedPasswordSessionKey == refreshKey) return@LaunchedEffect
        refreshedPasswordSessionKey = refreshKey
        runCatching {
            StashLoginClient().loginWithPassword(
                baseUrl = profile.baseUrl,
                username = profile.username,
                password = profile.password,
            )
        }.onSuccess { login ->
            settingsRepository.updateSessionCookieIfCurrent(profile, login.sessionCookie)
        }.onFailure { throwable ->
            StashDebugLogBuffer.record("Navigation", "Password session refresh failed", throwable)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { updateChecker.checkForUpdate(currentAppVersionName(context)) }
            .onSuccess { notice ->
                if (notice != null) {
                    availableUpdateNotice = notice
                    val result = snackbarHostState.showSnackbar(
                        message = resources.getString(
                            R.string.settings_support_update_available_snackbar,
                            notice.latestVersionName,
                        ),
                        actionLabel = resources.getString(R.string.settings_support_update_changelog_action),
                        withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        updateChangelogNotice = notice
                    }
                }
            }
            .onFailure { throwable ->
                StashDebugLogBuffer.record("Navigation", "App update check failed", throwable)
            }
    }

    fun playNext(scene: SceneCardModel) {
        val item = PlayerQueueItem(scene.id, scene.title, scene.thumbnailUrl, scene.durationText)
        val old = queueState.current
        val oldPending = pendingNext
        val activeId = minimizedScene?.id ?: old.currentSceneId?.takeIf {
            (navigator.current is PlayingScene)
        }
        if (activeId == scene.id) {
            scope.launch {
                snackbarHostState.newestSnackbarData()?.dismiss()
                snackbarHostState.showSnackbar(resources.getString(R.string.v5_already_playing))
            }
            return
        }
        val changed = if (activeId == null) {
            pendingNext = item
            null
        } else {
            old.playNext(item).also(queueState::update)
        }
        undoJob?.cancel()
        undoJob = scope.launch {
            snackbarHostState.newestSnackbarData()?.dismiss()
            val action = snackbarHostState.showSnackbar(
                message = resources.getString(R.string.v5_play_next_feedback, scene.title),
                actionLabel = resources.getString(R.string.v5_undo),
                duration = SnackbarDuration.Short,
            )
            if (action == SnackbarResult.ActionPerformed) {
                if (changed != null && queueState.current === changed) queueState.update(old)
                if (changed == null && pendingNext === item) pendingNext = oldPending
            }
        }
    }

    fun invalidateDeletedScenes(ids: Set<String>) {
        sessions.discardDeleted(ids, localRepository.storage.id)
        if (managedSceneId in ids) managedSceneId = null
        edits = edits - ids
        deletedSceneIds = deletedSceneIds + ids
        recommendedScenes = recommendedScenes?.filterNot { it.id in ids }
        if (pendingNext?.sceneId in ids) pendingNext = null
        if (requestedShort?.id in ids) requestedShort = null
    }

    fun onScenesDeleted(ids: Set<String>) {
        if (ids.isEmpty()) return
        invalidateDeletedScenes(ids)
        val currentId = minimizedScene?.id ?: queueState.current.currentSceneId ?: return
        val result = applyPlayerPlaylistDeleteResult(
            queueState.current, currentId, SceneBulkDeleteResult(ids.toList(), ids),
        )
        queueState.update(result.queue)
        if (minimizedScene?.id in ids) {
            minimizedScene = result.sceneToOpen?.let { minimizedScene?.copy(id = it, resumePosition = null) }
        }
    }

    fun openQueuedPlayback(
        queue: PlayerPlaybackQueue,
        sceneId: String,
        continuation: PlayerPlaybackQueueContinuation? = null,
        savedQueueId: String? = null,
        resumePosition: Long? = null,
    ) {
        val pending = pendingNext?.takeUnless { queue.selectionOnly }
        if (pending != null) pendingNext = null
        queueState.update(if (pending != null) queue.playNext(pending) else queue)
        val presentation = resolvePlayerPresentationLaunchStateForOpenedScene(
            openedFromActivePlayer = (navigator.current is PlayingScene),
            currentMode = playerPresentationMode,
            currentLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
        )
        playerPresentationMode = presentation.mode
        playerLandscapeAutoFullscreen = presentation.landscapeAutoFullscreen
        playbackQueueContinuation = continuation
        navigator.push(PlayingScene(sceneId, savedQueueId, resumePosition))
    }

    fun openPlaybackQueueScene(
        sceneId: String,
        scenes: List<SceneCardModel>,
        randomShuffle: Boolean = false,
        continuation: PlayerPlaybackQueueContinuation? = null,
        resumeExisting: Boolean = false,
        restart: Boolean = false,
    ) {
        val nextQueue = if (resumeExisting) {
            handOffHomeResumePlaybackQueue(queueState.current, scenes, sceneId)
        } else {
            handOffLoadedResultPlaybackQueue(
                currentQueue = queueState.current,
                scenes = scenes,
                selectedSceneId = sceneId,
                randomShuffle = shouldApplyPlayerShuffle(randomShuffle, continuation),
            )
        }
        openQueuedPlayback(
            if (resumeExisting) nextQueue else nextQueue.copy(selectionOnly = false),
            sceneId,
            continuation,
            resumePosition = if (restart) 0L else null,
        )
    }

    fun restartScene(id: String, scenes: List<SceneCardModel>, continuation: PlayerPlaybackQueueContinuation?) {
        sessions.restartIfCurrent(id)
        openPlaybackQueueScene(id, scenes, continuation = continuation, restart = true)
    }

    fun applySceneEdits(scene: StashSceneEditor) {
        managedSceneId = null
        if (scene.id in deletedSceneIds) return
        edits = edits + (scene.id to EditedScene(
            scene.id, scene.title, scene.tags, (edits[scene.id]?.revision ?: 0L) + 1L,
        ))
        sessions.current.value?.takeIf { it.sceneId == scene.id }?.refreshMetadata()
        queueState.update(queueState.current.withSceneTitle(scene.id, scene.title))
        pendingNext = pendingNext?.let { if (it.sceneId == scene.id) it.copy(title = scene.title) else it }
        scope.launch {
            val message = try {
                localRepository.updateSceneMetadataSnapshots(scene)
                R.string.scene_editor_success
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A local cache failure cannot undo an acknowledged server edit.
                R.string.scene_editor_cache_error
            }
            snackbarHostState.showSnackbar(resources.getString(message))
        }
    }

    suspend fun saveQueueCopy(queue: PlayerPlaybackQueue, positionMs: Long, name: String): Boolean {
        val profile = savedProfile ?: throw IOException()
        return localRepository.savePlaybackQueueCopy(profile, queue, positionMs, name)
    }

    suspend fun ensurePlaylistTrailingItems(sceneId: String, minimumTrailingCount: Int) {
        val activeProfile = runtimeProfile ?: return
        var continuation = playbackQueueContinuation ?: return
        var base = queueState.current
        var queue = if (base.currentSceneId == sceneId) base else base.withCurrent(sceneId)
        if (
            !shouldLoadMorePlayerPlaylistItems(
                queue = queue,
                currentSceneId = sceneId,
                minimumTrailingCount = minimumTrailingCount,
                hasMore = continuation.hasMore,
            )
        ) {
            return
        }

        val client = StashGraphQlClient(activeProfile)
        while (
            shouldLoadMorePlayerPlaylistItems(
                queue = queue,
                currentSceneId = sceneId,
                minimumTrailingCount = minimumTrailingCount,
                hasMore = continuation.hasMore,
            )
        ) {
            val pageToLoad = continuation.nextPage
            val result = runCatching {
                when (val activeContinuation = continuation) {
                    is PlayerPlaybackQueueContinuation.Browse -> client.findSceneCardsPage(
                        perPage = activeContinuation.pageSize,
                        page = pageToLoad,
                        sort = activeContinuation.sort,
                        direction = activeContinuation.direction,
                        videoFilter = activeContinuation.videoFilter,
                    )
                    is PlayerPlaybackQueueContinuation.Explore -> client.findSceneCardsPage(
                        perPage = activeContinuation.pageSize,
                        page = pageToLoad,
                        query = activeContinuation.query,
                        sort = activeContinuation.sort,
                        direction = activeContinuation.direction,
                        videoFilter = activeContinuation.videoFilter,
                    )
                }
            }.getOrElse { failure ->
                if (failure is CancellationException) throw failure
                break
            }
            val completed = if (continuation.hideCompleted) localRepository.completedSceneIds.first() else emptySet()
            if (queueState.current !== base || playbackQueueContinuation != continuation) break
            val scenes = result.scenes.filterNot { it.id in completed || it.id in deletedSceneIds }.applyLocalFavoriteFilter(
                continuation.videoFilterState().localFavoriteOnly,
                favoriteSceneIds,
            )
            continuation = continuation.afterLoadedPage(pageToLoad, result.totalCount)
            queue = appendLoadedResultPlaybackQueue(queue, scenes)
            queueState.update(queue)
            base = queue
            playbackQueueContinuation = continuation
        }
    }

    fun navigateTopLevel(destination: TopLevelDestination) {
        navigator.open(destination)
    }

    fun openTab(destination: TopLevelDestination) {
        if (destination == TopLevelDestination.Queue) queueSection = null
        if (destination == TopLevelDestination.Shorts && currentRoute != destination.route) requestedShort = null
        navigateTopLevel(destination)
    }

    fun openQueueSection(section: String?) {
        queueSection = section
        navigateTopLevel(TopLevelDestination.Queue)
    }

    fun replaceCurrentPlayerScene(sceneId: String) {
        if (navigator.current !is PlayingScene) {
            minimizedScene = minimizedScene?.copy(id = sceneId, resumePosition = null)
            return
        }
        val savedQueueId = fullEntry?.savedQueueId
        val presentation = resolvePlayerPresentationLaunchStateForOpenedScene(
            openedFromActivePlayer = true,
            currentMode = playerPresentationMode,
            currentLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
        )
        playerPresentationMode = presentation.mode
        playerLandscapeAutoFullscreen = presentation.landscapeAutoFullscreen
        navigator.push(PlayingScene(sceneId, savedQueueId))
    }

    fun exitPlayer() {
        if (navigator.current is PlayingScene) navigator.back() else minimizedScene = null
    }

    CompositionLocalProvider(
        LocalSnackbarHostState provides snackbarHostState,
        LocalEditedScenes provides edits,
    ) {
        StashUiScaleProvider(uiScale = activeUiScale) {
            managedSceneId?.let { id ->
                if (runtimeProfile != null) {
                    SceneEditorSheet(id, runtimeProfile, onDismiss = { managedSceneId = null }, onSaved = ::applySceneEdits)
                }
            }
            updateChangelogNotice?.let { notice ->
                AppUpdateChangelogDialog(
                    notice = notice,
                    onOpenRelease = {
                        updateChangelogNotice = null
                        openSupportUrl(context, notice.releaseUrl)?.let { error ->
                            scope.launch { snackbarHostState.showSnackbar(error) }
                        }
                    },
                    onDismiss = { updateChangelogNotice = null },
                )
            }
            Box(Modifier.fillMaxSize()) {
                Scaffold(
                    containerColor = if (shortsVisible) androidx.compose.ui.graphics.Color(0xFF0C0D11) else MiuixTheme.colorScheme.background,
                    snackbarHost = {
                        if (fullEntry == null && !pictureInPicture) {
                            SnackbarHost(
                                snackbarHostState,
                                modifier = Modifier.imePadding().padding(bottom = if (showMini) 90.dp else 0.dp),
                            )
                        }
                    },
                    bottomBar = {
                        if (shouldShowBottomNavigation(currentRoute, isFoldLikeLayout, pictureInPicture)) {
                            MainNavigation(currentRoute, rail = false, hasUpdate = availableUpdateNotice != null, ::openTab)
                        }
                    },
                ) { scaffoldPadding ->
                    // The IME already covers the bottom bar. Both the mini and its list need
                    // the larger inset, otherwise a second empty bar appears over the keyboard.
                    val paddingValues = if (showMini && !pictureInPicture) {
                        val direction = LocalLayoutDirection.current
                        PaddingValues(
                            start = scaffoldPadding.calculateStartPadding(direction),
                            top = scaffoldPadding.calculateTopPadding(),
                            end = scaffoldPadding.calculateEndPadding(direction),
                            bottom = maxOf(
                                scaffoldPadding.calculateBottomPadding(),
                                WindowInsets.ime.asPaddingValues().calculateBottomPadding(),
                            ),
                        )
                    } else scaffoldPadding
                    Box(Modifier.fillMaxSize()) {
                        androidx.compose.foundation.layout.Row {
                            val navHostModifier = if (shouldApplyScaffoldChromePadding(currentRoute, pictureInPicture)) {
                                Modifier.weight(1f).padding(paddingValues).consumeWindowInsets(paddingValues)
                                    .padding(bottom = if (showMini) 90.dp else 0.dp)
                            } else {
                                Modifier.weight(1f)
                            }
                            if (shouldShowNavigationRail(currentRoute, isFoldLikeLayout, pictureInPicture)) {
                                MainNavigation(currentRoute, rail = true, hasUpdate = availableUpdateNotice != null, ::openTab)
                            }
                            NavigationDisplay(navigator, navHostModifier) { route ->
                                when (route) {
                                    is Connection -> ServerSetupRoute(
                                        initial = savedProfile,
                                        onCancel = if (route.reset) ({ navigator.back() }) else null,
                                        onSaveVerified = onSaveVerified,
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        onContinue = navigator::connected,
                                    )
                                    is GalleryDetail -> GalleryDetailRoute(
                                        galleryId = route.id,
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        onNavigateBack = { navigator.back() },
                                        onOpenPhoto = { activeGalleryPhotoViewer = it },
                                        onOpenScene = { id ->
                                            openQueuedPlayback(buildPlayerPlaybackQueue(emptyList(), id), id)
                                        },
                                        onOpenGallery = { navigator.push(GalleryDetail(it)) },
                                        onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                    )
                                    is SettingPage -> SettingsDetailRoute(
                                        focusSetting = route.focus,
                                        serverPage = route.serverPage,
                                        onServerPage = { page ->
                                            navigator.push(SettingPage(SettingsSection.Server, serverPage = page))
                                        },
                                        section = route.section,
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        availableUpdateNotice = availableUpdateNotice,
                                        onUpdateNoticeChange = { availableUpdateNotice = it },
                                        onNavigateBack = { navigator.back() },
                                        onOpenOnboarding = { navigator.push(Connection(reset = true)) },
                                    )
                                    // The same player surface remains attached when the user minimizes it.
                                    is PlayingScene -> Unit
                                    is Tab -> when (route.destination) {
                                        TopLevelDestination.Home -> HomeRoute(
                                            deletedSceneIds = deletedSceneIds,
                                            onOpenSearch = {
                                                requestSearchFocus = true
                                                navigateTopLevel(TopLevelDestination.Explore)
                                            },
                                            onOpenRecommendations = {
                                                recommendedScenes = it
                                                navigateTopLevel(TopLevelDestination.Explore)
                                            },
                                            isFoldLikeLayout = isFoldLikeLayout,
                                            onOpenScene = { sceneId, scenes, randomShuffle ->
                                                openPlaybackQueueScene(
                                                    sceneId = sceneId,
                                                    scenes = scenes,
                                                    randomShuffle = randomShuffle,
                                                )
                                            },
                                            onResumeScene = { sceneId, scenes ->
                                                openPlaybackQueueScene(
                                                    sceneId = sceneId,
                                                    scenes = scenes,
                                                    resumeExisting = true,
                                                )
                                            },
                                            onOpenServer = { navigator.push(SettingPage(SettingsSection.Server)) },
                                            onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                            onOpenQueue = { openQueueSection("queue") },
                                            onOpenWatchLater = { openQueueSection("later") },
                                            onOpenFavorites = { openQueueSection("fav") },
                                            onPlayNext = ::playNext,
                                            onRestartScene = ::restartScene,
                                            onManageScene = { managedSceneId = it },
                                            onOpenExplore = { navigateTopLevel(TopLevelDestination.Explore) },
                                            onOpenShorts = {
                                                requestedShort = null
                                                navigateTopLevel(TopLevelDestination.Shorts)
                                            },
                                            onOpenShort = {
                                                requestedShort = it
                                                navigateTopLevel(TopLevelDestination.Shorts)
                                            },
                                        )
                                        TopLevelDestination.Explore -> ExploreRoute(
                                            deletedSceneIds = deletedSceneIds,
                                            initialRecommendations = recommendedScenes,
                                            onRecommendationsHandled = { recommendedScenes = null },
                                            requestSearchFocus = requestSearchFocus,
                                            onSearchFocusHandled = { requestSearchFocus = false },
                                            onScenesDeleted = ::onScenesDeleted,
                                            onPlayNext = ::playNext,
                                            onRestartScene = ::restartScene,
                                            onManageScene = { managedSceneId = it },
                                            onPlaySelection = { id, scenes ->
                                                openQueuedPlayback(buildPlayerPlaybackQueue(scenes, id).copy(selectionOnly = true), id)
                                            },
                                            isFoldLikeLayout = isFoldLikeLayout,
                                            onOpenScene = { sceneId, scenes, randomShuffle, continuation ->
                                                openPlaybackQueueScene(
                                                    sceneId = sceneId,
                                                    scenes = scenes,
                                                    randomShuffle = randomShuffle,
                                                    continuation = continuation,
                                                )
                                            },
                                            onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                        )
                                        TopLevelDestination.Shorts -> ShortsRoute(
                                            onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                            externalSheetVisible = managedSceneId != null || updateChangelogNotice != null,
                                            active = shortsVisible &&
                                                !pictureInPicture && activeGalleryPhotoViewer == null,
                                            initialScene = requestedShort,
                                            onScenesDeleted = ::onScenesDeleted,
                                            isFoldLikeLayout = isFoldLikeLayout,
                                        )
                                        TopLevelDestination.Gallery -> GalleryRoute(
                                            isFoldLikeLayout = isFoldLikeLayout,
                                            onOpenGallery = { galleryId ->
                                                navigator.push(GalleryDetail(galleryId))
                                            },
                                            onOpenPhoto = { session ->
                                                activeGalleryPhotoViewer = session
                                            },
                                            onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                        )
                                        TopLevelDestination.Queue -> QueueRoute(
                                            deletedSceneIds = deletedSceneIds,
                                            onOpenSearch = {
                                                requestSearchFocus = true
                                                navigateTopLevel(TopLevelDestination.Explore)
                                            },
                                            onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                            initialSection = queueSection,
                                            onSectionHandled = { queueSection = null },
                                            isFoldLikeLayout = isFoldLikeLayout,
                                            currentSceneId = queueState.current.currentSceneId,
                                            savedProfile = savedProfile,
                                            onResumeSavedQueue = { saved ->
                                                val sceneId = saved.queue.currentSceneId
                                                if (sceneId != null) {
                                                    openQueuedPlayback(
                                                        saved.queue, sceneId, savedQueueId = saved.id, resumePosition = saved.positionMs,
                                                    )
                                                }
                                            },
                                            onOpenScene = { sceneId, scenes, randomShuffle ->
                                                openPlaybackQueueScene(
                                                    sceneId = sceneId,
                                                    scenes = scenes,
                                                    randomShuffle = randomShuffle,
                                                )
                                            },
                                            onOpenBrowse = { navigateTopLevel(TopLevelDestination.Explore) },
                                            onOpenExplore = { navigateTopLevel(TopLevelDestination.Explore) },
                                        )
                                        TopLevelDestination.Settings -> SettingsRoute(
                                            isFoldLikeLayout = isFoldLikeLayout,
                                            hasAvailableUpdate = availableUpdateNotice != null,
                                            onOpenSection = { path ->
                                                navigator.push(SettingPage(SettingsSection.entries.first { it.route == path }))
                                            },
                                            onOpenSetting = { section, target ->
                                                navigator.push(SettingPage(section, target))
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        playerScene?.let { scene ->
                            val sceneId = scene.id
                            val savedQueueId = scene.savedQueueId
                            val playerModifier = when {
                                pictureInPicture -> Modifier.fillMaxSize()
                                miniSuspended -> Modifier.height(0.dp).clearAndSetSemantics {}
                                mini -> Modifier.align(Alignment.BottomCenter)
                                    .padding(paddingValues).consumeWindowInsets(paddingValues)
                                    .padding(start = if (isFoldLikeLayout) 88.dp else 12.dp, end = 12.dp, bottom = 8.dp)
                                    .widthIn(max = 530.dp).fillMaxWidth().height(76.dp).clip(RoundedCornerShape(21.dp))
                                else -> Modifier.fillMaxSize()
                            }
                            Box(playerModifier) {
                                key(sceneId) {
                                    PlayerRoute(
                                        externalSheetVisible = managedSceneId != null || updateChangelogNotice != null,
                                        onManageScene = { managedSceneId = it },
                                        onScenesDeleted = ::invalidateDeletedScenes,
                                        sceneId = sceneId,
                                        resumePlaylistPositionMs = scene.resumePosition,
                                        minimized = mini,
                                        miniSuspended = miniSuspended,
                                        onMinimize = {
                                            minimizedScene = scene
                                            playerPresentationMode = PlayerPresentationMode.WatchPage
                                            playerLandscapeAutoFullscreen = false
                                            navigator.back()
                                        },
                                        onExpand = { navigator.push(scene.copy(resumePosition = null)) },
                                        onSavePlaylist = if (savedProfile != null) ::saveQueueCopy else null,
                                        onPlaylistCheckpoint = savedQueueId?.let { id ->
                                            { positionMs ->
                                                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                                    try {
                                                        localRepository.updateSavedPlaybackQueuePosition(id, sceneId, positionMs)
                                                    } catch (_: IOException) {
                                                        StashDebugLogBuffer.record("Player", "Saved queue checkpoint failed")
                                                    }
                                                }
                                            }
                                        },
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        playbackQueue = queueState.current,
                                        initialPresentationMode = playerPresentationMode,
                                        initialLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
                                        initialPlaybackSpeed = playerPlaybackSpeed,
                                        onPlaybackQueueChange = queueState::update,
                                        onPresentationStateChange = { mode, landscapeAutoFullscreen ->
                                            playerPresentationMode = mode
                                            playerLandscapeAutoFullscreen = landscapeAutoFullscreen
                                        },
                                        onPlaybackSpeedChange = { playerPlaybackSpeed = it },
                                        onOpenScene = { sceneId -> replaceCurrentPlayerScene(sceneId) },
                                        onOpenSettings = {
                                            minimizedScene = scene
                                            navigator.back()
                                            navigateTopLevel(TopLevelDestination.Settings)
                                        },
                                        onExitPlayer = ::exitPlayer,
                                        onPlaylistDrawerOpen = ::ensurePlaylistTrailingItems,
                                    )
                                }
                            }
                        }
                    }
                }
                activeGalleryPhotoViewer?.let { viewer ->
                    GalleryPhotoViewerOverlay(
                        session = viewer,
                        serverProfile = runtimeProfile,
                        onDismiss = { activeGalleryPhotoViewer = null },
                        modifier = Modifier.fillMaxSize(),
                        onOpenLinkedGallery = { galleryId ->
                            activeGalleryPhotoViewer = null
                            navigator.push(GalleryDetail(galleryId))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppOrientationEffect(
    activity: Activity?,
    request: AppOrientationRequest,
) {
    DisposableEffect(activity, request) {
        val previousOrientation = activity?.requestedOrientation
        if (activity != null) {
            activity.requestedOrientation = request.toActivityInfoOrientation()
        }
        onDispose {
            if (activity != null && previousOrientation != null) {
                activity.requestedOrientation = previousOrientation
            }
        }
    }
}

private fun AppOrientationRequest.toActivityInfoOrientation(): Int = when (this) {
    AppOrientationRequest.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    AppOrientationRequest.Landscape -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    AppOrientationRequest.Sensor -> ActivityInfo.SCREEN_ORIENTATION_SENSOR
    AppOrientationRequest.Unspecified -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
}


private fun PlayerPlaybackQueueContinuation.videoFilterState() = when (this) {
    is PlayerPlaybackQueueContinuation.Browse -> videoFilter
    is PlayerPlaybackQueueContinuation.Explore -> videoFilter
}
