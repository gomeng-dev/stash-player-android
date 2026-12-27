package gomeng.dev.stashplayer.core.model

import kotlin.math.abs
import kotlin.math.roundToInt

internal fun adjustedGridColumns(columns: Int, zoom: Float): Int = when {
    zoom < .73f -> columns + 1
    zoom > 1.32f -> columns - 1
    else -> columns
}.coerceIn(2, 4)

internal fun fastScrollIndex(fraction: Float, itemCount: Int): Int =
    ((itemCount - 1).coerceAtLeast(0) * fraction.coerceIn(0f, 1f)).roundToInt()

internal data class LibraryAnchor(val sceneId: String, val index: Int, val offset: Int)

internal fun orderedLibraryAnchors(visible: List<LibraryAnchor>, preferred: String?): List<LibraryAnchor> {
    val target = visible.firstOrNull { it.sceneId == preferred } ?: return visible
    return visible.sortedBy { abs(it.index - target.index) }
}

internal fun resolveLibraryAnchor(
    anchors: List<LibraryAnchor>,
    resultIds: List<String>,
): LibraryAnchor? {
    if (resultIds.isEmpty() || anchors.isEmpty()) return null
    for (anchor in anchors) {
        val index = resultIds.indexOf(anchor.sceneId)
        if (index >= 0) return anchor.copy(index = index)
    }
    val nearest = anchors.first().index.coerceIn(resultIds.indices)
    return LibraryAnchor(resultIds[nearest], nearest, 0)
}

internal fun discoverySuggestions(
    query: String,
    candidates: List<Pair<String, String>>,
    maxCount: Int = 8,
): List<Pair<String, String>> {
    val term = query.trim()
    if (term.isEmpty() || maxCount < 1) return emptyList()
    return candidates.asSequence()
        .filter { (text, _) -> text.contains(term, ignoreCase = true) }
        .distinctBy { (text, type) -> text.trim().lowercase() to type }
        .sortedBy { !it.first.startsWith(term, ignoreCase = true) }
        .take(maxCount)
        .toList()
}

internal fun videoSearchSuggestions(
    query: String,
    scenes: List<SceneCardModel>,
    titleLabel: String,
    tagLabel: String,
    tags: List<StashSelectedTag> = emptyList(),
): List<Pair<String, String>> {
    if (query.isBlank()) return emptyList()
    val tagNames = scenes.flatMap { scene -> scene.tagChips.map { it.label to tagLabel } } + tags.map { it.name to tagLabel }
    return discoverySuggestions(query, scenes.map { it.title to titleLabel }, 4) +
        discoverySuggestions(query, tagNames, 4)
}

internal fun List<SceneCardModel>.visibleForPlayback(hideCompleted: Boolean, completed: Set<String>): List<SceneCardModel> =
    if (hideCompleted && completed.isNotEmpty()) filterNot { it.id in completed } else this
