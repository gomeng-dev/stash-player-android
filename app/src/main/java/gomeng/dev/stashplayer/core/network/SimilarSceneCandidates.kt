package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarSceneSummary
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.ui.i18n.stashString

internal fun buildSimilarSceneCandidateVariables(
    tagIds: List<String>,
    perPage: Int,
): Map<String, Any?> = buildMap {
    val normalizedTagIds = tagIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    put("perPage", perPage.coerceIn(1, 50))
    put("page", 1)
    put("q", null)
    put("sort", "updated_at")
    put("direction", StashSortDirection.Desc.graphQlValue)
    put(
        "sceneFilter",
        normalizedTagIds.takeIf { it.isNotEmpty() }?.let { ids ->
            mapOf(
                "tags" to mapOf(
                    "value" to ids,
                    "modifier" to "INCLUDES",
                ),
            )
        },
    )
}

internal fun buildSimilarRecommendationsFromSceneCards(
    currentScene: StashScene,
    candidateScenes: List<SceneCardModel>,
    limit: Int,
): List<SimilarSceneRecommendation> {
    val safeLimit = limit.coerceIn(1, 50)
    val currentTagIds = currentScene.tags.map { it.id }.filter { it.isNotBlank() }.toSet()
    val currentTagLabelsById = currentScene.tags.associate { it.id to it.label }
    val currentStudio = currentScene.studioName?.trim()?.takeIf { it.isNotBlank() }

    return candidateScenes.asSequence()
        .filter { candidate -> candidate.id != currentScene.id }
        .distinctBy { it.id }
        .map { candidate ->
            val sharedTags = candidate.tagChips.filter { tag -> tag.id in currentTagIds }
            val sharedTagScore = if (currentTagIds.isNotEmpty()) {
                sharedTags.size.toDouble() / currentTagIds.size.toDouble()
            } else {
                0.0
            }
            val sameStudio = currentStudio != null && candidate.studio == currentStudio
            val score = when {
                sharedTags.isNotEmpty() -> 0.55 + sharedTagScore * 0.35 + if (sameStudio) 0.05 else 0.0
                sameStudio -> 0.45
                else -> 0.30
            }.coerceIn(0.0, 0.98)
            SimilarSceneRecommendation(
                sceneId = candidate.id,
                scene = SimilarSceneSummary(
                    id = candidate.id,
                    title = candidate.title,
                    thumbnailUrl = candidate.thumbnailUrl,
                    playCount = candidate.playCount,
                ),
                score = score,
                reasons = buildSimilarRecommendationReasons(
                    sharedTags = sharedTags.map { tag -> currentTagLabelsById[tag.id] ?: tag.label },
                    sameStudio = sameStudio,
                ),
            )
        }
        .sortedWith(compareByDescending<SimilarSceneRecommendation> { it.score }.thenBy { it.scene.title })
        .take(safeLimit)
        .toList()
}

private fun buildSimilarRecommendationReasons(
    sharedTags: List<String>,
    sameStudio: Boolean,
): List<String> = buildList {
    sharedTags.take(2).forEach { tag -> add(stashString(R.string.auto_kr_0175, tag)) }
    if (sameStudio) add(stashString(R.string.auto_kr_0176))
    if (isEmpty()) add(stashString(R.string.auto_kr_0048))
}
