package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Whatshot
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionVisualState
import gomeng.dev.stashplayer.core.player.SceneWatchPageContentState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun WatchHeading(
    state: SceneWatchPageContentState,
    onManage: () -> Unit,
    onDetails: () -> Unit,
    modifier: Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                state.title, Modifier.weight(1f), fontSize = 23.sp, fontWeight = FontWeight.Bold,
                lineHeight = 30.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onManage, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Tune, stashString(R.string.playback_manage), tint = colors.onSurfaceSecondary)
            }
            IconButton(onClick = onDetails, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Outlined.Info, stashString(R.string.playback_information), tint = colors.onSurfaceSecondary)
            }
        }
        val quality = state.metadataBadges.firstOrNull { it == "4K" || it.endsWith("p") && it.dropLast(1).toIntOrNull() != null }
        val other = state.metadataBadges.filterNot { it == quality }.sortedBy { it.startsWith("★") }
        if (state.metadataBadges.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                quality?.let {
                    Text(
                        it, Modifier.background(colors.primary.copy(alpha = .1f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    )
                }
                Text(other.joinToString("  ·  "), color = colors.onSurfaceSecondary, fontSize = 13.sp, maxLines = 1)
            }
        }
    }
}

@Composable
internal fun WatchSaveActions(
    items: List<PlayerExpandedStashActionRowItem>,
    onFavorite: () -> Unit,
    onLater: () -> Unit,
    onQueue: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        @Composable
        fun action(key: PlayerExpandedStashAction, label: Int, icon: ImageVector, filled: ImageVector, onClick: () -> Unit) {
            val item = items.firstOrNull { it.action == key } ?: return
            val active = item.visualState == PlayerExpandedStashActionVisualState.Active
            val tint = when {
                !active -> colors.onSurface
                key == PlayerExpandedStashAction.Favorite -> Color(0xFFE55372)
                else -> colors.primary
            }
            Row(
                Modifier.weight(if (key == PlayerExpandedStashAction.WatchLater) 1.18f else 1f)
                    .heightIn(min = 48.dp).clip(CircleShape)
                    .background(if (active) tint.copy(alpha = .12f) else colors.onSurface.copy(alpha = .055f))
                    .clickable(enabled = item.enabled, role = Role.Button, onClick = onClick)
                    .semantics { selected = active; contentDescription = item.contentDescription }
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            ) {
                Icon(if (active) filled else icon, null, Modifier.size(19.dp), tint)
                Text(
                    stashString(label), color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        action(PlayerExpandedStashAction.Favorite, R.string.player_v5_favorite, Icons.Outlined.FavoriteBorder, Icons.Outlined.Favorite, onFavorite)
        action(PlayerExpandedStashAction.WatchLater, R.string.player_v5_later, Icons.Outlined.BookmarkBorder, Icons.Outlined.Bookmark, onLater)
        action(PlayerExpandedStashAction.Queue, R.string.player_v5_queue, Icons.AutoMirrored.Outlined.PlaylistAdd, Icons.Outlined.Check, onQueue)
    }
}

@Composable
internal fun WatchReactions(
    tags: List<String>,
    items: List<PlayerExpandedStashActionRowItem>,
    onOpenTags: () -> Unit,
    onIncrement: () -> Unit,
    rating: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(22.dp))
            .padding(horizontal = 15.dp, vertical = 2.dp),
    ) {
        rating()
        Box(Modifier.fillMaxWidth().heightIn(min = 1.dp).background(colors.onSurface.copy(alpha = .075f)))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            items.firstOrNull { it.action == PlayerExpandedStashAction.StashTag }?.let {
                Row(
                    Modifier.heightIn(min = 50.dp).clickable(enabled = it.enabled, role = Role.Button, onClick = onOpenTags)
                        .semantics { contentDescription = it.contentDescription },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Outlined.LocalOffer, null, Modifier.size(18.dp), colors.primary)
                    Text(it.label, color = colors.primary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
            Text(
                tags.joinToString("  ") { "#" + it.removePrefix("#") },
                Modifier.weight(1f).padding(horizontal = 10.dp).horizontalScroll(rememberScrollState()),
                fontSize = 13.sp, color = colors.onSurfaceSecondary, maxLines = 1,
            )
            items.firstOrNull { it.action == PlayerExpandedStashAction.OCounter }?.let {
                Row(
                    Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp)
                        .clickable(enabled = it.enabled, role = Role.Button, onClick = onIncrement)
                        .semantics { contentDescription = it.contentDescription },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                ) {
                    Icon(Icons.Outlined.Whatshot, null, Modifier.size(18.dp), Color(0xFFDF844F))
                    Text(it.valueLabel.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun WatchNowPlaying(
    index: Int?,
    size: Int,
    nextTitle: String?,
    shuffled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, null, Modifier.size(23.dp), colors.primary)
        Text(stashString(R.string.player_v5_playlist), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text((index?.toString() ?: "–") + " / " + size, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (shuffled) Icon(Icons.Outlined.Shuffle, stashString(R.string.player_v5_shuffle), Modifier.size(16.dp), colors.primary)
        Text(
            nextTitle?.let { stashString(R.string.playback_next_title, it) }.orEmpty(),
            Modifier.weight(1f), color = colors.onSurfaceSecondary, fontSize = 13.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(19.dp), colors.onSurfaceSecondary)
    }
}
