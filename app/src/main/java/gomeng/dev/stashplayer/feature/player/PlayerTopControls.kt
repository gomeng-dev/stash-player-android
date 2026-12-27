package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.formatPlayerPlaybackSpeed
import gomeng.dev.stashplayer.core.player.nextPlayerPlaybackModeShuffleEnabled
import gomeng.dev.stashplayer.core.player.nextPlayerPlaybackSpeed
import gomeng.dev.stashplayer.core.player.playerLockButtonContentDescription
import gomeng.dev.stashplayer.core.player.playerPlaybackModeLabel
import gomeng.dev.stashplayer.core.player.playerPlaybackOrientationContentDescription
import gomeng.dev.stashplayer.core.player.playerPlaybackSpeedOptionsContentDescription
import gomeng.dev.stashplayer.core.player.PlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.playerStreamOptionsContentDescription
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashSwitch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlayerTopControls(
    tools: PlayerTools,
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    layout: PlayerControlsLayout,
    transportState: PlayerOverlayTransportUiState,
    onOverflowChange: (Boolean) -> Unit,
    onOpenStreamOptions: () -> Unit,
    onOpenSpeedOptions: () -> Unit,
    onOpenAspectOptions: () -> Unit,
    onOpenIntroSkip: () -> Unit,
) {
    var overflow by remember { mutableStateOf(false) }
    DisposableEffect(overflow) {
        onOverflowChange(overflow)
        onDispose { onOverflowChange(false) }
    }
    val width = layout.width.value
    val full = state.fullscreenPlayerActive
    val showActions = state.seekPreview == null && state.playbackStatus != PlayerPlaybackUiStatus.Error
    val actionWidth = if (width < 540) 40.dp else 48.dp
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Text(
                state.title, Modifier.weight(1f, fill = false), color = Color.White,
                fontSize = if (width >= 540) 18.sp else 15.sp, letterSpacing = (-.35).sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (width >= 390) {
                Text(
                    state.sourceLabel,
                    Modifier.widthIn(max = if (width >= 540) 96.dp else 68.dp).padding(start = 7.dp, end = 2.dp)
                        .background(Color.White.copy(alpha = .14f), RoundedCornerShape(7.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    color = Color.White.copy(alpha = .85f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    val actions: @Composable (Modifier) -> Unit = { modifier ->
        Row(
            modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            PlayerPill(
                formatPlayerPlaybackSpeed(state.playbackSpeed) + "×",
                playerPlaybackSpeedOptionsContentDescription(state.playbackSpeed), Icons.Outlined.Speed, onOpenSpeedOptions,
                onLongClick = { callbacks.onSelectPlaybackSpeed(nextPlayerPlaybackSpeed(state.playbackSpeed)) },
            )
            PlayerPill(
                stashString(
                    when (state.playbackOrientationMode) {
                        PlaybackOrientationMode.Off -> R.string.playback_rotation
                        PlaybackOrientationMode.Sensor -> R.string.playback_sensor
                        PlaybackOrientationMode.Landscape -> R.string.playback_landscape
                    },
                ),
                playerPlaybackOrientationContentDescription(state.playbackOrientationMode),
                Icons.Outlined.ScreenRotation, callbacks.onTogglePlaybackOrientationMode,
                selected = state.playbackOrientationMode != PlaybackOrientationMode.Off,
            )
            PlayerPill(
                stashString(R.string.playback_intro, state.introSkipSeconds),
                stashString(R.string.player_intro_skip_button, state.introSkipSeconds),
                Icons.Outlined.Timer, onOpenIntroSkip,
            )
            if (layout.transportInHeader) {
                PlayerTransportButtons(state, callbacks, layout, transportState)
            }
            if (layout.combineActions) {
                PlayerQuickBar(
                    tools, state.quickActions, callbacks.onToggleFavorite,
                    callbacks.onToggleWatchLater, callbacks.onAddCurrentSceneToQueue,
                )
            }
            if (layout.singleRow) title(Modifier.widthIn(max = 240.dp))
        }
    }
    Column(
        Modifier.fillMaxWidth().onSizeChanged { callbacks.onTopControlsHeightChanged(it.height.toFloat()) }
            .playerTopInsets()
            .padding(horizontal = if (width >= 680) 26.dp else 5.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlayerTopIcon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                PlayerWatchPageController.playerExitButtonContentDescription(full, state.showFullscreenToggle),
                callbacks.onExitPlayer,
            )
            if (layout.singleRow && showActions) {
                actions(Modifier.weight(1f))
            } else {
                title(Modifier.weight(1f))
            }
            if (full) {
                val playlist = stashString(R.string.player_v5_playlist)
                if (width >= 540) {
                    PlayerPill(playlist, playlist, Icons.AutoMirrored.Outlined.PlaylistPlay, callbacks.onOpenPlaylistDrawer)
                } else {
                    PlayerTopIcon(Icons.AutoMirrored.Outlined.PlaylistPlay, playlist, callbacks.onOpenPlaylistDrawer, actionWidth)
                }
            } else {
                tools.minimize?.let {
                    PlayerTopIcon(Icons.Outlined.PictureInPictureAlt, stashString(R.string.player_v5_mini_label), it, actionWidth)
                }
            }
            PlayerTopIcon(Icons.Outlined.Tune, playerStreamOptionsContentDescription(), onOpenStreamOptions, actionWidth)
            if (state.showFullscreenToggle) {
                PlayerTopIcon(
                    if (full) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                    PlayerWatchPageController.playerFullscreenToggleContentDescription(full),
                    callbacks.onToggleFullscreenPlayer,
                    actionWidth,
                )
            }
            PlayerTopIcon(
                Icons.Outlined.MoreVert, stashString(R.string.player_more_options_content_description),
                { overflow = true }, actionWidth,
            )
        }
        if (!layout.singleRow && showActions) actions(Modifier.fillMaxWidth())
    }
    if (overflow) {
        PlaybackMenu(state, callbacks, tools, onOpenAspectOptions, onDismiss = { overflow = false })
    }
}

@Composable
private fun PlayerTopIcon(icon: ImageVector, description: String, onClick: () -> Unit, width: Dp = 48.dp) {
    IconButton(onClick = onClick, modifier = Modifier.size(width, 48.dp)) {
        Icon(icon, description, Modifier.size(23.dp), Color.White)
    }
}

@Composable
private fun PlayerPill(
    label: String,
    description: String,
    icon: ImageVector,
    onClick: () -> Unit,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        Modifier.heightIn(min = 48.dp).clip(CircleShape)
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClick?.let { stashString(R.string.playback_speed_cycle) },
            )
            .semantics { contentDescription = description }
            .padding(vertical = if (LocalDensity.current.fontScale > 1.4f) 0.dp else 6.dp)
            .background(if (selected) MiuixTheme.colorScheme.primary.copy(alpha = .72f) else Color(0xAA171923), CircleShape)
            .border(1.dp, Color.White.copy(alpha = .2f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(16.dp), Color.White)
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
internal fun PlayerShuffleToggle(
    shuffleEnabled: Boolean,
    canShuffleQueue: Boolean,
    change: (Boolean) -> Unit,
) {
    val target = nextPlayerPlaybackModeShuffleEnabled(shuffleEnabled, canShuffleQueue)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .toggleable(value = shuffleEnabled, enabled = target != null, role = Role.Switch) { target?.let(change) },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Icon(Icons.Outlined.Shuffle, null, Modifier.size(22.dp))
        Text(playerPlaybackModeLabel(shuffleEnabled = true), Modifier.weight(1f), fontSize = 16.sp)
        StashSwitch(
            checked = shuffleEnabled, onCheckedChange = null, enabled = target != null,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun Modifier.playerTopInsets(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

@Composable
fun PlayerLockedTopControls(onToggleLock: () -> Unit) {
    Row(Modifier.fillMaxWidth().playerTopInsets().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.End) {
        PlayerTopIcon(Icons.Outlined.Lock, playerLockButtonContentDescription(true), onToggleLock)
    }
}
