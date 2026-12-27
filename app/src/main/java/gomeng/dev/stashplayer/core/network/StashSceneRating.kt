package gomeng.dev.stashplayer.core.network

internal fun buildSceneRatingUpdateVariables(sceneId: String, rating100: Int?): Map<String, Any?> = mapOf(
    "input" to mapOf(
        "id" to sceneId,
        "rating100" to rating100?.coerceIn(0, 100),
    ),
)

internal fun parseSceneRatingUpdateResponse(json: String): Boolean =
    !parseMutationData(json)?.sceneUpdate?.id.isNullOrBlank()

internal fun parseSceneAddOResponse(json: String): Int =
    parseMutationData(json)?.sceneAddO?.count?.coerceAtLeast(0)
        ?: error("Stash did not return O-counter update.")
