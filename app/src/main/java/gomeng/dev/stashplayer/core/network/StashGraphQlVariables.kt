package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState

internal fun buildTagCreateVariables(name: String): Map<String, Any?> = mapOf(
    "input" to mapOf("name" to name.trim().ifBlank { SHORTS_TAG_NAME }),
)

internal fun buildSceneTagUpdateVariables(
    sceneId: String,
    existingTagIds: List<String>,
    shortsTagId: String,
): Map<String, Any?> = buildSceneTagsReplaceVariables(
    sceneId = sceneId,
    tagIds = existingTagIds + shortsTagId,
)

internal fun buildSceneTagsReplaceVariables(
    sceneId: String,
    tagIds: List<String>,
): Map<String, Any?> = mapOf(
    "input" to mapOf(
        "id" to sceneId,
        "tag_ids" to tagIds
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct(),
    ),
)

internal fun buildConfigureCreateGalleriesFromFoldersVariables(enabled: Boolean): Map<String, Any?> = mapOf(
    "input" to mapOf("createGalleriesFromFolders" to enabled),
)

internal fun buildMetadataScanVariables(
    options: StashScanOptions = StashScanOptions(),
    paths: List<String>? = null,
): Map<String, Any?> {
    require(paths == null || (paths.isNotEmpty() && paths.all(::isValidStashScanPath))) {
        "Selective scan requires non-empty paths"
    }
    return mapOf(
        "input" to buildMap {
            paths?.distinct()?.let { put("paths", it) }
            put("scanGenerateCovers", options.scanGenerateCovers)
            put("scanGeneratePreviews", options.scanGeneratePreviews)
            put("scanGenerateImagePreviews", options.scanGenerateImagePreviews)
            put("scanGenerateSprites", options.scanGenerateSprites)
            put("scanGeneratePhashes", options.scanGeneratePhashes)
            put("scanGenerateThumbnails", options.scanGenerateThumbnails)
            put("scanGenerateImagePhashes", options.scanGenerateImagePhashes)
            put("scanGenerateClipPreviews", options.scanGenerateClipPreviews)
            put("rescan", options.rescan)
        },
    )
}

internal fun buildConfigureScanOptionsVariables(options: StashScanOptions): Map<String, Any?> = mapOf(
    "key" to "taskDefaults.scan",
    "value" to buildMetadataScanVariables(options).getValue("input"),
)

internal fun buildDirectoryVariables(path: String): Map<String, Any?> = mapOf("path" to path)

internal fun buildStashTagMetadataGenerateVariables(sceneId: String): Map<String, Any?> = mapOf(
    "input" to mapOf(
        "sprites" to true,
        "sceneIDs" to listOf(sceneId.trim()),
        "overwrite" to true,
    ),
)

internal fun buildFindJobVariables(jobId: String): Map<String, Any?> = mapOf(
    "input" to mapOf("id" to jobId.trim()),
)

internal fun buildFindScenesVariables(
    perPage: Int,
    page: Int,
    query: String?,
    sort: String,
    direction: StashSortDirection,
    videoFilter: StashVideoFilterState = StashVideoFilterState(),
): Map<String, Any?> = buildMap {
    put("perPage", perPage)
    put("page", page.coerceAtLeast(1))
    put("q", query?.trim()?.takeIf { it.isNotBlank() })
    put("sort", sort)
    put("direction", direction.graphQlValue)
    put("sceneFilter", videoFilter.toGraphQlSceneFilterOrNull())
}

internal fun buildFindGalleriesVariables(
    perPage: Int,
    page: Int,
    query: String?,
    sort: String,
    direction: StashSortDirection,
    galleryFilter: StashGalleryFilterState = StashGalleryFilterState(),
): Map<String, Any?> = buildMap {
    put("perPage", perPage)
    put("page", page.coerceAtLeast(1))
    put("q", query?.trim()?.takeIf { it.isNotBlank() })
    put("sort", sort)
    put("direction", direction.graphQlValue)
    put("galleryFilter", galleryFilter.toGraphQlGalleryFilterOrNull())
}

internal fun buildFindGalleryImagesVariables(
    galleryId: String,
    perPage: Int,
    page: Int,
    sort: String,
    direction: StashSortDirection,
): Map<String, Any?> = buildFindImagesVariables(
    perPage = perPage,
    page = page,
    query = null,
    sort = sort,
    direction = direction,
    imageFilter = StashImageFilterState(
        galleries = listOf(StashSelectedEntity(id = galleryId.trim(), name = galleryId.trim())),
    ),
)

internal fun buildFindImagesVariables(
    perPage: Int,
    page: Int,
    query: String?,
    sort: String,
    direction: StashSortDirection,
    imageFilter: StashImageFilterState = StashImageFilterState(),
): Map<String, Any?> = mapOf(
    "perPage" to perPage,
    "page" to page.coerceAtLeast(1),
    "q" to query?.trim()?.takeIf { it.isNotBlank() },
    "sort" to sort,
    "direction" to direction.graphQlValue,
    "imageFilter" to imageFilter.toGraphQlImageFilterOrNull(),
)

internal fun buildFindGalleryDetailVariables(galleryId: String): Map<String, Any?> = mapOf(
    "id" to galleryId.trim(),
)

internal fun buildFindTagsVariables(
    perPage: Int,
    page: Int,
    query: String?,
): Map<String, Any?> = mapOf(
    "perPage" to perPage,
    "page" to page.coerceAtLeast(1),
    "q" to query?.trim()?.takeIf { it.isNotBlank() },
    "sort" to "name",
    "direction" to StashSortDirection.Asc.graphQlValue,
)
