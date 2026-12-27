package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.core.model.StashDateRange
import gomeng.dev.stashplayer.core.model.StashDurationRange
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryNumberRange
import gomeng.dev.stashplayer.core.model.StashImageFileType
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashMediaFormatFilter
import gomeng.dev.stashplayer.core.model.StashPlaybackState
import gomeng.dev.stashplayer.core.model.StashRatingRange
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashVideoFileType
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.StashVideoResolution
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.normalizeStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities

internal fun serverSortForStashVideoFilters(
    baseSort: String,
    videoFilter: StashVideoFilterState,
    randomSeed: Int? = null,
    supportsRandomSort: Boolean = true,
): String {
    val isRandomRequested = videoFilter.randomShuffle || baseSort == "random"
    if (!supportsRandomSort || !isRandomRequested) return baseSort
    val seed = normalizeStashRandomSortSeed(
        randomSeed ?: videoFilter.randomShuffleSeed ?: if (baseSort == "random") 0 else nextStashRandomSortSeed(),
    )
    return "random_$seed"
}

internal fun StashVideoFilterState.toGraphQlSceneFilterOrNull(): Map<String, Any?>? = buildMap {
    tags.takeIf { it.isNotEmpty() }?.let { selectedTags ->
        put(
            "tags",
            mapOf(
                "value" to selectedTags.map { it.id },
                "modifier" to "INCLUDES_ALL",
            ),
        )
    }
    dateRange?.toDateCriterionOrNull()?.let { put("date", it) }
    durationRange?.toIntCriterionOrNull()?.let { put("duration", it) }
    ratingRange?.toRatingCriterionOrNull()?.let { put("rating100", it) }
    oCounterFilter?.toGraphQlCriterionOrNull()?.let { criterion ->
        put("o_counter", criterion)
    }
    playbackState?.let { state ->
        when (state) {
            StashPlaybackState.Watched -> put("play_count", mapOf("value" to 0, "modifier" to "GREATER_THAN"))
            StashPlaybackState.Unwatched -> {
                put("play_count", mapOf("value" to 0, "modifier" to "EQUALS"))
                put("resume_time", mapOf("value" to 0, "modifier" to "EQUALS"))
            }
            StashPlaybackState.Resumable -> put("resume_time", mapOf("value" to 0, "modifier" to "GREATER_THAN"))
        }
    }
    mediaFormat.toGraphQlCriteria().forEach { (key, value) -> put(key, value) }
}.takeIf { it.isNotEmpty() }

private fun StashDateRange.toDateCriterionOrNull(): Map<String, Any?>? = rangeCriterion(
    value = start?.takeIf { it.isNotBlank() },
    value2 = end?.takeIf { it.isNotBlank() },
)

private fun StashDurationRange.toIntCriterionOrNull(): Map<String, Any?>? = rangeCriterion(
    value = minSeconds,
    value2 = maxSeconds,
)

private fun StashRatingRange.toRatingCriterionOrNull(): Map<String, Any?>? = when {
    min != null && max != null -> mapOf("value" to min, "value2" to max, "modifier" to "BETWEEN")
    min != null -> mapOf("value" to (min - 1).coerceAtLeast(0), "modifier" to "GREATER_THAN")
    max != null -> mapOf("value" to (max + 1).coerceAtMost(101), "modifier" to "LESS_THAN")
    else -> null
}

private fun <T : Any> rangeCriterion(value: T?, value2: T?): Map<String, Any?>? = when {
    value != null && value2 != null -> mapOf("value" to value, "value2" to value2, "modifier" to "BETWEEN")
    value != null -> mapOf("value" to value, "modifier" to "GREATER_THAN")
    value2 != null -> mapOf("value" to value2, "modifier" to "LESS_THAN")
    else -> null
}

private fun StashMediaFormatFilter.toGraphQlCriteria(): Map<String, Any?> = buildMap {
    resolution?.toGraphQlAtLeastResolutionCriterion()?.let { criterion ->
        put("resolution", criterion)
    }
    fileTypes.takeIf { it.isNotEmpty() }?.let { types ->
        put("path", mapOf("value" to types.toFileExtensionRegex(), "modifier" to "MATCHES_REGEX"))
    }
}

internal fun StashGalleryFilterState.toGraphQlGalleryFilterOrNull(): Map<String, Any?>? = buildMap {
    text.title.toTextCriterionOrNull()?.let { put("title", it) }
    text.details.toTextCriterionOrNull()?.let { put("details", it) }
    text.code.toTextCriterionOrNull()?.let { put("code", it) }
    text.photographer.toTextCriterionOrNull()?.let { put("photographer", it) }
    text.path.toTextCriterionOrNull()?.let { put("path", it) }
    text.url.toTextCriterionOrNull()?.let { put("url", it) }
    text.checksum.toTextCriterionOrNull()?.let { put("checksum", it) }
    dateRange?.toDateCriterionOrNull()?.let { put("date", it) }
    createdAtRange?.toDateCriterionOrNull()?.let { put("created_at", it) }
    updatedAtRange?.toDateCriterionOrNull()?.let { put("updated_at", it) }
    ratingRange?.toRatingCriterionOrNull()?.let { put("rating100", it) }
    organized?.let { put("organized", it) }
    isZip?.let { put("is_zip", it) }
    hasChapters?.let { put("has_chapters", it) }
    imageCountRange?.toIntCriterionOrNull()?.let { put("image_count", it) }
    fileCountRange?.toIntCriterionOrNull()?.let { put("file_count", it) }
    tagCountRange?.toIntCriterionOrNull()?.let { put("tag_count", it) }
    averageResolution?.toGraphQlAtLeastResolutionCriterion()?.let { put("average_resolution", it) }
    tags.toGalleryEntityCriterionOrNull()?.let { put("tags", it) }
    studios.toGalleryEntityCriterionOrNull()?.let { put("studios", it) }
    performers.toGalleryEntityCriterionOrNull()?.let { put("performers", it) }
    scenes.toGalleryEntityCriterionOrNull()?.let { put("scenes", it) }
    parentFolders.toGalleryEntityCriterionOrNull()?.let { put("parent_folder", it) }
}.takeIf { it.isNotEmpty() }

internal fun StashImageFilterState.toGraphQlImageFilterOrNull(): Map<String, Any?>? = buildMap {
    text.title.toTextCriterionOrNull()?.let { put("title", it) }
    text.details.toTextCriterionOrNull()?.let { put("details", it) }
    text.code.toTextCriterionOrNull()?.let { put("code", it) }
    text.photographer.toTextCriterionOrNull()?.let { put("photographer", it) }
    text.path.toTextCriterionOrNull()?.let { put("path", it) }
    text.url.toTextCriterionOrNull()?.let { put("url", it) }
    text.checksum.toTextCriterionOrNull()?.let { put("checksum", it) }
    dateRange?.toDateCriterionOrNull()?.let { put("date", it) }
    createdAtRange?.toDateCriterionOrNull()?.let { put("created_at", it) }
    updatedAtRange?.toDateCriterionOrNull()?.let { put("updated_at", it) }
    ratingRange?.toRatingCriterionOrNull()?.let { put("rating100", it) }
    organized?.let { put("organized", it) }
    oCounterRange?.toIntCriterionOrNull()?.let { put("o_counter", it) }
    resolution?.toGraphQlAtLeastResolutionCriterion()?.let { put("resolution", it) }
    orientations.takeIf { it.isNotEmpty() }?.let { values ->
        put("orientation", mapOf("value" to values.distinct().map { it.serverValue }))
    }
    val fileTypePathCriterion = fileTypes.takeIf { it.isNotEmpty() }?.let { types ->
        mapOf("value" to types.distinct().toImageFileExtensionRegex(), "modifier" to "MATCHES_REGEX")
    }
    if (fileTypePathCriterion != null) {
        if (containsKey("path")) {
            put("AND", mapOf("path" to fileTypePathCriterion))
        } else {
            put("path", fileTypePathCriterion)
        }
    }
    fileCountRange?.toIntCriterionOrNull()?.let { put("file_count", it) }
    tagCountRange?.toIntCriterionOrNull()?.let { put("tag_count", it) }
    performerCountRange?.toIntCriterionOrNull()?.let { put("performer_count", it) }
    performerAgeRange?.toIntCriterionOrNull()?.let { put("performer_age", it) }
    performerFavorite?.let { put("performer_favorite", it) }
    tags.toGalleryEntityCriterionOrNull()?.let { put("tags", it) }
    performerTags.toGalleryEntityCriterionOrNull()?.let { put("performer_tags", it) }
    studios.toGalleryEntityCriterionOrNull()?.let { put("studios", it) }
    performers.toGalleryEntityCriterionOrNull()?.let { put("performers", it) }
    galleries.toGalleryEntityCriterionOrNull()?.let { put("galleries", it) }
}.takeIf { it.isNotEmpty() }

private fun List<StashSelectedEntity>.toGalleryEntityCriterionOrNull(): Map<String, Any?>? {
    val ids = normalizedGalleryEntities().map { it.id }
    return ids.takeIf { it.isNotEmpty() }?.let { value ->
        mapOf("value" to value, "modifier" to "INCLUDES")
    }
}

private fun String.toTextCriterionOrNull(): Map<String, Any?>? = trim()
    .takeIf { it.isNotBlank() }
    ?.let { value -> mapOf("value" to value, "modifier" to "INCLUDES") }

private fun StashGalleryNumberRange.toIntCriterionOrNull(): Map<String, Any?>? = rangeCriterion(
    value = min,
    value2 = max,
)

private fun StashVideoResolution.toGraphQlAtLeastResolutionCriterion(): Map<String, Any?> = when (this) {
    StashVideoResolution.P480 -> mapOf("value" to "STANDARD", "modifier" to "EQUALS")
    StashVideoResolution.P720 -> mapOf("value" to "STANDARD", "modifier" to "GREATER_THAN")
    StashVideoResolution.P1080 -> mapOf("value" to "STANDARD_HD", "modifier" to "GREATER_THAN")
    StashVideoResolution.P1440 -> mapOf("value" to "FULL_HD", "modifier" to "GREATER_THAN")
    StashVideoResolution.P4K -> mapOf("value" to "QUAD_HD", "modifier" to "GREATER_THAN")
}

private fun List<StashVideoFileType>.toFileExtensionRegex(): String = joinToString(
    separator = "|",
    prefix = """(?i)\.(""",
    postfix = ")$",
) { it.id.lowercase() }

private fun List<StashImageFileType>.toImageFileExtensionRegex(): String = joinToString(
    separator = "|",
    prefix = """(?i)\.(""",
    postfix = ")$",
) { it.id.lowercase() }
