package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text

// Keep the optional transport callbacks out of the large route's generated DEX method.
@Composable
internal fun PlaybackMiniPlayer(
    stream: StashStream,
    profile: StashServerProfile,
    controller: StashPlayerController,
    aspectRatioMode: AspectRatioMode,
    status: PlayerPlaybackUiStatus,
    positionMs: Long,
    durationMs: Long,
    playbackRequested: Boolean,
    upNext: PlayerUpNext?,
    hasNext: Boolean,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onRetry: () -> Unit,
) {
    val failed = status == PlayerPlaybackUiStatus.Error
    PlayerMini(
        title = stream.title,
        fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
        progress = if (failed) stashString(R.string.player_v5_load_error)
            else formatPlayerPosition(positionMs) + " / " + formatPlayerPosition(durationMs),
        onExpand = onExpand,
        onClose = onClose,
        controller = controller,
        thumbnailUrl = stream.thumbnailUrl,
        profile = profile,
        aspectRatioMode = aspectRatioMode,
        playing = playbackRequested && status != PlayerPlaybackUiStatus.Ended,
        upNext = upNext,
        onPlayPause = onPlayPause,
        onNext = if (hasNext) onNext else null,
        onRetry = if (failed) onRetry else null,
    )
}

@Composable
internal fun PlayerMini(
    title: String,
    progress: String,
    fraction: Float = 0f,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    controller: StashPlayerController? = null,
    thumbnailUrl: String? = null,
    profile: StashServerProfile? = null,
    aspectRatioMode: AspectRatioMode = AspectRatioMode.Fit,
    playing: Boolean = false,
    upNext: PlayerUpNext? = null,
    onPlayPause: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null,
) {
    val expand by rememberUpdatedState(onExpand)
    val close by rememberUpdatedState(onClose)
    val compact = playerWindowSize().width < 370.dp
    Box(Modifier.fillMaxSize().background(Color(0xFA20232C))) {
        Row(
            Modifier.fillMaxSize().padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f)
                    .clickable(onClickLabel = stashString(R.string.player_v5_expand), onClick = onExpand)
                    .pointerInput(Unit) {
                        var delta = 0f
                        detectVerticalDragGestures(
                            onDragStart = { delta = 0f },
                            onVerticalDrag = { _, dy -> delta += dy },
                            onDragEnd = {
                                if (delta < -44.dp.toPx()) expand()
                                if (delta > 44.dp.toPx()) close()
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (controller != null) {
                    Box(Modifier.size(if (compact) 66.dp else 84.dp, 57.dp).clip(RoundedCornerShape(14.dp)).background(Color.Black)) {
                        PlayerSurface(
                            controller, aspectRatioMode, Modifier.fillMaxSize(),
                            transformable = true, thumbnailUrl = thumbnailUrl, profile = profile, showBackdrop = false,
                        )
                    }
                }
                Column {
                    Text(
                        upNext?.label ?: title,
                        color = Color.White, fontSize = if (compact) 13.sp else 15.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        upNext?.item?.title ?: progress,
                        color = if (upNext == null) Color.LightGray else Color(0xFF87B6FF),
                        fontSize = if (compact) 11.sp else 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when {
                upNext != null -> {
                    IconButton(modifier = Modifier.size(48.dp), onClick = upNext.cancel) {
                        Icon(Icons.Default.Pause, stashString(R.string.player_v5_cancel_next), tint = Color.White)
                    }
                    IconButton(modifier = Modifier.size(48.dp), onClick = upNext.play) {
                        Icon(Icons.Default.SkipNext, stashString(R.string.player_v5_now), tint = Color.White)
                    }
                }
                onRetry != null -> IconButton(modifier = Modifier.size(48.dp), onClick = onRetry) {
                    Icon(Icons.Default.Refresh, stashString(R.string.player_v5_retry), tint = Color.White)
                }
                onPlayPause != null -> {
                    IconButton(modifier = Modifier.size(48.dp), onClick = onPlayPause) {
                        Icon(
                            if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                            stashString(if (playing) R.string.player_v5_pause else R.string.player_v5_play),
                            tint = Color.White,
                        )
                    }
                    if (onNext != null) IconButton(modifier = Modifier.size(48.dp), onClick = onNext) {
                        Icon(Icons.Default.SkipNext, stashString(R.string.player_v5_next), tint = Color.White)
                    }
                }
            }
            IconButton(modifier = Modifier.size(48.dp), onClick = onClose) {
                Icon(Icons.Default.Close, stashString(R.string.player_v5_close), tint = Color.White)
            }
        }
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 16.dp)
            .height(3.dp).background(Color.White.copy(alpha = .15f))) {
            Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(Color(0xFF92A7FF)))
        }
    }
}
