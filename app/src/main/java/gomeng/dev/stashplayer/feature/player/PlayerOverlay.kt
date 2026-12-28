package gomeng.dev.stashplayer.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashSpriteFrame
import gomeng.dev.stashplayer.core.player.PlayerBackAction
import gomeng.dev.stashplayer.core.player.PlayerGestureExclusionBounds
import gomeng.dev.stashplayer.core.player.PlayerInfoDrawerState
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerSeekPreviewTimelineUiState
import gomeng.dev.stashplayer.core.player.PlayerSeparatedPlaybackOptionSheet
import gomeng.dev.stashplayer.core.player.buildPlayerSeekPreviewTimelineUiState
import gomeng.dev.stashplayer.core.player.resolvePlayerBackAction
import gomeng.dev.stashplayer.core.player.resolvePlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.resolvePlayerOverlayVisibilityPolicy
import gomeng.dev.stashplayer.core.player.shouldShowPlaybackStatusOverlay
import gomeng.dev.stashplayer.core.ui.designsystem.StashAlpha
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashPlayerYoutubeVisualTokens
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlin.math.roundToLong
import okhttp3.OkHttpClient
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class PlayerControlsLayout(
    val width: Dp,
    val height: Dp,
    private val usableHeight: Dp,
    private val fullscreen: Boolean,
) {
    // The extra toolbar and quick-save row each take 48 dp. Move them into the
    // scrollable strip in two steps, keeping the timeline and transport anchored.
    val combineActions = fullscreen && usableHeight < 336.dp
    val singleRow = combineActions && usableHeight < 290.dp
    // Leave two lines of large subtitles below a localized action strip (up to 56 dp)
    // and above the 100 dp occupied by the normal seek and transport rows.
    val inlineSeek = singleRow && usableHeight < 240.dp
    val transportInHeader = inlineSeek && width < 640.dp
}

@Composable
internal fun PlayerOverlay(
    tools: PlayerTools,
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    modifier: Modifier = Modifier,
    bottomInset: Dp = 0.dp,
) {
    with(state) {
        with(callbacks) {
            val context = LocalContext.current
            val spriteImageLoader = remember(context) {
                ImageLoader.Builder(context)
                    // A redirect must never carry Stash headers/query credentials to another origin.
                    .components {
                        add(OkHttpNetworkFetcherFactory(callFactory = {
                            OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build()
                        }))
                    }
                    .build()
            }
            DisposableEffect(spriteImageLoader) {
                onDispose { spriteImageLoader.shutdown() }
            }
            // Load once for the current sheet. A short drag can end before a cold download finishes.
            val spriteSheet = rememberPlayerSpriteSheet(
                frame = seekPreview?.frame ?: previewFrameFor(positionMs),
                serverProfile = serverProfile,
                imageLoader = spriteImageLoader,
                seeking = seekPreview != null,
            )
            val playbackFraction = if (durationMs > 0L) {
                (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            var showRemainingTime by rememberSaveable { mutableStateOf(false) }
            var precision by remember { mutableIntStateOf(1) }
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
            val playbackFailed = playbackStatus == PlayerPlaybackUiStatus.Error
            val visibilityPolicy = resolvePlayerOverlayVisibilityPolicy(
                controlsVisible = controlsVisible || playbackFailed,
                locked = locked,
                infoDrawerExpanded = infoDrawerState == PlayerInfoDrawerState.Expanded,
            )
            val showBottomControls = visibilityPolicy.showBottomControls && !playbackFailed
            var bottomControlsBaseGestureBounds by remember { mutableStateOf<PlayerGestureExclusionBounds?>(null) }

            LaunchedEffect(
                showBottomControls,
                bottomControlsBaseGestureBounds,
                infoDrawerLayout.drawerOffsetPx,
            ) {
                val baseBounds = bottomControlsBaseGestureBounds
                if (!showBottomControls) onBottomControlsHeightChanged(0f)
                onBottomControlsGestureBoundsChanged(
                    if (showBottomControls && baseBounds != null) {
                        baseBounds.translatedBy(infoDrawerLayout.drawerOffsetPx)
                    } else {
                        null
                    },
                )
            }

            LaunchedEffect(playbackOptionsOpen, overflowOpen) {
                onPlayerGestureSuspendedByModalSurfaceChanged(playbackOptionsOpen || overflowOpen)
            }
            DisposableEffect(Unit) {
                onDispose {
                    onPlayerGestureSuspendedByModalSurfaceChanged(false)
                    onBottomControlsGestureBoundsChanged(null)
                    onBottomControlsHeightChanged(0f)
                    onTopControlsHeightChanged(0f)
                    tools.onPress(false)
                }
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

            BoxWithConstraints(modifier = modifier) {
                // Leave space for subtitles between the toolbars. Use the player's actual
                // allocation, since the activity may also host a split pane or a sheet.
                val bars = WindowInsets.safeDrawing.asPaddingValues()
                val usable = maxHeight - bottomInset - bars.calculateTopPadding() - bars.calculateBottomPadding()
                // Reserve the extra height of two caption lines at accessibility sizes.
                val extra = with(LocalDensity.current) { (27.sp.toDp() - 38.dp).coerceAtLeast(0.dp) * 2 }
                val layout = PlayerControlsLayout(maxWidth, maxHeight, usable - extra, tools.fullscreen)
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
                        state = state,
                        callbacks = callbacks,
                        layout = layout,
                        transportState = transportState,
                        onOverflowChange = { overflowOpen = it },
                        onOpenStreamOptions = { activePlaybackOptionSheet = PlayerSeparatedPlaybackOptionSheet.Stream },
                        onOpenSpeedOptions = { activePlaybackOptionSheet = PlayerSeparatedPlaybackOptionSheet.Speed },
                        onOpenAspectOptions = { activePlaybackOptionSheet = PlayerSeparatedPlaybackOptionSheet.AspectRatio },
                        onOpenIntroSkip = { introSkipSheetOpen = true },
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

                if (!playbackFailed && tools.zoom > 1f && visibilityPolicy.showTopControls && seekPreview == null) {
                    PlayerZoomToolbar(tools, Modifier.align(Alignment.Center))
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
                            spriteSheet = spriteSheet,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(bottom = if (fullscreenPlayerActive) 32.dp else 16.dp),
                        )
                    }
                }

                if (showBottomControls) {
                    PlayerBottomControls(
                        tools = tools,
                        state = state,
                        callbacks = callbacks,
                        layout = layout,
                        bottomInset = bottomInset,
                        displayedPositionMs = displayedPositionMs,
                        sliderFraction = sliderFraction,
                        transportState = transportState,
                        showRemainingTime = showRemainingTime,
                        onToggleTime = { showRemainingTime = !showRemainingTime },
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
                    holdSpeed = holdSpeed,
                    onOpenPlayerPreferences = {
                        activePlaybackOptionSheet = null
                        onOpenPlayerPreferences()
                    },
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
    }
}

@Composable
private fun PlayerSeekPreviewTimelineCard(
    state: PlayerSeekPreviewTimelineUiState,
    precision: Int?,
    frame: StashSpriteFrame?,
    spriteSheet: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .widthIn(min = 145.dp, max = 240.dp)
            .semantics { contentDescription = state.contentDescription },
        shape = RoundedCornerShape(18.dp),
        color = StashColors.ScrimStrong.copy(alpha = StashAlpha.PlayerHudSurface),
        contentColor = StashColors.TextPrimary,
        border = BorderStroke(1.dp, StashColors.PlayerChromeBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (frame != null && spriteSheet != null) PlayerSpriteThumbnail(frame, spriteSheet)
            Text(
                text = "${state.targetLabel} / ${state.durationLabel}",
                style = MiuixTheme.textStyles.footnote1,
                color = StashColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            if (precision != null) {
                Text(
                    text = if (precision > 1) stashString(R.string.player_v5_precision, precision)
                        else stashString(R.string.player_v5_drag_hint),
                    style = MiuixTheme.textStyles.footnote2,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = state.deltaLabel,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.SemiBold,
                color = StashColors.Primary,
            )
            // A horizontal gesture also works with the main progress bar hidden.
            if (precision == null) {
                Box(
                    Modifier.width(130.dp).height(3.dp).clip(RoundedCornerShape(StashRadii.Pill))
                        .background(Color.White.copy(alpha = .22f)),
                ) {
                    Box(Modifier.fillMaxWidth(state.targetFraction).height(3.dp).background(StashColors.Primary))
                }
            }
        }
    }
}
