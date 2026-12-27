package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickAction
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.formatPlayerPlaybackSpeed
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.components.LibraryAction
import gomeng.dev.stashplayer.core.ui.components.LibraryActionGroup
import gomeng.dev.stashplayer.core.ui.components.LibraryMenuDivider
import gomeng.dev.stashplayer.core.ui.components.LibraryMenuRow
import gomeng.dev.stashplayer.core.ui.components.LibraryMenuSheet
import gomeng.dev.stashplayer.core.ui.i18n.stashQuantityString
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlaybackMenu(
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    tools: PlayerTools,
    onOpenAspectOptions: () -> Unit,
    onDismiss: () -> Unit,
) {
    var guide by remember { mutableStateOf(false) }
    val guideTitle = stashString(R.string.playback_shorts_guide)
    LibraryMenuSheet(
        title = if (guide) guideTitle else stashString(R.string.playback_more),
        onDismiss = onDismiss,
        onBack = if (guide) ({ guide = false }) else null,
    ) {
        if (guide) {
            PlayerGestureGuide(state, canMinimize = tools.minimize != null)
            return@LibraryMenuSheet
        }

        val colors = MiuixTheme.colorScheme
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerPlaylistThumbnail(state.thumbnailUrl, state.serverProfile, state.title)
            Column {
                Text(state.title, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                val progress = stashString(
                    R.string.playback_progress, formatPlayerPosition(state.positionMs), formatPlayerPosition(state.durationMs),
                )
                Text(
                    listOfNotNull(progress, state.resolution).joinToString(" · "),
                    fontSize = 13.sp, color = colors.onSurfaceSecondary,
                )
            }
        }

        fun open(action: () -> Unit) {
            onDismiss()
            action()
        }
        LibraryActionGroup {
            val count = state.playlistItems.size
            LibraryMenuRow(
                Icons.AutoMirrored.Outlined.PlaylistPlay, stashString(R.string.player_v5_playlist),
                detail = stashQuantityString(R.plurals.library_loaded_count, count, count),
                enabled = count > 0,
            ) { open(callbacks.onOpenPlaylistDrawer) }
            LibraryMenuDivider()
            Box(Modifier.padding(horizontal = 16.dp)) {
                PlayerShuffleToggle(state.shuffleEnabled, state.canShuffleQueue, callbacks.onSelectShuffleEnabled)
            }
        }
        LibraryActionGroup {
            state.quickActions.forEachIndexed { index, item ->
                if (index > 0) LibraryMenuDivider()
                val (icon, action) = when (item.action) {
                    PlayerOverlayQuickAction.Queue -> Icons.AutoMirrored.Outlined.PlaylistAdd to callbacks.onAddCurrentSceneToQueue
                    PlayerOverlayQuickAction.Favorite -> Icons.Outlined.FavoriteBorder to callbacks.onToggleFavorite
                    PlayerOverlayQuickAction.WatchLater -> Icons.Outlined.BookmarkBorder to callbacks.onToggleWatchLater
                }
                LibraryAction(
                    item.contentDescription, { open(action) }, icon = icon,
                    checked = item.active, enabled = item.enabled, minHeight = 50.dp,
                ) {
                    Icon(
                        if (item.active) Icons.Outlined.Check else Icons.Outlined.Add, null, Modifier.size(20.dp),
                        tint = if (item.active) colors.primary else colors.onSurface,
                    )
                }
            }
        }
        LibraryActionGroup {
            tools.minimize?.let {
                LibraryMenuRow(Icons.Outlined.PictureInPictureAlt, stashString(R.string.player_v5_mini_label)) { open(it) }
                LibraryMenuDivider()
            }
            val resetZoom = tools.zoom >= 4f
            LibraryMenuRow(
                if (resetZoom) Icons.Outlined.ZoomOut else Icons.Outlined.ZoomIn,
                stashString(if (resetZoom) R.string.player_v5_reset_zoom else R.string.player_v5_zoom),
                detail = String.format(Locale.ROOT, "%.1f×", tools.zoom),
            ) { open { tools.changeZoom(if (resetZoom) 0f else .5f) } }
            LibraryMenuDivider()
            LibraryMenuRow(Icons.Outlined.Subtitles, stashString(R.string.settings_search_subtitles), state.subtitleLabel) {
                open(callbacks.onOpenSubtitles)
            }
            LibraryMenuDivider()
            LibraryMenuRow(Icons.Outlined.Settings, stashString(R.string.playback_player_settings)) { open(callbacks.onOpenPlayerPreferences) }
            LibraryMenuDivider()
            LibraryMenuRow(Icons.Outlined.Tune, stashString(R.string.playback_manage)) { open(tools.onManage) }
            LibraryMenuDivider()
            LibraryMenuRow(Icons.Outlined.TouchApp, guideTitle) { guide = true }
        }
        LibraryActionGroup {
            LibraryMenuRow(Icons.Outlined.AspectRatio, stashString(R.string.playback_ratio)) { open(onOpenAspectOptions) }
            LibraryMenuDivider()
            LibraryMenuRow(Icons.Outlined.VideoFile, stashString(R.string.playback_device_open)) { open(callbacks.onOpenDeviceMovie) }
            if (state.canEnterPictureInPicture) {
                LibraryMenuDivider()
                LibraryMenuRow(Icons.Outlined.PictureInPictureAlt, stashString(R.string.player_pip_button_content_description)) {
                    open(callbacks.onEnterPictureInPicture)
                }
            }
        }
    }
}

@Composable
private fun PlayerGestureGuide(state: PlayerOverlayState, canMinimize: Boolean) {
    @Composable
    fun instruction(gesture: Int, result: String) {
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
                .heightIn(min = 50.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stashString(gesture), Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(result, Modifier.weight(1.15f), fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary)
        }
    }
    LibraryActionGroup {
        instruction(R.string.playback_shorts_tap, stashString(R.string.player_v5_guide_controls))
        instruction(R.string.player_v5_guide_left, stashString(R.string.playback_back_ten))
        instruction(R.string.player_v5_guide_center, stashString(R.string.playback_shorts_toggle))
        instruction(R.string.player_v5_guide_right, stashString(R.string.playback_forward_ten))
        val multiplier = state.holdSpeed.playbackSpeed
        instruction(
            R.string.playback_shorts_hold,
            if (multiplier == null) stashString(R.string.settings_fast_playback_hold_speed_off_label)
            else stashString(R.string.player_v5_guide_hold, formatPlayerPlaybackSpeed(multiplier)),
        )
    }
    LibraryActionGroup {
        instruction(R.string.player_v5_guide_horizontal, stashString(R.string.player_v5_guide_preview))
        instruction(R.string.player_v5_guide_precision, stashString(R.string.player_v5_guide_precision_detail))
        instruction(R.string.player_v5_guide_large_seek, stashString(R.string.player_v5_guide_undo))
        instruction(R.string.player_v5_guide_pinch, stashString(R.string.player_v5_guide_pan))
        instruction(R.string.player_v5_guide_reset, stashString(R.string.player_v5_reset_zoom))
    }
    LibraryActionGroup {
        instruction(R.string.player_v5_guide_vertical, stashString(R.string.player_v5_guide_fullscreen))
        instruction(
            R.string.player_v5_guide_edges,
            stashString(
                if (state.sideLayout == PlayerSideGestureLayout.Reversed) R.string.settings_player_side_gesture_layout_reversed_label
                else R.string.settings_player_side_gesture_layout_default_label,
            ),
        )
        if (canMinimize) instruction(R.string.player_v5_mini_label, stashString(R.string.player_v5_guide_mini))
        instruction(R.string.playback_rotation, stashString(R.string.player_v5_guide_rotate))
    }
}
