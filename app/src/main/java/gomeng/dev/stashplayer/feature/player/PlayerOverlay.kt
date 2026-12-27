package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import okhttp3.OkHttpClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSpriteFrame
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlayerBackAction
import gomeng.dev.stashplayer.core.player.PlayerDebugInfoUiState
import gomeng.dev.stashplayer.core.player.PlayerGestureExclusionBounds
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerContentState
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerLayout
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerState
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickActionState
import gomeng.dev.stashplayer.core.player.PlayerPlaylistUiItem
import gomeng.dev.stashplayer.core.player.PlayerSeparatedPlaybackOptionSheet
import gomeng.dev.stashplayer.core.player.PlayerStreamPreferenceOption
import gomeng.dev.stashplayer.core.player.PlayerStreamSourceOption
import gomeng.dev.stashplayer.core.player.PlayerSeekPreviewTimelineUiState
import gomeng.dev.stashplayer.core.player.buildPlayerSeekPreviewTimelineUiState
import gomeng.dev.stashplayer.core.player.resolvePlayerBackAction
import gomeng.dev.stashplayer.core.player.resolvePlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.resolvePlayerOverlayVisibilityPolicy
import gomeng.dev.stashplayer.core.player.shouldShowPlaybackStatusOverlay
import gomeng.dev.stashplayer.core.ui.designsystem.StashAlpha
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashPlayerYoutubeVisualTokens
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import kotlin.math.roundToLong

@Composable
internal fun PlayerOverlay(
    tools: PlayerTools,
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    modifier: Modifier = Modifier,
) {
    PlayerOverlay(
        tools = tools,
        title = state.title,
        controlsVisible = state.controlsVisible,
        locked = state.locked,
        isPlaying = state.isPlaying,
        positionMs = state.positionMs,
        durationMs = state.durationMs,
        playbackSpeed = state.playbackSpeed,
        playbackOrientationMode = state.playbackOrientationMode,
        introSkipSeconds = state.introSkipSeconds,
        aspectRatioMode = state.aspectRatioMode,
        hudText = state.hudText,
        seekPreview = state.seekPreview,
        playbackStatus = state.playbackStatus,
        playbackErrorText = state.playbackErrorText,
        canTryAlternateSource = state.canTryAlternateSource,
        canOpenSettings = state.canOpenSettings,
        canOpenNextScene = state.canOpenNextScene,
        canEnterPictureInPicture = state.canEnterPictureInPicture,
        canShuffleQueue = state.canShuffleQueue,
        shuffleEnabled = state.shuffleEnabled,
        ratingStep = state.ratingStep,
        ratingMessage = state.ratingMessage,
        ratingUpdating = state.ratingUpdating,
        currentStreamInfoText = state.currentStreamInfoText,
        quickActions = state.quickActions,
        fullscreenPlayerActive = state.fullscreenPlayerActive,
        showFullscreenToggle = state.showFullscreenToggle,
        sceneId = state.sceneId,
        infoDrawerContentState = state.infoDrawerContentState,
        debugInfoUiState = state.debugInfoUiState,
        similarRecommendations = state.similarRecommendations,
        similarRecommendationsLoading = state.similarRecommendationsLoading,
        similarRecommendationsError = state.similarRecommendationsError,
        similarRecommendationsSource = state.similarRecommendationsSource,
        serverProfile = state.serverProfile,
        streamPreferenceOptions = state.streamPreferenceOptions,
        streamSourceOptions = state.streamSourceOptions,
        playlistItems = state.playlistItems,
        infoDrawerState = state.infoDrawerState,
        infoDrawerLayout = state.infoDrawerLayout,
        previewFrameFor = state.previewFrameFor,
        onSeekPreview = callbacks.onSeekPreview,
        onExitPlayer = callbacks.onExitPlayer,
        onPlayPause = callbacks.onPlayPause,
        onSeekTo = callbacks.onSeekTo,
        onPreviousTransport = callbacks.onPreviousTransport,
        onNextTransport = callbacks.onNextTransport,
        onToggleLock = callbacks.onToggleLock,
        onToggleFullscreenPlayer = callbacks.onToggleFullscreenPlayer,
        onEnterPictureInPicture = callbacks.onEnterPictureInPicture,
        onCycleSpeed = callbacks.onCycleSpeed,
        onTogglePlaybackOrientationMode = callbacks.onTogglePlaybackOrientationMode,
        onSaveIntroSkipSeconds = callbacks.onSaveIntroSkipSeconds,
        onCycleAspectRatio = callbacks.onCycleAspectRatio,
        onSelectPlaybackSpeed = callbacks.onSelectPlaybackSpeed,
        onSelectAspectRatioMode = callbacks.onSelectAspectRatioMode,
        onSelectShuffleEnabled = callbacks.onSelectShuffleEnabled,
        onSelectRatingStep = callbacks.onSelectRatingStep,
        onAddCurrentSceneToQueue = callbacks.onAddCurrentSceneToQueue,
        onToggleFavorite = callbacks.onToggleFavorite,
        onToggleWatchLater = callbacks.onToggleWatchLater,
        onPlaySimilarScene = callbacks.onPlaySimilarScene,
        onAddSimilarSceneToQueue = callbacks.onAddSimilarSceneToQueue,
        onRetrySimilarRecommendations = callbacks.onRetrySimilarRecommendations,
        onSelectStreamPreference = callbacks.onSelectStreamPreference,
        onSelectStreamSource = callbacks.onSelectStreamSource,
        onToggleInfoDrawer = callbacks.onToggleInfoDrawer,
        onInfoDrawerDrag = callbacks.onInfoDrawerDrag,
        onInfoDrawerDragEnd = callbacks.onInfoDrawerDragEnd,
        onOpenPlaylistDrawer = callbacks.onOpenPlaylistDrawer,
        onRetryPlayback = callbacks.onRetryPlayback,
        onTryAlternateSource = callbacks.onTryAlternateSource,
        onOpenSettings = callbacks.onOpenSettings,
        onBottomControlsGestureBoundsChanged = callbacks.onBottomControlsGestureBoundsChanged,
        onBottomControlsHeightChanged = callbacks.onBottomControlsHeightChanged,
        onPlayerGestureSuspendedByModalSurfaceChanged = callbacks.onPlayerGestureSuspendedByModalSurfaceChanged,
        modifier = modifier,
    )
}

@Composable
internal fun PlayerOverlay(
    tools: PlayerTools,
    title: String,
    controlsVisible: Boolean,
    locked: Boolean,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    playbackOrientationMode: PlaybackOrientationMode,
    introSkipSeconds: Int,
    aspectRatioMode: AspectRatioMode,
    hudText: String?,
    seekPreview: PlayerSeekPreview?,
    playbackStatus: PlayerPlaybackUiStatus,
    playbackErrorText: String?,
    canTryAlternateSource: Boolean,
    canOpenSettings: Boolean,
    canOpenNextScene: Boolean,
    canEnterPictureInPicture: Boolean,
    canShuffleQueue: Boolean,
    shuffleEnabled: Boolean,
    ratingStep: Int,
    ratingMessage: String?,
    ratingUpdating: Boolean,
    currentStreamInfoText: String?,
    quickActions: List<PlayerOverlayQuickActionState>,
    fullscreenPlayerActive: Boolean,
    showFullscreenToggle: Boolean,
    sceneId: String,
    infoDrawerContentState: PlayerInfoDrawerContentState,
    debugInfoUiState: PlayerDebugInfoUiState,
    similarRecommendations: List<SimilarSceneRecommendation>,
    similarRecommendationsLoading: Boolean,
    similarRecommendationsError: String?,
    similarRecommendationsSource: SimilarVideosRecommendationSource,
    serverProfile: StashServerProfile?,
    streamPreferenceOptions: List<PlayerStreamPreferenceOption>,
    streamSourceOptions: List<PlayerStreamSourceOption>,
    playlistItems: List<PlayerPlaylistUiItem>,
    infoDrawerState: PlayerInfoDrawerState,
    infoDrawerLayout: PlayerInfoDrawerLayout,
    previewFrameFor: (Long) -> StashSpriteFrame?,
    onSeekPreview: (PlayerSeekPreview?) -> Unit,
    onExitPlayer: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPreviousTransport: () -> Unit,
    onNextTransport: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleFullscreenPlayer: () -> Unit,
    onEnterPictureInPicture: () -> Unit,
    onCycleSpeed: () -> Unit,
    onTogglePlaybackOrientationMode: () -> Unit,
    onSaveIntroSkipSeconds: suspend (Int) -> Unit,
    onCycleAspectRatio: () -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatioMode: (AspectRatioMode) -> Unit,
    onSelectShuffleEnabled: (Boolean) -> Unit,
    onSelectRatingStep: (Int) -> Unit,
    onAddCurrentSceneToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onPlaySimilarScene: (String) -> Unit,
    onAddSimilarSceneToQueue: (String) -> Unit,
    onRetrySimilarRecommendations: () -> Unit,
    onSelectStreamPreference: (String) -> Unit,
    onSelectStreamSource: (Int) -> Unit,
    onToggleInfoDrawer: () -> Unit,
    onInfoDrawerDrag: (Float) -> Unit,
    onInfoDrawerDragEnd: () -> Unit,
    onOpenPlaylistDrawer: () -> Unit,
    onRetryPlayback: () -> Unit,
    onTryAlternateSource: () -> Unit,
    onOpenSettings: () -> Unit,
    onBottomControlsGestureBoundsChanged: (PlayerGestureExclusionBounds?) -> Unit = {},
    onBottomControlsHeightChanged: (Float) -> Unit = {},
    onPlayerGestureSuspendedByModalSurfaceChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val spriteImageLoader = remember(context) {
        ImageLoader.Builder(context)
            // A redirect must never carry Stash headers/query credentials to another origin.
            .okHttpClient { OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build() }
            .build()
    }
    DisposableEffect(spriteImageLoader) {
        onDispose { spriteImageLoader.shutdown() }
    }
    val playbackFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    var precision by remember { mutableStateOf(1) }
    var sliderDragging by remember { mutableStateOf(false) }
    var sliderPreviewFraction by remember { mutableFloatStateOf(0f) }
    var activePlaybackOptionSheet by remember { mutableStateOf<PlayerSeparatedPlaybackOptionSheet?>(null) }
    var introSkipSheetOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }
    val playbackOptionsOpen = activePlaybackOptionSheet != null || introSkipSheetOpen
    val sliderFraction = if (sliderDragging) sliderPreviewFraction else playbackFraction
    val displayedPositionMs = if (sliderDragging && durationMs > 0L) {
        (sliderFraction * durationMs).roundToLong()
    } else {
        positionMs
    }
    val backAction = resolvePlayerBackAction(
        playlistDrawerOpen = false,
        playbackOptionsOpen = playbackOptionsOpen,
    )
    val visibilityPolicy = resolvePlayerOverlayVisibilityPolicy(
        controlsVisible = controlsVisible,
        locked = locked,
        infoDrawerExpanded = infoDrawerState == PlayerInfoDrawerState.Expanded,
    )
    var bottomControlsBaseGestureBounds by remember { mutableStateOf<PlayerGestureExclusionBounds?>(null) }

    LaunchedEffect(
        visibilityPolicy.showBottomControls,
        bottomControlsBaseGestureBounds,
        infoDrawerLayout.drawerOffsetPx,
    ) {
        val baseBounds = bottomControlsBaseGestureBounds
        onBottomControlsGestureBoundsChanged(
            if (visibilityPolicy.showBottomControls && baseBounds != null) {
                baseBounds.translatedBy(infoDrawerLayout.drawerOffsetPx)
            } else {
                null
            },
        )
    }

    LaunchedEffect(playbackOptionsOpen, overflowOpen) {
        onPlayerGestureSuspendedByModalSurfaceChanged(playbackOptionsOpen || overflowOpen)
    }

    val transportState = resolvePlayerOverlayTransportUiState(
        controlsVisible = controlsVisible,
        locked = locked,
        isPlaying = isPlaying,
        canOpenNextScene = canOpenNextScene,
        seekPreviewActive = seekPreview != null,
        playbackStatusVisible = hudText != null || shouldShowPlaybackStatusOverlay(
            status = playbackStatus,
            hasSeekPreview = seekPreview != null,
            hasHudText = false,
        ),
    )

    BackHandler(
        enabled = backAction == PlayerBackAction.DismissPlaybackOptions,
    ) {
        activePlaybackOptionSheet = null
        introSkipSheetOpen = false
    }

    Box(modifier = modifier) {
        if (visibilityPolicy.showTopControls || visibilityPolicy.showUnlockOnly) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(StashPlayerYoutubeVisualTokens.TopScrimHeightDp.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = StashPlayerYoutubeVisualTokens.TopScrimStartAlpha),
                                Color.Black.copy(alpha = StashPlayerYoutubeVisualTokens.TopScrimEndAlpha),
                            ),
                        ),
                    ),
            )
        }

        if (visibilityPolicy.showTopControls) {
            PlayerTopControls(
                tools = tools,
                onOverflowChange = { overflowOpen = it },
                title = title,
                playlistItemCount = playlistItems.size,
                playbackSpeed = playbackSpeed,
                playbackOrientationMode = playbackOrientationMode,
                introSkipSeconds = introSkipSeconds,
                shuffleEnabled = shuffleEnabled,
                canShuffleQueue = canShuffleQueue,
                quickActions = if (visibilityPolicy.showQuickActions) quickActions else emptyList(),
                fullscreenPlayerActive = fullscreenPlayerActive,
                showFullscreenToggle = showFullscreenToggle,
                onToggleFullscreenPlayer = onToggleFullscreenPlayer,
                onOpenStreamOptions = { activePlaybackOptionSheet = PlayerSeparatedPlaybackOptionSheet.Stream },
                onOpenSpeedOptions = { activePlaybackOptionSheet = PlayerSeparatedPlaybackOptionSheet.Speed },
                onTogglePlaybackOrientationMode = onTogglePlaybackOrientationMode,
                onOpenIntroSkip = { introSkipSheetOpen = true },
                onTogglePlaybackMode = onSelectShuffleEnabled,
                onOpenPlaylistDrawer = onOpenPlaylistDrawer,
                onExitPlayer = onExitPlayer,
                onAddCurrentSceneToQueue = onAddCurrentSceneToQueue,
                onToggleFavorite = onToggleFavorite,
                onToggleWatchLater = onToggleWatchLater,
            )
        } else if (visibilityPolicy.showUnlockOnly) {
            PlayerLockedTopControls(onToggleLock = onToggleLock)
        }

        if (!visibilityPolicy.showUnlockOnly) {
            PlayerStatusOverlay(
                hudText = hudText,
                hasSeekPreview = seekPreview != null,
                playbackStatus = playbackStatus,
                playbackErrorText = playbackErrorText,
                canTryAlternateSource = canTryAlternateSource,
                canOpenSettings = canOpenSettings,
                canOpenNextScene = canOpenNextScene,
                onRetryPlayback = onRetryPlayback,
                onTryAlternateSource = onTryAlternateSource,
                onOpenNextScene = onNextTransport,
                onOpenSettings = onOpenSettings,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (transportState.visible) {
            PlayerOverlayTransportControls(
                state = transportState,
                isPlaying = isPlaying,
                onPreviousTransport = onPreviousTransport,
                onPlayPause = onPlayPause,
                onNextTransport = onNextTransport,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        seekPreview?.let { preview ->
            val timelineState = buildPlayerSeekPreviewTimelineUiState(
                deltaMs = preview.deltaMs,
                targetPositionMs = preview.targetPositionMs,
                durationMs = preview.durationMs,
            )
            if (timelineState.visible) {
                PlayerSeekPreviewTimelineCard(
                    state = timelineState,
                    precision = precision.takeIf { sliderDragging },
                    frame = preview.frame,
                    serverProfile = serverProfile,
                    imageLoader = spriteImageLoader,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = if (visibilityPolicy.showBottomControls) (if (fullscreenPlayerActive) 152.dp else 108.dp) else 28.dp),
                )
            }
        }

        if (visibilityPolicy.showBottomControls) {
            PlayerBottomControls(
                tools = tools,
                title = title,
                displayedPositionMs = displayedPositionMs,
                durationMs = durationMs,
                sliderFraction = sliderFraction,
                transportState = transportState,
                isPlaying = isPlaying,
                aspectRatioMode = aspectRatioMode,
                canEnterPictureInPicture = canEnterPictureInPicture,
                ratingStep = ratingStep,
                ratingMessage = ratingMessage,
                ratingUpdating = ratingUpdating,
                quickActions = quickActions,
                sceneId = sceneId,
                infoDrawerContentState = infoDrawerContentState,
                debugInfoUiState = debugInfoUiState,
                similarRecommendations = similarRecommendations,
                similarRecommendationsLoading = similarRecommendationsLoading,
                similarRecommendationsError = similarRecommendationsError,
                similarRecommendationsSource = similarRecommendationsSource,
                serverProfile = serverProfile,
                onSliderFractionChange = { fraction ->
                    sliderDragging = true
                    sliderPreviewFraction = fraction.coerceIn(0f, 1f)
                    val targetPositionMs = (sliderPreviewFraction * durationMs).roundToLong()
                    onSeekPreview(
                        PlayerSeekPreview(
                            deltaMs = targetPositionMs - positionMs,
                            targetPositionMs = targetPositionMs,
                            durationMs = durationMs,
                            frame = previewFrameFor(targetPositionMs),
                        ),
                    )
                },
                onPrecisionChange = { precision = it },
                onCancelSeek = {
                    sliderDragging = false
                    onSeekPreview(null)
                },
                onSliderChangeFinished = {
                    if (durationMs > 0L && sliderDragging) {
                        onSeekTo((sliderPreviewFraction * durationMs).roundToLong())
                    }
                    sliderDragging = false
                    onSeekPreview(null)
                },
                onPreviousTransport = onPreviousTransport,
                onPlayPause = onPlayPause,
                onNextTransport = onNextTransport,
                onToggleLock = onToggleLock,
                onCycleAspectRatio = onCycleAspectRatio,
                onEnterPictureInPicture = onEnterPictureInPicture,
                onSelectRatingStep = onSelectRatingStep,
                onAddCurrentSceneToQueue = onAddCurrentSceneToQueue,
                onToggleFavorite = onToggleFavorite,
                onToggleWatchLater = onToggleWatchLater,
                onPlaySimilarScene = onPlaySimilarScene,
                onAddSimilarSceneToQueue = onAddSimilarSceneToQueue,
                onRetrySimilarRecommendations = onRetrySimilarRecommendations,
                infoDrawerState = infoDrawerState,
                infoDrawerLayout = infoDrawerLayout,
                onToggleInfoDrawer = onToggleInfoDrawer,
                onInfoDrawerDrag = onInfoDrawerDrag,
                onInfoDrawerDragEnd = onInfoDrawerDragEnd,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onGloballyPositioned { coordinates ->
                        val bounds = coordinates.boundsInParent()
                        onBottomControlsHeightChanged(coordinates.size.height.toFloat())
                        bottomControlsBaseGestureBounds = PlayerGestureExclusionBounds(
                            leftPx = bounds.left,
                            topPx = bounds.top,
                            rightPx = bounds.right,
                            bottomPx = bounds.bottom,
                        )
                    },
            )
        }
    }

    if (introSkipSheetOpen) {
        PlayerIntroSkipSheet(
            seconds = introSkipSeconds,
            onDismiss = { introSkipSheetOpen = false },
            onSave = onSaveIntroSkipSeconds,
        )
    }
    activePlaybackOptionSheet?.let { sheet ->
        PlayerPlaybackOptionsSheet(
            sheet = sheet,
            currentStreamInfoText = currentStreamInfoText,
            streamPreferenceOptions = streamPreferenceOptions,
            streamSourceOptions = streamSourceOptions,
            playbackSpeed = playbackSpeed,
            aspectRatioMode = aspectRatioMode,
            canShuffleQueue = canShuffleQueue,
            shuffleEnabled = shuffleEnabled,
            onDismiss = { activePlaybackOptionSheet = null },
            onSelectStreamSource = { index ->
                activePlaybackOptionSheet = null
                onSelectStreamSource(index)
            },
            onSelectStreamPreference = { id ->
                activePlaybackOptionSheet = null
                onSelectStreamPreference(id)
            },
            onSelectPlaybackSpeed = { speed ->
                activePlaybackOptionSheet = null
                onSelectPlaybackSpeed(speed)
            },
            onSelectAspectRatioMode = { mode ->
                activePlaybackOptionSheet = null
                onSelectAspectRatioMode(mode)
            },
            onSelectShuffleEnabled = { enabled ->
                activePlaybackOptionSheet = null
                if (enabled || enabled != shuffleEnabled) {
                    onSelectShuffleEnabled(enabled)
                }
            },
        )
    }

}

@Composable
private fun PlayerSeekPreviewTimelineCard(
    state: PlayerSeekPreviewTimelineUiState,
    precision: Int?,
    frame: StashSpriteFrame?,
    serverProfile: StashServerProfile?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(0.76f)
            .semantics {
                contentDescription = state.contentDescription
            },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        color = StashColors.ScrimStrong.copy(alpha = StashAlpha.PlayerHudSurface),
        contentColor = StashColors.TextPrimary,
        border = androidx.compose.foundation.BorderStroke(1.dp, StashColors.PlayerChromeBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                frame?.let { PlayerSpriteThumbnail(it, serverProfile, imageLoader) }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (precision != null) {
                        Text(
                            text = if (precision > 1) stashString(R.string.player_v5_precision, precision)
                                else stashString(R.string.player_v5_drag_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                    Text(
                        text = state.deltaLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = StashColors.Primary,
                    )
                    Text(
                        text = "${state.targetLabel} / ${state.durationLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StashColors.TextPrimary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(StashRadii.Pill))
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(state.targetFraction)
                        .height(5.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(StashRadii.Pill))
                        .background(StashColors.Primary),
                )
            }
        }
    }
}
