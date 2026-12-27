package gomeng.dev.stashplayer.core.player

import android.os.SystemClock
import androidx.media3.common.Player
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class PlaybackHistoryProgress(val durationText: String, val progress: Float)

/** The home card reconstructs elapsed time from whole seconds in its duration label. */
internal fun playbackHistoryProgress(positionMs: Long, durationMs: Long, ended: Boolean): PlaybackHistoryProgress? {
    if (durationMs <= 0L || positionMs < 0L) return null
    val total = durationMs / 1_000L
    val fraction = when {
        ended -> 1f
        total == 0L -> positionMs.toFloat() / durationMs
        else -> (positionMs / 1_000L).toFloat() / total
    }
    return PlaybackHistoryProgress(formatPlayerPosition(durationMs), fraction.coerceIn(0f, 1f))
}

/**
 * All callers run on the app's main scope. A delayed final save must precede another
 * visit to the same scene, but cannot hold up another server's history.
 */
internal class PlaybackWriteOrder {
    private data class Scene(val library: String, val id: String)
    private class Pending {
        val lock = Mutex()
        var users = 0
        var deleted = false
    }
    private val pending = mutableMapOf<Scene, Pending>()

    fun discardDeleted(libraryId: String, ids: Set<String>) {
        ids.forEach { pending.remove(Scene(libraryId, it))?.deleted = true }
    }

    suspend fun write(libraryId: String, sceneId: String, block: suspend (isCurrent: () -> Boolean) -> Unit) {
        val scene = Scene(libraryId, sceneId)
        val entry = pending.getOrPut(scene) { Pending() }
        entry.users++
        try {
            entry.lock.withLock {
                if (!entry.deleted) block { !entry.deleted }
            }
        } finally {
            if (--entry.users == 0 && pending[scene] === entry) pending.remove(scene)
        }
    }
}

/** A final write may still be in flight when a new scene opens. */
internal class PlaybackReports(private val scope: CoroutineScope) {
    private val writes = PlaybackWriteOrder()
    private val localWrites = PlaybackWriteOrder()
    private var lastVisitAt = 0L
    private var counts = PlayerSceneAddPlaySyncState()

    fun discardDeleted(libraryId: String, ids: Set<String>) {
        writes.discardDeleted(libraryId, ids)
        localWrites.discardDeleted(libraryId, ids)
    }

    fun forScene(
        sceneId: String,
        client: StashGraphQlClient,
        library: StashLocalLibraryRepository,
    ): Visit {
        // The sort position also distinguishes two opens in the same millisecond.
        lastVisitAt = maxOf(System.currentTimeMillis(), lastVisitAt + 1)
        return Visit(sceneId, client, library, lastVisitAt)
    }

    inner class Visit(
        private val sceneId: String,
        private val client: StashGraphQlClient,
        private val library: StashLocalLibraryRepository,
        private val openedAt: Long,
    ) {
        private val key = library.storage.id + ":" + sceneId
        private val clock = PlaybackClock()
        private var saved = PlayerResumeSaveEffectState()
        private var counted = false
        private var thresholdReached = false
        private var countWakeup: Job? = null
        private var initialCard: SceneCardModel? = null
        private var recordedHistory: PlaybackHistoryProgress? = null
        private var lastCompleted: Boolean? = null
        private var removed = false

        fun playing(value: Boolean) {
            clock.setPlaying(value)
            countWakeup?.cancel()
            countWakeup = null
            if (removed || thresholdReached) return
            val remaining = clock.millisUntilPlayCount() ?: return
            if (remaining == 0L) {
                countPlay(clock.seconds(), SystemClock.elapsedRealtime())
            } else {
                // A 15 s checkpoint can land just before the threshold after buffering.
                // Wake once for this visit. Checkpoints still retry a failed server write.
                countWakeup = scope.launch {
                    delay(remaining)
                    if (!thresholdReached) countPlay(clock.seconds(), SystemClock.elapsedRealtime())
                }
            }
        }

        fun markSeek() {
            saved = PlayerResumeSyncPolicy.markSeekForResumeSave(saved, SystemClock.elapsedRealtime())
        }

        fun discard() {
            removed = true
            countWakeup?.cancel()
        }

        fun recordHistory(card: SceneCardModel) {
            if (removed || initialCard != null || card.id != sceneId) return
            initialCard = card
            saveHistory(PlaybackHistoryProgress(card.durationText, card.progress))
        }

        fun checkpoint(positionMs: Long, durationMs: Long, ended: Boolean) {
            if (removed) return
            val card = initialCard ?: return
            val next = playbackHistoryProgress(positionMs, durationMs, ended)
                ?: if (ended) PlaybackHistoryProgress(recordedHistory?.durationText ?: card.durationText, 1f) else return
            saveHistory(next, ended || isPlayerWatchedAtPosition(positionMs, durationMs))
        }

        private fun saveHistory(next: PlaybackHistoryProgress, completed: Boolean? = null) {
            val card = initialCard ?: return
            scope.launch {
                try {
                    // A slow server cannot block Room. Compare inside the lock so a rewind
                    // to an earlier value cannot be lost behind an in-flight update.
                    localWrites.write(library.storage.id, sceneId) { current ->
                        if (removed) return@write
                        val completionChanged = completed != null && completed != lastCompleted
                        if (recordedHistory == next && !completionChanged) return@write
                        if (recordedHistory == null) {
                            library.recordPlaybackHistory(
                                card.copy(durationText = next.durationText, progress = next.progress), openedAt,
                            )
                        } else if (!library.updatePlaybackHistory(sceneId, openedAt, next.durationText, next.progress)) {
                            // The entry was cleared, trimmed or replaced by a newer visit.
                            return@write
                        }
                        recordedHistory = next
                        if (completionChanged && !removed && current()) {
                            library.setSceneCompleted(sceneId, completed)
                            lastCompleted = completed
                        }
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    StashDebugLogBuffer.record("Player", "Playback history write failed")
                }
            }
        }

        fun flush(player: Player, reason: PlayerResumeSaveReason) {
            if (removed) return
            // Snapshot the real decoder once, before it can be replaced or released.
            val now = SystemClock.elapsedRealtime()
            val position = player.currentPosition.coerceAtLeast(0L)
            val duration = player.duration.coerceAtLeast(0L)
            val ended = player.playbackState == Player.STATE_ENDED
            val playing = player.isPlaying
            val elapsed = clock.seconds()
            checkpoint(position, duration, ended)
            countPlay(elapsed, now)
            scope.launch {
                writes.write(library.storage.id, sceneId) {
                    if (removed) return@write
                    val decision = PlayerResumeSyncPolicy.resolveResumeSave(
                        saved, reason, true, playing, position, duration, elapsed, now,
                    )
                    val payload = decision.payload
                    try {
                        if (payload != null) {
                            client.saveActivity(sceneId, payload.resumeTimeSeconds, payload.playDurationSeconds)
                            saved = decision.state.copy(lastSeekAtMs = saved.lastSeekAtMs)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        // The next successful save includes the entire unacknowledged interval.
                        StashDebugLogBuffer.record("Player", "Playback activity write failed")
                    }
                }
            }
        }

        private fun countPlay(elapsed: Double, now: Long) {
            if (counted || removed) return
            if (elapsed >= PLAYER_ADD_PLAY_MIN_PLAY_SECONDS) thresholdReached = true
            val attempt = PlayerSceneAddPlaySyncPolicy.resolveAttempt(counts, key, elapsed, now)
            counts = attempt.state
            if (!attempt.shouldCallAddPlay) return
            scope.launch {
                try {
                    client.addPlay(sceneId)
                    counts = PlayerSceneAddPlaySyncPolicy.markSucceeded(counts, key, SystemClock.elapsedRealtime())
                    counted = true
                } catch (cancelled: CancellationException) {
                    counts = PlayerSceneAddPlaySyncPolicy.markFailed(counts, key)
                    throw cancelled
                } catch (_: Exception) {
                    counts = PlayerSceneAddPlaySyncPolicy.markFailed(counts, key)
                    StashDebugLogBuffer.record("Player", "Play count write failed")
                }
            }
        }
    }
}
