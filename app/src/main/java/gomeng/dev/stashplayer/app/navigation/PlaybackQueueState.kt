package gomeng.dev.stashplayer.app.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import java.io.IOException

/** One instance belongs to a single account's navigation tree. */
internal class PlaybackQueueState(
    private val save: (PlayerPlaybackQueue) -> Unit,
) {
    var current by mutableStateOf(PlayerPlaybackQueue.Empty)
        private set
    private var edited = false

    suspend fun restore(read: suspend () -> PlayerPlaybackQueue?) {
        val queue = try {
            read()
        } catch (_: IOException) {
            return
        }
        // A read never writes back. A failed or unrecognized snapshot may be recoverable later.
        if (!edited && queue != null) current = queue
    }

    fun update(queue: PlayerPlaybackQueue) {
        if (current == queue) return
        edited = true
        current = queue
        save(queue)
    }
}
