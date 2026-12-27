package gomeng.dev.stashplayer.core.network

import com.squareup.moshi.Json
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryChapterModel
import gomeng.dev.stashplayer.core.model.GalleryFileInfoModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryLinkedGalleryModel
import gomeng.dev.stashplayer.core.model.GalleryLinkedSceneModel
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryPage
import gomeng.dev.stashplayer.core.model.StashImagePage
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.model.toStashDisplayPathOrNull

fun parseFindGalleriesPageResponse(json: String): StashGalleryPage {
    val envelope = parseJson<FindGalleriesEnvelope>(json)
    envelope.throwIfErrors()
    val result = envelope.data?.findGalleries
    return StashGalleryPage(
        galleries = result?.galleries.orEmpty().map { it.toCard() },
        totalCount = result?.count ?: result?.galleries.orEmpty().size,
    )
}

fun parseFindGalleryDetailResponse(json: String): StashGalleryDetailModel? {
    val envelope = parseJson<FindGalleryEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findGallery?.toDetail()
}

fun parseFindImagesPageResponse(json: String): StashImagePage {
    val envelope = parseJson<FindImagesEnvelope>(json)
    envelope.throwIfErrors()
    val result = envelope.data?.findImages
    return StashImagePage(
        images = result?.images.orEmpty().map { it.toImage() },
        totalCount = result?.count ?: result?.images.orEmpty().size,
    )
}

private data class FindGalleriesEnvelope(
    val data: FindGalleriesData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindGalleriesData(val findGalleries: ApiFindGalleries? = null)
private data class ApiFindGalleries(
    val count: Int? = null,
    val galleries: List<ApiGallery> = emptyList(),
)

private data class FindGalleryEnvelope(
    val data: FindGalleryData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindGalleryData(val findGallery: ApiGallery? = null)

private data class FindImagesEnvelope(
    val data: FindImagesData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindImagesData(val findImages: ApiFindImages? = null)

private data class ApiFindImages(
    val count: Int? = null,
    val images: List<ApiImage> = emptyList(),
)

private data class ApiGalleryScene(val id: String, val title: String? = null)

private data class ApiGallery(
    val id: String,
    val title: String? = null,
    val date: String? = null,
    val rating100: Int? = null,
    @Json(name = "image_count") val imageCount: Int? = null,
    @Json(name = "file_count") val fileCount: Int? = null,
    val details: String? = null,
    val code: String? = null,
    val photographer: String? = null,
    val organized: Boolean? = null,
    @Json(name = "performer_count") val performerCount: Int? = null,
    @Json(name = "scene_count") val sceneCount: Int? = null,
    val studio: ApiStudio? = null,
    val tags: List<ApiTag> = emptyList(),
    val performers: List<ApiNamedEntity> = emptyList(),
    val scenes: List<ApiGalleryScene> = emptyList(),
    val folder: ApiGalleryFolder? = null,
    val files: List<ApiGalleryFile> = emptyList(),
    val chapters: List<ApiGalleryChapter> = emptyList(),
    val paths: ApiGalleryPaths? = null,
) {
    fun toCard(): GalleryCardModel = GalleryCardModel(
        id = id,
        title = displayTitle(),
        coverUrl = paths?.cover?.trim()?.takeIf { it.isNotBlank() },
        previewUrl = paths?.preview?.trim()?.takeIf { it.isNotBlank() },
        imageCount = imageCount,
        date = date?.trim()?.takeIf { it.isNotBlank() },
        studio = studio?.name?.trim()?.takeIf { it.isNotBlank() },
        rating100 = rating100,
        details = details?.trim()?.takeIf { it.isNotBlank() },
        organized = organized,
        performerCount = performerCount ?: performers.size,
        sceneCount = sceneCount ?: scenes.size,
        tagChips = tags.mapNotNull { it.toSceneCardTagChipOrNull() },
        performerChips = performers.mapNotNull { it.toSceneCardChipOrNull() },
        sceneChips = scenes.mapNotNull { it.toGallerySceneChipOrNull() },
    )

    fun toDetail(): StashGalleryDetailModel = StashGalleryDetailModel(
        gallery = toCard(),
        code = code?.trim()?.takeIf { it.isNotBlank() },
        photographer = photographer?.trim()?.takeIf { it.isNotBlank() },
        fileCount = fileCount ?: files.size,
        linkedScenes = scenes.mapNotNull { it.toLinkedGallerySceneOrNull() },
        files = files.mapNotNull { it.toFileInfoOrNull() },
        chapters = chapters.mapNotNull { it.toChapterOrNull() },
        path = folder?.path?.toStashDisplayPathOrNull()
            ?: files.firstNotNullOfOrNull { it.path?.toStashDisplayPathOrNull() },
    )

    private fun displayTitle(): String = title?.trim()?.takeIf { it.isNotBlank() }
        ?: folder?.displayNameOrNull()
        ?: files.firstNotNullOfOrNull { it.displayFileNameOrNull() }
        ?: id
}

private data class ApiGalleryFolder(
    val path: String? = null,
    val basename: String? = null,
) {
    fun displayNameOrNull(): String? = basename?.toStashDisplayFileNameOrNull()
        ?: path?.toStashFileNameOrNull()
}

private data class ApiGalleryFile(
    val path: String? = null,
    val basename: String? = null,
    val size: Long? = null,
) {
    fun displayFileNameOrNull(): String? = basename?.toStashDisplayFileNameOrNull()
        ?: path?.toStashFileNameOrNull()

    fun toFileInfoOrNull(): GalleryFileInfoModel? {
        val fileName = displayFileNameOrNull() ?: return null
        return GalleryFileInfoModel(
            fileName = fileName,
            sizeBytes = size,
        )
    }
}

private data class ApiGalleryChapter(
    val id: String? = null,
    val title: String? = null,
    @Json(name = "image_index") val imageIndex: Int? = null,
) {
    fun toChapterOrNull(): GalleryChapterModel? {
        val normalizedTitle = title?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return GalleryChapterModel(
            id = id?.trim()?.takeIf { it.isNotBlank() } ?: normalizedTitle,
            title = normalizedTitle,
            imageIndex = imageIndex ?: 0,
        )
    }
}

private data class ApiGalleryPaths(
    val cover: String? = null,
    val preview: String? = null,
)

private data class ApiImage(
    val id: String,
    val title: String? = null,
    val date: String? = null,
    val rating100: Int? = null,
    val details: String? = null,
    val photographer: String? = null,
    val organized: Boolean? = null,
    @Json(name = "o_counter") val oCounter: Int? = null,
    val paths: ApiImagePaths? = null,
    @Json(name = "visual_files") val visualFiles: List<ApiImageVisualFile> = emptyList(),
    val studio: ApiStudio? = null,
    val tags: List<ApiTag> = emptyList(),
    val performers: List<ApiNamedEntity> = emptyList(),
    val galleries: List<ApiImageGallery> = emptyList(),
) {
    fun toImage(): GalleryImageModel {
        val visualFile = visualFiles.firstOrNull()
        return GalleryImageModel(
            id = id,
            title = displayTitle(),
            thumbnailUrl = paths?.thumbnail?.trim()?.takeIf { it.isNotBlank() },
            previewUrl = paths?.preview?.trim()?.takeIf { it.isNotBlank() },
            imageUrl = paths?.image?.trim()?.takeIf { it.isNotBlank() },
            date = date?.trim()?.takeIf { it.isNotBlank() },
            studio = studio?.name?.trim()?.takeIf { it.isNotBlank() },
            rating100 = rating100,
            width = visualFile?.width,
            height = visualFile?.height,
            sizeBytes = visualFile?.size,
            tagChips = tags.mapNotNull { it.toSceneCardTagChipOrNull() },
            performerChips = performers.mapNotNull { it.toSceneCardChipOrNull() },
            linkedGalleries = galleries.mapNotNull { it.toLinkedGalleryOrNull() },
            details = details?.trim()?.takeIf { it.isNotBlank() },
            photographer = photographer?.trim()?.takeIf { it.isNotBlank() },
            organized = organized,
            oCounter = oCounter,
            fileName = visualFile?.displayFileNameOrNull(),
            filePath = visualFile?.displayPathOrNull(),
        )
    }

    private fun displayTitle(): String = title?.trim()?.takeIf { it.isNotBlank() }
        ?: visualFiles.firstNotNullOfOrNull { it.displayFileNameOrNull() }
        ?: id
}

private data class ApiImagePaths(
    val thumbnail: String? = null,
    val preview: String? = null,
    val image: String? = null,
)

private data class ApiImageGallery(
    val id: String? = null,
    val title: String? = null,
) {
    fun toLinkedGalleryOrNull(): GalleryLinkedGalleryModel? {
        val normalizedId = id?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val normalizedTitle = normalizeStashVideoFilterText(title.orEmpty()).takeIf { it.isNotBlank() } ?: normalizedId
        return GalleryLinkedGalleryModel(id = normalizedId, title = normalizedTitle)
    }
}

private data class ApiImageVisualFile(
    val path: String? = null,
    val basename: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val size: Long? = null,
) {
    fun displayFileNameOrNull(): String? = basename?.toStashDisplayFileNameOrNull()
        ?: path?.toStashFileNameOrNull()

    fun displayPathOrNull(): String? = path?.toStashDisplayPathOrNull()
}

private fun ApiNamedEntity.toSceneCardChipOrNull(): SceneCardTagChip? {
    val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedName)
}

private fun ApiGalleryScene.toGallerySceneChipOrNull(): SceneCardTagChip? {
    val normalizedTitle = normalizeStashVideoFilterText(title.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedTitle)
}

private fun ApiGalleryScene.toLinkedGallerySceneOrNull(): GalleryLinkedSceneModel? {
    val normalizedTitle = normalizeStashVideoFilterText(title.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return GalleryLinkedSceneModel(id = id, title = normalizedTitle)
}
