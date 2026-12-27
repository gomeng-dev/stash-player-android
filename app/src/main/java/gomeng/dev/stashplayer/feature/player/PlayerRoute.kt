package gomeng.dev.stashplayer.feature.player

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.app.findHostActivity
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.network.StashStreamSourceCategory
import gomeng.dev.stashplayer.core.network.findStashSpriteAtTime
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.BrightnessController
import gomeng.dev.stashplayer.core.player.PLAYER_CONTROLS_AUTO_HIDE_MS
import gomeng.dev.stashplayer.core.player.PlaybackSession
import gomeng.dev.stashplayer.core.player.PlaybackSource
import gomeng.dev.stashplayer.core.player.PlayerBackAction
import gomeng.dev.stashplayer.core.player.PlayerFastPlaybackHoldState
import gomeng.dev.stashplayer.core.player.PlayerGestureExclusionBounds
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerState
import gomeng.dev.stashplayer.core.player.PlayerNextAction
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerPlaylistDrawerHostScope
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragRelease
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.PlayerPresentationMode
import gomeng.dev.stashplayer.core.player.PlayerPresentationRouteState
import gomeng.dev.stashplayer.core.player.PlayerPreviousAction
import gomeng.dev.stashplayer.core.player.PlayerStreamFallbackDecision
import gomeng.dev.stashplayer.core.player.PlayerStreamSelectionController
import gomeng.dev.stashplayer.core.player.PlayerStreamSourceCandidateLabel
import gomeng.dev.stashplayer.core.player.PlayerTransportController
import gomeng.dev.stashplayer.core.player.QueuePlaybackDefaults
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.StashPictureInPictureController
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.VideoZoom
import gomeng.dev.stashplayer.core.player.VolumeController
import gomeng.dev.stashplayer.core.player.allowsPlayerPresentationModeChanges
import gomeng.dev.stashplayer.core.player.appendSimilarSceneToPlaybackQueue
import gomeng.dev.stashplayer.core.player.buildPlayerDebugInfoUiState
import gomeng.dev.stashplayer.core.player.buildPlayerPresentationMotionState
import gomeng.dev.stashplayer.core.player.buildPlayerStreamPreferenceOptions
import gomeng.dev.stashplayer.core.player.buildPlayerStreamSourceOptions
import gomeng.dev.stashplayer.core.player.buildSingleScenePlaybackQueue
import gomeng.dev.stashplayer.core.player.formatPlayerInfoDrawerResolution
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.player.nextPlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.playerAspectRatioHudText
import gomeng.dev.stashplayer.core.player.playerDebugOverlayText
import gomeng.dev.stashplayer.core.player.playerLockedTouchHint
import gomeng.dev.stashplayer.core.player.playerPlaybackOrientationHudText
import gomeng.dev.stashplayer.core.player.playerPlaybackSpeedHudText
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationClickLogMessage
import gomeng.dev.stashplayer.core.player.playerSimilarRecommendationQueueLogMessage
import gomeng.dev.stashplayer.core.player.resolvePlayerOpeningPositionMs
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistDrawerPresentationPolicy
import gomeng.dev.stashplayer.core.player.resolvePlayerPresentationOverlayAlpha
import gomeng.dev.stashplayer.core.player.resolvePlayerResumeStartPositionMs
import gomeng.dev.stashplayer.core.player.sanitizePlaybackErrorText
import gomeng.dev.stashplayer.core.player.selectSimilarSceneForPlayback
import gomeng.dev.stashplayer.core.player.shouldAutoFallbackPlaybackSource
import gomeng.dev.stashplayer.core.player.shouldAutoHidePlayerControls
import gomeng.dev.stashplayer.core.player.shouldHidePlayerSystemBars
import gomeng.dev.stashplayer.core.player.shouldPromptForPlayerResumePosition
import gomeng.dev.stashplayer.core.player.subtitleTrackLanguageCode
import gomeng.dev.stashplayer.core.player.togglePlayerLockState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.settings.SubtitleLanguageSettingCopy
import gomeng.dev.stashplayer.feature.settings.SubtitleSettingsContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val RESUME_PROMPT_SECONDS = 4

private val PLAYER_PRESENTATION_MOTION_DURATION_MS = 240
private val PLAYER_SIDE_CONTROL_OVERLAY_AUTO_HIDE_MS = 2_000L
private val PLAYER_SIDE_CONTROL_OVERLAY_FADE_MS = 220
@Composable
fun PlayerRoute(
    sceneId: String,
    isFoldLikeLayout: Boolean,
    playbackQueue: PlayerPlaybackQueue = buildSingleScenePlaybackQueue(sceneId),
    initialPresentationMode: PlayerPresentationMode = PlayerPresentationMode.WatchPage,
    initialLandscapeAutoFullscreen: Boolean = false,
    initialPlaybackSpeed: Float = 1f,
    onPlaybackQueueChange: (PlayerPlaybackQueue) -> Unit = {},
    onPresentationStateChange: (PlayerPresentationMode, Boolean) -> Unit = { _, _ -> },
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onOpenScene: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onExitPlayer: () -> Unit = {},
    onPlaylistDrawerOpen: suspend (String, Int) -> Unit = { _, _ -> },
    resumePlaylistPositionMs: Long? = null,
    onSavePlaylist: (suspend (PlayerPlaybackQueue, Long) -> Boolean)? = null,
    onPlaylistCheckpoint: ((Long) -> Unit)? = null,
    onMinimize: (() -> Unit)? = null,
    minimized: Boolean = false,
    miniSuspended: Boolean = false,
    onExpand: () -> Unit = {},
    onScenesDeleted: (Set<String>) -> Unit = {},
    onManageScene: (String) -> Unit = {},
    externalSheetVisible: Boolean = false,
) {
    val context = LocalContext.current
    val settingsRepository = context.stashSettings
    val activeProfile = LocalStashSession.current.active
    if (activeProfile == null) {
        PlayerActionMessage(
            message = stashString(R.string.auto_kr_0470),
            primaryActionLabel = stashString(R.string.auto_kr_0270),
            onPrimaryAction = onOpenSettings,
        )
        return
    }

    val sessions = (context.applicationContext as StashPlayerApp).playbackSessions
    val current by sessions.current.collectAsStateWithLifecycle()
    val session = current?.takeIf { it.sceneId == sceneId && it.profile == activeProfile }
    if (session == null) {
        if (!minimized) PlayerLoadingMessage(stashString(R.string.auto_kr_0472))
        return
    }
    val source by session.source.collectAsStateWithLifecycle()
    val stream = (source as? PlaybackSource.Available)?.stream
    val loadError = (source as? PlaybackSource.Failure)?.message
    val preferences = settingsRepository.playbackPreferences()
    LaunchedEffect(session, preferences?.backgroundPlaybackEnabled) {
        preferences?.let { session.setBackgroundPlayback(it.backgroundPlaybackEnabled) }
    }
    when {
        minimized && (loadError != null || stream == null || preferences == null) -> {
            if (!miniSuspended) PlayerMini(
                title = playbackQueue.items.firstOrNull { it.sceneId == sceneId }?.title.orEmpty(),
                progress = stashString(if (loadError != null) R.string.player_v5_load_error else R.string.player_v5_loading),
                onExpand = onExpand,
                onClose = onExitPlayer,
                onRetry = if (loadError != null) session::reload else null,
            )
        }
        loadError != null -> PlayerActionMessage(
            message = stashString(R.string.auto_kr_0471, loadError),
            primaryActionLabel = stashString(R.string.auto_kr_0031),
            onPrimaryAction = session::reload,
            secondaryActionLabel = stashString(R.string.auto_kr_0270),
            onSecondaryAction = onOpenSettings,
        )
        stream == null || preferences == null -> PlayerLoadingMessage(stashString(R.string.auto_kr_0472))
        else -> preferences.RealPlayerRoute(
            sceneId = sceneId,
            session = session,
            stream = stream,
            settingsRepository = settingsRepository,
            isFoldLikeLayout = isFoldLikeLayout,
            playbackQueue = playbackQueue.withCurrent(sceneId),
            initialPresentationMode = initialPresentationMode,
            initialLandscapeAutoFullscreen = initialLandscapeAutoFullscreen,
            initialPlaybackSpeed = initialPlaybackSpeed,
            onPlaybackQueueChange = onPlaybackQueueChange,
            onPresentationStateChange = onPresentationStateChange,
            onPlaybackSpeedChange = onPlaybackSpeedChange,
            onOpenScene = onOpenScene,
            onOpenSettings = onOpenSettings,
            onExitPlayer = onExitPlayer,
            onPlaylistDrawerOpen = onPlaylistDrawerOpen,
            resumePlaylistPositionMs = resumePlaylistPositionMs,
            onSavePlaylist = onSavePlaylist,
            onPlaylistCheckpoint = onPlaylistCheckpoint,
            onMinimize = onMinimize,
            minimized = minimized,
            miniSuspended = miniSuspended,
            onExpand = onExpand,
            onScenesDeleted = onScenesDeleted,
            onManageScene = onManageScene,
            externalSheetVisible = externalSheetVisible,
        )
    }
}

@Composable
private fun PlaybackPreferences.RealPlayerRoute(
    session: PlaybackSession,
    sceneId: String,
    stream: StashStream,
    settingsRepository: StashSettingsRepository,
    isFoldLikeLayout: Boolean,
    playbackQueue: PlayerPlaybackQueue,
    initialPresentationMode: PlayerPresentationMode,
    initialLandscapeAutoFullscreen: Boolean,
    initialPlaybackSpeed: Float,
    onPlaybackQueueChange: (PlayerPlaybackQueue) -> Unit,
    onPresentationStateChange: (PlayerPresentationMode, Boolean) -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onExitPlayer: () -> Unit,
    onPlaylistDrawerOpen: suspend (String, Int) -> Unit,
    resumePlaylistPositionMs: Long?,
    onSavePlaylist: (suspend (PlayerPlaybackQueue, Long) -> Boolean)?,
    onPlaylistCheckpoint: ((Long) -> Unit)?,
    onMinimize: (() -> Unit)?,
    minimized: Boolean,
    miniSuspended: Boolean,
    onExpand: () -> Unit,
    onScenesDeleted: (Set<String>) -> Unit,
    onManageScene: (String) -> Unit,
    externalSheetVisible: Boolean,
) {
    val context = LocalContext.current
    val profile = session.profile
    val client = session.client
    val onRefreshStream = session::refreshMetadata
    val localView = LocalView.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val localRepository = LocalStashSession.current.library
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val latestPlaylistCheckpoint by rememberUpdatedState(onPlaylistCheckpoint)
    val notices = rememberPlayerNotices(sceneId, playbackQueue)
    val files = androidx.compose.runtime.key(session) {
        rememberPlayerFiles(settingsRepository, notices, session::setDevicePreview)
    }
    PlayerSettingsSheet(files, settingsRepository, notices) { SubtitleSettingsContent() }
    val deviceMovie = files.movie
    if (deviceMovie != null) {
        DeviceMoviePlayer(deviceMovie, files, this)
        return
    }
    val activity = remember(context, localView) { context.findHostActivity() ?: localView.context.findHostActivity() }
    val baseResolvedCandidates = PlayerStreamSelectionController.resolvedCandidates(stream)
    var activeCandidateIndex by remember(session) { mutableIntStateOf(session.selectedIndex) }
    var streamPreference by remember(session, defaultStreamPreference) { mutableStateOf(session.preference ?: defaultStreamPreference) }
    var prepareRequestKey by remember(session) { mutableLongStateOf(0L) }
    val resolvedCandidates = PlayerStreamSelectionController.orderResolvedCandidatesForPreference(
        resolvedCandidates = baseResolvedCandidates,
        streamCandidates = stream.streamCandidates,
        preference = streamPreference,
    )
    var reprepareStartPositionMs by remember(session) { mutableStateOf<Long?>(null) }
    var seekPreviewState by remember(session) { mutableStateOf(PlayerSeekPreviewControllerState()) }
    val activeCandidate = resolvedCandidates[
        PlayerStreamSelectionController.coerceCandidateIndex(activeCandidateIndex, resolvedCandidates.size),
    ]
    val activeCandidateKey = PlayerStreamSelectionController.candidateKey(activeCandidate)
    val controller = session.controller
    val externalCaptions = files.captions.takeUnless { subtitleLanguage == SubtitleLanguagePreference.Off }
    val importedCue = rememberDeviceCue(controller, externalCaptions)
    LaunchedEffect(session, activeCandidateIndex, streamPreference) {
        session.selectedIndex = activeCandidateIndex
        session.preference = streamPreference
    }
    val suggestions by session.recommendations.state.collectAsStateWithLifecycle()
    val similarRecommendations = suggestions.items
    val similarRecommendationsLoading = suggestions.loading
    val similarRecommendationsError = suggestions.error
    val similarRecommendationsSource = suggestions.source
    val brightnessController = remember(activity) { activity?.let(::BrightnessController) }
    val volumeController = remember(context) { VolumeController(context) }

    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var presentationRouteState by remember(sceneId) {
        mutableStateOf(
            PlayerPresentationRouteState.initial(initialPresentationMode)
                .copy(landscapeAutoFullscreen = initialLandscapeAutoFullscreen)
                .forDeviceLandscape(isLandscape && !minimized),
        )
    }
    val canChangePlayerPresentation = allowsPlayerPresentationModeChanges(isLandscape)
    val fullscreenPlayerActive = presentationRouteState.fullscreenPlayerActive
    val presentationTransitionActive = presentationRouteState.presentationTransitionActive
    val fullscreenChromeActive = presentationRouteState.fullscreenChromeActive
    val playerSurfacePresentationMode = presentationRouteState.playerSurfacePresentationMode
    val presentationDragUpdate = presentationRouteState.dragUpdate
    val presentationProgressAnimation = remember(sceneId) {
        Animatable(if (presentationRouteState.targetMode == PlayerPresentationMode.Fullscreen) 1f else 0f)
    }
    LaunchedEffect(isLandscape) {
        if (!minimized) presentationRouteState = presentationRouteState.forDeviceLandscape(isLandscape)
    }
    LaunchedEffect(presentationRouteState.targetMode, presentationRouteState.landscapeAutoFullscreen) {
        onPresentationStateChange(
            presentationRouteState.targetMode,
            presentationRouteState.landscapeAutoFullscreen,
        )
    }
    LaunchedEffect(sceneId, presentationRouteState.targetMode, presentationDragUpdate) {
        val dragUpdate = presentationDragUpdate
        if (dragUpdate != null) {
            presentationProgressAnimation.snapTo(dragUpdate.progress.coerceIn(0f, 1f))
        } else {
            presentationRouteState.releaseProgress?.let { releaseProgress ->
                presentationProgressAnimation.snapTo(releaseProgress.coerceIn(0f, 1f))
                presentationRouteState = presentationRouteState.copy(releaseProgress = null)
            }
            val targetMode = presentationRouteState.targetMode
            val targetProgress = if (targetMode == PlayerPresentationMode.Fullscreen) 1f else 0f
            if (presentationRouteState.settledMode != targetMode || presentationProgressAnimation.value != targetProgress) {
                presentationProgressAnimation.animateTo(
                    targetValue = targetProgress,
                    animationSpec = tween(
                        durationMillis = PLAYER_PRESENTATION_MOTION_DURATION_MS,
                        easing = FastOutSlowInEasing,
                    ),
                )
            }
            presentationRouteState = presentationRouteState.settleAnimation()
        }
    }
    val statusHeight = with(LocalDensity.current) { WindowInsets.statusBarsIgnoringVisibility.getTop(this).toDp() }
    val windowSize = playerWindowSize()
    val windowHeight = (windowSize.height - statusHeight).coerceAtLeast(0.dp)
    val playerHeight = (windowHeight * 0.386f).coerceIn(264.dp, 395.dp)
    val panelHeight = (windowHeight - playerHeight).coerceAtLeast(0.dp)
    val panelMaxTranslationYPx = with(LocalDensity.current) { panelHeight.toPx() }
    val presentationMotionState = buildPlayerPresentationMotionState(
        transitionProgress = presentationProgressAnimation.value,
        maxWatchPageContentTranslationYPx = panelMaxTranslationYPx,
        presentationGestureMode = presentationRouteState.gestureMode,
        dragUpdate = presentationDragUpdate,
    )
    val fullscreenInfoPolicy = PlayerWatchPageController.resolveFullscreenOverlayInfoPolicy(
        legacyInfoDrawerState = PlayerInfoDrawerState.Collapsed,
        legacyDragDeltaPx = 0f,
        watchPageDetailsVisible = true,
    )
    val infoDrawerState = fullscreenInfoPolicy.overlayInfoState
    val infoDrawerLayout = fullscreenInfoPolicy.overlayLayout
    var playerGestureExclusionBounds by remember { mutableStateOf<PlayerGestureExclusionBounds?>(null) }
    var playerGesturesSuspendedByModalSurface by remember { mutableStateOf(false) }
    var detailsVisible by remember { mutableStateOf(false) }
    var quickActionPressed by remember { mutableStateOf(false) }
    var bottomControlsHeightPx by remember { mutableFloatStateOf(0f) }
    var noticeHeightPx by remember { mutableIntStateOf(0) }
    var topControlsHeightPx by remember { mutableFloatStateOf(0f) }
    var lastControlInteractionAtMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val resolvedResumeStartPositionMs = remember(session, resumePlaylistPositionMs) {
        resolvePlayerResumeStartPositionMs(
            startPositionMs = stream.startPositionMs,
            durationSeconds = stream.durationSeconds,
            savedQueuePositionMs = resumePlaylistPositionMs,
            resumeEnabled = resumeEnabled,
        )
    }
    val openingPositionMs = remember(session, resumePlaylistPositionMs) {
        if (resumePlaylistPositionMs == 0L) 0L else resolvePlayerOpeningPositionMs(resolvedResumeStartPositionMs, introSkipSeconds, stream.durationSeconds)
    }
    var positionMs by remember(session) {
        mutableLongStateOf(if (session.prepared) controller.player.currentPosition.coerceAtLeast(0L) else openingPositionMs)
    }
    var durationMs by remember(session) {
        mutableLongStateOf(controller.player.duration.takeIf { it > 0L } ?: ((stream.durationSeconds ?: 0.0) * 1_000L).toLong())
    }
    val playingState = remember(session) { mutableStateOf(controller.player.isPlaying) }
    val isPlaying by playingState
    var playbackStatus by remember(session) { mutableStateOf(PlayerPlaybackUiStatus.Loading) }
    var playbackErrorText by remember(session) { mutableStateOf<String?>(null) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var sideControlOverlayState by remember { mutableStateOf<PlayerSideControlOverlayState?>(null) }
    var sideControlOverlayVisible by remember { mutableStateOf(false) }
    var sideControlOverlayDragging by remember { mutableStateOf(false) }
    var subtitleCueText by remember(session) { mutableStateOf<String?>(null) }
    val seekPreview = seekPreviewState.preview
    val pictureInPictureActive by StashPictureInPictureController.active.collectAsStateWithLifecycle(
        initialValue = activity?.isInPictureInPictureMode == true,
    )
    DisposableEffect(brightnessController, minimized, pictureInPictureActive) {
        onDispose { brightnessController?.restore() }
    }

    fun markPlayerInteraction() {
        lastControlInteractionAtMs = System.currentTimeMillis()
    }

    fun exitFullscreenToWatchPage() {
        val update = presentationRouteState.exitFullscreenToWatchPage()
        presentationRouteState = update.state
        if (update.refreshControls) {
            controlsVisible = true
            lastControlInteractionAtMs = System.currentTimeMillis()
        }
    }

    fun updatePresentationDrag(update: PlayerPresentationDragUpdate?) {
        presentationRouteState = presentationRouteState.withDragUpdate(update)
    }

    fun releasePresentationDrag(release: PlayerPresentationDragRelease) {
        val update = presentationRouteState.withDragRelease(release)
        presentationRouteState = update.state
        if (update.refreshControls) {
            controlsVisible = true
            lastControlInteractionAtMs = System.currentTimeMillis()
        }
    }

    fun showSideControlOverlay(kind: PlayerSideControlKind, fraction: Float) {
        sideControlOverlayVisible = true
        sideControlOverlayState = PlayerSideControlOverlayState(
            kind = kind,
            fraction = fraction.coerceIn(0f, 1f),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    fun updateBrightnessFraction(fraction: Float): String {
        val controller = brightnessController ?: return stashString(R.string.auto_kr_0480)
        val value = controller.setFraction(fraction)
        showSideControlOverlay(PlayerSideControlKind.Brightness, value)
        return controller.label(value)
    }

    fun updateVolumeFraction(fraction: Float): String {
        val value = volumeController.setFraction(fraction)
        showSideControlOverlay(PlayerSideControlKind.Volume, value)
        return volumeController.label(value)
    }

    var playbackSpeed by remember(session) {
        mutableFloatStateOf(if (session.prepared) controller.player.playbackParameters.speed else initialPlaybackSpeed)
    }
    var fastPlaybackHoldState by remember { mutableStateOf(PlayerFastPlaybackHoldState.Idle) }
    var aspectRatioMode by remember { mutableStateOf(AspectRatioMode.Fit) }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var zoom by remember(sceneId, fullscreenPlayerActive, aspectRatioMode, minimized) { mutableStateOf(VideoZoom()) }
    fun transformVideo(factor: Float, translation: Offset, center: Offset) {
        val size = controller.player.videoSize
        val width = size.width.takeIf { it > 0 } ?: stream.width ?: 0
        val height = size.height.takeIf { it > 0 } ?: stream.height ?: 0
        val ratio = controller.fittedAspectRatio(viewport.width, viewport.height)
            ?: (width.toFloat() * size.pixelWidthHeightRatio / height.coerceAtLeast(1))
        sideControlOverlayVisible = false
        zoom = zoom.transform(
            factor, translation.x, translation.y, center.x - viewport.width / 2f, center.y - viewport.height / 2f,
            viewport.width.toFloat(), viewport.height.toFloat(), ratio, aspectRatioMode,
        )
        markPlayerInteraction()
    }
    val changeZoom: (Float) -> Unit = { step ->
        controlsVisible = true
        transformVideo(
            if (step == 0f) 1f / zoom.scale else (zoom.scale + step) / zoom.scale,
            Offset.Zero, Offset(viewport.width / 2f, viewport.height / 2f),
        )
    }
    LaunchedEffect(viewport) {
        if (zoom.scale > 1f) transformVideo(1f, Offset.Zero, Offset.Zero)
    }
    val tags = rememberPlayerStashTags(stream, client, notices, onRefreshStream) {
        markPlayerInteraction()
        controlsVisible = true
    }
    val actions = rememberPlayerSceneActions(session, stream, positionMs, durationMs, notices, tags) {
        markPlayerInteraction()
        controlsVisible = true
    }
    val ratingState = actions.rating
    val playlist = rememberPlayerPlaylist(
        session = session,
        playbackQueue = playbackQueue,
        fullscreenPlayerActive = fullscreenPlayerActive,
        positionMs = positionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        notices = notices,
        onInteraction = {
            markPlayerInteraction()
            controlsVisible = true
        },
        onPlaybackQueueChange = onPlaybackQueueChange,
        onPlaylistDrawerOpen = onPlaylistDrawerOpen,
        onSavePlaylist = onSavePlaylist,
        onOpenScene = onOpenScene,
        onExitPlayer = onExitPlayer,
        onScenesDeleted = onScenesDeleted,
    )
    val playlistDrawerOpen = playlist.visible
    val playlistItems = playlist.items
    val retrySimilarRecommendations: () -> Unit = {
        markPlayerInteraction()
        controlsVisible = true
        scope.launch { session.recommendations.load(retry = true) }
    }
    var autoAdvanceArmed by remember(session) { mutableStateOf(session.endVisit.armed) }
    val shouldShowResumePrompt = !session.prepared && resumePlaylistPositionMs == null &&
        shouldPromptForPlayerResumePosition(
            resolvedResumeStartPositionMs, minimized = minimized, pictureInPicture = pictureInPictureActive,
        )
    var resumeStartPositionMs by remember(session) {
        mutableStateOf<Long?>(
            if (shouldShowResumePrompt) {
                null
            } else {
                openingPositionMs
            },
        )
    }
    var resumePromptVisible by remember(session) { mutableStateOf(shouldShowResumePrompt) }
    var resumeSeconds by remember(session) { mutableIntStateOf(RESUME_PROMPT_SECONDS) }
    fun startFromPrompt(atMs: Long) {
        markPlayerInteraction()
        positionMs = atMs
        resumeStartPositionMs = atMs
        resumePromptVisible = false
    }

    PlayerSystemBarsEffect(
        activity = activity,
        hideSystemBars = !minimized && presentationDragUpdate == null &&
            (presentationMotionState.hideSystemBars ||
                (fullscreenPlayerActive && shouldHidePlayerSystemBars(controlsVisible))),
    )
    LaunchedEffect(controller, subtitleLanguage) {
        controller.applySubtitleLanguagePreference(
            preference = subtitleLanguage,
            languageCode = subtitleTrackLanguageCode(subtitleLanguage),
        )
    }

    val watchPageVisible = !minimized && fullscreenInfoPolicy.watchPageDetailsEnabled
    LaunchedEffect(session, watchPageVisible) {
        if (watchPageVisible) session.recommendations.load()
    }

    fun retryPlaybackAt(startPositionMs: Long) {
        controller.clearLastError()
        playbackStatus = PlayerPlaybackUiStatus.Loading
        playbackErrorText = null
        seekPreviewState = seekPreviewState.copy(pendingSeekTargetMs = null, pendingSeekStartedAtMs = 0L)
        session.prepare(stream, activeCandidate, startPositionMs, playbackSpeed, retry = true)
    }

    fun tryNextPlaybackSource(startPositionMs: Long) {
        when (
            val decision = PlayerStreamSelectionController.resolveFallback(
                activeCandidateIndex = activeCandidateIndex,
                candidateCount = resolvedCandidates.size,
                startPositionMs = startPositionMs,
            )
        ) {
            is PlayerStreamFallbackDecision.TryNext -> {
                activeCandidateIndex = decision.nextIndex
                reprepareStartPositionMs = decision.startPositionMs
                prepareRequestKey += 1
                seekPreviewState = seekPreviewState.copy(pendingSeekTargetMs = null, pendingSeekStartedAtMs = 0L)
                playbackStatus = PlayerPlaybackUiStatus.Loading
                playbackErrorText = null
                notices.show(decision.hudText)
            }
            is PlayerStreamFallbackDecision.RetryCurrent -> retryPlaybackAt(decision.startPositionMs)
        }
    }

    LaunchedEffect(session, minimized) {
        if (minimized) session.checkpointHistory()
    }
    DisposableEffect(session) {
        val checkpoint: (Long) -> Unit = { position -> latestPlaylistCheckpoint?.invoke(position) }
        session.playlistCheckpoint = checkpoint
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playingState.value = isPlaying
                if (isPlaying) autoAdvanceArmed = true
            }

            override fun onCues(cueGroup: CueGroup) {
                subtitleCueText = cueGroup.cues.mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotBlank) }
                    .joinToString("\n").takeIf { it.isNotBlank() }
            }
        }
        controller.player.addListener(listener)
        listener.onCues(controller.player.currentCues)
        onDispose {
            controller.player.removeListener(listener)
            if (session.playlistCheckpoint === checkpoint) {
                session.flush()
                session.playlistCheckpoint = null
            }
        }
    }
    DisposableEffect(lifecycleOwner, session) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                seekPreviewState = PlayerSeekPreviewController.cleanupTransientSeekState(seekPreviewState)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val resumeBlocked = files.blocked || externalSheetVisible || playerGesturesSuspendedByModalSurface || playlistDrawerOpen ||
        detailsVisible || tags.visible || playlist.confirming || seekPreview != null || miniSuspended
    LaunchedEffect(session, resumePromptVisible, resumeBlocked) {
        if (!resumePromptVisible || resumeBlocked) return@LaunchedEffect
        while (resumeSeconds > 0) {
            delay(1_000L)
            resumeSeconds--
        }
        startFromPrompt(resolvedResumeStartPositionMs)
    }

    val lifecycleState by lifecycleOwner.lifecycle.currentStateAsState()
    val needsOutput = !miniSuspended && lifecycleState.isAtLeast(Lifecycle.State.STARTED) &&
        activeCandidate.mimeType?.startsWith("audio/") != true
    LaunchedEffect(session, activeCandidateKey, prepareRequestKey, resumeStartPositionMs, needsOutput) {
        if (resumeStartPositionMs == null) return@LaunchedEffect
        if (session.prepared && session.preparedCandidate == activeCandidateKey && reprepareStartPositionMs == null) {
            return@LaunchedEffect
        }
        val startPositionMs = PlayerStreamSelectionController.resolvePrepareStartPosition(
            reprepareStartPositionMs = reprepareStartPositionMs,
            playbackPrepared = session.prepared,
            resumeStartPositionMs = resumeStartPositionMs,
            currentPositionMs = controller.player.currentPosition,
        ) ?: return@LaunchedEffect
        playbackStatus = PlayerPlaybackUiStatus.Loading
        playbackErrorText = null
        if (!session.prepared && needsOutput) controller.awaitVideoSurface()
        session.prepare(stream, activeCandidate, startPositionMs, playbackSpeed)
        reprepareStartPositionMs = null
        markPlayerInteraction()
    }

    LaunchedEffect(controller, resolvedCandidates, activeCandidateKey) {
        while (true) {
            if (!session.prepared) {
                durationMs = ((stream.durationSeconds ?: 0.0) * 1_000).toLong().coerceAtLeast(0L)
                delay(100L)
                continue
            }
            positionMs = controller.player.currentPosition.coerceAtLeast(0L)
            durationMs = controller.player.duration.takeIf { it > 0L } ?: 0L
            val lastError = controller.lastError
            playbackErrorText = sanitizePlaybackErrorText(lastError?.message ?: lastError?.errorCodeName)
            if (
                shouldAutoFallbackPlaybackSource(
                    hasPlaybackError = lastError != null,
                    hasFallbackCandidate = activeCandidateIndex < resolvedCandidates.lastIndex,
                )
            ) {
                tryNextPlaybackSource(positionMs)
                delay(500L)
                continue
            }
            playbackStatus = when {
                lastError != null -> PlayerPlaybackUiStatus.Error
                controller.player.playbackState == Player.STATE_BUFFERING -> PlayerPlaybackUiStatus.Buffering
                controller.player.playbackState == Player.STATE_ENDED -> PlayerPlaybackUiStatus.Ended
                controller.player.playbackState == Player.STATE_READY -> PlayerPlaybackUiStatus.Ready
                else -> PlayerPlaybackUiStatus.Loading
            }
            if (isPlaying) {
                autoAdvanceArmed = true
            }
            val pendingSeekUpdate = PlayerSeekPreviewController.resolvePendingSeekWatch(
                state = seekPreviewState,
                playbackConfirmed = controller.seekPlaybackConfirmed,
                currentPositionMs = positionMs,
                hasFallbackCandidate = activeCandidateIndex < resolvedCandidates.lastIndex,
                nowMs = System.currentTimeMillis(),
            )
            seekPreviewState = pendingSeekUpdate.state
            when (val action = pendingSeekUpdate.action) {
                is PlayerPendingSeekAction.Fallback -> tryNextPlaybackSource(action.targetPositionMs)
                PlayerPendingSeekAction.Clear,
                PlayerPendingSeekAction.Keep -> Unit
            }
            delay(500L)
        }
    }

    LaunchedEffect(hudText) {
        if (hudText != null) {
            delay(1_200L)
            hudText = null
        }
    }

    LaunchedEffect(sideControlOverlayState?.updatedAtMs, sideControlOverlayDragging) {
        val state = sideControlOverlayState ?: return@LaunchedEffect
        if (sideControlOverlayDragging) return@LaunchedEffect
        delay(PLAYER_SIDE_CONTROL_OVERLAY_AUTO_HIDE_MS)
        if (sideControlOverlayState?.updatedAtMs == state.updatedAtMs && !sideControlOverlayDragging) {
            sideControlOverlayVisible = false
            delay(PLAYER_SIDE_CONTROL_OVERLAY_FADE_MS.toLong())
            if (sideControlOverlayState?.updatedAtMs == state.updatedAtMs && !sideControlOverlayDragging) {
                sideControlOverlayState = null
            }
        }
    }

    val touchExploration = rememberPlayerTouchExploration()
    LaunchedEffect(touchExploration) {
        if (touchExploration && !locked) controlsVisible = true
    }
    val controlsTimeout = androidx.compose.ui.platform.LocalAccessibilityManager.current
        ?.calculateRecommendedTimeoutMillis(
            originalTimeoutMillis = PLAYER_CONTROLS_AUTO_HIDE_MS,
            containsIcons = true,
            containsText = true,
            containsControls = true,
        ) ?: PLAYER_CONTROLS_AUTO_HIDE_MS
    LaunchedEffect(
        controlsVisible,
        locked,
        isPlaying,
        seekPreview,
        hudText,
        lastControlInteractionAtMs,
        playerGesturesSuspendedByModalSurface,
        quickActionPressed,
        controlsTimeout,
        touchExploration,
        externalSheetVisible,
        playlistDrawerOpen,
        detailsVisible,
        tags.visible,
    ) {
        if (playerGesturesSuspendedByModalSurface || quickActionPressed || externalSheetVisible ||
            playlistDrawerOpen || detailsVisible || tags.visible
        ) return@LaunchedEffect
        delay(controlsTimeout)
        val elapsedSinceInteractionMs = System.currentTimeMillis() - lastControlInteractionAtMs
        if (
            shouldAutoHidePlayerControls(
                controlsVisible = controlsVisible,
                locked = locked,
                isPlaying = isPlaying,
                hasTransientOverlay = seekPreview != null || hudText != null,
                elapsedSinceInteractionMs = elapsedSinceInteractionMs,
                touchExplorationEnabled = touchExploration,
            )
        ) {
            controlsVisible = false
        }
    }

    LaunchedEffect(playbackStatus, playbackEndAction, sceneId, autoAdvanceArmed, miniSuspended) {
        if (playbackStatus != PlayerPlaybackUiStatus.Ended) {
            return@LaunchedEffect
        }
        notices.value = null
        if (
            !miniSuspended && PlayerTransportController.shouldRepeatOnEnded(
                playbackStatus = playbackStatus,
                playbackEndAction = playbackEndAction,
                currentSceneId = sceneId,
                repeatedFromSceneId = sceneId.takeIf { session.endVisit.consumed },
                autoAdvanceArmed = autoAdvanceArmed,
            )
        ) {
            if (!session.endVisit.consume()) return@LaunchedEffect
            controller.seekTo(
                resolvePlayerOpeningPositionMs(0L, introSkipSeconds, durationMs / 1000.0),
                resumePlayback = true,
            )
            playbackStatus = PlayerPlaybackUiStatus.Loading
        }
    }

    val upNext = rememberPlayerUpNext(
        visit = session.endVisit,
        sceneId = sceneId,
        status = playbackStatus,
        eligible = autoAdvanceArmed && PlayerTransportController.shouldAutoAdvanceOnEnded(playbackEndAction),
        blocked = files.blocked || locked || playlistDrawerOpen || playerGesturesSuspendedByModalSurface || detailsVisible ||
            playlist.confirming || tags.visible || externalSheetVisible ||
            miniSuspended || pictureInPictureActive,
        queue = playbackQueue,
        recommendations = similarRecommendations,
        ensurePage = onPlaylistDrawerOpen,
        loadRecommendations = { session.recommendations.load() },
        advance = {
            onPlaybackQueueChange(it.queue)
            onOpenScene(it.nextSceneId)
        },
    )
    val handleBack: () -> Unit = {
        when (
            PlayerTransportController.resolveBackAction(
                playlistDrawerOpen = playlistDrawerOpen,
                infoDrawerExpanded = infoDrawerState == PlayerInfoDrawerState.Expanded,
                controlsVisible = controlsVisible,
                fullscreenActive = fullscreenPlayerActive,
                locked = locked,
                countdownVisible = upNext != null,
                zoomed = zoom.scale > 1f,
            )
        ) {
            PlayerBackAction.DismissPlaylistDrawer -> playlist.dismiss()
            PlayerBackAction.ShowUnlockHint -> {
                hudText = playerLockedTouchHint()
                controlsVisible = true
            }
            PlayerBackAction.CancelAutoAdvance -> upNext?.cancel?.invoke()
            PlayerBackAction.ResetZoom -> changeZoom(0f)
            PlayerBackAction.ExitFullscreen -> exitFullscreenToWatchPage()
            PlayerBackAction.ExitPlayer -> onExitPlayer()
            PlayerBackAction.DismissPlaybackOptions, PlayerBackAction.DismissDebugSurface -> Unit
        }
    }
    BackHandler(enabled = !minimized && !externalSheetVisible && !files.blocked, onBack = handleBack)
    BackHandler(enabled = minimized && !miniSuspended && upNext != null && !externalSheetVisible) {
        upNext?.cancel?.invoke()
    }

    val previewFrameFor: (Long) -> gomeng.dev.stashplayer.core.network.StashSpriteFrame? = remember(stream.spriteFrames) {
        { targetPositionMs -> findStashSpriteAtTime(stream.spriteFrames, targetPositionMs / 1000.0) }
    }

    fun performSeek(targetPositionMs: Long, resume: Boolean? = null, allowUndo: Boolean = false) {
        if (resumePromptVisible) {
            seekPreviewState = PlayerSeekPreviewControllerState()
            startFromPrompt(targetPositionMs.coerceIn(0L, durationMs.takeIf { it > 0 } ?: Long.MAX_VALUE))
            return
        }
        val before = controller.player.currentPosition.coerceAtLeast(0L)
        markPlayerInteraction()
        val update = PlayerSeekPreviewController.releaseSeek(
            state = seekPreviewState,
            targetPositionMs = targetPositionMs,
            durationMs = durationMs,
            playbackRequested = controller.playbackRequested,
            nowMs = System.currentTimeMillis(),
        )
        seekPreviewState = update.state
        session.reporting.markSeek()
        notices.onSeek(before, update.targetPositionMs, allowUndo) {
            // Undo restores the timestamp. A newer pause or play command still applies.
            performSeek(before)
        }
        controller.seekTo(update.targetPositionMs, resumePlayback = resume ?: update.resumePlayback)
        positionMs = update.targetPositionMs
    }
    val seekTo: (Long) -> Unit = { performSeek(it, allowUndo = true) }
    val seekBy: (Long) -> Unit = { deltaMs ->
        val basePositionMs = if (resumePromptVisible) positionMs else controller.player.currentPosition.coerceAtLeast(0L)
        performSeek(basePositionMs + deltaMs)
    }
    val updateSeekPreview: (PlayerSeekPreview?) -> Unit = { preview ->
        if (preview != null) {
            markPlayerInteraction()
        }
        val update = PlayerSeekPreviewController.updatePreview(
            state = seekPreviewState,
            preview = preview,
            playbackRequested = controller.playbackRequested,
        )
        seekPreviewState = update.state
        if (update.holdPlayback) controller.pause()
        controller.resumePlaybackIfDesired(update.resumeCancelledPreview)
    }
    val startFastPlaybackHold: () -> Unit = {
        markPlayerInteraction()
        val update = fastPlaybackHoldState.start(
            currentSpeed = playbackSpeed,
            locked = locked,
            speedPreference = fastPlaybackHoldSpeed,
        )
        fastPlaybackHoldState = update.state
        update.playbackSpeed?.let { speed ->
            playbackSpeed = speed
            controller.setPlaybackSpeed(speed)
        }
        hudText = update.hudText
    }
    val endFastPlaybackHold: () -> Unit = {
        markPlayerInteraction()
        val update = fastPlaybackHoldState.release()
        fastPlaybackHoldState = update.state
        update.playbackSpeed?.let { speed ->
            playbackSpeed = speed
            controller.setPlaybackSpeed(speed)
        }
        hudText = update.hudText
    }
    val streamSourceOptions = buildPlayerStreamSourceOptions(
        candidates = resolvedCandidates.map { candidate ->
            PlayerStreamSourceCandidateLabel(
                sourceLabel = candidate.sourceLabel,
                sourceTypeLabel = candidate.sourceType.displayName,
                sourceCategoryLabel = candidate.sourceCategory.displayName,
                mimeType = candidate.mimeType,
                urlExtensionHint = candidate.urlExtensionHint,
                isHlsManifest = candidate.isHlsManifest,
            )
        },
        selectedIndex = activeCandidateIndex,
    )
    val streamPreferenceOptions = buildPlayerStreamPreferenceOptions(
        selectedPreferenceId = streamPreference.id,
        canChooseDirect = resolvedCandidates.any { it.sourceCategory == StashStreamSourceCategory.Direct },
        canChooseHls = resolvedCandidates.any {
            it.sourceCategory == StashStreamSourceCategory.Hls || it.sourceCategory == StashStreamSourceCategory.Transcode
        },
    )
    val currentStreamInfoText = playerDebugOverlayText(
        enabled = playerDebugOverlayEnabled,
        option = streamSourceOptions.getOrNull(
            PlayerStreamSelectionController.coerceCandidateIndex(activeCandidateIndex, streamSourceOptions.size),
        ),
    )
    val debugInfoUiState = buildPlayerDebugInfoUiState(
        pathOrUrl = stream.path ?: activeCandidate.uri.toString(),
        streamSourceLabel = activeCandidate.sourceLabel,
        streamSourceTypeLabel = activeCandidate.sourceType.displayName,
        streamSourceCategoryLabel = activeCandidate.sourceCategory.displayName,
        thumbnailUrl = stream.thumbnailUrl,
        spriteVttUrl = stream.spriteVttUrl,
        spriteImageUrl = stream.spriteImageUrl,
        spriteFrameCount = stream.spriteFrames.size,
        activeCandidateIndex = activeCandidateIndex,
        resolvedCandidateCount = resolvedCandidates.size,
        rawCandidateCount = stream.streamCandidates.size,
        recommendationSourceLabel = when (similarRecommendationsSource) {
            SimilarVideosRecommendationSource.HybridBackend -> stashString(R.string.auto_kr_0034)
            SimilarVideosRecommendationSource.GraphQlFallback -> stashString(R.string.auto_kr_0033)
        },
    )
    val playlistDrawerPresentationPolicy = resolvePlayerPlaylistDrawerPresentationPolicy(playlistDrawerOpen)
    val playerGesturesSuspended = files.blocked || playerGesturesSuspendedByModalSurface || externalSheetVisible ||
        playlistDrawerPresentationPolicy.suspendsPlayerGestures
    val selectStreamSource: (Int) -> Unit = { selectedIndex ->
        val decision = PlayerStreamSelectionController.selectSource(
            selectedIndex = selectedIndex,
            activeCandidateIndex = activeCandidateIndex,
            candidateCount = resolvedCandidates.size,
            currentPositionMs = controller.player.currentPosition,
            title = streamSourceOptions.getOrNull(
                PlayerStreamSelectionController.coerceCandidateIndex(selectedIndex, streamSourceOptions.size),
            )?.title ?: resolvedCandidates[
                PlayerStreamSelectionController.coerceCandidateIndex(selectedIndex, resolvedCandidates.size),
            ].sourceType.displayName,
        )
        markPlayerInteraction()
        controlsVisible = true
        if (decision.shouldReprepare) {
            activeCandidateIndex = decision.selectedIndex
            reprepareStartPositionMs = decision.reprepareStartPositionMs
            prepareRequestKey += 1
            if (decision.shouldClearPendingSeek) {
                seekPreviewState = seekPreviewState.copy(pendingSeekTargetMs = null, pendingSeekStartedAtMs = 0L)
            }
            playbackStatus = PlayerPlaybackUiStatus.Loading
            playbackErrorText = null
        }
        notices.show(decision.hudText)
    }
    val selectStreamPreference: (String) -> Unit = { preferenceId ->
        val nextPreference = StashStreamPreference.entries.firstOrNull { it.id == preferenceId }
            ?: StashStreamPreference.Auto
        val nextResolvedCandidates = PlayerStreamSelectionController.orderResolvedCandidatesForPreference(
            resolvedCandidates = baseResolvedCandidates,
            streamCandidates = stream.streamCandidates,
            preference = nextPreference,
        )
        val decision = PlayerStreamSelectionController.selectPreferenceFromOrderedCandidates(
            preferenceId = preferenceId,
            activeCandidateKey = activeCandidateKey,
            preferredCandidateKey = PlayerStreamSelectionController.candidateKey(nextResolvedCandidates.firstOrNull()),
            currentPositionMs = controller.player.currentPosition,
        )
        markPlayerInteraction()
        controlsVisible = true
        streamPreference = decision.preference
        activeCandidateIndex = decision.selectedIndex
        if (decision.shouldReprepare) {
            reprepareStartPositionMs = decision.reprepareStartPositionMs
            prepareRequestKey += 1
            if (decision.shouldClearPendingSeek) {
                seekPreviewState = seekPreviewState.copy(pendingSeekTargetMs = null, pendingSeekStartedAtMs = 0L)
            }
            playbackStatus = PlayerPlaybackUiStatus.Loading
            playbackErrorText = null
        }
        notices.show(decision.hudText)
    }
    val transportQueue = playbackQueue.withCurrent(sceneId)
    if (backgroundPlaybackEnabled && !miniSuspended) {
        val sessions = (context.applicationContext as StashPlayerApp).playbackSessions
        val defaults = QueuePlaybackDefaults(defaultStreamPreference, resumeEnabled, introSkipSeconds, playbackSpeed)
        val selected by rememberUpdatedState<(PlayerPlaybackQueue) -> Unit> { queue ->
            onPlaybackQueueChange(queue)
            queue.currentSceneId?.let(onOpenScene)
        }
        DisposableEffect(session, transportQueue, defaults) {
            sessions.bindSystemQueue(session, transportQueue, defaults) { selected(it) }
            onDispose { session.controller.systemPlayer.setQueueActions(null, null) }
        }
    }
    val infoDrawerDurationMs = durationMs.takeIf { it > 0L }
        ?: ((stream.durationSeconds ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
    fun selectSuggestion(id: String, playNow: Boolean) {
        val latest = session.recommendations.state.value
        val item = latest.queueItem(id) ?: return
        val selected = if (playNow) {
            selectSimilarSceneForPlayback(playbackQueue, sceneId, item.sceneId, item.title, item.thumbnailUrl, item.durationText)
        } else {
            appendSimilarSceneToPlaybackQueue(playbackQueue, sceneId, item.sceneId, item.title, item.thumbnailUrl, item.durationText)
        }
        val target = selected.currentSceneId ?: item.sceneId
        val message = if (playNow) {
            playerSimilarRecommendationClickLogMessage(
                sceneId, item.sceneId, latest.source, true, !item.thumbnailUrl.isNullOrBlank(),
                playbackQueue.items.size, selected.items.size, target,
            )
        } else {
            playerSimilarRecommendationQueueLogMessage(
                sceneId, item.sceneId, latest.source, true, !item.thumbnailUrl.isNullOrBlank(),
                playbackQueue.items.size, selected.items.size,
            )
        }
        StashDebugLogBuffer.record("Player", message)
        markPlayerInteraction()
        controlsVisible = true
        onPlaybackQueueChange(selected)
        if (playNow) onOpenScene(target)
        else notices.show(stashString(if (selected.items.any { it.sceneId == item.sceneId }) R.string.auto_kr_0227 else R.string.auto_kr_0479))
    }

    val previousTransportAction = PlayerTransportController.resolvePreviousAction(
        currentPositionMs = positionMs,
        previousSceneId = transportQueue.previousSceneId(),
    )
    val nextTransportAction = PlayerTransportController.resolveNextAction(transportQueue.nextSceneId())
    val previousPictureInPictureSceneId = transportQueue.previousSceneId()
    fun openTransportScene(targetSceneId: String) {
        val updatedQueue = PlayerTransportController.updateCurrentScene(transportQueue, targetSceneId)
        markPlayerInteraction()
        controlsVisible = true
        onPlaybackQueueChange(updatedQueue)
        onOpenScene(updatedQueue.currentSceneId ?: targetSceneId)
    }
    val handlePreviousTransport: () -> Unit = {
        when (val action = previousTransportAction) {
            is PlayerPreviousAction.OpenPrevious -> openTransportScene(action.sceneId)
            PlayerPreviousAction.RestartCurrent -> {
                markPlayerInteraction()
                controlsVisible = true
                performSeek(0L)
                notices.show(stashString(R.string.auto_kr_0481))
            }
        }
    }
    val handleNextTransport: () -> Unit = {
        when (val action = nextTransportAction) {
            is PlayerNextAction.OpenNext -> openTransportScene(action.sceneId)
            PlayerNextAction.Unavailable -> {
                markPlayerInteraction()
                controlsVisible = true
                notices.show(stashString(R.string.auto_kr_0226))
            }
        }
    }
    val handlePreviousPictureInPicture: () -> Unit = {
        previousPictureInPictureSceneId?.let(::openTransportScene)
    }

    val watchPageContentState = PlayerWatchPageController.buildSceneWatchPageContentState(
        title = stream.title,
        tagChips = stream.tags,
        studioName = stream.studioName,
        playCount = stream.playCount,
        width = stream.width,
        height = stream.height,
        durationMs = infoDrawerDurationMs,
        rating100 = ratingState.rating100,
        hasSimilarScenes = PlayerWatchPageController.shouldShowSceneWatchPageSimilarSection(
            recommendationCount = similarRecommendations.size,
            isLoading = similarRecommendationsLoading,
            errorMessage = similarRecommendationsError,
        ),
    )
    val togglePlayback: () -> Unit = {
        markPlayerInteraction()
        controlsVisible = true
        if (resumePromptVisible) {
            startFromPrompt(resolvedResumeStartPositionMs)
        } else if (controller.player.playbackState == Player.STATE_ENDED) {
            upNext?.cancel?.invoke()
            performSeek(0L, resume = true)
        } else {
            controller.playPause()
        }
    }
    val enterPictureInPicture = rememberPlayerPictureInPicture(
        session = session,
        activity = activity,
        stream = stream,
        enabled = pictureInPictureEnabled,
        active = pictureInPictureActive,
        suspended = miniSuspended,
        status = playbackStatus,
        playing = isPlaying,
        locked = locked,
        modal = playerGesturesSuspended || tags.visible || detailsVisible || playlist.confirming,
        toggle = togglePlayback,
        previous = handlePreviousPictureInPicture.takeIf { previousPictureInPictureSceneId != null },
        next = handleNextTransport.takeIf { nextTransportAction is PlayerNextAction.OpenNext },
    ) {
        controlsVisible = true
        notices.show(stashString(R.string.playback_pip_unavailable))
    }

    if (minimized && !pictureInPictureActive) {
        if (!miniSuspended) {
            PlaybackMiniPlayer(
                stream = stream,
                profile = profile,
                controller = controller,
                aspectRatioMode = aspectRatioMode,
                status = playbackStatus,
                positionMs = positionMs,
                durationMs = durationMs,
                playbackRequested = controller.playbackRequested,
                upNext = upNext,
                hasNext = nextTransportAction is PlayerNextAction.OpenNext,
                onExpand = onExpand,
                onClose = onExitPlayer,
                onPlayPause = togglePlayback,
                onNext = handleNextTransport,
                onRetry = { retryPlaybackAt(positionMs) },
            )
        }
        return
    }

    val minimize = onMinimize?.let { collapse ->
        {
            if (resumePromptVisible) startFromPrompt(resolvedResumeStartPositionMs)
            zoom = VideoZoom()
            playlist.dismiss()
            presentationRouteState = PlayerPresentationRouteState.initial(PlayerPresentationMode.WatchPage)
            playerGesturesSuspendedByModalSurface = false
            controlsVisible = true
            collapse()
        }
    }
    val sourceBadge = when (activeCandidate.sourceCategory) {
        StashStreamSourceCategory.Unknown -> activeCandidate.sourceType.displayName
        else -> activeCandidate.sourceCategory.displayName
    }
    val overlayState = PlayerOverlayState(
        title = stream.title,
        resolution = formatPlayerInfoDrawerResolution(stream.width, stream.height),
        sourceLabel = if (isFoldLikeLayout) stashString(R.string.playback_fold_source, sourceBadge) else sourceBadge,
        thumbnailUrl = stream.thumbnailUrl,
        controlsVisible = controlsVisible,
        locked = locked,
        isPlaying = isPlaying,
        positionMs = positionMs,
        durationMs = durationMs,
        playbackSpeed = playbackSpeed,
        holdSpeed = fastPlaybackHoldSpeed,
        sideLayout = playerSideGestureLayout,
        subtitleLabel = stashString(
            when {
                externalCaptions != null -> R.string.scene_editor_file
                subtitleLanguage == SubtitleLanguagePreference.Auto -> R.string.settings_stream_preference_auto_label
                else -> SubtitleLanguageSettingCopy.labelFor(subtitleLanguage)
            },
        ),
        playbackOrientationMode = playbackOrientationMode,
        introSkipSeconds = introSkipSeconds,
        aspectRatioMode = aspectRatioMode,
        hudText = hudText,
        seekPreview = seekPreview,
        playbackStatus = if (resumePromptVisible) PlayerPlaybackUiStatus.Ready else playbackStatus,
        playbackErrorText = playbackErrorText,
        canTryAlternateSource = activeCandidateIndex < resolvedCandidates.lastIndex,
        canOpenSettings = true,
        canOpenNextScene = nextTransportAction is PlayerNextAction.OpenNext,
        canEnterPictureInPicture = enterPictureInPicture != null,
        canShuffleQueue = playbackQueue.hasQueue,
        shuffleEnabled = playbackQueue.shuffleEnabled,
        ratingStep = ratingState.ratingStep,
        currentStreamInfoText = currentStreamInfoText,
        quickActions = actions.quick,
        fullscreenPlayerActive = fullscreenChromeActive,
        showFullscreenToggle = true,
        sceneId = sceneId,
        serverProfile = profile,
        streamPreferenceOptions = streamPreferenceOptions,
        streamSourceOptions = streamSourceOptions,
        playlistItems = playlistItems,
        infoDrawerState = infoDrawerState,
        infoDrawerLayout = infoDrawerLayout,
        previewFrameFor = previewFrameFor,
    )
    val overlayCallbacks = PlayerOverlayCallbacks(
        onSeekPreview = updateSeekPreview,
        onExitPlayer = handleBack,
        onPlayPause = togglePlayback,
        onSeekTo = seekTo,
        onPreviousTransport = handlePreviousTransport,
        onNextTransport = handleNextTransport,
        onToggleLock = {
            markPlayerInteraction()
            val toggleResult = togglePlayerLockState(locked)
            locked = toggleResult.locked
            notices.show(toggleResult.hudText)
            controlsVisible = toggleResult.controlsVisible
        },
        onToggleFullscreenPlayer = {
            markPlayerInteraction()
            controlsVisible = true
            if (fullscreenPlayerActive) {
                exitFullscreenToWatchPage()
            } else {
                presentationRouteState = presentationRouteState
                    .withTargetMode(PlayerPresentationMode.Fullscreen)
                    .state
            }
        },
        onEnterPictureInPicture = {
            markPlayerInteraction()
            controlsVisible = false
            enterPictureInPicture?.invoke()
        },
        onTogglePlaybackOrientationMode = {
            markPlayerInteraction()
            controlsVisible = true
            val nextMode = nextPlaybackOrientationMode(playbackOrientationMode)
            scope.launch {
                try {
                    settingsRepository.setPlaybackOrientationMode(nextMode)
                    notices.show(playerPlaybackOrientationHudText(nextMode))
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    notices.show(stashString(R.string.player_v5_save_error))
                }
            }
        },
        onSaveIntroSkipSeconds = { seconds ->
            settingsRepository.setIntroSkipSeconds(seconds)
            markPlayerInteraction()
        },
        onCycleAspectRatio = {
            markPlayerInteraction()
            controlsVisible = true
            aspectRatioMode = aspectRatioMode.next()
            notices.show(playerAspectRatioHudText(aspectRatioMode))
        },
        onSelectPlaybackSpeed = { speed ->
            markPlayerInteraction()
            controlsVisible = true
            playbackSpeed = speed
            controller.setPlaybackSpeed(speed)
            onPlaybackSpeedChange(speed)
            notices.show(playerPlaybackSpeedHudText(speed))
        },
        onSelectAspectRatioMode = { mode ->
            markPlayerInteraction()
            controlsVisible = true
            aspectRatioMode = mode
            notices.show(playerAspectRatioHudText(mode))
        },
        onSelectShuffleEnabled = playlist.shuffle,
        onAddCurrentSceneToQueue = actions.addToQueue,
        onToggleFavorite = actions.toggleFavorite,
        onToggleWatchLater = actions.toggleWatchLater,
        onSelectStreamPreference = selectStreamPreference,
        onSelectStreamSource = selectStreamSource,
        onOpenPlaylistDrawer = playlist.open,
        onRetryPlayback = {
            markPlayerInteraction()
            controlsVisible = true
            retryPlaybackAt(
                if (playbackStatus == PlayerPlaybackUiStatus.Ended) 0L else positionMs,
            )
        },
        onTryAlternateSource = {
            markPlayerInteraction()
            controlsVisible = true
            tryNextPlaybackSource(positionMs)
        },
        onOpenSettings = {
            markPlayerInteraction()
            controlsVisible = true
            onOpenSettings()
        },
        onOpenPlayerPreferences = { files.panel = PlayerSettingsPanel.Playback },
        onOpenSubtitles = { files.panel = PlayerSettingsPanel.Subtitles },
        onOpenDeviceMovie = files.openMovie,
        onBottomControlsGestureBoundsChanged = { bounds ->
            playerGestureExclusionBounds = bounds
        },
        onBottomControlsHeightChanged = { bottomControlsHeightPx = it },
        onTopControlsHeightChanged = { topControlsHeightPx = it },
        onPlayerGestureSuspendedByModalSurfaceChanged = { suspended ->
            playerGesturesSuspendedByModalSurface = suspended
        },
    )

    val noticeInsetPx = if (fullscreenChromeActive && !pictureInPictureActive && !playlistDrawerOpen) noticeHeightPx else 0
    val keyboardFocus = remember { FocusRequester() }
    var surfaceFocused by remember { mutableStateOf(false) }
    LaunchedEffect(keyboardFocus) { keyboardFocus.requestFocus() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(keyboardFocus)
            .onFocusChanged { surfaceFocused = it.isFocused }
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown || event.isAltPressed || event.isCtrlPressed ||
                    event.isMetaPressed || locked || playerGesturesSuspended || pictureInPictureActive ||
                    tags.visible || detailsVisible || playlist.confirming
                ) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> if (surfaceFocused) seekBy(-10_000L) else return@onKeyEvent false
                    Key.DirectionRight -> if (surfaceFocused) seekBy(10_000L) else return@onKeyEvent false
                    Key.Spacebar -> if (surfaceFocused) togglePlayback() else return@onKeyEvent false
                    Key.M -> minimize?.invoke() ?: return@onKeyEvent false
                    Key.F -> overlayCallbacks.onToggleFullscreenPlayer()
                    Key.R -> overlayCallbacks.onTogglePlaybackOrientationMode()
                    else -> return@onKeyEvent false
                }
                true
            }
            .focusable(),
    ) {
        val reservePlaylist = fullscreenPlayerActive && playlistDrawerOpen && !pictureInPictureActive
        val playlistRail = playlistPanelWidth(windowSize.width.value.toInt())
        Column(
            modifier = Modifier.fillMaxSize().padding(
                end = if (reservePlaylist && isLandscape) playlistRail else 0.dp,
                bottom = if (reservePlaylist && !isLandscape) windowSize.height * .56f else 0.dp,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black),
            ) {
                PlayerSurface(
                    transformable = true,
                    showBackdrop = !pictureInPictureActive,
                    thumbnailUrl = stream.thumbnailUrl,
                    profile = profile,
                    zoom = if (pictureInPictureActive) 1f else zoom.scale,
                    panX = if (pictureInPictureActive) 0f else zoom.x,
                    panY = if (pictureInPictureActive) 0f else zoom.y,
                    controller = controller,
                    aspectRatioMode = aspectRatioMode,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = infoDrawerLayout.videoScale * presentationMotionState.videoScale
                            scaleY = infoDrawerLayout.videoScale * presentationMotionState.videoScale
                            translationY = infoDrawerLayout.videoTranslateYPx + presentationMotionState.videoTranslationYPx
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        },
                )

                if (!pictureInPictureActive) {
                    PlayerGestureLayer(
                        zoomed = zoom.scale > 1f,
                        allowPresentationDrag = canChangePlayerPresentation,
                        onTransform = ::transformVideo,
                        locked = locked,
                        currentPositionMs = positionMs,
                        durationMs = durationMs,
                        onToggleOverlay = {
                            markPlayerInteraction()
                            val nextControlsVisible = !controlsVisible
                            controlsVisible = nextControlsVisible
                        },
                        onPlayPause = togglePlayback,
                        onSeekBy = seekBy,
                        onSeekTo = seekTo,
                        brightnessFraction = { brightnessController?.currentFraction() ?: 0.5f },
                        volumeFraction = { volumeController.currentFraction() },
                        onBrightnessFraction = ::updateBrightnessFraction,
                        onVolumeFraction = ::updateVolumeFraction,
                        onHudText = {
                            markPlayerInteraction()
                            hudText = it
                        },
                        onSeekPreview = updateSeekPreview,
                        sideGestureLayout = playerSideGestureLayout,
                        fastPlaybackHoldEnabled = fastPlaybackHoldSpeed.enabled,
                        onFastPlaybackHoldStart = startFastPlaybackHold,
                        onFastPlaybackHoldEnd = endFastPlaybackHold,
                        previewFrameFor = previewFrameFor,
                        modifier = Modifier.fillMaxSize().onSizeChanged { viewport = it },
                        gestureExclusionBounds = playerGestureExclusionBounds,
                        gesturesSuspendedByModalSurface = playerGesturesSuspended || (upNext != null && !locked),
                        presentationMode = playerSurfacePresentationMode,
                        onPresentationDragUpdate = { update ->
                            markPlayerInteraction()
                            controlsVisible = true
                            updatePresentationDrag(update)
                        },
                        onPresentationDragRelease = ::releasePresentationDrag,
                    )

                    if (!resumePromptVisible && seekPreview == null && hudText == null && upNext == null &&
                        !(zoom.scale > 1f && controlsVisible)
                    ) {
                        val chromeVisible = controlsVisible && !locked && !playlistDrawerOpen
                        PlayerSubtitleOverlay(
                            cueText = if (externalCaptions == null) subtitleCueText else importedCue,
                            fontScale = subtitleFontScale,
                            position = subtitlePosition,
                            alignment = subtitleTextAlignment,
                            topControlsPx = if (chromeVisible) topControlsHeightPx else 0f,
                            bottomControlsPx = if (chromeVisible) bottomControlsHeightPx else noticeInsetPx.toFloat(),
                        )
                    }

                    if (!playlistDrawerOpen &&
                        (upNext == null || locked || playerGesturesSuspendedByModalSurface)
                    ) {
                        PlayerOverlay(
                            state = overlayState,
                            bottomInset = with(LocalDensity.current) { noticeInsetPx.toDp() },
                            tools = PlayerTools(fullscreenPlayerActive, minimize, zoom.scale, changeZoom, { onManageScene(sceneId) }) { pressed ->
                                quickActionPressed = pressed
                                if (pressed) markPlayerInteraction()
                            },
                            callbacks = overlayCallbacks,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = resolvePlayerPresentationOverlayAlpha(
                                        motionState = presentationMotionState,
                                        fullscreenPlayerActive = fullscreenPlayerActive,
                                        presentationDragActive = presentationTransitionActive,
                                    )
                                    translationY = if (fullscreenPlayerActive || presentationTransitionActive) {
                                        presentationMotionState.fullscreenChromeTranslationYPx
                                    } else 0f
                                },
                        )
                    }

                    sideControlOverlayState?.let { state ->
                        PlayerSideControlSliderOverlay(
                            state = state,
                            visible = sideControlOverlayVisible,
                            onFractionChange = { fraction ->
                                markPlayerInteraction()
                                sideControlOverlayVisible = true
                                sideControlOverlayDragging = true
                                hudText = when (state.kind) {
                                    PlayerSideControlKind.Brightness -> updateBrightnessFraction(fraction)
                                    PlayerSideControlKind.Volume -> updateVolumeFraction(fraction)
                                }
                            },
                            onChangeFinished = {
                                sideControlOverlayDragging = false
                                sideControlOverlayState = sideControlOverlayState?.copy(
                                    updatedAtMs = System.currentTimeMillis(),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (!locked && !playerGesturesSuspended && upNext != null) {
                        PlayerUpNextCard(upNext, profile, Modifier.align(Alignment.Center).padding(horizontal = 18.dp))
                    }

                    if (resumePromptVisible && !resumeBlocked && !locked) {
                        ResumePlaybackPrompt(
                            resumePositionMs = resolvedResumeStartPositionMs,
                            remainingSeconds = resumeSeconds,
                            onResume = { startFromPrompt(resolvedResumeStartPositionMs) },
                            onRestart = { startFromPrompt(0L) },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
            if (presentationMotionState.renderWatchPageContent && !pictureInPictureActive) {
                PlayerWatchPageContent(
                    state = watchPageContentState,
                    actionItems = actions.controls,
                    onManage = { onManageScene(sceneId) },
                    currentIndex = playlistItems.firstOrNull { it.isCurrent }?.index,
                    nextTitle = playlistItems.firstOrNull { it.sceneId == playbackQueue.nextSceneId() }?.title,
                    shuffled = playbackQueue.shuffleEnabled,
                    debugInfoUiState = debugInfoUiState,
                    ratingStep = ratingState.ratingStep,
                    ratingMessage = ratingState.message,
                    ratingUpdating = ratingState.isUpdating,
                    sceneId = sceneId,
                    similarRecommendations = similarRecommendations,
                    similarRecommendationsLoading = similarRecommendationsLoading,
                    similarRecommendationsError = similarRecommendationsError,
                    similarRecommendationsSource = similarRecommendationsSource,
                    queuedSceneIds = playbackQueue.items.mapTo(mutableSetOf()) { it.sceneId },
                    serverProfile = profile,
                    onSelectRatingStep = actions.setRating,
                    onAddCurrentSceneToQueue = actions.addToQueue,
                    onIncrementOCounter = actions.incrementCounter,
                    onOpenStashTag = tags.open,
                    onToggleFavorite = actions.toggleFavorite,
                    onToggleWatchLater = actions.toggleWatchLater,
                    onPlaySimilarScene = { selectSuggestion(it, playNow = true) },
                    onAddSimilarSceneToQueue = { selectSuggestion(it, playNow = false) },
                    onPlayNext = { id -> session.recommendations.state.value.queueItem(id)?.let(playlist.playNext) },
                    nextSceneId = playbackQueue.nextSceneId(),
                    onOpenPlaylist = overlayCallbacks.onOpenPlaylistDrawer,
                    onDetailsVisible = { detailsVisible = it },
                    playlistSize = playlistItems.size,
                    onRetrySimilarRecommendations = retrySimilarRecommendations,
                    onPresentationDragUpdate = { update ->
                        markPlayerInteraction()
                        controlsVisible = true
                        updatePresentationDrag(update)
                    },
                    onPresentationDragRelease = ::releasePresentationDrag,
                    onGestureHudText = {
                        markPlayerInteraction()
                        hudText = it
                    },
                    presentationGestureLocked = locked,
                    modifier = Modifier
                        .height(panelHeight * presentationMotionState.watchPageContentHeightFraction)
                        .graphicsLayer {
                            alpha = presentationMotionState.watchPageContentAlpha
                            translationY = presentationMotionState.watchPageContentTranslationYPx
                        },
                )
            }
        }
        if (!pictureInPictureActive && !playlistDrawerOpen) {
            PlayerBottomNotices { noticeHeightPx = it }
        }
        if (!pictureInPictureActive && playlistDrawerPresentationPolicy.hostScope == PlayerPlaylistDrawerHostScope.FullPlayerPage) {
            playlist.Panel()
        }
        tags.Dialog()
    }
}
