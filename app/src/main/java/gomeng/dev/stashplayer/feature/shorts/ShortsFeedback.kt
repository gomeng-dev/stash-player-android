package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.runtime.mutableStateMapOf
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.StashLocalLibraryRepository
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.toggleShortsExplicitFeedback
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** A tap is visible immediately. An older Room emission cannot erase a newer reaction. */
internal class ShortsFeedback(
    private val scope: CoroutineScope,
    private val library: StashLocalLibraryRepository,
    private val client: StashGraphQlClient?,
    private val notify: (Int) -> Unit,
) {
    private data class Change(
        val feedback: ShortsExplicitFeedback,
        val version: Long,
        val written: Boolean = false,
    )

    private var version = 0L
    private val writes = Mutex()
    private val changes = mutableStateMapOf<String, Change>()
    private val tags = mutableStateMapOf<String, Boolean>()
    private val tagging = mutableSetOf<String>()
    private val deleted = mutableSetOf<String>()

    val tagUpdates: Map<String, Boolean> get() = tags
    val versions get() = changes.toMap().mapValues { (_, change) -> change.version to change.written }

    fun merge(item: ShortsFeedItem, saved: ShortsExplicitFeedback): ShortsFeedItem {
        val id = item.scene.id
        val pending = changes[id]
        if (pending?.written == true && pending.feedback == saved) changes.remove(id)
        return item.copy(explicitFeedback = pending?.feedback ?: saved)
    }

    fun forget(id: String) {
        deleted += id
        changes.remove(id)
        tags.remove(id)
    }

    fun toggle(item: ShortsFeedItem, requested: ShortsExplicitFeedback) {
        val scene = item.scene
        val id = scene.id
        if (id in deleted) return
        val current = changes[id]?.feedback ?: item.explicitFeedback
        val change = Change(toggleShortsExplicitFeedback(current, requested), ++version)
        changes[id] = change
        scope.launch {
            try {
                writes.withLock {
                    if (changes[id]?.version != change.version) return@launch
                    library.setShortsExplicitFeedback(scene, change.feedback)
                    if (changes[id]?.version != change.version) return@launch
                    changes[id] = change.copy(written = true)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (changes[id]?.version == change.version) {
                    changes.remove(id)
                    notify(R.string.playback_feedback_error)
                }
                return@launch
            }
            if (change.feedback == ShortsExplicitFeedback.Liked && id !in deleted) addTag(scene)
        }
    }

    private suspend fun addTag(scene: SceneCardModel) {
        val server = client ?: return
        // Unliking only changes the local recommendation signal. The server keeps the
        // tag, so another like must not replace newer server tags with this stale card.
        if (tags[scene.id] == true || !tagging.add(scene.id)) return
        val saved = try {
            server.ensureShortsTagOnScene(scene)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        } finally {
            tagging.remove(scene.id)
        }
        if (scene.id !in deleted) {
            tags[scene.id] = saved
            if (!saved) notify(R.string.playback_shorts_tag_error)
        }
    }
}
