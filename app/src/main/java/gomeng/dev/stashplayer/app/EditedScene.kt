package gomeng.dev.stashplayer.app

import androidx.compose.runtime.compositionLocalOf
import gomeng.dev.stashplayer.core.model.SceneCardTagChip

// Only edits acknowledged by the active server are overlaid on already loaded pages.
internal data class EditedScene(
    val id: String,
    val title: String,
    val tags: List<SceneCardTagChip>,
    val revision: Long,
)

internal val LocalEditedScenes = compositionLocalOf<Map<String, EditedScene>> { emptyMap() }
