package gomeng.dev.stashplayer.core.network

internal fun buildImageRatingUpdateVariables(imageId: String, rating100: Int?): Map<String, Any?> = mapOf(
    "input" to mapOf(
        "id" to imageId.trim(),
        "rating100" to rating100?.coerceIn(0, 100),
    ),
)

internal fun parseImageRatingUpdateResponse(json: String): Boolean =
    !parseMutationData(json)?.imageUpdate?.id.isNullOrBlank()

internal fun parseImageOCounterMutationResponse(json: String, mutationName: String): Int {
    val data = parseMutationData(json)
    val count = when (mutationName) {
        "imageIncrementO" -> data?.imageIncrementO
        "imageDecrementO" -> data?.imageDecrementO
        "imageResetO" -> data?.imageResetO
        else -> null
    }
    return count?.coerceAtLeast(0) ?: error("Stash did not return image O-counter update.")
}
