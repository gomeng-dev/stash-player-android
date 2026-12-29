package gomeng.dev.stashplayer.core.ui.components

import android.database.sqlite.SQLiteException
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryFavoriteToggleDecision
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryQueueAddDecision
import gomeng.dev.stashplayer.core.discovery.buildStashDiscoveryWatchLaterToggleDecision
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChip
import gomeng.dev.stashplayer.core.ui.designsystem.StashTagChipModel
import gomeng.dev.stashplayer.core.ui.designsystem.buildStashTagChipOverflowState
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.io.IOException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class LibrarySceneActions(
    val favoriteIds: Set<String>,
    val laterIds: Set<String>,
    val queueIds: Set<String>,
    val onToggleFavorite: (SceneCardModel) -> Unit,
    val onToggleWatchLater: (SceneCardModel) -> Unit,
    val onToggleQueue: (SceneCardModel) -> Unit,
    val onPlayNext: (SceneCardModel) -> Unit,
    val onManage: ((String) -> Unit)? = null,
)

@Composable
internal fun librarySceneActions(
    favoriteIds: Set<String>,
    laterIds: Set<String>,
    queueIds: Set<String>,
    snackbar: SnackbarHostState,
    onPlayNext: (SceneCardModel) -> Unit,
    onManage: ((String) -> Unit)? = null,
): LibrarySceneActions {
    val local = LocalStashSession.current.library
    val scope = rememberCoroutineScope()
    val queueEdits = remember(local) { Mutex() }

    fun change(write: suspend () -> Unit) {
        scope.launch {
            try {
                write()
            } catch (_: SQLiteException) {
                snackbar.showSnackbar(stashString(R.string.renewal_library_queue_change_failed))
            } catch (_: IOException) {
                snackbar.showSnackbar(stashString(R.string.renewal_library_queue_change_failed))
            }
        }
    }
    return LibrarySceneActions(
        favoriteIds, laterIds, queueIds,
        onToggleFavorite = { scene ->
            val decision = buildStashDiscoveryFavoriteToggleDecision(scene.id, favoriteIds)
            change {
                local.setFavorite(scene, decision.shouldEnable)
                decision.feedbackText?.let { snackbar.showSnackbar(it) }
            }
        },
        onToggleWatchLater = { scene ->
            val decision = buildStashDiscoveryWatchLaterToggleDecision(scene.id, laterIds)
            change {
                local.setWatchLater(scene, decision.shouldEnable)
                val message = if (decision.shouldEnable) R.string.auto_kr_0486 else R.string.auto_kr_0487
                snackbar.showSnackbar(decision.feedbackText ?: stashString(message))
            }
        },
        onToggleQueue = { scene ->
            val decision = buildStashDiscoveryQueueAddDecision(scene.id, queueIds)
            change {
                if (decision.shouldAdd) {
                    val addedAt = queueEdits.withLock { local.addToQueueIfMissing(scene) } ?: return@change
                    snackbar.newestSnackbarData()?.dismiss()
                    val result = snackbar.showSnackbar(
                        decision.feedbackText, actionLabel = stashString(R.string.v5_undo), withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        // Reordering or re-adding this id invalidates the original insertion.
                        local.undoQueueAddition(scene.id, addedAt)
                    }
                } else {
                    queueEdits.withLock { local.removeFromQueue(scene.id) }
                    snackbar.showSnackbar(stashString(R.string.scene_card_queue_removed_feedback))
                }
            }
        },
        onPlayNext = onPlayNext,
        onManage = onManage,
    )
}


@Composable
internal fun LibrarySceneCard(
    scene: SceneCardModel,
    thumbnailModel: Any?,
    actions: LibrarySceneActions,
    modifier: Modifier = Modifier,
    explore: Boolean = false,
    listView: Boolean = false,
    compact: Boolean = false,
    shelf: Boolean = false,
    columns: Int = if (compact) 3 else 2,
    first: Boolean = true,
    last: Boolean = true,
    isSelected: Boolean = false,
    selecting: Boolean = false,
    onSelect: (() -> Unit)? = null,
    onRestart: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val colors = MiuixTheme.colorScheme
    val wide = currentWindowSizeDp().width > 540.dp
    val dense = !listView && !shelf && columns >= 3
    val overlaySaves = !dense && !listView
    val shape = RoundedCornerShape(when {
        listView -> 12.dp
        columns == 4 -> 11.dp
        dense -> 13.dp
        else -> 14.dp
    })
    val groupShape = RoundedCornerShape(
        topStart = if (first) 20.dp else 0.dp, topEnd = if (first) 20.dp else 0.dp,
        bottomStart = if (last) 20.dp else 0.dp, bottomEnd = if (last) 20.dp else 0.dp,
    )
    val card = modifier.fillMaxWidth()
        .then(if (listView) Modifier.clip(groupShape).background(colors.surface) else Modifier)
        .combinedClickable(
            role = Role.Button, onClick = onClick,
            onClickLabel = stashString(if (selecting) R.string.library_select else R.string.auto_kr_0039),
            onLongClickLabel = onSelect?.let { stashString(R.string.renewal_library_select_many) },
            onLongClick = onSelect?.let {
                {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (selecting) onClick() else it()
                }
            },
        )
        .semantics { if (selecting) selected = isSelected }

    @Composable
    fun Artwork(modifier: Modifier) {
        Box(
            modifier.clip(shape).background(colors.surfaceContainerHigh)
                .then(if (isSelected) Modifier.border(3.dp, colors.primary, shape) else Modifier),
        ) {
            AsyncImage(thumbnailModel, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            if (selecting) {
                if (isSelected) Box(Modifier.matchParentSize().background(colors.primary.copy(alpha = .14f)))
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp).size(23.dp)
                        .background(if (isSelected) colors.primary else Color.Black.copy(alpha = .5f), CircleShape)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), Color.White)
                }
            } else {
                if (!explore) {
                    SceneBadges(
                        scene.id, actions, if (dense && !wide) 5 - columns else 3,
                        modifier = Modifier.align(Alignment.TopStart).padding(if (dense || listView) 5.dp else 8.dp),
                    )
                } else if (overlaySaves) {
                    SceneQuickSaves(scene, actions, Modifier.align(Alignment.TopEnd), overlay = true)
                }
                if (dense) LibrarySceneMenu(
                    scene, actions, Modifier.align(Alignment.TopEnd), onSelect = onSelect, overlay = true,
                    thumbnailModel = thumbnailModel, onOpen = onClick, onRestart = onRestart,
                )
            }
            if (scene.durationText.isNotBlank()) {
                Text(
                    scene.durationText, Modifier.align(Alignment.BottomEnd).padding(5.dp)
                        .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    color = Color.White, fontWeight = FontWeight.Medium,
                    fontSize = if (dense) 10.5.sp else 11.5.sp,
                    letterSpacing = if (columns == 4) (-.25).sp else 0.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            SceneProgress(scene.progress, Modifier.align(Alignment.BottomCenter))
        }
    }

    @Composable
    fun Details(modifier: Modifier) {
        val subtitle = listOfNotNull(
            scene.studio.takeIf(String::isNotBlank),
            scene.metadataBadges.firstOrNull { it.id == "resolution" }?.label,
        ).joinToString(" · ").ifBlank {
            if (explore) "" else scene.tagChips.take(2).joinToString(" · ") { it.label }
        }
        val details = scene.metadataBadges.filter { it.id in setOf("date", "format", "rating") }
            .joinToString(" · ") { if (it.id == "rating") "★ ${it.label}" else it.label }
        Column(modifier) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).padding(top = when { listView -> 0.dp; dense -> 7.dp; else -> 10.dp }),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        scene.title, color = colors.onSurface,
                        fontSize = when { columns == 4 && !wide -> 12.5.sp; dense -> 13.5.sp; else -> 15.5.sp },
                        fontWeight = FontWeight.SemiBold, letterSpacing = (-.3).sp,
                        maxLines = if (explore || listView || dense) 2 else 1, overflow = TextOverflow.Ellipsis,
                    )
                    if ((!dense || wide) && subtitle.isNotEmpty()) {
                        Text(
                            subtitle, color = colors.onSurfaceVariantSummary, fontSize = if (listView) 12.sp else 12.5.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (listView && details.isNotEmpty()) {
                        Text(details, color = colors.onSurfaceVariantSummary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (!dense && !selecting) {
                    LibrarySceneMenu(
                        scene, actions, Modifier.width(34.dp).height(48.dp), onSelect = onSelect, thumbnailModel = thumbnailModel,
                        onOpen = onClick, onRestart = onRestart,
                    )
                }
            }
            if (explore && scene.tagChips.isNotEmpty()) {
                val tags = buildStashTagChipOverflowState(scene.tagChips.map { it.label }, maxVisible = 3)
                FlowRow(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    tags.visibleTags.forEach { StashTagChip(it) }
                    if (tags.hasOverflow) StashTagChip(StashTagChipModel(tags.overflowLabel))
                }
            }
            if (explore && !selecting && !overlaySaves) {
                SceneQuickSaves(scene, actions, Modifier, overlay = false)
            }
        }
    }

    if (listView) {
        Column(card) {
            if (!first) Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(Modifier.fillMaxWidth(.32f).aspectRatio(1.55f))
                Details(Modifier.weight(1f).padding(start = 12.dp))
            }
        }
    } else {
        val ratio = when {
            shelf -> 16f / 9f
            columns == 4 -> 1f
            dense -> 1.22f
            wide -> 1.8f
            else -> 1.52f
        }
        Column(card) {
            Artwork(Modifier.fillMaxWidth().aspectRatio(ratio))
            Details(Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun SceneProgress(fraction: Float, modifier: Modifier = Modifier) {
    if (!fraction.isFinite() || fraction <= 0f) return
    Box(modifier.fillMaxWidth().height(3.dp).background(Color.Black.copy(alpha = .3f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceAtMost(1f)).fillMaxHeight().background(MiuixTheme.colorScheme.primary))
    }
}

@Composable
private fun SceneQuickSaves(
    scene: SceneCardModel,
    actions: LibrarySceneActions,
    modifier: Modifier,
    overlay: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    Row(modifier.widthIn(max = 144.dp).fillMaxWidth()) {
        @Composable
        fun Save(icon: ImageVector, copy: SceneCardOverlayActionCopy, toggle: (SceneCardModel) -> Unit) {
            IconButton(
                onClick = { toggle(scene) },
                modifier = Modifier.weight(1f).height(48.dp).semantics { selected = copy.selected },
            ) {
                val tint = when {
                    overlay -> Color.White
                    copy.selected -> colors.primary
                    else -> colors.onSurfaceVariantSummary
                }
                val background = when {
                    !overlay -> Color.Transparent
                    copy.selected -> colors.primary
                    else -> Color.Black.copy(alpha = .64f)
                }
                Box(Modifier.size(32.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, copy.contentDescription, Modifier.size(19.dp), tint)
                }
            }
        }
        val favorite = scene.id in actions.favoriteIds
        val later = scene.id in actions.laterIds
        val queued = scene.id in actions.queueIds
        Save(
            if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
            favoriteSceneCardActionCopy(favorite), actions.onToggleFavorite,
        )
        Save(
            if (later) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
            watchLaterSceneCardActionCopy(later), actions.onToggleWatchLater,
        )
        Save(Icons.AutoMirrored.Outlined.PlaylistPlay, queueSceneCardActionCopy(queued), actions.onToggleQueue)
    }
}

@Composable
private fun SceneBadges(id: String, actions: LibrarySceneActions, limit: Int, modifier: Modifier) {
    val icons = buildList {
        if (id in actions.favoriteIds) add(Icons.Filled.Favorite to favoriteBadgeLabel())
        if (id in actions.laterIds) add(Icons.Filled.Bookmark to watchLaterBadgeLabel())
        if (id in actions.queueIds) add(Icons.AutoMirrored.Outlined.PlaylistPlay to stashString(R.string.library_queue))
    }
    if (icons.isEmpty()) return
    Row(
        modifier.background(Color.Black.copy(alpha = .58f), RoundedCornerShape(7.dp)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icons.take(limit).forEach { (icon, label) -> Icon(icon, label, Modifier.size(13.dp), Color.White) }
    }
}

@Composable
internal fun LibrarySceneMenu(
    scene: SceneCardModel,
    actions: LibrarySceneActions,
    modifier: Modifier = Modifier,
    onSelect: (() -> Unit)? = null,
    overlay: Boolean = false,
    hero: Boolean = false,
    thumbnailModel: Any? = null,
    onOpen: (() -> Unit)? = null,
    onRestart: (() -> Unit)? = null,
) {
    var expanded by remember(scene.id) { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    IconButton(onClick = { expanded = true }, modifier = modifier.size(if (hero) 48.dp else 40.dp)) {
        val surface = when {
            hero -> Modifier.size(44.dp).background(Color.White.copy(alpha = .2f), CircleShape).padding(11.dp)
            overlay -> Modifier.size(22.dp, 25.dp).background(Color.Black.copy(alpha = .52f), CircleShape).padding(vertical = 2.dp)
            else -> Modifier.size(20.dp)
        }
        Icon(
            if (hero) Icons.Outlined.MoreHoriz else Icons.Outlined.MoreVert,
            contentDescription = stashString(R.string.library_more, scene.title),
            modifier = surface, tint = if (overlay) Color.White else colors.onSurfaceVariantSummary,
        )
    }
    if (!expanded) return
    LibraryMenuSheet(stashString(R.string.renewal_library_video_menu), { expanded = false }) {
        @Composable
        fun Action(icon: ImageVector, label: Int, active: Boolean = false, onClick: () -> Unit) {
            LibraryMenuRow(icon, stashString(label), checked = active.takeIf { it }) {
                expanded = false
                onClick()
            }
        }

        Column {
            LibraryActionGroup {
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (onOpen == null) Modifier else Modifier.clickable { expanded = false; onOpen() })
                        .padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (thumbnailModel != null) {
                        AsyncImage(
                            thumbnailModel, null, Modifier.size(90.dp, 60.dp).clip(RoundedCornerShape(11.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            scene.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        val detail = listOfNotNull(
                            scene.durationText.takeIf { it.isNotBlank() },
                            scene.metadataBadges.firstOrNull { it.id == "resolution" }?.label,
                            scene.metadataBadges.firstOrNull { it.id == "format" }?.label,
                        ).joinToString(" · ")
                        if (detail.isNotBlank()) Text(
                            detail, fontSize = 13.sp, color = colors.onSurfaceVariantSummary,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            LibraryActionGroup {
                val favorite = scene.id in actions.favoriteIds
                val later = scene.id in actions.laterIds
                val queued = scene.id in actions.queueIds
                Action(Icons.Outlined.SkipNext, R.string.library_next) { actions.onPlayNext(scene) }
                LibraryMenuDivider()
                Action(
                    if (favorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    if (favorite) R.string.renewal_library_remove_favorite else R.string.renewal_library_add_favorite, favorite,
                ) { actions.onToggleFavorite(scene) }
                LibraryMenuDivider()
                Action(
                    if (later) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    if (later) R.string.renewal_library_remove_later else R.string.renewal_library_add_later, later,
                ) { actions.onToggleWatchLater(scene) }
                LibraryMenuDivider()
                Action(
                    Icons.AutoMirrored.Outlined.PlaylistPlay,
                    if (queued) R.string.renewal_library_remove_queue else R.string.renewal_library_add_queue, queued,
                ) { actions.onToggleQueue(scene) }
            }
            if (onSelect != null || actions.onManage != null || onRestart != null) {
                LibraryActionGroup {
                    if (onSelect != null) Action(Icons.Outlined.CheckCircle, R.string.renewal_library_select_many, onClick = onSelect)
                    if (actions.onManage != null) {
                        if (onSelect != null) LibraryMenuDivider()
                        Action(Icons.Outlined.Edit, R.string.playback_manage) { actions.onManage(scene.id) }
                    }
                    if (onRestart != null) {
                        if (onSelect != null || actions.onManage != null) LibraryMenuDivider()
                        Action(Icons.Outlined.PlayArrow, R.string.auto_kr_0273, onClick = onRestart)
                    }
                }
            }
        }
    }
}
