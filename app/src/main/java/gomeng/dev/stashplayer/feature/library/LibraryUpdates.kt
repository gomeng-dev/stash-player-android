package gomeng.dev.stashplayer.feature.library

import gomeng.dev.stashplayer.app.EditedScene
import gomeng.dev.stashplayer.core.model.SceneCardModel

/** A server change can arrive while this screen is parked behind the player. */
internal fun List<SceneCardModel>.withLibraryUpdates(
    edits: Map<String, EditedScene>,
    deletedIds: Set<String>,
): List<SceneCardModel> {
    if (edits.isEmpty() && deletedIds.isEmpty()) return this
    return mapNotNull { scene ->
        if (scene.id in deletedIds) return@mapNotNull null
        val edit = edits[scene.id] ?: return@mapNotNull scene
        scene.copy(title = edit.title, tagChips = edit.tags)
    }
}
