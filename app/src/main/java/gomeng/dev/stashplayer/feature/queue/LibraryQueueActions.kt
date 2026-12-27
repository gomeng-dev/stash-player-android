package gomeng.dev.stashplayer.feature.queue

import android.database.sqlite.SQLiteException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.SAVED_PLAYBACK_QUEUE_LIMIT
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.local.queueClearUndoFeedback
import gomeng.dev.stashplayer.core.local.watchLaterAddedToQueueFeedback
import gomeng.dev.stashplayer.core.local.watchLaterRemoveUndoFeedback
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.buildPlayerPlaybackQueue
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.SnackbarResult

/** Serialize only Room mutations. Waiting for an undo must never hold up the next edit. */
internal class LibraryQueueActions(
    private val repository: StashLocalLibraryRepository,
    private val scope: CoroutineScope,
    private val snackbar: SnackbarHostState,
    private val deleted: () -> Set<String>,
) {
    private val writes = Mutex()
    private var revision = 0L
    var saving by mutableStateOf(false)
        private set

    private fun launchChange(error: Int = R.string.renewal_library_queue_change_failed, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (_: SQLiteException) {
                snackbar.showSnackbar(stashString(error))
            } catch (_: IOException) {
                snackbar.showSnackbar(stashString(error))
            }
        }
    }

    private suspend fun currentQueue() = repository.queueScenes.first().filterNot { it.id in deleted() }

    fun move(sceneId: String, direction: QueueMoveDirection) = launchChange {
        writes.withLock {
            val current = currentQueue()
            val moved = moveQueueScene(current, sceneId, direction)
            if (current != moved) {
                repository.restoreQueue(moved)
                revision++
            }
        }
    }

    fun remove(sceneId: String) = launchChange {
        writes.withLock {
            repository.removeFromQueue(sceneId)
            revision++
        }
        snackbar.showSnackbar(stashString(R.string.scene_card_queue_removed_feedback))
    }

    fun add(scenes: List<SceneCardModel>, fromHistory: Boolean = false) = launchChange {
        val added = writes.withLock {
            val candidates = buildWatchLaterQueueAddCandidates(scenes.filterNot { it.id in deleted() }, currentQueue())
            if (candidates.isEmpty()) return@withLock 0
            repository.addAllToQueue(candidates)
            revision++
            candidates.size
        }
        if (added > 0) snackbar.showSnackbar(
            if (fromHistory) stashString(R.string.auto_kr_0008) else watchLaterAddedToQueueFeedback(added).message,
        )
    }

    fun clear() = launchChange {
        val (snapshot, token) = writes.withLock {
            val scenes = currentQueue()
            if (scenes.isNotEmpty()) {
                repository.clearQueue()
                revision++
            }
            scenes to revision
        }
        if (snapshot.isEmpty()) return@launchChange
        val feedback = queueClearUndoFeedback()
        snackbar.newestSnackbarData()?.dismiss()
        val result = snackbar.showSnackbar(feedback.message, feedback.actionLabel, withDismissAction = true)
        if (result != SnackbarResult.ActionPerformed) return@launchChange
        writes.withLock {
            if (token == revision && shouldRestoreClearedQueue(repository.queueSceneCount())) {
                repository.restoreQueue(snapshot.filterNot { it.id in deleted() })
                revision++
            }
        }
    }

    fun removeLater(scene: SceneCardModel) = launchChange {
        val removal = repository.removeWatchLaterForUndo(scene.id) ?: return@launchChange
        val feedback = watchLaterRemoveUndoFeedback()
        snackbar.newestSnackbarData()?.dismiss()
        val result = snackbar.showSnackbar(feedback.message, feedback.actionLabel, withDismissAction = true)
        if (result != SnackbarResult.ActionPerformed || scene.id in deleted()) return@launchChange
        if (!shouldRestoreRemovedWatchLater(repository.watchLaterSceneIds.first(), scene.id) || !removal.undo()) {
            snackbar.showSnackbar(stashString(R.string.playback_changed_elsewhere))
        }
    }

    fun removeFavorite(scene: SceneCardModel) = launchChange {
        repository.setFavorite(scene, false)
        snackbar.showSnackbar(stashString(R.string.renewal_library_favorite_removed))
    }

    fun saveCopy(profile: StashServerProfile, scenes: List<SceneCardModel>) {
        if (saving || scenes.isEmpty()) return
        saving = true
        launchChange(R.string.saved_queues_save_failed) {
            val saved = try {
                val available = scenes.filterNot { it.id in deleted() }
                val first = available.firstOrNull() ?: return@launchChange
                repository.savePlaybackQueueCopy(profile, buildPlayerPlaybackQueue(available, first.id), 0L)
            } finally {
                saving = false
            }
            snackbar.showSnackbar(
                if (saved) stashString(R.string.saved_queues_saved)
                else stashString(R.string.saved_queues_limit_reached, SAVED_PLAYBACK_QUEUE_LIMIT),
            )
        }
    }

    fun deleteCopy(id: String) = launchChange(R.string.saved_queues_remove_failed) {
        repository.deleteSavedPlaybackQueue(id)
        snackbar.showSnackbar(stashString(R.string.renewal_library_copy_removed))
    }
}
