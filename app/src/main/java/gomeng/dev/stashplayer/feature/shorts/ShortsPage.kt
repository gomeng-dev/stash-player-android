package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.STASH_SHORTS_PLAYBACK_FEEDBACK_VISIBLE_MS
import gomeng.dev.stashplayer.core.model.ShortsActionRailButton
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.ShortsGestureTarget
import gomeng.dev.stashplayer.core.model.resolveShortsCenterPlaybackFeedback
import gomeng.dev.stashplayer.core.model.resolveShortsLongPressSpeed
import gomeng.dev.stashplayer.core.model.resolveShortsSeekTarget
import gomeng.dev.stashplayer.core.model.shortsActionRailButtons
import gomeng.dev.stashplayer.core.model.shouldToggleShortsLikeOnDoubleTap
import gomeng.dev.stashplayer.core.model.shouldToggleShortsPlaybackOnTap
import gomeng.dev.stashplayer.core.model.toggleShortsExplicitFeedback
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.defaultPlayerFullscreenSeekBarVisualPolicy
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.components.ReusablePlayerSeekRow
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.player.PlayerSurface
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text

private class ShortsReaction(val value: ShortsExplicitFeedback, val origin: Offset)

@Composable
internal fun ShortsPage(
    item: gomeng.dev.stashplayer.core.model.ShortsFeedItem,
    serverProfile: gomeng.dev.stashplayer.core.network.StashServerProfile?,
    activeController: gomeng.dev.stashplayer.core.player.StashPlayerController?,
    streamTitle: String?,
    errorMessage: String?,
    isActive: Boolean,
    onLike: () -> Unit,
    onNotInterested: () -> Unit,
    onDelete: () -> Unit,
    onTogglePlayback: () -> Boolean,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    onSkip: (() -> Unit)?,
) {
    var positionMs by remember(activeController) { mutableLongStateOf(0L) }
    var durationMs by remember(activeController) { mutableLongStateOf(0L) }
    var sliderFraction by remember(activeController) { mutableFloatStateOf(0f) }
    var isSeeking by remember(activeController) { mutableStateOf(false) }
    var speedHudVisible by remember(activeController) { mutableStateOf(false) }
    var heldSpeedRestore by remember(activeController) { mutableStateOf<Float?>(null) }
    var playbackFeedbackRequested by remember(activeController) { mutableStateOf(false) }
    var playbackFeedbackSerial by remember(activeController) { mutableIntStateOf(0) }
    var playbackFeedbackPlaying by remember(activeController) { mutableStateOf(false) }
    val latestLike by rememberUpdatedState(onLike)
    val latestNotInterested by rememberUpdatedState(onNotInterested)
    val currentFeedback by rememberUpdatedState(item.explicitFeedback)
    var reaction by remember(activeController) { mutableStateOf<ShortsReaction?>(null) }
    var buffering by remember(activeController) { mutableStateOf(true) }
    var ended by remember(activeController) { mutableStateOf(false) }
    var playing by remember(activeController) { mutableStateOf(false) }
    val centerPlaybackFeedback = resolveShortsCenterPlaybackFeedback(
        active = isActive,
        controllerReady = activeController != null,
        hasError = errorMessage != null,
        feedbackRequested = playbackFeedbackRequested,
        playing = playbackFeedbackPlaying,
    )

    fun react(requested: ShortsExplicitFeedback, origin: Offset = Offset.Zero) {
        playbackFeedbackRequested = false
        reaction = ShortsReaction(toggleShortsExplicitFeedback(currentFeedback, requested), origin)
        if (requested == ShortsExplicitFeedback.Liked) latestLike() else latestNotInterested()
    }

    fun togglePlaybackWithFeedback() {
        if (activeController == null) return
        reaction = null
        playbackFeedbackPlaying = onTogglePlayback()
        playbackFeedbackRequested = true
        playbackFeedbackSerial += 1
    }

    LaunchedEffect(activeController) {
        while (activeController != null) {
            val player = activeController.player
            buffering = player.playbackState == Player.STATE_BUFFERING || player.playbackState == Player.STATE_IDLE
            ended = player.playbackState == Player.STATE_ENDED
            playing = player.playWhenReady && !ended
            positionMs = player.currentPosition.coerceAtLeast(0L)
            durationMs = activeController.player.duration.takeIf { it > 0L } ?: 0L
            if (!isSeeking) {
                sliderFraction = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
            }
            delay(250L)
        }
    }

    LaunchedEffect(activeController, playbackFeedbackSerial) {
        if (playbackFeedbackSerial > 0) {
            delay(STASH_SHORTS_PLAYBACK_FEEDBACK_VISIBLE_MS)
            playbackFeedbackRequested = false
        }
    }

    DisposableEffect(activeController) {
        onDispose {
            val controller = activeController ?: return@onDispose
            heldSpeedRestore?.let { controller.setPlaybackSpeed(it) }
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black),
    ) {
        if (activeController != null) {
            PlayerSurface(
                controller = activeController,
                aspectRatioMode = AspectRatioMode.Fit,
                modifier = Modifier.fillMaxSize(),
                thumbnailUrl = item.scene.thumbnailUrl,
                profile = serverProfile,
                posterScale = ContentScale.Crop,
            )
        } else {
            AsyncImage(
                model = rememberStashThumbnailModel(item.scene.thumbnailUrl, serverProfile),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xE3090A0D), .13f to Color(0x52030612),
                        .31f to Color.Transparent, .52f to Color.Transparent,
                        .68f to Color(0x5401030A), .84f to Color(0x9E03040A), 1f to Color(0xFC08090D),
                    ),
                ),
        )

        if (activeController != null && errorMessage == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics {
                        onClick(label = stashString(if (playing) R.string.shorts_pause_content_description else R.string.shorts_play_content_description)) {
                            togglePlaybackWithFeedback()
                            true
                        }
                    }
                    .pointerInput(activeController, isActive) {
                        detectTapGestures(
                            onTap = {
                                if (shouldToggleShortsPlaybackOnTap(isActive, ShortsGestureTarget.Surface)) {
                                    togglePlaybackWithFeedback()
                                }
                            },
                            onDoubleTap = {
                                if (shouldToggleShortsLikeOnDoubleTap(isActive, ShortsGestureTarget.Surface)) {
                                    react(ShortsExplicitFeedback.Liked, it)
                                }
                            },
                            onLongPress = {
                                if (isActive) {
                                    val previousSpeed = activeController.player.playbackParameters.speed
                                    val decision = resolveShortsLongPressSpeed(previousSpeed, pressed = true)
                                    heldSpeedRestore = decision.restoreSpeed
                                    speedHudVisible = decision.showHud
                                    activeController.setPlaybackSpeed(decision.playbackSpeed)
                                }
                            },
                            onPress = {
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    heldSpeedRestore?.let { restore ->
                                        val decision = resolveShortsLongPressSpeed(restore, pressed = false)
                                        activeController.setPlaybackSpeed(decision.playbackSpeed)
                                        speedHudVisible = decision.showHud
                                        heldSpeedRestore = null
                                    }
                                }
                            },
                        )
                    },
            )
        }

        if (isActive && errorMessage == null && (activeController == null || buffering)) {
            InfiniteProgressIndicator(
                modifier = Modifier.align(Alignment.Center).size(72.dp)
                    .background(Color(0x8512131B), CircleShape).padding(23.dp),
                color = Color.White,
            )
        }

        val clipTitle = streamTitle?.takeIf(String::isNotBlank) ?: item.scene.title
        val length = if (durationMs > 0L) formatPlayerPosition(durationMs) else item.scene.durationText
        val metadata = listOf(item.scene.studio, length)
            .filter(String::isNotBlank).distinct().joinToString("  ·  ")
        if (errorMessage != null) {
            // Keep the title and recovery actions in flow below the Shorts toolbar.
            Column(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = .54f))
                    .padding(horizontal = 16.dp).padding(top = 64.dp, bottom = 10.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    if (maxHeight < 440.dp) 6.dp else 12.dp,
                    Alignment.CenterVertically,
                ),
            ) {
                Text(
                    text = stashString(R.string.shorts_stream_error_title),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Text(
                    text = errorMessage,
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRetry) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stashString(R.string.shorts_retry_action))
                    }
                    if (onSkip != null) Button(onClick = onSkip) {
                        Icon(Icons.Filled.SkipNext, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stashString(R.string.shorts_skip_action))
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    maxItemsInEachRow = if (this@BoxWithConstraints.maxHeight < 440.dp) 2 else 1,
                ) {
                    Text(
                        clipTitle, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    if (metadata.isNotEmpty()) Text(
                        metadata, fontSize = 14.sp, color = Color.White.copy(alpha = .85f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            return@BoxWithConstraints
        }

        if (activeController != null) {
            androidx.compose.animation.AnimatedVisibility(
                visible = !ended && !buffering && !isSeeking && centerPlaybackFeedback != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center),
            ) {
                IconButton(
                    onClick = { togglePlaybackWithFeedback() },
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color.Black.copy(alpha = 0.36f), CircleShape),
                ) {
                    Icon(
                        imageVector = if (playbackFeedbackPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackFeedbackPlaying) {
                            stashString(R.string.shorts_pause_content_description)
                        } else {
                            stashString(R.string.shorts_play_content_description)
                        },
                        tint = Color.White,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }

            ShortsActionRail(
                deviceOnly = serverProfile == null,
                liked = item.explicitFeedback == ShortsExplicitFeedback.Liked,
                notInterested = item.explicitFeedback == ShortsExplicitFeedback.NotInterested,
                onLike = {
                    react(ShortsExplicitFeedback.Liked, Offset(constraints.maxWidth * .5f, constraints.maxHeight * .45f))
                },
                onNotInterested = { react(ShortsExplicitFeedback.NotInterested) },
                onDelete = onDelete,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (maxHeight >= 440.dp) 116.dp else 58.dp),
            )
        }

        reaction?.takeIf { it.value == ShortsExplicitFeedback.Liked }?.let { pulse ->
            key(pulse) {
                val at = pulse.origin
                val progress = remember { Animatable(0f) }
                LaunchedEffect(Unit) {
                    progress.animateTo(1f, tween(720))
                    reaction = null
                }
                Icon(
                    Icons.Filled.Favorite, contentDescription = null,
                    modifier = Modifier.size(92.dp)
                        .offset { IntOffset(at.x.roundToInt() - 46.dp.roundToPx(), at.y.roundToInt() - 46.dp.roundToPx()) }
                        .graphicsLayer {
                            val fraction = progress.value
                            alpha = ((1f - fraction) * 2f).coerceIn(0f, 1f)
                            scaleX = .65f + .5f * (fraction * 4f).coerceAtMost(1f)
                            scaleY = scaleX
                            rotationZ = -12f + 9f * fraction
                            translationY = -56.dp.toPx() * fraction
                        },
                    tint = Color(0xFFFF4268),
                )
            }
        }
        if (speedHudVisible || ended || isSeeking) {
            val replay = ended && !speedHudVisible && !isSeeking
            Row(
                Modifier.align(Alignment.Center).background(Color(0xB312131B), CircleShape)
                    .then(if (replay) Modifier.clickable(role = Role.Button, onClick = ::togglePlaybackWithFeedback) else Modifier)
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isSeeking) Icon(
                    if (replay) Icons.Outlined.Replay else Icons.Outlined.FastForward,
                    contentDescription = null, modifier = Modifier.size(19.dp), tint = Color.White,
                )
                Text(
                    text = when {
                        isSeeking -> formatPlayerPosition(resolveShortsSeekTarget(sliderFraction, durationMs))
                        replay -> stashString(R.string.playback_shorts_replay)
                        else -> stashString(R.string.playback_shorts_speed)
                    },
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .padding(start = 22.dp, end = 78.dp, bottom = 62.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            reaction?.takeUnless { it.value == ShortsExplicitFeedback.Liked }?.let { notice ->
                LaunchedEffect(notice) {
                    delay(800)
                    reaction = null
                }
                Text(
                    text = stashString(
                        if (notice.value == ShortsExplicitFeedback.NotInterested) R.string.shorts_not_interested_content_description
                        else R.string.playback_shorts_cleared,
                    ),
                    modifier = Modifier.background(Color(0xB312131B), CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
                    fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White,
                )
            }
            Text(
                text = clipTitle,
                fontSize = 25.sp, fontWeight = FontWeight.Bold, lineHeight = 31.sp, letterSpacing = (-1).sp,
                color = Color.White,
                maxLines = if (this@BoxWithConstraints.maxHeight < 440.dp) 1 else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (metadata.isNotEmpty()) Text(
                text = metadata,
                fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = .85f),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (isActive) {
            ReusablePlayerSeekRow(
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 21.dp).padding(bottom = 6.dp),
                displayedPositionMs = resolveShortsSeekTarget(sliderFraction, durationMs),
                durationMs = durationMs,
                sliderFraction = sliderFraction,
                sliderEnabled = activeController != null && durationMs > 0L,
                visualPolicy = defaultPlayerFullscreenSeekBarVisualPolicy(),
                onSliderFractionChange = { value ->
                    isSeeking = true
                    sliderFraction = value
                },
                onCancel = { isSeeking = false },
                onSliderChangeFinished = {
                    isSeeking = false
                    onSeekTo(resolveShortsSeekTarget(sliderFraction, durationMs))
                },
            )
        }
    }
}

@Composable
private fun ShortsActionRail(
    deviceOnly: Boolean,
    liked: Boolean,
    notInterested: Boolean,
    onLike: () -> Unit,
    onNotInterested: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        shortsActionRailButtons().forEach { button ->
            val active = when (button) {
                ShortsActionRailButton.Like -> liked
                ShortsActionRailButton.NotInterested -> notInterested
                ShortsActionRailButton.Delete -> false
            }
            val target = Modifier.size(50.dp)
                .border(1.dp, Color(0x0CFFFFFF), CircleShape)
                .background(if (active) Color(0xAB141722) else Color(0x67131520), CircleShape)
                .semantics { if (button != ShortsActionRailButton.Delete) selected = active }
            when (button) {
                ShortsActionRailButton.Like -> {
                    IconButton(onClick = onLike, modifier = target, cornerRadius = 25.dp) {
                        Icon(
                            imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (liked) {
                                stashString(R.string.shorts_liked_content_description)
                            } else {
                                stashString(R.string.shorts_like_content_description)
                            },
                            tint = if (liked) Color(0xFFFF4E75) else Color.White,
                        )
                    }
                }
                ShortsActionRailButton.NotInterested -> {
                    IconButton(onClick = onNotInterested, modifier = target, cornerRadius = 25.dp) {
                        Icon(
                            imageVector = if (notInterested) Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                            contentDescription = if (notInterested) {
                                stashString(R.string.shorts_not_interested_selected_content_description)
                            } else {
                                stashString(R.string.shorts_not_interested_content_description)
                            },
                            tint = if (notInterested) Color(0xFFFFD077) else Color.White,
                        )
                    }
                }
                ShortsActionRailButton.Delete -> {
                    IconButton(onClick = onDelete, modifier = target, cornerRadius = 25.dp) {
                        Icon(
                            imageVector = if (deviceOnly) Icons.Outlined.RemoveCircleOutline else Icons.Outlined.Delete,
                            contentDescription = stashString(
                                if (deviceOnly) R.string.playback_device_remove else R.string.shorts_delete_content_description,
                            ),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShortsMessageSurface(
    title: String,
    message: String,
    isFoldLikeLayout: Boolean,
    loading: Boolean = false,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(if (isFoldLikeLayout) 32.dp else 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loading) {
            InfiniteProgressIndicator(color = Color.White)
        }
        Text(
            text = title,
            fontSize = 23.sp, fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            text = message,
            fontSize = 15.sp,
            color = Color.White.copy(alpha = 0.72f),
        )
        if (actionLabel != null && onAction != null) {
            Button(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
