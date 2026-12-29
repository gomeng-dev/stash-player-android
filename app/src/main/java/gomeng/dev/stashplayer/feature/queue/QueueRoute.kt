package gomeng.dev.stashplayer.feature.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.design.StashIcons
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.local.SAVED_PLAYBACK_QUEUE_LIMIT
import gomeng.dev.stashplayer.core.local.SavedPlaybackQueue
import gomeng.dev.stashplayer.core.local.SavedQueueSnapshot
import gomeng.dev.stashplayer.core.local.resumeItem
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.buildPlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.components.LibraryChip
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.PlaylistSaveSheet
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.feature.library.LibraryHeader
import gomeng.dev.stashplayer.feature.library.LibraryHeading
import gomeng.dev.stashplayer.feature.library.libraryGutter
import gomeng.dev.stashplayer.feature.library.withLibraryUpdates
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private class SavedQueueLoad(val entries: List<SavedPlaybackQueue>?)

@Composable
fun QueueRoute(
    isFoldLikeLayout: Boolean,
    currentSceneId: String?,
    savedProfile: StashServerProfile?,
    onResumeSavedQueue: (SavedPlaybackQueue) -> Unit,
    onOpenScene: (String, List<SceneCardModel>, Boolean) -> Unit,
    onOpenBrowse: () -> Unit,
    onOpenExplore: () -> Unit,
    initialSection: String? = null,
    onSectionHandled: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenSearch: () -> Unit = onOpenExplore,
    deletedSceneIds: Set<String> = emptySet(),
) {
    val repository = LocalStashSession.current.library
    val server = LocalStashSession.current.active
    val queue by repository.queueScenes.collectAsStateWithLifecycle(initialValue = null)
    val later by repository.watchLaterScenes.collectAsStateWithLifecycle(initialValue = null)
    val favorites by repository.favoriteScenes.collectAsStateWithLifecycle(initialValue = null)
    val history by repository.playbackHistoryScenes.collectAsStateWithLifecycle(initialValue = null)
    val completed by repository.completedSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val edits = LocalEditedScenes.current
    val queueScenes = remember(queue, edits, deletedSceneIds) { queue.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val laterScenes = remember(later, edits, deletedSceneIds) { later.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val favoriteScenes = remember(favorites, edits, deletedSceneIds) { favorites.orEmpty().withLibraryUpdates(edits, deletedSceneIds) }
    val historyScenes = remember(history, edits, deletedSceneIds) {
        history.orEmpty().withLibraryUpdates(edits, deletedSceneIds).distinctBy { it.id }
    }
    val queueIds = remember(queueScenes) { queueScenes.mapTo(mutableSetOf()) { it.id } }
    val moreLater = remember(laterScenes, queueIds) { laterScenes.any { it.id !in queueIds } }
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHostState.current
    val currentDeleted by rememberUpdatedState(deletedSceneIds)
    val actions = remember(repository, scope, snackbar) { LibraryQueueActions(repository, scope, snackbar) { currentDeleted } }
    val queueListState = rememberLazyListState()
    val scrolled by remember { derivedStateOf { queueListState.firstVisibleItemIndex > 0 || queueListState.firstVisibleItemScrollOffset > 32 } }
    var draft by remember(savedProfile) { mutableStateOf<SavedQueueSnapshot?>(null) }
    var deleteCopy by remember(savedProfile) { mutableStateOf<SavedPlaybackQueue?>(null) }
    var retrySaved by remember { mutableIntStateOf(0) }
    val savedLoad = key(savedProfile, retrySaved) {
        if (savedProfile == null) null else {
            val flow = remember(repository, savedProfile, retrySaved) {
                repository.savedPlaybackQueues(savedProfile)
                    .map { entries -> SavedQueueLoad(entries.filter { it.queue.items.isNotEmpty() }) }
                    .catch { if (it is IOException) emit(SavedQueueLoad(null)) else throw it }
            }
            flow.collectAsStateWithLifecycle(initialValue = null).value
        }
    }
    val savedQueues = savedLoad?.entries
    val ready = queue != null && later != null && history != null && favorites != null &&
        (savedProfile == null || savedLoad != null)
    val snapshot = draft
    if (snapshot != null && savedProfile != null) {
        PlaylistSaveSheet(
            snapshot = snapshot,
            server = server,
            atCapacity = savedQueues.orEmpty().size >= SAVED_PLAYBACK_QUEUE_LIMIT,
            onDismiss = { draft = null },
            onSave = { name ->
                if (snapshot.queue.items.any { it.sceneId in currentDeleted }) throw IOException()
                repository.savePlaybackQueueCopy(savedProfile, snapshot.queue, snapshot.positionMs, name)
            },
            onSaved = {
                draft = null
                scope.launch { snackbar.showSnackbar(stashString(R.string.playlist_saved)) }
            },
        )
    }
    deleteCopy?.let { saved ->
        val current = saved.queue.resumeItem() ?: return@let
        ConfirmDeleteCopy(
            saved.name ?: edits[current.sceneId]?.title ?: current.title, onCancel = { deleteCopy = null },
            onDelete = { deleteCopy = null; actions.deleteCopy(saved.id) },
        )
    }
    var expanded by rememberSaveable { mutableStateOf(initialSection == "history") }
    val sections = librarySectionPositions(
        saved = if (savedProfile == null) null else savedQueues.orEmpty().size,
        history = historyScenes.size, historyExpanded = expanded,
        queue = queueScenes.size, watchLater = laterScenes.size, favorites = favoriteScenes.size,
    )
    // A key-based anchor follows the old first row down when its neighbor moves up. Keep the
    // viewport at the same slot for a reorder so the newly moved row stays on screen.
    SideEffect {
        val layout = queueListState.layoutInfo
        if (!queueListState.isScrollInProgress && layout.totalItemsCount == sections.getValue("end")) {
            val top = queueListState.firstVisibleItemIndex
            val firstQueueRow = sections.getValue("queue") + 2
            val next = queueScenes.getOrNull(top - firstQueueRow)
            val priorKey = layout.visibleItemsInfo.firstOrNull { it.index == top }?.key as? String
            if (next != null && priorKey != null && priorKey != "queue-${next.id}" &&
                priorKey.removePrefix("queue-") in queueIds
            ) {
                queueListState.requestScrollToItem(top, queueListState.firstVisibleItemScrollOffset)
            }
        }
    }
    val shortcuts = buildMap {
        put("queue", R.string.library_queue to queueScenes.size)
        put("later", R.string.library_later to laterScenes.size)
        put("fav", R.string.library_favorites to favoriteScenes.size)
        if (savedProfile != null) put("saved", R.string.library_saved to savedQueues.orEmpty().size)
        put("history", R.string.library_history to historyScenes.size)
    }
    LaunchedEffect(ready, initialSection) {
        if (!ready || initialSection == null) return@LaunchedEffect
        if (initialSection == "history") expanded = true
        sections[initialSection]?.let { queueListState.requestScrollToItem(it) }
        onSectionHandled()
    }

    fun openQueue(shuffle: Boolean, selected: String? = null) {
        val request = buildQueuePlaybackRequest(queueScenes, shuffle, selectedSceneId = selected) ?: return
        onOpenScene(request.selectedSceneId, request.scenes, request.randomShuffle)
    }

    val gutter = libraryGutter(isFoldLikeLayout)
    val colors = MiuixTheme.colorScheme
    val inset = Modifier.padding(horizontal = gutter)
    val heading = inset.padding(top = 17.dp, bottom = 4.dp)
    Column(Modifier.fillMaxSize().background(colors.background)) {
        LibraryHeader(gutter, onOpenSettings, onOpenSearch, stashString(R.string.library_section), scrolled)
        if (!ready) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { InfiniteProgressIndicator(color = colors.primary) }
            return@Column
        }
        Box(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            var shortcutsHeight by remember(density) { mutableStateOf(48.dp) }
            LazyColumn(
                state = queueListState, modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "shortcuts") {
                    Row(
                        Modifier.fillMaxWidth()
                            .onSizeChanged { shortcutsHeight = with(density) { it.height.toDp() } }
                            .horizontalScroll(rememberScrollState()).padding(horizontal = gutter),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        shortcuts.forEach { (section, entry) ->
                            LibraryChip(
                                stashString(entry.first),
                                onClick = {
                                    if (section == "history") expanded = true
                                    scope.launch { queueListState.animateScrollToItem(sections.getValue(section)) }
                                },
                                count = entry.second,
                            )
                        }
                    }
                }
                if (savedProfile != null) {
                    item(key = "saved") {
                        LibraryHeading(
                            stashString(R.string.renewal_library_saved),
                            savedQueues?.let { stashString(R.string.saved_queues_capacity, it.size, SAVED_PLAYBACK_QUEUE_LIMIT) },
                            heading, action = stashString(R.string.renewal_library_save_queue), actionIcon = StashIcons.FolderPlus,
                            actionEnabled = savedQueues != null && savedQueues.size < SAVED_PLAYBACK_QUEUE_LIMIT &&
                                queueScenes.isNotEmpty() && draft == null,
                            onAction = {
                                queueScenes.firstOrNull()?.let { first ->
                                    draft = SavedQueueSnapshot(buildPlayerPlaybackQueue(queueScenes, first.id), 0L)
                                }
                            },
                        )
                    }
                    if (savedQueues.isNullOrEmpty()) {
                        item(key = "saved-state") {
                            if (savedQueues == null) {
                                LibraryPill(stashString(R.string.renewal_library_more_retry), { retrySaved++ }, inset)
                            } else {
                                Text(
                                    stashString(R.string.renewal_library_empty_saved), inset.padding(vertical = 6.dp),
                                    color = colors.onSurfaceVariantSummary, fontSize = 14.sp,
                                )
                            }
                        }
                    }
                    itemsIndexed(savedQueues.orEmpty(), key = { _, row -> "saved-${row.id}" }) { index, saved ->
                        val current = saved.queue.resumeItem() ?: return@itemsIndexed
                        val title = saved.name ?: edits[current.sceneId]?.title ?: current.title
                        val stamp = remember(saved.savedAt) {
                            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(saved.savedAt))
                        }
                        QueueSceneRow(
                            title, current.thumbnailUrl, server,
                            stashString(R.string.renewal_library_from, saved.queue.items.size, formatPlayerPosition(saved.positionMs)),
                            index, savedQueues.orEmpty().size, onOpen = { onResumeSavedQueue(saved) }, detail = stamp, modifier = inset,
                        ) {
                            QueueButton(
                                StashIcons.Trash2, stashString(R.string.renewal_library_remove_copy, title),
                                { deleteCopy = saved },
                            )
                        }
                    }
                }
                item(key = "history") {
                    LibraryHeading(
                        stashString(R.string.library_history), historyScenes.size.toString(), heading,
                        action = if (historyScenes.isEmpty()) null else stashString(
                            if (expanded) R.string.renewal_library_collapse else R.string.renewal_library_expand,
                        ),
                        actionIcon = if (expanded) StashIcons.ChevronUp else StashIcons.ChevronDown,
                        trailingIcon = true, onAction = { expanded = !expanded },
                    )
                }
                if (historyScenes.isEmpty()) {
                    item(key = "empty-history") { QueueEmptyRow(onOpenBrowse, inset) }
                } else if (expanded) {
                    itemsIndexed(historyScenes, key = { _, scene -> "history-${scene.id}" }) { index, scene ->
                        QueueSceneRow(
                            scene.title, scene.thumbnailUrl, server, scene.historyLabel(scene.id in completed),
                            index, historyScenes.size, { onOpenScene(scene.id, historyScenes, false) }, modifier = inset, progress = scene.progress,
                        ) {
                            AddToQueueButton(scene, scene.id in queueIds) { actions.add(listOf(scene), fromHistory = true) }
                        }
                    }
                }
                item(key = "queue") {
                    LibraryHeading(stashString(R.string.auto_kr_0004), queueScenes.size.toString(), heading)
                }
                if (queueScenes.isEmpty()) {
                    item(key = "empty-queue") { QueueEmptyRow(onOpenExplore, inset) }
                } else {
                    item(key = "queue-actions") {
                        QueueButtons({ openQueue(false) }, { openQueue(true) }, actions::clear, inset)
                    }
                    itemsIndexed(queueScenes, key = { _, scene -> "queue-${scene.id}" }) { index, scene ->
                        val current = currentSceneId == scene.id
                        val status = if (current) stashString(R.string.renewal_library_current) else scene.durationText
                        QueueSceneRow(
                            scene.title, scene.thumbnailUrl, server, "${index + 1}/${queueScenes.size} · $status",
                            index, queueScenes.size, { openQueue(false, scene.id) }, modifier = inset, progress = scene.progress, current = current,
                        ) {
                            QueueButton(
                                StashIcons.ArrowUp, stashString(R.string.auto_kr_0495, scene.title),
                                { actions.move(scene.id, QueueMoveDirection.Up) }, enabled = index > 0,
                            )
                            QueueButton(
                                StashIcons.ArrowDown, stashString(R.string.auto_kr_0496, scene.title),
                                { actions.move(scene.id, QueueMoveDirection.Down) }, enabled = index < queueScenes.lastIndex,
                            )
                            QueueButton(
                                StashIcons.X,
                                stashString(R.string.renewal_library_remove, stashString(R.string.library_queue), scene.title),
                                { actions.remove(scene.id) },
                            )
                        }
                    }
                }
                item(key = "later") {
                    LibraryHeading(
                        stashString(R.string.library_later), laterScenes.size.toString(), inset.padding(top = 17.dp),
                        action = if (laterScenes.isEmpty()) null else stashString(R.string.renewal_library_add_all),
                        actionIcon = StashIcons.ListPlus, actionEnabled = moreLater,
                        onAction = { actions.add(laterScenes) },
                    )
                }
                if (laterScenes.isEmpty()) {
                    item(key = "empty-later") { QueueEmptyRow(onOpenExplore, inset) }
                } else {
                    item(key = "later-gutter") { Spacer(Modifier.height(4.dp)) }
                    itemsIndexed(laterScenes, key = { _, scene -> "later-${scene.id}" }) { index, scene ->
                        QueueSceneRow(
                            scene.title, scene.thumbnailUrl, server, scene.libraryLabel(),
                            index, laterScenes.size, { onOpenScene(scene.id, laterScenes, false) }, modifier = inset, progress = scene.progress,
                        ) {
                            AddToQueueButton(scene, scene.id in queueIds) { actions.add(listOf(scene)) }
                            QueueButton(
                                StashIcons.X,
                                stashString(R.string.renewal_library_remove, stashString(R.string.library_later), scene.title),
                                { actions.removeLater(scene) },
                            )
                        }
                    }
                }
                item(key = "fav") {
                    LibraryHeading(stashString(R.string.library_favorites), favoriteScenes.size.toString(), heading)
                }
                if (favoriteScenes.isEmpty()) {
                    item(key = "empty-favorites") { QueueEmptyRow(onOpenBrowse, inset) }
                } else {
                    itemsIndexed(favoriteScenes, key = { _, scene -> "fav-${scene.id}" }) { index, scene ->
                        QueueSceneRow(
                            scene.title, scene.thumbnailUrl, server, scene.libraryLabel(),
                            index, favoriteScenes.size, { onOpenScene(scene.id, favoriteScenes, false) }, modifier = inset, progress = scene.progress,
                        ) {
                            QueueButton(
                                StashIcons.HeartFilled,
                                stashString(R.string.renewal_library_remove, stashString(R.string.library_favorites), scene.title),
                                { actions.removeFavorite(scene) }, tint = colors.primary,
                            )
                        }
                    }
                }
            }
            if (sections.getValue("end") > 16) {
                StashFastScrollRail(
                    state = queueListState, itemCount = sections.getValue("end") - 1, firstItemIndex = 1,
                    label = { index ->
                        val section = sections.entries.last { it.value <= index + 1 }.key
                        stashString(shortcuts.getValue(section).first)
                    },
                    modifier = Modifier.align(Alignment.CenterEnd).padding(top = shortcutsHeight),
                )
            }
        }
    }
}

@Composable
private fun ConfirmDeleteCopy(title: String, onCancel: () -> Unit, onDelete: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stashString(R.string.renewal_library_delete_copy_title), color = colors.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(stashString(R.string.renewal_library_delete_copy_message, title), color = colors.onSurfaceVariantSummary, fontSize = 15.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LibraryPill(stashString(android.R.string.cancel), onCancel, Modifier.weight(1f))
                LibraryPill(stashString(R.string.auto_kr_0081), onDelete, Modifier.weight(1f), destructive = true)
            }
        }
    }
}
