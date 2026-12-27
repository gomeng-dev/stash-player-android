package gomeng.dev.stashplayer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.LibraryAction
import gomeng.dev.stashplayer.core.ui.components.LibraryActionSheet
import gomeng.dev.stashplayer.core.ui.components.LibraryChip
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun HomeConnection(
    profile: StashServerProfile,
    refreshing: Boolean,
    failed: Boolean,
    modifier: Modifier,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val muted = colors.onSurfaceVariantSummary
    val name = profile.name.ifBlank { stashString(R.string.auto_kr_0439) }
    val status = stashString(when {
        refreshing -> R.string.renewal_library_connecting
        failed -> R.string.renewal_library_offline
        else -> R.string.auto_kr_0438
    })
    var details by remember(profile) { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(role = Role.Button) { details = true }.padding(start = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val dot = when {
                refreshing -> muted
                failed -> colors.error
                else -> Color(0xFF29B872)
            }
            Box(Modifier.size(7.dp).background(dot, CircleShape))
            Text(
                "$name · $status", fontSize = 13.sp, color = muted, fontWeight = FontWeight.Medium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (refreshing) {
            Box(Modifier.size(36.dp, 48.dp).semantics { contentDescription = status }, contentAlignment = Alignment.Center) {
                InfiniteProgressIndicator(color = muted, size = 18.dp)
            }
        } else LibraryIconButton(
            ImageVector.vectorResource(R.drawable.renewal_library_refresh), stashString(R.string.renewal_library_refresh),
            onRefresh, Modifier.size(36.dp, 48.dp), tint = muted, size = 18.dp,
        )
    }
    if (details) {
        LibraryActionSheet(name, { details = false }) {
            val host = profile.normalizedBaseUrl().toUri().host
            Text(
                listOfNotNull(host, status).joinToString(" · "), modifier = Modifier.padding(16.dp),
                color = muted, fontSize = 14.sp,
            )
            LibraryAction(stashString(R.string.navigation_settings_label), { details = false; onSettings() }, icon = Icons.Outlined.Settings)
        }
    }
}

@Composable
internal fun HomeStatus(
    modifier: Modifier,
    onSettings: () -> Unit,
    onRetry: (() -> Unit)? = null,
    onExplore: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val (icon, title) = when {
        onRetry != null -> Icons.Outlined.CloudOff to R.string.renewal_library_disconnected
        onExplore != null -> Icons.Outlined.Movie to R.string.renewal_library_empty
        else -> Icons.Outlined.Storage to R.string.auto_kr_0415
    }
    Column(
        modifier.fillMaxWidth().padding(vertical = 12.dp).background(colors.surface, RoundedCornerShape(20.dp))
            .padding(horizontal = 15.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        Icon(icon, null, Modifier.size(34.dp), tint = colors.onSurfaceVariantSummary)
        Text(stashString(title), color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (onRetry != null) LibraryPill(stashString(R.string.auto_kr_0031), onRetry, primary = true)
            LibraryPill(
                stashString(if (onExplore == null) R.string.navigation_settings_label else R.string.renewal_library_explore),
                onExplore ?: onSettings, primary = onRetry == null,
            )
        }
    }
}

@Composable
internal fun HomeShortcuts(
    gutter: Dp,
    queue: Int,
    later: Int,
    favorites: Int,
    onClick: (HomeHubAction) -> Unit,
) {
    val counts = mapOf(
        HomeQuickActionKey.OpenQueue to queue,
        HomeQuickActionKey.OpenWatchLater to later,
        HomeQuickActionKey.OpenFavorites to favorites,
    )
    val actions = buildHomeQuickActions(queue > 0, queue > 1).sortedBy { if (it.key in counts) 0 else 1 }
    LazyRow(
        Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = gutter),
    ) {
        items(actions, key = { it.key }) { action ->
            val icon = when (action.key) {
                HomeQuickActionKey.PlayQueue -> Icons.Outlined.PlayArrow
                HomeQuickActionKey.ShuffleQueue -> Icons.Outlined.Shuffle
                HomeQuickActionKey.OpenQueue -> Icons.AutoMirrored.Outlined.PlaylistPlay
                HomeQuickActionKey.OpenWatchLater -> ImageVector.vectorResource(R.drawable.renewal_library_bookmark)
                HomeQuickActionKey.OpenFavorites -> Icons.Outlined.FavoriteBorder
                HomeQuickActionKey.OpenExplore -> Icons.Outlined.Explore
                HomeQuickActionKey.OpenShorts -> Icons.Outlined.Movie
                HomeQuickActionKey.OpenSettings -> Icons.Outlined.Settings
            }
            val title = when (action.key) {
                HomeQuickActionKey.OpenQueue -> stashString(R.string.library_queue)
                HomeQuickActionKey.ShuffleQueue -> stashString(R.string.player_v5_shuffle)
                else -> action.label
            }
            LibraryChip(
                title, { onClick(action.action) }, icon = icon, count = counts[action.key],
                enabled = action.enabled, accent = action.key == HomeQuickActionKey.OpenQueue,
            )
        }
    }
}

@Composable
internal fun HomeShorts(
    scenes: List<SceneCardModel>,
    profile: StashServerProfile?,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val muted = colors.onSurfaceVariantSummary
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surface)
            .clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 15.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box {
            Row(horizontalArrangement = Arrangement.spacedBy((-9).dp)) {
                scenes.asReversed().forEach { scene ->
                    val shape = RoundedCornerShape(8.dp)
                    AsyncImage(
                        rememberStashThumbnailModel(scene.thumbnailUrl, profile), null,
                        Modifier.size(27.dp, 36.dp).clip(shape).border(1.dp, colors.surface, shape)
                            .background(colors.surfaceContainerHigh), contentScale = ContentScale.Crop,
                    )
                }
            }
            Icon(
                Icons.Filled.PlayArrow, null, Modifier.align(Alignment.CenterEnd).padding(end = 6.dp).size(14.dp),
                tint = Color.White,
            )
        }
        Text(stashString(R.string.navigation_shorts_label), color = colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            scenes.first().title, Modifier.weight(1f), color = muted, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
        )
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = muted)
    }
}
