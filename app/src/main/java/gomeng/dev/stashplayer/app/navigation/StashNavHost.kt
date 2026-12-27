package gomeng.dev.stashplayer.app.navigation

import android.app.Activity
import android.content.Context
import gomeng.dev.stashplayer.app.findHostActivity
import android.content.pm.ActivityInfo
import gomeng.dev.stashplayer.core.ui.components.openSupportUrl
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.player.applyPlayerPlaylistDeleteResult
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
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
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Movie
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
import gomeng.dev.stashplayer.feature.settings.SettingsDestinations
import gomeng.dev.stashplayer.feature.settings.SettingsDetailRoute
import gomeng.dev.stashplayer.feature.settings.SettingsRoute
import gomeng.dev.stashplayer.feature.settings.SettingsSection
import gomeng.dev.stashplayer.feature.setup.ServerSetupRoute
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private const val SAVED_QUEUE_ID_KEY = "savedQueueId"
private const val SAVED_QUEUE_POSITION_KEY = "savedQueuePosition"

private enum class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    Home("home", topLevelDestinationLabelResource("home"), Icons.Outlined.Home),
    Explore("browse", topLevelDestinationLabelResource("browse"), Icons.Outlined.Search),
    Shorts("shorts", topLevelDestinationLabelResource("shorts"), Icons.Outlined.Movie),
    Gallery("gallery", topLevelDestinationLabelResource("gallery"), Icons.Outlined.PhotoLibrary),
    Queue("queue", topLevelDestinationLabelResource("queue"), Icons.AutoMirrored.Outlined.PlaylistPlay),
    Settings("settings", topLevelDestinationLabelResource("settings"), Icons.Outlined.Settings),
}

private data class PlayingScene(
    val id: String,
    val savedQueueId: String?,
    val resumePosition: Long?,
)

@Composable
private fun TopLevelDestinationIcon(
    destination: TopLevelDestination,
    label: String,
    showBadge: Boolean,
) {
    if (showBadge) {
        BadgedBox(badge = { Badge() }) {
            androidx.compose.material3.Icon(destination.icon, contentDescription = label)
        }
    } else {
        androidx.compose.material3.Icon(destination.icon, contentDescription = label)
    }
}

@Composable
fun StashNavHost(
    isFoldLikeLayout: Boolean,
    uiScale: StashUiScale = StashUiScale.default,
    onSaveVerified: suspend (StashServerProfile, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val settingsRepository = remember(context) { StashSettingsRepository(context) }
    val localRepository = LocalStashSession.current.library
    val savedProfile = LocalStashSession.current.saved
    val runtimeProfile = LocalStashSession.current.active
    val playbackOrientationMode by settingsRepository.playbackOrientationMode.collectAsState(
        initial = StashSettingsRepository.DEFAULT_PLAYBACK_ORIENTATION_MODE,
    )
    val favoriteSceneIds by localRepository.favoriteSceneIds.collectAsState(initial = emptySet())
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val updateChecker = remember { AppUpdateChecker() }
    val topLevelDestinations = TopLevelDestination.entries
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    var playbackQueue by remember { mutableStateOf(PlayerPlaybackQueue.Empty) }
    var playbackQueueRestored by remember { mutableStateOf(false) }
    var playbackQueueContinuation by remember { mutableStateOf<PlayerPlaybackQueueContinuation?>(null) }
    var playerPresentationMode by remember { mutableStateOf(PlayerPresentationMode.WatchPage) }
    var playerLandscapeAutoFullscreen by remember { mutableStateOf(false) }
    var playerPlaybackSpeed by remember { mutableFloatStateOf(1f) }
    var refreshedPasswordSessionKey by remember { mutableStateOf<String?>(null) }
    var availableUpdateNotice by remember { mutableStateOf<AppUpdateNotice?>(null) }
    var updateChangelogNotice by remember { mutableStateOf<AppUpdateNotice?>(null) }
    var activeGalleryPhotoViewer by remember { mutableStateOf<GalleryPhotoSession?>(null) }
    var minimizedScene by remember { mutableStateOf<PlayingScene?>(null) }
    var pendingNext by remember { mutableStateOf<PlayerQueueItem?>(null) }
    var undoJob by remember { mutableStateOf<Job?>(null) }
    var requestedShort by remember { mutableStateOf<SceneCardModel?>(null) }
    var queueSection by rememberSaveable { mutableStateOf<String?>(null) }
    val fullEntry = navBackStackEntry?.takeIf { isPlayerRoute(it.destination.route) }
    val playerScene = fullEntry?.let { entry ->
        val queueId = entry.savedStateHandle.get<String>(SAVED_QUEUE_ID_KEY)
            ?.takeIf { it.startsWith("queue_${savedProfile?.localStorageScope()}_") }
        PlayingScene(
            id = entry.arguments?.getString("sceneId").orEmpty(),
            savedQueueId = queueId,
            resumePosition = queueId?.let { entry.savedStateHandle.get<Long>(SAVED_QUEUE_POSITION_KEY) },
        )
    } ?: minimizedScene
    val mini = fullEntry == null && minimizedScene != null
    val miniSuspended = mini && (currentRoute == TopLevelDestination.Shorts.route ||
        activeGalleryPhotoViewer != null || currentRoute == SetupRoute || currentRoute == SetupResetRoute)
    val showMini = mini && !miniSuspended
    LaunchedEffect(fullEntry) {
        if (fullEntry != null) minimizedScene = null
    }
    LaunchedEffect(savedProfile) {
        if (savedProfile == null) {
            minimizedScene = null
            activeGalleryPhotoViewer = null
        }
    }
    val navigationChromePolicy = stashNavigationChromeVisualPolicy()
    val activeUiScale = if (isPlayerRoute(currentRoute)) StashUiScale.Default else uiScale
    val view = androidx.compose.ui.platform.LocalView.current
    val activity = remember(context, view) { context.findHostActivity() ?: view.context.findHostActivity() }
    val lightChrome = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val lightStatus = lightChrome && fullEntry == null && activeGalleryPhotoViewer == null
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
        .collectAsState(initial = activity?.isInPictureInPictureMode == true)
    AppOrientationEffect(
        activity = activity,
        request = resolveAppOrientationRequest(
            isFoldLikeLayout = isFoldLikeLayout,
            route = currentRoute,
            playerPresentationMode = playerPresentationMode,
            playbackOrientationMode = playbackOrientationMode,
        ),
    )

    LaunchedEffect(Unit) {
        val restoredQueue = runCatching { localRepository.persistedPlaybackQueue.first() }.getOrNull()
        if (!playbackQueueRestored) {
            playbackQueue = restoredQueue ?: PlayerPlaybackQueue.Empty
            playbackQueueRestored = true
        }
    }

    LaunchedEffect(playbackQueue, playbackQueueRestored) {
        if (playbackQueueRestored) localRepository.savePlaybackQueue(playbackQueue)
    }

    fun updatePlaybackQueue(queue: PlayerPlaybackQueue) {
        playbackQueueRestored = true
        playbackQueue = queue
    }

    LaunchedEffect(savedProfile, currentRoute) {
        if (shouldRedirectSetupWithSavedProfile(savedProfile != null, currentRoute)) {
            navController.navigate(TopLevelDestination.Home.route) {
                popUpTo(SetupRoute) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(savedProfile) {
        val profile = savedProfile ?: return@LaunchedEffect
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
            settingsRepository.saveServerProfile(profile.copy(sessionCookie = login.sessionCookie))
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
                        message = context.getString(
                            R.string.settings_support_update_available_snackbar,
                            notice.latestVersionName,
                        ),
                        actionLabel = context.getString(R.string.settings_support_update_changelog_action),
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
        val old = playbackQueue
        val oldPending = pendingNext
        val activeId = minimizedScene?.id ?: old.currentSceneId?.takeIf {
            isPlayerRoute(navController.currentDestination?.route)
        }
        if (activeId == scene.id) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(context.getString(R.string.v5_already_playing))
            }
            return
        }
        val changed = if (activeId == null) {
            pendingNext = item
            null
        } else {
            old.playNext(item).also(::updatePlaybackQueue)
        }
        undoJob?.cancel()
        undoJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val action = snackbarHostState.showSnackbar(
                message = context.getString(R.string.v5_play_next_feedback, scene.title),
                actionLabel = context.getString(R.string.v5_undo),
                duration = SnackbarDuration.Short,
            )
            if (action == SnackbarResult.ActionPerformed) {
                if (changed != null && playbackQueue === changed) updatePlaybackQueue(old)
                if (changed == null && pendingNext === item) pendingNext = oldPending
            }
        }
    }

    fun onScenesDeleted(ids: Set<String>) {
        if (ids.isEmpty()) return
        if (pendingNext?.sceneId in ids) pendingNext = null
        if (requestedShort?.id in ids) requestedShort = null
        val currentId = minimizedScene?.id ?: playbackQueue.currentSceneId ?: return
        val result = applyPlayerPlaylistDeleteResult(
            playbackQueue, currentId, SceneBulkDeleteResult(ids.toList(), ids),
        )
        updatePlaybackQueue(result.queue)
        if (minimizedScene?.id in ids) {
            minimizedScene = result.sceneToOpen?.let { minimizedScene?.copy(id = it, resumePosition = null) }
        }
    }

    fun openQueuedPlayback(
        queue: PlayerPlaybackQueue,
        sceneId: String,
        continuation: PlayerPlaybackQueueContinuation? = null,
    ) {
        val pending = pendingNext?.takeUnless { queue.selectionOnly }
        if (pending != null) pendingNext = null
        updatePlaybackQueue(if (pending != null) queue.playNext(pending) else queue)
        val presentation = resolvePlayerPresentationLaunchStateForOpenedScene(
            openedFromActivePlayer = isPlayerRoute(navController.currentDestination?.route),
            currentMode = playerPresentationMode,
            currentLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
        )
        playerPresentationMode = presentation.mode
        playerLandscapeAutoFullscreen = presentation.landscapeAutoFullscreen
        playbackQueueContinuation = continuation
        navController.navigate(playerRouteForScene(sceneId))
    }

    fun openPlaybackQueueScene(
        sceneId: String,
        scenes: List<SceneCardModel>,
        randomShuffle: Boolean = false,
        continuation: PlayerPlaybackQueueContinuation? = null,
        resumeExisting: Boolean = false,
    ) {
        val nextQueue = if (resumeExisting) {
            handOffHomeResumePlaybackQueue(playbackQueue, scenes, sceneId)
        } else {
            handOffLoadedResultPlaybackQueue(
                currentQueue = playbackQueue,
                scenes = scenes,
                selectedSceneId = sceneId,
                randomShuffle = shouldApplyPlayerShuffle(randomShuffle, continuation),
            )
        }
        openQueuedPlayback(
            if (resumeExisting) nextQueue else nextQueue.copy(selectionOnly = false),
            sceneId,
            continuation,
        )
    }

    suspend fun saveQueueCopy(queue: PlayerPlaybackQueue, positionMs: Long): Boolean {
        val profile = savedProfile ?: throw IOException()
        return localRepository.savePlaybackQueueCopy(profile, queue, positionMs)
    }

    suspend fun ensurePlaylistTrailingItems(sceneId: String, minimumTrailingCount: Int) {
        val activeProfile = runtimeProfile ?: return
        var continuation = playbackQueueContinuation ?: return
        var base = playbackQueue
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
            }.getOrNull() ?: break
            val completed = if (continuation.hideCompleted) localRepository.completedSceneIds.first() else emptySet()
            if (playbackQueue !== base || playbackQueueContinuation != continuation) break
            val scenes = result.scenes.filterNot { it.id in completed }.applyLocalFavoriteFilter(
                continuation.videoFilterState().localFavoriteOnly,
                favoriteSceneIds,
            )
            continuation = continuation.afterLoadedPage(pageToLoad, result.totalCount)
            queue = appendLoadedResultPlaybackQueue(queue, scenes)
            updatePlaybackQueue(queue)
            base = queue
            playbackQueueContinuation = continuation
        }
    }

    fun navigateTopLevel(destination: TopLevelDestination) {
        val statePolicy = resolveTopLevelNavigationStatePolicy(destination.route)
        navController.navigate(destination.route) {
            popUpTo(navController.graph.startDestinationId) {
                saveState = statePolicy.saveState
            }
            launchSingleTop = true
            restoreState = statePolicy.restoreState
        }
    }

    fun openQueueSection(section: String?) {
        queueSection = section
        navigateTopLevel(TopLevelDestination.Queue)
    }

    fun replaceCurrentPlayerScene(sceneId: String) {
        if (!isPlayerRoute(navController.currentDestination?.route)) {
            minimizedScene = minimizedScene?.copy(id = sceneId, resumePosition = null)
            return
        }
        val savedQueueId = navController.currentBackStackEntry?.savedStateHandle?.get<String>(SAVED_QUEUE_ID_KEY)
        val presentation = resolvePlayerPresentationLaunchStateForOpenedScene(
            openedFromActivePlayer = true,
            currentMode = playerPresentationMode,
            currentLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
        )
        playerPresentationMode = presentation.mode
        playerLandscapeAutoFullscreen = presentation.landscapeAutoFullscreen
        navController.navigate(playerRouteForScene(sceneId)) {
            popUpTo("player/{sceneId}") { inclusive = true }
            launchSingleTop = true
        }
        navController.currentBackStackEntry?.savedStateHandle?.set(SAVED_QUEUE_ID_KEY, savedQueueId)
    }

    fun exitPlayer() {
        if (!isPlayerRoute(navController.currentDestination?.route)) {
            minimizedScene = null
            return
        }
        if (!navController.popBackStack()) {
            navController.navigate(TopLevelDestination.Home.route) {
                popUpTo(navController.graph.startDestinationId) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    StashUiScaleProvider(uiScale = activeUiScale) {
        updateChangelogNotice?.let { notice ->
            AppUpdateChangelogDialog(
                notice = notice,
                onOpenRelease = {
                    updateChangelogNotice = null
                    openExternalUrl(context, notice.releaseUrl)
                },
                onDismiss = { updateChangelogNotice = null },
            )
        }
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                snackbarHost = {
                    SnackbarHost(
                        snackbarHostState,
                        modifier = Modifier.padding(bottom = if (showMini) 84.dp else 0.dp),
                    )
                },
                bottomBar = {
                    if (shouldShowBottomNavigation(currentRoute, isFoldLikeLayout)) {
                        val navigationDividerColor = navigationChromePolicy.dividerRole.toNavigationChromeColor()
                            .copy(alpha = navigationChromePolicy.dividerAlpha)
                        val navigationContainerColor = navigationChromePolicy.containerRole.toNavigationChromeColor()
                            .copy(alpha = navigationChromePolicy.containerAlpha)
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(navigationContainerColor)
                                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                                .height(64.dp)
                                .selectableGroup()
                                .drawBehind {
                                    drawLine(
                                        color = navigationDividerColor,
                                        start = Offset.Zero,
                                        end = Offset(size.width, 0f),
                                        strokeWidth = 1.dp.toPx(),
                                    )
                                },
                        ) {
                            topLevelDestinations.forEach { destination ->
                                val destinationLabel = stringResource(destination.labelRes)
                                NavigationBarItem(
                                    selected = isTopLevelDestinationSelected(currentRoute, currentDestination?.hierarchy?.map { it.route }, destination),
                                    onClick = {
                                        if (destination == TopLevelDestination.Queue) queueSection = null
                                        if (destination == TopLevelDestination.Shorts && currentRoute != destination.route) requestedShort = null
                                        navigateTopLevel(destination)
                                    },
                                    icon = {
                                        TopLevelDestinationIcon(
                                            destination = destination,
                                            label = destinationLabel,
                                            showBadge = destination == TopLevelDestination.Settings &&
                                                availableUpdateNotice != null,
                                        )
                                    },
                                    colors = navigationChromePolicy.navigationBarItemColors(),
                                    label = {
                                        Text(
                                            destinationLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                },
            ) { paddingValues ->
                Box(Modifier.fillMaxSize()) {
                    androidx.compose.foundation.layout.Row {
                        val navHostModifier = if (shouldApplyScaffoldChromePadding(currentRoute)) {
                            Modifier.weight(1f).padding(paddingValues).padding(bottom = if (showMini) 90.dp else 0.dp)
                        } else {
                            Modifier.weight(1f)
                        }
                        if (shouldShowNavigationRail(currentRoute, isFoldLikeLayout)) {
                            NavigationRail(
                                containerColor = navigationChromePolicy.containerRole.toNavigationChromeColor()
                                    .copy(alpha = navigationChromePolicy.containerAlpha),
                            ) {
                                topLevelDestinations.forEach { destination ->
                                    val destinationLabel = stringResource(destination.labelRes)
                                    NavigationRailItem(
                                        selected = isTopLevelDestinationSelected(currentRoute, currentDestination?.hierarchy?.map { it.route }, destination),
                                        onClick = {
                                            if (destination == TopLevelDestination.Queue) queueSection = null
                                            if (destination == TopLevelDestination.Shorts && currentRoute != destination.route) requestedShort = null
                                            navigateTopLevel(destination)
                                        },
                                        icon = {
                                            TopLevelDestinationIcon(
                                                destination = destination,
                                                label = destinationLabel,
                                                showBadge = destination == TopLevelDestination.Settings &&
                                                    availableUpdateNotice != null,
                                            )
                                        },
                                        colors = navigationChromePolicy.navigationRailItemColors(),
                                        label = { Text(destinationLabel) },
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = resolveStashStartDestination(savedProfile != null),
                            modifier = navHostModifier,
                        ) {
                            composable(SetupRoute) {
                                ServerSetupRoute(
                                    onSaveVerified = onSaveVerified,
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    onContinue = {
                                        navController.navigate(TopLevelDestination.Home.route) {
                                            popUpTo(SetupRoute) { inclusive = true }
                                        }
                                    },
                                )
                            }
                            composable(SetupResetRoute) {
                                ServerSetupRoute(
                                    onSaveVerified = onSaveVerified,
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    onContinue = {
                                        navController.navigate(TopLevelDestination.Home.route) {
                                            popUpTo(SetupResetRoute) { inclusive = true }
                                        }
                                    },
                                )
                            }
                            composable(TopLevelDestination.Home.route) {
                                HomeRoute(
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
                                    onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                    onOpenQueue = { openQueueSection("queue") },
                                    onOpenWatchLater = { openQueueSection("later") },
                                    onOpenFavorites = { openQueueSection("fav") },
                                    onPlayNext = ::playNext,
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
                            }
                            composable(TopLevelDestination.Explore.route) {
                                ExploreRoute(
                                    onScenesDeleted = ::onScenesDeleted,
                                    onPlayNext = ::playNext,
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
                            }
                            composable(TopLevelDestination.Shorts.route) {
                                ShortsRoute(
                                    initialScene = requestedShort,
                                    onScenesDeleted = ::onScenesDeleted,
                                    isFoldLikeLayout = isFoldLikeLayout,
                                )
                            }
                            composable(TopLevelDestination.Gallery.route) {
                                GalleryRoute(
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    onOpenGallery = { galleryId ->
                                        navController.navigate(galleryDetailRouteForGallery(galleryId))
                                    },
                                    onOpenPhoto = { session ->
                                        activeGalleryPhotoViewer = session
                                    },
                                    onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                )
                            }
                            composable("gallery/{galleryId}") { backStackEntry ->
                                GalleryDetailRoute(
                                    galleryId = backStackEntry.arguments?.getString("galleryId") ?: "",
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    onNavigateBack = {
                                        if (!navController.popBackStack()) {
                                            navController.navigate(TopLevelDestination.Gallery.route) {
                                                launchSingleTop = true
                                            }
                                        }
                                    },
                                    onOpenPhoto = { session ->
                                        activeGalleryPhotoViewer = session
                                    },
                                    onOpenScene = { sceneId ->
                                        openQueuedPlayback(buildPlayerPlaybackQueue(emptyList(), sceneId), sceneId)
                                    },
                                    onOpenGallery = { linkedGalleryId -> navController.navigate(galleryDetailRouteForGallery(linkedGalleryId)) },
                                    onOpenSettings = { navigateTopLevel(TopLevelDestination.Settings) },
                                )
                            }
                            composable(TopLevelDestination.Queue.route) {
                                QueueRoute(
                                    initialSection = queueSection,
                                    onSectionHandled = { queueSection = null },
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    currentSceneId = playbackQueue.currentSceneId,
                                    savedProfile = savedProfile,
                                    onResumeSavedQueue = { saved ->
                                        val sceneId = saved.queue.currentSceneId
                                        if (sceneId != null) {
                                            openQueuedPlayback(saved.queue, sceneId)
                                            navController.currentBackStackEntry?.savedStateHandle?.apply {
                                                set(SAVED_QUEUE_ID_KEY, saved.id)
                                                set(SAVED_QUEUE_POSITION_KEY, saved.positionMs)
                                            }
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
                            }
                            composable(TopLevelDestination.Settings.route) {
                                SettingsRoute(
                                    isFoldLikeLayout = isFoldLikeLayout,
                                    hasAvailableUpdate = availableUpdateNotice != null,
                                    onOpenSection = { route -> navController.navigate(route) },
                                    onOpenSetting = { section, target ->
                                        navController.navigate(section.route)
                                        navController.currentBackStackEntry?.savedStateHandle?.set("focusSetting", target)
                                    },
                                )
                            }
                            SettingsSection.entries.forEach { section ->
                                composable(section.route) { settingsEntry ->
                                    SettingsDetailRoute(
                                        focusSetting = settingsEntry.savedStateHandle.get<String>("focusSetting"),
                                        section = section,
                                        isFoldLikeLayout = isFoldLikeLayout,
                                        availableUpdateNotice = availableUpdateNotice,
                                        onUpdateNoticeChange = { availableUpdateNotice = it },
                                        onNavigateBack = {
                                            if (!navController.popBackStack()) {
                                                navController.navigate(SettingsDestinations.Root) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        onOpenOnboarding = { navController.navigate(SetupResetRoute) },
                                    )
                                }
                            }
                            composable("player/{sceneId}") { /* The shared player is hosted above both destinations. */ }
                        }
                    }
                    playerScene?.let { scene ->
                        val sceneId = scene.id
                        val savedQueueId = scene.savedQueueId
                        val playerModifier = when {
                            pictureInPicture -> Modifier.fillMaxSize()
                            miniSuspended -> Modifier.height(0.dp).clearAndSetSemantics {}
                            mini -> Modifier.align(Alignment.BottomCenter)
                                .padding(paddingValues)
                                .padding(start = if (isFoldLikeLayout) 88.dp else 12.dp, end = 12.dp, bottom = 8.dp)
                                .widthIn(max = 530.dp).fillMaxWidth().height(76.dp).clip(RoundedCornerShape(21.dp))
                            else -> Modifier.fillMaxSize()
                        }
                        Box(playerModifier) {
                            key(sceneId) {
                                PlayerRoute(
                                    sceneId = sceneId,
                                    resumePlaylistPositionMs = scene.resumePosition,
                                    minimized = mini,
                                    miniSuspended = miniSuspended,
                                    onMinimize = {
                                        minimizedScene = scene
                                        playerPresentationMode = PlayerPresentationMode.WatchPage
                                        playerLandscapeAutoFullscreen = false
                                        navController.popBackStack()
                                    },
                                    onExpand = {
                                        navController.navigate(playerRouteForScene(scene.id))
                                        navController.currentBackStackEntry?.savedStateHandle?.set(SAVED_QUEUE_ID_KEY, scene.savedQueueId)
                                    },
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
                                    playbackQueue = playbackQueue,
                                    initialPresentationMode = playerPresentationMode,
                                    initialLandscapeAutoFullscreen = playerLandscapeAutoFullscreen,
                                    initialPlaybackSpeed = playerPlaybackSpeed,
                                    onPlaybackQueueChange = ::updatePlaybackQueue,
                                    onPresentationStateChange = { mode, landscapeAutoFullscreen ->
                                        playerPresentationMode = mode
                                        playerLandscapeAutoFullscreen = landscapeAutoFullscreen
                                    },
                                    onPlaybackSpeedChange = { playerPlaybackSpeed = it },
                                    onOpenScene = { sceneId -> replaceCurrentPlayerScene(sceneId) },
                                    onOpenSettings = {
                                        minimizedScene = scene
                                        navController.popBackStack()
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
                        navController.navigate(galleryDetailRouteForGallery(galleryId))
                    },
                )
            }
        }
    }
}

@Composable
private fun AppUpdateChangelogDialog(
    notice: AppUpdateNotice,
    onOpenRelease: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    R.string.settings_support_update_changelog_title,
                    notice.latestVersionName,
                ),
            )
        },
        text = {
            Text(
                text = notice.changelog?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.settings_support_update_changelog_empty),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = {
            TextButton(onClick = onOpenRelease) {
                Text(stringResource(R.string.settings_support_update_open_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.settings_support_update_changelog_close))
            }
        },
    )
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


private fun openExternalUrl(context: Context, url: String) {
    if (openSupportUrl(context, url) != null) {
        StashDebugLogBuffer.record("Navigation", "External URL open failed")
    }
}

private fun currentAppVersionName(context: Context): String {
    return runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }.getOrDefault("")
}

private fun isTopLevelDestinationSelected(
    currentRoute: String?,
    hierarchyRoutes: Sequence<String?>?,
    destination: TopLevelDestination,
): Boolean = when (destination) {
    TopLevelDestination.Settings -> SettingsDestinations.isSettingsRoute(currentRoute)
    else -> hierarchyRoutes?.any { it == destination.route } == true
}

private fun PlayerPlaybackQueueContinuation.videoFilterState() = when (this) {
    is PlayerPlaybackQueueContinuation.Browse -> videoFilter
    is PlayerPlaybackQueueContinuation.Explore -> videoFilter
}

@Composable
private fun StashNavigationColorRole.toNavigationChromeColor(): Color = when (this) {
    StashNavigationColorRole.Surface -> MaterialTheme.colorScheme.surface
    StashNavigationColorRole.OnSurfaceVariant -> MaterialTheme.colorScheme.onSurfaceVariant
    StashNavigationColorRole.Primary -> MaterialTheme.colorScheme.primary
    StashNavigationColorRole.PrimaryContainer -> MaterialTheme.colorScheme.primaryContainer
    StashNavigationColorRole.Outline -> MaterialTheme.colorScheme.outline
}

@Composable
private fun StashNavigationChromeVisualPolicy.navigationBarItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = selectedIconRole.toNavigationChromeColor().copy(alpha = selectedContentAlpha),
    selectedTextColor = selectedTextRole.toNavigationChromeColor().copy(alpha = selectedContentAlpha),
    indicatorColor = Color.Transparent,
    unselectedIconColor = unselectedIconRole.toNavigationChromeColor().copy(alpha = unselectedContentAlpha),
    unselectedTextColor = unselectedTextRole.toNavigationChromeColor().copy(alpha = unselectedContentAlpha),
    disabledIconColor = unselectedIconRole.toNavigationChromeColor().copy(alpha = disabledContentAlpha),
    disabledTextColor = unselectedTextRole.toNavigationChromeColor().copy(alpha = disabledContentAlpha),
)

@Composable
private fun StashNavigationChromeVisualPolicy.navigationRailItemColors() = NavigationRailItemDefaults.colors(
    selectedIconColor = selectedIconRole.toNavigationChromeColor().copy(alpha = selectedContentAlpha),
    selectedTextColor = selectedTextRole.toNavigationChromeColor().copy(alpha = selectedContentAlpha),
    indicatorColor = selectedIndicatorRole.toNavigationChromeColor().copy(alpha = indicatorAlpha),
    unselectedIconColor = unselectedIconRole.toNavigationChromeColor().copy(alpha = unselectedContentAlpha),
    unselectedTextColor = unselectedTextRole.toNavigationChromeColor().copy(alpha = unselectedContentAlpha),
    disabledIconColor = unselectedIconRole.toNavigationChromeColor().copy(alpha = disabledContentAlpha),
    disabledTextColor = unselectedTextRole.toNavigationChromeColor().copy(alpha = disabledContentAlpha),
)
