package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickAction
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickActionState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.util.Locale

internal class PlayerTools(
    val fullscreen: Boolean,
    val minimize: (() -> Unit)?,
    val zoom: Float,
    val changeZoom: (Float) -> Unit,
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
    if (!tools.fullscreen && tools.zoom <= 1f) return
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().pointerInput(Unit) {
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
        },
        contentAlignment = if (tools.fullscreen) Alignment.CenterEnd else Alignment.Center,
    ) {
        val wide = maxWidth >= 640.dp
        val enoughSpace = maxWidth >= 335.dp
        val expanded = tools.zoom > 1f
        Row(
            horizontalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tools.fullscreen && (!expanded || enoughSpace)) {
                val active = actions.filter { it.active }.map { it.action }
                val favorite = PlayerOverlayQuickAction.Favorite in active
                val later = PlayerOverlayQuickAction.WatchLater in active
                val queued = PlayerOverlayQuickAction.Queue in active
                val labels = wide && !expanded
                QuickAction(
                    if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    R.string.player_v5_favorite, labels, favorite, onFavorite,
                )
                QuickAction(
                    if (later) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    R.string.player_v5_later, labels, later, onLater,
                )
                QuickAction(
                    if (queued) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.PlaylistAdd,
                    R.string.player_v5_queue, labels, queued, onQueue,
                )
            }
            if (expanded) {
                QuickAction(Icons.Outlined.ZoomOut, R.string.player_v5_shrink) { tools.changeZoom(-0.5f) }
                val reset = stashString(R.string.player_v5_reset_zoom)
                Text(
                    text = String.format(Locale.ROOT, "%.1f×", tools.zoom),
                    modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = .62f))
                        .clickable(role = Role.Button, onClickLabel = reset) { tools.changeZoom(0f) }
                        .padding(10.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            QuickAction(Icons.Outlined.ZoomIn, R.string.player_v5_zoom) { tools.changeZoom(0.5f) }
            if (tools.fullscreen && tools.minimize != null && !expanded) {
                QuickAction(Icons.Outlined.PictureInPictureAlt, R.string.player_v5_minimize, wide, false, tools.minimize)
            }
        }
    }
}

@Composable
private fun QuickAction(
    icon: ImageVector,
    label: Int,
    showLabel: Boolean = false,
    active: Boolean = false,
    action: () -> Unit,
) {
    val text = stashString(label)
    val tint = when {
        !active -> Color.White
        label == R.string.player_v5_favorite -> Color(0xFFFF778A)
        else -> Color(0xFF87B6FF)
    }
    Row(
        modifier = Modifier.height(44.dp).widthIn(min = 44.dp).clip(CircleShape)
            .background(Color.Black.copy(alpha = .62f))
            .clickable(role = Role.Button, onClick = action)
            .semantics {
                contentDescription = text
                selected = active
            }.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(21.dp), tint = tint)
        if (showLabel) Text(text, style = MaterialTheme.typography.labelMedium, color = tint, maxLines = 1)
    }
}
