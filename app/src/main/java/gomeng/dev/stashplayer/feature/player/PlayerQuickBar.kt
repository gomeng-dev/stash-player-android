package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickAction
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickActionState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text

internal class PlayerTools(
    val fullscreen: Boolean,
    val minimize: (() -> Unit)?,
    val zoom: Float,
    val changeZoom: (Float) -> Unit,
    val onManage: () -> Unit,
    val onPress: (Boolean) -> Unit,
)

@Composable
internal fun PlayerQuickBar(
    tools: PlayerTools,
    actions: List<PlayerOverlayQuickActionState>,
    onFavorite: () -> Unit,
    onLater: () -> Unit,
    onQueue: () -> Unit,
) {
    if (!tools.fullscreen) return
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().holdPlayerControls(tools),
    ) {
        val wide = constraints.hasBoundedWidth && maxWidth >= 608.dp
        val active = actions.filter { it.active }.map { it.action }
        val favorite = PlayerOverlayQuickAction.Favorite in active
        val later = PlayerOverlayQuickAction.WatchLater in active
        val queued = PlayerOverlayQuickAction.Queue in active
        Row(
            Modifier.align(if (wide) Alignment.CenterEnd else Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(if (maxWidth < 315.dp) 3.dp else 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickAction(
                if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                R.string.player_v5_favorite, wide, favorite, action = onFavorite,
            )
            QuickAction(
                if (later) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                R.string.player_v5_later, wide, later, action = onLater,
            )
            QuickAction(
                if (queued) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.PlaylistAdd,
                R.string.player_v5_queue, wide, queued, action = onQueue,
            )
            Box(Modifier.width(1.dp).height(20.dp).background(Color.White.copy(alpha = .25f)))
            QuickAction(Icons.Outlined.ZoomIn, R.string.player_v5_zoom, enabled = tools.zoom < 4f) { tools.changeZoom(.5f) }
            tools.minimize?.let { QuickAction(Icons.Outlined.PictureInPictureAlt, R.string.playback_mini, wide, false, action = it) }
        }
    }
}

private fun Modifier.holdPlayerControls(tools: PlayerTools) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        tools.onPress(true)
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
            } while (event.changes.any { it.pressed })
        } finally {
            tools.onPress(false)
        }
    }
}

@Composable
internal fun PlayerZoomToolbar(tools: PlayerTools, modifier: Modifier) {
    Row(
        modifier.holdPlayerControls(tools).clip(CircleShape)
            .background(Color(0xDC12151D)).border(1.dp, Color.White.copy(alpha = .18f), CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickAction(Icons.Outlined.Remove, R.string.player_v5_shrink) { tools.changeZoom(-.5f) }
        Row(
            Modifier.height(48.dp).clickable(role = Role.Button, onClickLabel = stashString(R.string.player_v5_reset_zoom)) {
                tools.changeZoom(0f)
            }.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(String.format(Locale.ROOT, "%.1f×", tools.zoom), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Icon(Icons.Outlined.RestartAlt, null, Modifier.size(16.dp), Color.White)
        }
        QuickAction(Icons.Outlined.Add, R.string.player_v5_zoom, enabled = tools.zoom < 4f) { tools.changeZoom(.5f) }
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: Int,
    showLabel: Boolean = false,
    active: Boolean = false,
    enabled: Boolean = true,
    action: () -> Unit,
) {
    val text = stashString(label)
    val tint = when {
        !enabled -> Color.White.copy(alpha = .4f)
        !active -> Color.White
        label == R.string.player_v5_favorite -> Color(0xFFFF778A)
        else -> Color(0xFF87B6FF)
    }
    Row(
        modifier = Modifier.height(48.dp).widthIn(min = 48.dp).clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = action)
            .padding(vertical = 4.dp)
            .background(
                when {
                    !active -> Color(0xB812151D)
                    label == R.string.player_v5_favorite -> Color(0xB545192D)
                    else -> Color(0x77657FFF)
                },
                CircleShape,
            )
            .border(1.dp, Color.White.copy(alpha = .18f), CircleShape)
            .semantics {
                contentDescription = if (label == R.string.playback_mini) stashString(R.string.player_v5_mini_label) else text
                selected = active
            }.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = tint)
        if (showLabel) Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tint, maxLines = 1)
    }
}
