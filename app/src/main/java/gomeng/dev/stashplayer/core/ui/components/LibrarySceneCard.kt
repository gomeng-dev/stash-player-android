package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryFavoriteToggleDecision
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryQueueAddDecision
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryWatchLaterToggleDecision
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.launch

internal class LibrarySceneActions(
    val favoriteIds: Set<String>,
    val laterIds: Set<String>,
    val queueIds: Set<String>,
    val onToggleFavorite: (SceneCardModel) -> Unit,
    val onToggleWatchLater: (SceneCardModel) -> Unit,
    val onToggleQueue: (SceneCardModel) -> Unit,
    val onPlayNext: (SceneCardModel) -> Unit,
)

@Composable
internal fun librarySceneActions(
    favoriteIds: Set<String>,
    laterIds: Set<String>,
    queueIds: Set<String>,
    snackbar: SnackbarHostState,
    onPlayNext: (SceneCardModel) -> Unit,
): LibrarySceneActions {
    val local = LocalStashSession.current.library
    val scope = rememberCoroutineScope()
    return LibrarySceneActions(
        favoriteIds, laterIds, queueIds,
        onToggleFavorite = { scene ->
            val decision = buildStashDiscoveryFavoriteToggleDecision(scene.id, favoriteIds)
            scope.launch {
                local.setFavorite(scene, decision.shouldEnable)
                decision.feedbackText?.let { snackbar.showSnackbar(it) }
            }
        },
        onToggleWatchLater = { scene ->
            val decision = buildStashDiscoveryWatchLaterToggleDecision(scene.id, laterIds)
            scope.launch {
                local.setWatchLater(scene, decision.shouldEnable)
                val message = if (decision.shouldEnable) R.string.auto_kr_0486 else R.string.auto_kr_0487
                snackbar.showSnackbar(decision.feedbackText ?: stashString(message))
            }
        },
        onToggleQueue = { scene ->
            val decision = buildStashDiscoveryQueueAddDecision(scene.id, queueIds)
            scope.launch {
                if (decision.shouldAdd) {
                    local.addToQueue(scene)
                    snackbar.showSnackbar(decision.feedbackText)
                } else {
                    local.removeFromQueue(scene.id)
                    snackbar.showSnackbar(stashString(R.string.scene_card_queue_removed_feedback))
                }
            }
        },
        onPlayNext = onPlayNext,
    )
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
internal fun LibrarySceneCard(
    scene: SceneCardModel,
    thumbnailModel: Any?,
    actions: LibrarySceneActions,
    modifier: Modifier = Modifier,
    listView: Boolean = false,
    compact: Boolean = false,
    isSelected: Boolean = false,
    selecting: Boolean = false,
    onSelect: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(if (compact) 12.dp else 18.dp)
    val card = modifier.fillMaxWidth().clip(shape)
        .background(if (isSelected) colors.primaryContainer else if (compact) Color.Transparent else colors.surface)
        .combinedClickable(
            onClick = onClick,
            onLongClickLabel = onSelect?.let { stashString(R.string.library_select) },
            onLongClick = onSelect?.let {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    it()
                }
            },
        )
        .semantics { if (selecting) selected = isSelected }

    @Composable
    fun Artwork(modifier: Modifier) {
        Box(modifier.clip(shape).background(colors.surfaceContainerHighest)) {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            if (selecting) {
                Icon(
                    if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .background(if (isSelected) colors.primary else Color.Black.copy(alpha = .54f), CircleShape),
                    tint = if (isSelected) colors.onPrimary else Color.White,
                )
            } else if (compact) {
                LibrarySceneMenu(scene, actions, onSelect, Modifier.align(Alignment.TopEnd), overlay = true)
            }
            if (scene.durationText.isNotBlank()) {
                Text(
                    scene.durationText,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                        .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
            }
            if (scene.progress > 0f) {
                LinearProgressIndicator(
                    progress = { scene.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                    trackColor = Color.Black.copy(alpha = .3f),
                )
            }
        }
    }

    @Composable
    fun Details(modifier: Modifier) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f).padding(
                    start = if (compact) 3.dp else 10.dp,
                    end = if (compact) 3.dp else 0.dp,
                    top = if (compact) 5.dp else 8.dp,
                    bottom = if (compact) 4.dp else 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    scene.title,
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                    minLines = if (listView || compact) 1 else 2,
                    maxLines = if (compact) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    val detail = scene.studio.ifEmpty { scene.tagChips.take(2).joinToString(" · ") { it.label } }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (scene.id in actions.favoriteIds) {
                            Icon(Icons.Filled.Favorite, favoriteBadgeLabel(), Modifier.size(14.dp), tint = colors.error)
                        }
                        if (scene.id in actions.laterIds) {
                            Icon(Icons.Outlined.Bookmarks, watchLaterBadgeLabel(), Modifier.size(14.dp), tint = colors.primary)
                        }
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (!compact && !selecting) LibrarySceneMenu(scene, actions, onSelect)
        }
    }
    if (listView) {
        Row(card, verticalAlignment = Alignment.CenterVertically) {
            Artwork(Modifier.fillMaxWidth(.39f).aspectRatio(1.55f))
            Details(Modifier.weight(1f))
        }
    } else {
        Column(card) {
            Artwork(Modifier.fillMaxWidth().aspectRatio(if (compact) 1.22f else 1.52f))
            Details(Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun LibrarySceneMenu(
    scene: SceneCardModel,
    actions: LibrarySceneActions,
    onSelect: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    overlay: Boolean = false,
) {
    var expanded by remember(scene.id) { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = stashString(R.string.library_more, scene.title),
                modifier = if (overlay) Modifier.size(30.dp).background(Color.Black.copy(alpha = .56f), CircleShape)
                    .padding(4.dp) else Modifier,
                tint = if (overlay) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Column(Modifier.widthIn(max = 260.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(scene.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                val details = listOf(
                    scene.subtitle,
                    scene.metadataBadges.joinToString(" · ") { it.label },
                    scene.tagChips.joinToString(" · ") { it.label },
                ).filter(String::isNotBlank).joinToString(" · ")
                if (details.isNotEmpty()) {
                    Text(
                        details,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            @Composable
            fun Action(icon: ImageVector, label: String, onClick: () -> Unit) {
                DropdownMenuItem(
                    text = { Text(label) },
                    leadingIcon = { Icon(icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onClick()
                    },
                )
            }
            Action(Icons.Outlined.SkipNext, stashString(R.string.library_next)) { actions.onPlayNext(scene) }
            Action(
                Icons.AutoMirrored.Outlined.PlaylistPlay,
                queueSceneCardActionCopy(scene.id in actions.queueIds).contentDescription,
            ) { actions.onToggleQueue(scene) }
            Action(
                Icons.Outlined.FavoriteBorder,
                favoriteSceneCardActionCopy(scene.id in actions.favoriteIds).contentDescription,
            ) { actions.onToggleFavorite(scene) }
            Action(
                Icons.Outlined.Bookmarks,
                watchLaterSceneCardActionCopy(scene.id in actions.laterIds).contentDescription,
            ) { actions.onToggleWatchLater(scene) }
            if (onSelect != null) Action(Icons.Outlined.CheckCircle, stashString(R.string.library_select), onSelect)
        }
    }
}
