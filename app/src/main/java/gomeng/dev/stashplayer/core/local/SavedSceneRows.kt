package gomeng.dev.stashplayer.core.local

import gomeng.dev.stashplayer.core.model.SceneCardModel
import java.util.WeakHashMap

/**
 * Two inserts can share a millisecond, including after a delete. Give each insertion a distinct
 * createdAt while keeping the requested favorite order (updatedAt) and list position. The clock
 * belongs to the open database, shared by all screens that can act on the same undo notice.
 */
internal class SavedSceneRows {
    private var last = 0L
    val favoriteRemovals = PendingSceneRemovals()
    val watchLaterRemovals = PendingSceneRemovals()

    @Synchronized
    private fun reserve(at: Long, count: Int = 1): Long {
        last = maxOf(at, Math.addExact(last, count.toLong()))
        return last
    }

    fun favorite(scene: SceneCardModel, at: Long): LocalFavoriteSceneEntity =
        scene.toFavoriteEntity(at, insertedAt = reserve(at))

    fun listItem(scene: SceneCardModel, type: LocalSceneListType, at: Long): LocalSceneListItemEntity =
        scene.toListItemEntity(type, at, insertedAt = reserve(at))

    fun queue(scenes: List<SceneCardModel>, at: Long): List<LocalSceneListItemEntity> {
        val distinct = scenes.distinctBy { it.id }
        if (distinct.isEmpty()) return emptyList()
        val head = reserve(at, distinct.size)
        return distinct.mapIndexed { index, scene ->
            scene.toListItemEntity(LocalSceneListType.Queue, at - index, insertedAt = head - index)
        }
    }
}

/**
 * A missing row cannot distinguish an untouched removal from a later deletion. All access is
 * serialized by the database's write transaction. Only live undo callbacks retain their keys.
 */
internal class PendingSceneRemovals {
    private val pending = WeakHashMap<Any, String>()

    fun invalidate(sceneId: String) {
        pending.values.remove(sceneId)
    }

    fun invalidateAll(sceneIds: Set<String>) {
        pending.values.removeAll(sceneIds)
    }

    fun remember(sceneId: String, insert: suspend () -> Boolean): suspend () -> Boolean {
        invalidate(sceneId)
        val key = Any()
        pending[key] = sceneId
        return {
            if (key !in pending) false else insert().also { pending.remove(key) }
        }
    }
}
