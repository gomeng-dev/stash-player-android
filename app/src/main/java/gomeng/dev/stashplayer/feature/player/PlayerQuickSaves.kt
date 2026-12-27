package gomeng.dev.stashplayer.feature.player

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Read membership after the last tap has committed, even if Room has not recomposed the buttons yet. */
internal class PlayerQuickSaves(
    private val library: StashLocalLibraryRepository,
    private val scope: CoroutineScope,
    private val notices: PlayerNoticeState,
) {
    private val writes = Mutex()
    private var revision = 0L

    fun queue(card: SceneCardModel) = change {
        val added = library.addToQueueIfMissing(card) ?: return@change PlayerNotice(stashString(R.string.auto_kr_0484))
        confirmed(R.string.auto_kr_0227) { library.undoQueueAddition(card.id, added) }
    }

    fun favorite(card: SceneCardModel) = change {
        val result = library.toggleFavoriteForUndo(card)
        confirmed(if (result.added) R.string.auto_kr_0485 else R.string.auto_kr_0121, result.undo)
    }

    fun watchLater(card: SceneCardModel) = change {
        val result = library.toggleWatchLaterForUndo(card)
        confirmed(if (result.added) R.string.auto_kr_0486 else R.string.auto_kr_0487, result.undo)
    }

    private fun confirmed(label: Int, undo: suspend () -> Boolean): PlayerNotice {
        val token = revision
        return PlayerNotice(stashString(label)) {
            if (token == revision) change {
                PlayerNotice(stashString(if (undo()) R.string.playback_undone else R.string.playback_changed_elsewhere))
            }
        }
    }

    private fun change(commit: suspend () -> PlayerNotice) {
        val request = ++revision
        scope.launch {
            writes.withLock {
                val result = try {
                    commit()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    PlayerNotice(stashString(R.string.player_v5_save_error), retry = true) {
                        if (revision == request) change(commit)
                    }
                }
                if (revision == request) notices.value = result
            }
        }
    }
}
