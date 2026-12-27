package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.core.local.SAVED_PLAYBACK_QUEUE_LIMIT
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteConfirmationState
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.localizedSummary
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.PlaybackSession
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaylistUiItem
import gomeng.dev.stashplayer.core.player.PlayerQueueItem
import gomeng.dev.stashplayer.core.player.PlayerTransportController
import gomeng.dev.stashplayer.core.player.applyPlayerPlaylistDeleteResult
import gomeng.dev.stashplayer.core.player.buildPlayerPlaylistUiItems
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.player.removePlayerPlaylistItem
import gomeng.dev.stashplayer.core.player.reorderPlayerPlaylistItem
import gomeng.dev.stashplayer.core.ui.components.SceneBulkDeleteConfirmationDialog
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val PLAYER_PLAYLIST_TRAILING_ITEM_COUNT = 30

internal class PlayerPlaylistCoordinator(
    val visible: Boolean,
    val confirming: Boolean,
    val items: List<PlayerPlaylistUiItem>,
    val open: () -> Unit,
    val dismiss: () -> Unit,
    val playNext: (PlayerQueueItem) -> Unit,
    val shuffle: (Boolean) -> Unit,
    val Panel: @Composable () -> Unit,
)

/** Own queue mutations, undo and server deletion while all surfaces keep the same current item. */
@Composable
internal fun rememberPlayerPlaylist(
    session: PlaybackSession,
    playbackQueue: PlayerPlaybackQueue,
    fullscreenPlayerActive: Boolean,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    notices: PlayerNoticeState,
    onInteraction: () -> Unit,
    onPlaybackQueueChange: (PlayerPlaybackQueue) -> Unit,
    onPlaylistDrawerOpen: suspend (String, Int) -> Unit,
    onSavePlaylist: (suspend (PlayerPlaybackQueue, Long) -> Boolean)?,
    onOpenScene: (String) -> Unit,
    onExitPlayer: () -> Unit,
    onScenesDeleted: (Set<String>) -> Unit,
): PlayerPlaylistCoordinator {
    val context = LocalContext.current
    val noticeHost = LocalSnackbarHostState.current
    val sceneId = session.sceneId
    val controller = session.controller
    val profile = session.profile
    val client = session.client
    val localRepository = session.library
    val scope = rememberCoroutineScope()
    // A second action can arrive before navigation's updated queue recomposes this panel.
    // Apply it to the previous edit immediately, then reconcile external changes on commit.
    var latestQueue by remember(session) { mutableStateOf(playbackQueue) }
    SideEffect { latestQueue = playbackQueue }
    val latestQueueChange by rememberUpdatedState(onPlaybackQueueChange)
    fun updateQueue(next: PlayerPlaybackQueue) {
        latestQueue = next
        latestQueueChange(next)
    }
    var playlistDrawerOpen by remember { mutableStateOf(false) }
    var playlistSaving by remember { mutableStateOf(false) }
    var playlistDeleteConfirmation by remember { mutableStateOf(SceneBulkDeleteConfirmationState.Hidden) }
    val playlistItems = remember(playbackQueue, sceneId) {
        buildPlayerPlaylistUiItems(playbackQueue.withCurrent(sceneId))
    }
    val selectPlaylistScene: (String) -> Unit = { selectedSceneId ->
        val updatedQueue = PlayerTransportController.updateCurrentScene(latestQueue.withCurrent(sceneId), selectedSceneId)
        onInteraction()
        if (selectedSceneId != sceneId) {
            updateQueue(updatedQueue)
            onOpenScene(updatedQueue.currentSceneId ?: selectedSceneId)
        }
    }
    val reorderPlaylistScene: (String, Int) -> Unit = { reorderedSceneId, toIndex ->
        val currentQueue = latestQueue.withCurrent(sceneId)
        val updatedQueue = reorderPlayerPlaylistItem(currentQueue, sceneId = reorderedSceneId, toIndex = toIndex)
        if (updatedQueue != currentQueue) {
            onInteraction()
            updateQueue(updatedQueue)
            notices.value = PlayerNotice(stashString(R.string.auto_kr_0476))
        }
    }
    fun changeQueueWithUndo(updated: PlayerPlaybackQueue, message: String) {
        val prior = latestQueue
        if (updated == prior) return
        onInteraction()
        updateQueue(updated)
        notices.value = PlayerNotice(message, queue = updated) {
            if (latestQueue === updated) updateQueue(prior)
        }
    }
    fun playNext(item: PlayerQueueItem) {
        val current = latestQueue.withCurrent(sceneId)
        if (item.sceneId != sceneId && item.sceneId != current.nextSceneId()) {
            changeQueueWithUndo(current.playNext(item), stashString(R.string.player_v5_scheduled, item.title))
        }
    }
    val removePlaylistScene: (String) -> Unit = { removedSceneId ->
        val currentQueue = latestQueue.withCurrent(sceneId)
        val updatedQueue = removePlayerPlaylistItem(currentQueue, removedSceneId)
        onInteraction()
        if (updatedQueue != currentQueue) {
            changeQueueWithUndo(updatedQueue, stashString(R.string.auto_kr_0477))
        } else {
            notices.show(stashString(R.string.auto_kr_0478))
        }
    }
    val shuffle: (Boolean) -> Unit = { enabled ->
        onInteraction()
        val updatedQueue = latestQueue.withCurrent(sceneId).withShuffleEnabled(enabled)
        updateQueue(updatedQueue)
        notices.show(stashString(if (enabled) R.string.auto_kr_0482 else R.string.auto_kr_0483))
    }
    return PlayerPlaylistCoordinator(
        visible = playlistDrawerOpen,
        confirming = playlistDeleteConfirmation.isVisible,
        items = playlistItems,
        open = {
            if (!playlistDrawerOpen) {
                playlistDrawerOpen = true
                scope.launch {
                    try {
                        onPlaylistDrawerOpen(sceneId, PLAYER_PLAYLIST_TRAILING_ITEM_COUNT)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        notices.show(stashString(R.string.auto_kr_0473))
                    }
                }
            }
        },
        dismiss = { playlistDrawerOpen = false },
        playNext = ::playNext,
        shuffle = shuffle,
    ) {
        SceneBulkDeleteConfirmationDialog(
            state = playlistDeleteConfirmation,
            onDeleteFileChange = { playlistDeleteConfirmation = playlistDeleteConfirmation.withDeleteFile(it) },
            onDeleteGeneratedChange = { playlistDeleteConfirmation = playlistDeleteConfirmation.withDeleteGenerated(it) },
            onCancel = {
                playlistDeleteConfirmation = playlistDeleteConfirmation.dismiss()
            },
            onDelete = {
                val selectedIds = playlistDeleteConfirmation.sceneIds
                if (selectedIds.isEmpty()) {
                    playlistDeleteConfirmation = playlistDeleteConfirmation.dismiss()
                    return@SceneBulkDeleteConfirmationDialog
                }
                val deleteOptions = playlistDeleteConfirmation.deleteOptions
                playlistDeleteConfirmation = playlistDeleteConfirmation.deleting()
                scope.launch {
                    val result = runCatching { client.deleteScenes(selectedIds, deleteOptions) }.getOrElse { throwable ->
                        if (throwable is CancellationException) throw throwable
                        SceneBulkDeleteResult(
                            requestedSceneIds = selectedIds,
                            deletedSceneIds = emptySet(),
                            failedSceneIds = selectedIds.associateWith {
                                redactStashCredentialText(throwable.message ?: stashString(R.string.auto_kr_0411))
                            },
                        )
                    }
                    if (sceneId in result.deletedSceneIds) session.reporting.discard()
                    var cleanupFailed = false
                    if (result.deletedSceneIds.isNotEmpty()) {
                        onScenesDeleted(result.deletedSceneIds)
                        try {
                            localRepository.removeScenesFromLocalSnapshots(result.deletedSceneIds)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            cleanupFailed = true
                        }
                    }
                    val cleanup = applyPlayerPlaylistDeleteResult(
                        queue = latestQueue,
                        currentSceneId = sceneId,
                        result = result,
                    )
                    updateQueue(cleanup.queue)
                    playlistDeleteConfirmation = playlistDeleteConfirmation.dismiss()
                    val message = if (cleanupFailed) stashString(R.string.playback_local_cleanup_error) else result.localizedSummary
                    if (cleanup.shouldExitPlayer || cleanup.sceneToOpen != null) {
                        (context.applicationContext as StashPlayerApp).applicationScope.launch {
                            noticeHost.showSnackbar(message)
                        }
                    } else {
                        notices.show(message)
                    }
                    onInteraction()
                    when {
                        cleanup.shouldExitPlayer -> onExitPlayer()
                        cleanup.sceneToOpen != null -> onOpenScene(cleanup.sceneToOpen)
                    }
                }
            },
        )

        if (playlistDrawerOpen) {
            // Keep the fullscreen menu dark even with a light library theme.
            val drawer: @Composable () -> Unit = {
                PlayerPlaylistDrawer(
                    items = playlistItems,
                    shuffleEnabled = playbackQueue.shuffleEnabled,
                    serverProfile = profile,
                    onDismiss = { playlistDrawerOpen = false },
                    onSave = onSavePlaylist?.let { save ->
                        {
                            if (!playlistSaving) {
                                val position = if (session.prepared) controller.player.currentPosition else positionMs
                                val snapshot = latestQueue
                                playlistSaving = true
                                scope.launch {
                                    try {
                                        notices.show(if (save(snapshot, position)) {
                                            stashString(R.string.saved_queues_saved)
                                        } else {
                                            stashString(R.string.saved_queues_limit_reached, SAVED_PLAYBACK_QUEUE_LIMIT)
                                        })
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        notices.show(stashString(R.string.saved_queues_save_failed))
                                    } finally {
                                        playlistSaving = false
                                    }
                                }
                                playlistDrawerOpen = false
                            }
                        }
                    },
                    saving = playlistSaving,
                    onSelectScene = { selectedSceneId ->
                        playlistDrawerOpen = false
                        selectPlaylistScene(selectedSceneId)
                    },
                    onReorderScene = reorderPlaylistScene,
                    onRemoveScene = { item -> removePlaylistScene(item.sceneId) },
                    nextSceneId = playbackQueue.nextSceneId(),
                    onPlayNext = { item -> latestQueue.items.firstOrNull { it.sceneId == item.sceneId }?.let(::playNext) },
                    onShuffle = { shuffle(!latestQueue.shuffleEnabled) },
                    notice = { PlayerNoticeBar(Modifier.fillMaxWidth()) },
                    currentProgress = stashString(R.string.playback_progress, formatPlayerPosition(positionMs), formatPlayerPosition(durationMs)),
                    fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
                    playing = isPlaying,
                    fullscreen = fullscreenPlayerActive,
                    onRequestDeleteScene = { item ->
                        onInteraction()
                        playlistDeleteConfirmation = playlistDeleteConfirmation.request(listOf(item.sceneId))
                    },
                )
            }
            if (fullscreenPlayerActive) {
                gomeng.dev.stashplayer.core.ui.theme.StashPlayerTheme(darkTheme = true, content = drawer)
            } else {
                drawer()
            }
        }
    }
}
