package gomeng.dev.stashplayer.feature.queue

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.local.SAVED_PLAYBACK_QUEUE_LIMIT
import gomeng.dev.stashplayer.core.local.SavedPlaybackQueue
import gomeng.dev.stashplayer.core.local.localPlaybackHistoryDisplayLimit
import gomeng.dev.stashplayer.core.local.queueClearUndoFeedback
import gomeng.dev.stashplayer.core.local.watchLaterAddedToQueueFeedback
import gomeng.dev.stashplayer.core.local.watchLaterRemoveUndoFeedback
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.buildPlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashActionPill
import gomeng.dev.stashplayer.core.ui.designsystem.StashCompactActionRow
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashGhostButton
import gomeng.dev.stashplayer.core.ui.designsystem.StashListMediaRow
import gomeng.dev.stashplayer.core.ui.designsystem.StashScreenHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSectionHeader
import gomeng.dev.stashplayer.core.ui.designsystem.StashSectionHeaderModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSectionHeaderV2
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.io.IOException
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
) {
    val repository = LocalStashSession.current.library
    val queue by repository.queueScenes.collectAsState(initial = null)
    val later by repository.watchLaterScenes.collectAsState(initial = null)
    val favorites by repository.favoriteScenes.collectAsState(initial = null)
    val history by repository.playbackHistoryScenes.collectAsState(initial = null)
    val queueScenes = queue.orEmpty()
    val watchLaterScenes = later.orEmpty()
    val favoriteScenes = favorites.orEmpty()
    val playbackHistoryScenes = history.orEmpty()
    val serverProfile = LocalStashSession.current.active
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val queueListState = rememberLazyListState()
    var savedQueueToDelete by remember(savedProfile) { mutableStateOf<SavedPlaybackQueue?>(null) }
    var retrySaved by remember { mutableStateOf(0) }
    val savedLoad = key(savedProfile, retrySaved) {
        if (savedProfile == null) null else {
            val flow = remember(repository, savedProfile, retrySaved) {
                repository.savedPlaybackQueues(savedProfile)
                    .map { SavedQueueLoad(it) }
                    .catch { if (it is IOException) emit(SavedQueueLoad(null)) else throw it }
            }
            flow.collectAsState(initial = null).value
        }
    }
    val savedQueues = savedLoad?.entries
    val ready = queue != null && later != null && history != null && favorites != null &&
        (savedProfile == null || savedLoad != null)
    savedQueueToDelete?.let { saved ->
        AlertDialog(
            onDismissRequest = { savedQueueToDelete = null },
            title = { Text(stashString(R.string.saved_queues_remove)) },
            text = { Text(stashString(R.string.saved_queues_remove_prompt)) },
            dismissButton = {
                TextButton(onClick = { savedQueueToDelete = null }) { Text(stashString(android.R.string.cancel)) }
            },
            confirmButton = {
                TextButton(onClick = {
                    savedQueueToDelete = null
                    scope.launch {
                        try {
                            repository.deleteSavedPlaybackQueue(saved.id)
                        } catch (_: IOException) {
                            snackbarHostState.showSnackbar(stashString(R.string.saved_queues_remove_failed))
                        }
                    }
                }) { Text(stashString(R.string.saved_queues_remove)) }
            },
        )
    }
    var playbackHistoryExpanded by rememberSaveable { mutableStateOf(initialSection == "history") }
    val playbackHistoryOverview = buildPlaybackHistoryOverviewModel(
        historyCount = playbackHistoryScenes.size,
        displayLimit = localPlaybackHistoryDisplayLimit(),
        expanded = playbackHistoryExpanded,
    )

    val sections = librarySectionPositions(
        saved = if (savedProfile == null) null else savedQueues.orEmpty().size,
        history = playbackHistoryScenes.size,
        historyExpanded = playbackHistoryOverview.showInlineRows,
        queue = queueScenes.size,
        watchLater = watchLaterScenes.size,
        favorites = favoriteScenes.size,
    )
    val shortcuts = buildMap {
        put("queue", R.string.library_queue to queueScenes.size)
        put("later", R.string.library_later to watchLaterScenes.size)
        put("fav", R.string.library_favorites to favoriteScenes.size)
        if (savedProfile != null) put("saved", R.string.library_saved to savedQueues.orEmpty().size)
        put("history", R.string.library_history to playbackHistoryScenes.size)
    }
    LaunchedEffect(ready, initialSection) {
        if (!ready || initialSection == null) return@LaunchedEffect
        if (initialSection == "history") playbackHistoryExpanded = true
        sections[initialSection]?.let { queueListState.requestScrollToItem(it) }
        onSectionHandled()
    }

    fun saveQueue() {
        val profile = savedProfile ?: return
        val first = queueScenes.firstOrNull() ?: return
        val copy = buildPlayerPlaybackQueue(queueScenes, first.id)
        scope.launch {
            val message = try {
                if (repository.savePlaybackQueueCopy(profile, copy, 0L)) {
                    stashString(R.string.saved_queues_saved)
                } else {
                    stashString(R.string.saved_queues_limit_reached, SAVED_PLAYBACK_QUEUE_LIMIT)
                }
            } catch (_: IOException) {
                stashString(R.string.saved_queues_save_failed)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    fun openQueue(shuffle: Boolean, selectedSceneId: String? = null) {
        val request = buildQueuePlaybackRequest(
            scenes = queueScenes,
            shuffle = shuffle,
            selectedSceneId = selectedSceneId,
        ) ?: return
        onOpenScene(request.selectedSceneId, request.scenes, request.randomShuffle)
    }

    fun moveQueuedScene(sceneId: String, direction: QueueMoveDirection) {
        val movedScenes = moveQueueScene(queueScenes, sceneId, direction)
        if (movedScenes == queueScenes) return
        scope.launch { repository.restoreQueue(movedScenes) }
    }

    fun addWatchLaterToQueue(scene: SceneCardModel) {
        if (!buildWatchLaterItemQueueActionState(scene.id, queueScenes).enabled) return
        scope.launch {
            repository.addToQueue(scene)
            val feedback = watchLaterAddedToQueueFeedback(count = 1)
            snackbarHostState.showSnackbar(
                message = feedback.message,
                withDismissAction = feedback.withDismissAction,
            )
        }
    }

    fun addHistoryToQueue(scene: SceneCardModel) {
        if (!buildWatchLaterItemQueueActionState(scene.id, queueScenes).enabled) return
        scope.launch {
            repository.addToQueue(scene)
            val feedback = watchLaterAddedToQueueFeedback(count = 1)
            snackbarHostState.showSnackbar(
                message = feedback.message,
                withDismissAction = feedback.withDismissAction,
            )
        }
    }

    fun addAllWatchLaterToQueue() {
        val candidates = buildWatchLaterQueueAddCandidates(
            watchLaterScenes = watchLaterScenes,
            queueScenes = queueScenes,
        )
        if (candidates.isEmpty()) return
        scope.launch {
            repository.addAllToQueue(candidates)
            val feedback = watchLaterAddedToQueueFeedback(count = candidates.size)
            snackbarHostState.showSnackbar(
                message = feedback.message,
                withDismissAction = feedback.withDismissAction,
            )
        }
    }

    fun clearQueueWithUndo() {
        val snapshot = queueScenes
        if (snapshot.isEmpty()) return
        scope.launch {
            repository.clearQueue()
            val feedback = queueClearUndoFeedback()
            val result = snackbarHostState.showSnackbar(
                message = feedback.message,
                actionLabel = feedback.actionLabel,
                withDismissAction = feedback.withDismissAction,
            )
            if (
                result == SnackbarResult.ActionPerformed &&
                shouldRestoreClearedQueue(repository.queueSceneCount())
            ) {
                repository.restoreQueue(snapshot)
            }
        }
    }

    fun removeWatchLaterWithUndo(scene: SceneCardModel) {
        scope.launch {
            repository.removeFromWatchLater(scene.id)
            val feedback = watchLaterRemoveUndoFeedback()
            val result = snackbarHostState.showSnackbar(
                message = feedback.message,
                actionLabel = feedback.actionLabel,
                withDismissAction = feedback.withDismissAction,
            )
            if (
                result == SnackbarResult.ActionPerformed &&
                shouldRestoreRemovedWatchLater(repository.watchLaterSceneIds.first(), scene.id)
            ) {
                repository.setWatchLater(scene, true)
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { contentPadding ->
        if (!ready) {
            Box(Modifier.fillMaxSize().padding(contentPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(contentPadding)) {
            LazyColumn(
                state = queueListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = if (isFoldLikeLayout) 24.dp else 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StashScreenHeader(title = stashString(R.string.library_section))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            shortcuts.forEach { (section, entry) ->
                                SuggestionChip(
                                    shape = RoundedCornerShape(20.dp),
                                    onClick = {
                                        if (section == "history") playbackHistoryExpanded = true
                                        scope.launch { queueListState.animateScrollToItem(sections.getValue(section)) }
                                    },
                                    label = { Text("${stashString(entry.first)} · ${entry.second}") },
                                )
                            }
                        }
                    }
                }

                if (savedProfile != null) {
                    item {
                        StashSectionHeaderV2(
                            title = stashString(R.string.library_saved),
                            actionLabel = if (savedQueues != null && savedQueues.size < SAVED_PLAYBACK_QUEUE_LIMIT && queueScenes.isNotEmpty()) {
                                stashString(R.string.saved_queues_save)
                            } else null,
                            onActionClick = ::saveQueue,
                            countLabel = savedQueues?.let {
                                stashString(R.string.saved_queues_capacity, it.size, SAVED_PLAYBACK_QUEUE_LIMIT)
                            },
                        )
                    }
                    if (savedQueues.isNullOrEmpty()) {
                        item {
                            if (savedLoad != null && savedQueues == null) {
                                TextButton(onClick = { retrySaved++ }) {
                                    Text("${stashString(R.string.saved_queues_load_failed)} · ${stashString(R.string.auto_kr_0031)}")
                                }
                            } else if (savedLoad != null) {
                                Text(
                                    stashString(R.string.saved_queues_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    items(savedQueues.orEmpty(), key = { it.id }) { saved ->
                        val first = saved.queue.items.first()
                        val thumbnail = rememberStashThumbnailModel(first.thumbnailUrl, serverProfile)
                        val dateLabel = remember(saved.savedAt) { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(saved.savedAt)) }
                        StashListMediaRow(
                            title = first.title,
                            subtitle = stashString(R.string.saved_queues_row_detail, saved.queue.items.size, dateLabel) +
                                " · " + formatPlayerPosition(saved.positionMs),
                            thumbnailModel = thumbnail,
                            onClick = { onResumeSavedQueue(saved) },
                        ) {
                            IconButton(onClick = { savedQueueToDelete = saved }) {
                                Icon(Icons.Outlined.Delete, contentDescription = stashString(R.string.saved_queues_remove))
                            }
                        }
                    }
                }

                item {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = playbackHistoryOverview.title,
                            itemCount = playbackHistoryOverview.itemCount,
                            subtitle = playbackHistoryOverview.subtitle,
                            actionLabel = if (playbackHistoryOverview.actionEnabled) playbackHistoryOverview.actionLabel else null,
                        ),
                        onActionClick = if (playbackHistoryOverview.actionEnabled) {
                            { playbackHistoryExpanded = !playbackHistoryExpanded }
                        } else {
                            null
                        },
                    )
                }
                if (playbackHistoryOverview.showInlineRows) {
                    if (playbackHistoryScenes.isEmpty()) {
                        item {
                            StashEmptyState(
                                state = StashEmptyStateModel(
                                    title = stringResource(R.string.queue_playback_history_empty_title),
                                    message = stringResource(R.string.queue_playback_history_empty_message),
                                    primaryActionLabel = stringResource(R.string.queue_explore_entry_label),
                                ),
                                onPrimaryAction = onOpenBrowse,
                            )
                        }
                    } else {
                        items(playbackHistoryScenes, key = { "history-${it.id}" }) { scene ->
                            val queueAction = buildWatchLaterItemQueueActionState(scene.id, queueScenes)
                            QueueSceneRow(
                                scene = scene,
                                onOpenScene = { sceneId -> onOpenScene(sceneId, playbackHistoryScenes, false) },
                                serverProfile = serverProfile,
                                actionLabel = queueAction.label,
                                actionEnabled = queueAction.enabled,
                                onAction = { addHistoryToQueue(scene) },
                            )
                        }
                    }
                } else if (playbackHistoryScenes.isEmpty()) {
                    item {
                        StashEmptyState(
                            state = StashEmptyStateModel(
                                title = stringResource(R.string.queue_playback_history_empty_title),
                                message = stringResource(R.string.queue_playback_history_empty_message),
                                primaryActionLabel = stringResource(R.string.queue_explore_entry_label),
                            ),
                            onPrimaryAction = onOpenBrowse,
                        )
                    }
                }

                item {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = stashString(R.string.auto_kr_0506),
                            itemCount = queueScenes.size,
                        ),
                    )
                }
                if (queueScenes.isNotEmpty()) {
                    item {
                        QueueBulkActionRow(
                            onPlayAll = { openQueue(shuffle = false) },
                            onShuffleAll = { openQueue(shuffle = true) },
                            onClearQueue = ::clearQueueWithUndo,
                        )
                    }
                }
                if (queueScenes.isEmpty()) {
                    item {
                        StashEmptyState(
                            state = StashEmptyStateModel(
                                title = stashString(R.string.auto_kr_0507),
                                message = stashString(R.string.auto_kr_0508),
                                primaryActionLabel = stringResource(R.string.queue_explore_entry_label),
                            ),
                            onPrimaryAction = onOpenBrowse,
                        )
                    }
                } else {
                    itemsIndexed(queueScenes, key = { _, scene -> "queue-${scene.id}" }) { index, scene ->
                        val rowContext = buildQueueRowContext(
                            scenes = queueScenes,
                            sceneId = scene.id,
                            currentSceneId = currentSceneId,
                        )
                        QueueSceneRow(
                            scene = scene,
                            rowContext = rowContext,
                            onOpenScene = { sceneId -> openQueue(shuffle = false, selectedSceneId = sceneId) },
                            serverProfile = serverProfile,
                            actionLabel = stashString(R.string.auto_kr_0504),
                            onAction = { scope.launch { repository.removeFromQueue(scene.id) } },
                            moveUpLabel = "↑",
                            onMoveUp = { moveQueuedScene(scene.id, QueueMoveDirection.Up) },
                            moveUpEnabled = index > 0,
                            moveDownLabel = "↓",
                            onMoveDown = { moveQueuedScene(scene.id, QueueMoveDirection.Down) },
                            moveDownEnabled = index >= 0 && index < queueScenes.lastIndex,
                        )
                    }
                }

                item {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = stashString(R.string.auto_kr_0016),
                            itemCount = watchLaterScenes.size,
                        ),
                    )
                }
                if (watchLaterScenes.isNotEmpty()) {
                    item {
                        WatchLaterBulkActionRow(
                            onAddAllToQueue = ::addAllWatchLaterToQueue,
                            addAllEnabled = buildWatchLaterQueueAddCandidates(watchLaterScenes, queueScenes).isNotEmpty(),
                        )
                    }
                }
                if (watchLaterScenes.isEmpty()) {
                    item {
                        StashEmptyState(
                            state = StashEmptyStateModel(
                                title = stashString(R.string.auto_kr_0511),
                                message = stashString(R.string.auto_kr_0512),
                                primaryActionLabel = stringResource(R.string.queue_explore_entry_label),
                            ),
                            onPrimaryAction = onOpenExplore,
                        )
                    }
                } else {
                    items(watchLaterScenes, key = { "later-${it.id}" }) { scene ->
                        val queueAction = buildWatchLaterItemQueueActionState(scene.id, queueScenes)
                        QueueSceneRow(
                            scene = scene,
                            onOpenScene = { sceneId -> onOpenScene(sceneId, watchLaterScenes, false) },
                            serverProfile = serverProfile,
                            actionLabel = queueAction.label,
                            actionEnabled = queueAction.enabled,
                            onAction = { addWatchLaterToQueue(scene) },
                            secondaryActionLabel = stashString(R.string.auto_kr_0144),
                            onSecondaryAction = { removeWatchLaterWithUndo(scene) },
                        )
                    }
                }

                item {
                    StashSectionHeader(
                        state = StashSectionHeaderModel(
                            title = stashString(R.string.auto_kr_0238),
                            itemCount = favoriteScenes.size,
                        ),
                    )
                }
                if (favoriteScenes.isEmpty()) {
                    item {
                        StashEmptyState(
                            state = StashEmptyStateModel(
                                title = stashString(R.string.auto_kr_0514),
                                message = stashString(R.string.auto_kr_0515),
                                primaryActionLabel = stringResource(R.string.queue_explore_entry_label),
                            ),
                            onPrimaryAction = onOpenBrowse,
                        )
                    }
                } else {
                    items(favoriteScenes, key = { "favorite-${it.id}" }) { scene ->
                        QueueSceneRow(
                            scene = scene,
                            onOpenScene = { sceneId -> onOpenScene(sceneId, favoriteScenes, false) },
                            serverProfile = serverProfile,
                            actionLabel = stashString(R.string.auto_kr_0144),
                            onAction = { scope.launch { repository.setFavorite(scene, false) } },
                        )
                    }
                }
            }
            if (sections.getValue("end") > 16) {
                StashFastScrollRail(
                    state = queueListState,
                    itemCount = sections.getValue("end") - 1,
                    firstItemIndex = 1,
                    label = { index ->
                        val section = sections.entries.last { it.value <= index + 1 }.key
                        stashString(shortcuts.getValue(section).first)
                    },
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@Composable
private fun QueueBulkActionRow(
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onClearQueue: () -> Unit,
) {
    StashCompactActionRow(
        actions = buildQueueBulkActionModels(),
        onActionClick = { actionId ->
            when (actionId) {
                "play_all" -> onPlayAll()
                "shuffle_all" -> onShuffleAll()
                "clear_queue" -> onClearQueue()
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun WatchLaterBulkActionRow(
    onAddAllToQueue: () -> Unit,
    addAllEnabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StashCompactActionRow(
            actions = buildWatchLaterBulkActionModels(addAllEnabled),
            onActionClick = { actionId ->
                if (actionId == "add_all_to_queue") {
                    onAddAllToQueue()
                }
            },
        )
        Text(
            text = if (addAllEnabled) {
                stashString(R.string.auto_kr_0516)
            } else {
                stashString(R.string.auto_kr_0517)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun QueueSceneRow(
    scene: SceneCardModel,
    rowContext: QueueRowContext? = null,
    onOpenScene: (String) -> Unit,
    serverProfile: StashServerProfile?,
    actionLabel: String,
    actionEnabled: Boolean = true,
    onAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    moveUpLabel: String? = null,
    onMoveUp: (() -> Unit)? = null,
    moveUpEnabled: Boolean = false,
    moveDownLabel: String? = null,
    onMoveDown: (() -> Unit)? = null,
    moveDownEnabled: Boolean = false,
) {
    val visualModel = buildQueueSceneVisualModel(
        scene = scene,
        rowContext = rowContext,
        actionLabel = actionLabel,
        actionEnabled = actionEnabled,
        secondaryActionLabel = secondaryActionLabel,
        moveUpLabel = moveUpLabel,
        moveUpEnabled = moveUpEnabled,
        moveDownLabel = moveDownLabel,
        moveDownEnabled = moveDownEnabled,
    )
    val thumbnailModel = rememberStashThumbnailModel(visualModel.thumbnailUrl, serverProfile)
    StashListMediaRow(
        title = visualModel.title,
        subtitle = visualModel.subtitle,
        thumbnailModel = thumbnailModel,
        thumbnailContentDescription = visualModel.title,
        progress = visualModel.progress,
        currentLabel = visualModel.currentLabel,
        current = visualModel.current,
        contentDescription = visualModel.accessibilityLabel,
        onClick = { onOpenScene(scene.id) },
        trailingActions = {
            visualModel.actions.forEach { action ->
                when (action.style) {
                    QueueVisualActionStyle.CompactPill -> StashActionPill(
                        label = action.label,
                        onClick = { handleQueueRowAction(action.id, onAction, onSecondaryAction, onMoveUp, onMoveDown) },
                        enabled = action.enabled,
                        destructive = action.destructive,
                        contentDescription = action.accessibilityLabel,
                    )

                    QueueVisualActionStyle.Ghost -> StashGhostButton(
                        text = action.label,
                        onClick = { handleQueueRowAction(action.id, onAction, onSecondaryAction, onMoveUp, onMoveDown) },
                        enabled = action.enabled,
                        contentDescription = action.accessibilityLabel,
                    )
                }
            }
        },
    )
}

private fun handleQueueRowAction(
    actionId: String,
    onAction: () -> Unit,
    onSecondaryAction: (() -> Unit)?,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
) {
    when (actionId) {
        "move_up" -> onMoveUp?.invoke()
        "move_down" -> onMoveDown?.invoke()
        "primary" -> onAction()
        "secondary" -> onSecondaryAction?.invoke()
    }
}
