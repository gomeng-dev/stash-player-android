package gomeng.dev.stashplayer.core.network

import android.net.Uri
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryChapterModel
import gomeng.dev.stashplayer.core.model.GalleryFileInfoModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryLinkedGalleryModel
import gomeng.dev.stashplayer.core.model.GalleryLinkedSceneModel
import gomeng.dev.stashplayer.core.model.SceneCardMetadataBadge
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryPage
import gomeng.dev.stashplayer.core.model.StashImagePage
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSelectedTag
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Locale

private val stashMoshi: Moshi = Moshi.Builder()
    .add(KotlinJsonAdapterFactory())
    .build()

data class StashScene(
    val id: String,
    val title: String,
    val streamCandidates: List<StashStreamCandidate>,
    val screenshotUrl: String? = null,
    val spriteVttUrl: String? = null,
    val spriteImageUrl: String? = null,
    val studioName: String? = null,
    val durationSeconds: Double? = null,
    val resumeTimeSeconds: Double? = null,
    val playCount: Int? = null,
    val oCounter: Int? = null,
    val rating100: Int? = null,
    val fileName: String? = null,
    val path: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val tags: List<SceneCardTagChip> = emptyList(),
    val captionBaseUrl: String? = null,
    val captions: List<StashSceneCaption> = emptyList(),
) {
    val preferredStream: StashStreamCandidate?
        get() = streamCandidates.firstOrNull()

    val streamUrl: String
        get() = preferredStream?.url.orEmpty()

    val streamMimeType: String?
        get() = preferredStream?.mimeType

    val streamLabel: String?
        get() = preferredStream?.displayLabel

    val streamSourceType: StashStreamSourceType?
        get() = preferredStream?.sourceType

    val streamSourceCategory: StashStreamSourceCategory?
        get() = preferredStream?.sourceCategory
}

data class StashSceneCaption(
    val languageCode: String,
    val captionType: String,
)

fun parseFindSceneResponse(json: String): StashScene? {
    val envelope = parseJson<FindSceneEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findScene?.toDomain()
}

data class StashSceneCardPage(
    val scenes: List<SceneCardModel>,
    val totalCount: Int,
)

data class StashServerLibrarySettings(
    val createGalleriesFromFolders: Boolean,
    val libraryPaths: List<String> = emptyList(),
    val scanOptions: StashScanOptions = StashScanOptions(),
)

enum class StashJobStatus {
    Ready,
    Running,
    Stopping,
    Finished,
    Failed,
    Cancelled,
    Missing,
}

data class StashJob(
    val id: String,
    val status: StashJobStatus,
    val description: String,
    val progress: Float?,
    val subTasks: List<String>,
    val error: String?,
)

fun parseJobQueueResponse(json: String): List<StashJob> {
    val envelope = parseJson<JobQueueEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.jobQueue.orEmpty().mapNotNull { it.toDomainOrNull() }
}

fun parseFindScenesResponse(json: String): List<SceneCardModel> {
    return parseFindScenesPageResponse(json).scenes
}

fun parseFindScenesPageResponse(json: String): StashSceneCardPage {
    val envelope = parseJson<FindScenesEnvelope>(json)
    envelope.throwIfErrors()
    val result = envelope.data?.findScenes
    return StashSceneCardPage(
        scenes = result?.scenes.orEmpty().map { it.toCard() },
        totalCount = result?.count ?: result?.scenes.orEmpty().size,
    )
}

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

fun parseFindTagsResponse(json: String): List<StashSelectedTag> {
    val envelope = parseJson<FindTagsEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findTags?.tags.orEmpty().mapNotNull { tag -> tag.toSelectedTagOrNull() }
}

fun parseFindStudiosResponse(json: String): List<StashSelectedEntity> {
    val envelope = parseJson<FindStudiosEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findStudios?.studios.orEmpty().mapNotNull { entity -> entity.toSelectedEntityOrNull() }
}

fun parseFindPerformersResponse(json: String): List<StashSelectedEntity> {
    val envelope = parseJson<FindPerformersEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findPerformers?.performers.orEmpty().mapNotNull { entity -> entity.toSelectedEntityOrNull() }
}

fun parseFindSceneEntitiesResponse(json: String): List<StashSelectedEntity> = parseFindScenesPageResponse(json).scenes
    .map { scene -> StashSelectedEntity(id = scene.id, name = scene.title.ifBlank { scene.id }) }

fun parseAllTagsResponse(json: String): List<StashKnownTag> {
    val envelope = parseJson<AllTagsEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.allTags.orEmpty().mapNotNull { tag -> tag.toKnownTagOrNull() }
}

fun parseTagCreateResponse(json: String): SceneCardTagChip {
    val envelope = parseJson<TagCreateEnvelope>(json)
    envelope.throwIfErrors()
    val tag = envelope.data?.tagCreate ?: error("Stash tagCreate returned no tag")
    return tag.toSceneCardTagChipOrNull() ?: error("Stash tagCreate returned an invalid tag")
}

fun parseSceneTagsUpdateResponse(json: String): Boolean {
    val envelope = parseJson<SceneTagsUpdateEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.sceneUpdate?.id?.isNotBlank() == true
}

fun parseVersionResponse(json: String): String {
    val envelope = parseJson<VersionEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.version?.version ?: "unknown"
}

fun parseServerLibrarySettingsResponse(json: String): StashServerLibrarySettings {
    val envelope = parseJson<ConfigurationEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.configuration?.toServerLibrarySettings()
        ?: error("Stash configuration returned no settings")
}

fun parseConfigureGeneralResponse(json: String): StashServerLibrarySettings {
    val envelope = parseJson<ConfigureGeneralEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.configureGeneral?.toServerLibrarySettings()
        ?: error("Stash configureGeneral returned no general settings")
}

fun parseMetadataScanResponse(json: String): String {
    val envelope = parseJson<MetadataScanEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.metadataScan?.trim()?.takeIf { it.isNotBlank() }
        ?: error("Stash metadataScan returned no job ID")
}

fun parseConfigureUiSettingResponse(json: String) {
    val envelope = parseJson<ConfigureUiSettingEnvelope>(json)
    envelope.throwIfErrors()
    if (envelope.data?.configureUISetting == null) error("Stash configureUISetting returned no settings")
}

fun parseDirectoryResponse(json: String): StashServerDirectory {
    val envelope = parseJson<DirectoryEnvelope>(json)
    envelope.throwIfErrors()
    val directory = envelope.data?.directory ?: error("Stash directory returned no result")
    return StashServerDirectory(
        path = directory.path?.takeIf(String::isNotEmpty) ?: error("Stash directory returned an empty path"),
        parent = directory.parent?.takeIf(String::isNotEmpty),
        directories = directory.directories.orEmpty().filter(String::isNotEmpty),
    )
}

fun parseMetadataGenerateResponse(json: String): String {
    val envelope = parseJson<MetadataGenerateEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.metadataGenerate?.trim()?.takeIf { it.isNotBlank() }
        ?: error("Stash metadataGenerate returned no job ID")
}

fun parseFindJobResponse(json: String): StashJobStatus {
    val envelope = parseJson<FindJobEnvelope>(json)
    envelope.throwIfErrors()
    return envelope.data?.findJob?.status?.toStashJobStatus() ?: StashJobStatus.Missing
}

private fun String.toStashJobStatus(): StashJobStatus = when (trim().uppercase(Locale.ROOT)) {
        "READY" -> StashJobStatus.Ready
        "FINISHED" -> StashJobStatus.Finished
        "STOPPING" -> StashJobStatus.Stopping
        "FAILED" -> StashJobStatus.Failed
        "CANCELLED", "CANCELED" -> StashJobStatus.Cancelled
        else -> StashJobStatus.Running
}

fun buildStashStream(profile: StashServerProfile, scene: StashScene): StashStream {
    val selectedStream = scene.preferredStream ?: error("Scene ${scene.id} has no playable stream URL")
    val resolvedCandidates = scene.streamCandidates.map { candidate ->
        ResolvedStashStreamCandidate(
            uri = Uri.parse(profile.absoluteUrl(candidate.url)),
            sourceCategory = candidate.sourceCategory,
            sourceType = candidate.sourceType,
            sourceLabel = candidate.displayLabel,
            mimeType = candidate.mimeType,
            urlExtensionHint = candidate.urlExtensionHint,
            isHlsManifest = candidate.isHlsManifest,
        )
    }
    return StashStream(
        sceneId = scene.id,
        title = scene.title,
        uri = Uri.parse(profile.absoluteUrl(selectedStream.url)),
        startPositionMs = ((scene.resumeTimeSeconds ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L),
        sourceCategory = selectedStream.sourceCategory,
        sourceType = selectedStream.sourceType,
        sourceLabel = selectedStream.displayLabel,
        sourceMimeType = selectedStream.mimeType,
        sourceUrlExtensionHint = selectedStream.urlExtensionHint,
        sourceIsHlsManifest = selectedStream.isHlsManifest,
        streamCandidates = scene.streamCandidates,
        resolvedCandidates = resolvedCandidates,
        thumbnailUrl = scene.screenshotUrl?.let(profile::authenticatedUrl),
        spriteVttUrl = scene.spriteVttUrl?.let(profile::authenticatedUrl),
        spriteImageUrl = scene.spriteImageUrl?.let(profile::authenticatedUrl),
        captionBaseUrl = scene.captionBaseUrl?.let(profile::absoluteUrl),
        captionTracks = buildStashCaptionTracks(profile, scene.captionBaseUrl, scene.captions),
        durationSeconds = scene.durationSeconds,
        studioName = scene.studioName,
        playCount = scene.playCount,
        oCounter = scene.oCounter,
        rating100 = scene.rating100,
        fileName = scene.fileName,
        path = scene.path,
        width = scene.width,
        height = scene.height,
        tags = scene.tags,
    )
}

fun buildStashCaptionTracks(
    profile: StashServerProfile,
    captionBaseUrl: String?,
    captions: List<StashSceneCaption>,
): List<StashCaptionTrack> {
    val baseUrl = captionBaseUrl?.trim()?.takeIf { it.isNotBlank() } ?: return emptyList()
    return captions.mapNotNull { caption ->
        val languageCode = caption.languageCode.trim().takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val captionType = caption.captionType.trim().lowercase().takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val trackUrl = appendStashCaptionQuery(baseUrl, languageCode, captionType)
        StashCaptionTrack(
            languageCode = languageCode,
            captionType = captionType,
            url = profile.absoluteUrl(trackUrl),
        )
    }
}

private fun appendStashCaptionQuery(baseUrl: String, languageCode: String, captionType: String): String {
    val separator = if (baseUrl.contains("?")) "&" else "?"
    return baseUrl +
        separator +
        "lang=${languageCode.urlEncodeForQuery()}" +
        "&type=${captionType.urlEncodeForQuery()}"
}

private fun String.urlEncodeForQuery(): String = URLEncoder.encode(this, Charsets.UTF_8.name())

private inline fun <reified T> parseJson(json: String): T {
    return stashMoshi.adapter(T::class.java).fromJson(json)
        ?: error("Empty GraphQL response")
}

private fun GraphQlEnvelope.throwIfErrors() {
    val message = errors?.firstOrNull()?.message
    if (!message.isNullOrBlank()) error("GraphQL error: $message")
}

private interface GraphQlEnvelope {
    val errors: List<GraphQlError>?
}

private data class GraphQlError(val message: String)

private data class ActivityEnvelope(
    val data: ActivityData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ActivityData(val sceneSaveActivity: Boolean? = null, val sceneAddPlay: PlayCount? = null)
private data class PlayCount(val count: Int? = null)

internal fun requireActivitySaved(json: String) {
    val response = parseJson<ActivityEnvelope>(json)
    check(response.errors.isNullOrEmpty() && response.data?.sceneSaveActivity == true) { "Activity save failed" }
}

internal fun requirePlayAdded(json: String) {
    val response = parseJson<ActivityEnvelope>(json)
    check(response.errors.isNullOrEmpty() && response.data?.sceneAddPlay?.count != null) { "Play count update failed" }
}

private data class VersionEnvelope(
    val data: VersionData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class VersionData(val version: VersionPayload? = null)
private data class VersionPayload(val version: String? = null)

private data class ConfigurationEnvelope(
    val data: ConfigurationData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigurationData(val configuration: ApiConfiguration? = null)
private data class ApiConfiguration(
    val general: ApiConfigGeneral? = null,
    val defaults: ApiConfigDefaults? = null,
    val ui: Map<String, Any?>? = null,
) {
    fun toServerLibrarySettings(): StashServerLibrarySettings {
        val defaultOptions = defaults?.scan?.toDomain() ?: StashScanOptions()
        return StashServerLibrarySettings(
            createGalleriesFromFolders = general?.createGalleriesFromFolders == true,
            libraryPaths = general?.stashes.orEmpty().mapNotNull { it.path?.takeIf(String::isNotEmpty) },
            scanOptions = ui.scanOptionsOrNull(defaultOptions) ?: defaultOptions,
        )
    }
}

private data class ConfigureGeneralEnvelope(
    val data: ConfigureGeneralData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigureGeneralData(val configureGeneral: ApiConfigGeneral? = null)

private data class MetadataScanEnvelope(
    val data: MetadataScanData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class MetadataScanData(val metadataScan: String? = null)

private data class ConfigureUiSettingEnvelope(
    val data: ConfigureUiSettingData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class ConfigureUiSettingData(val configureUISetting: Map<String, Any?>? = null)

private data class DirectoryEnvelope(
    val data: DirectoryData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class DirectoryData(val directory: ApiDirectory? = null)
private data class ApiDirectory(
    val path: String? = null,
    val parent: String? = null,
    val directories: List<String>? = null,
)

private data class MetadataGenerateEnvelope(
    val data: MetadataGenerateData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class MetadataGenerateData(val metadataGenerate: String? = null)

private data class FindJobEnvelope(
    val data: FindJobData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindJobData(val findJob: ApiJob? = null)
private data class JobQueueEnvelope(
    val data: JobQueueData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class JobQueueData(val jobQueue: List<ApiJob>? = null)
private data class ApiJob(
    val id: String? = null,
    val status: String? = null,
    val description: String? = null,
    val progress: Float? = null,
    val subTasks: List<String>? = null,
    val error: String? = null,
) {
    fun toDomainOrNull(): StashJob? {
        val normalizedId = id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val normalizedDescription = description?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return StashJob(
            id = normalizedId,
            status = status?.toStashJobStatus() ?: StashJobStatus.Running,
            description = normalizedDescription,
            progress = progress?.coerceIn(0f, 1f),
            subTasks = subTasks.orEmpty().mapNotNull { it.trim().takeIf(String::isNotEmpty) },
            error = error?.trim()?.takeIf(String::isNotEmpty),
        )
    }
}

private data class ApiConfigGeneral(
    val createGalleriesFromFolders: Boolean? = null,
    val stashes: List<ApiStashConfig>? = null,
) {
    fun toServerLibrarySettings(): StashServerLibrarySettings = StashServerLibrarySettings(
        createGalleriesFromFolders = createGalleriesFromFolders == true,
    )
}

private data class ApiStashConfig(val path: String? = null)
private data class ApiConfigDefaults(val scan: ApiScanOptions? = null)
private data class ApiScanOptions(
    val scanGenerateCovers: Boolean? = null,
    val scanGeneratePreviews: Boolean? = null,
    val scanGenerateImagePreviews: Boolean? = null,
    val scanGenerateSprites: Boolean? = null,
    val scanGeneratePhashes: Boolean? = null,
    val scanGenerateThumbnails: Boolean? = null,
    val scanGenerateImagePhashes: Boolean? = null,
    val scanGenerateClipPreviews: Boolean? = null,
    val rescan: Boolean? = null,
) {
    fun toDomain(base: StashScanOptions = StashScanOptions()): StashScanOptions = StashScanOptions(
        scanGenerateCovers = scanGenerateCovers ?: base.scanGenerateCovers,
        scanGeneratePreviews = scanGeneratePreviews ?: base.scanGeneratePreviews,
        scanGenerateImagePreviews = scanGenerateImagePreviews ?: base.scanGenerateImagePreviews,
        scanGenerateSprites = scanGenerateSprites ?: base.scanGenerateSprites,
        scanGeneratePhashes = scanGeneratePhashes ?: base.scanGeneratePhashes,
        scanGenerateThumbnails = scanGenerateThumbnails ?: base.scanGenerateThumbnails,
        scanGenerateImagePhashes = scanGenerateImagePhashes ?: base.scanGenerateImagePhashes,
        scanGenerateClipPreviews = scanGenerateClipPreviews ?: base.scanGenerateClipPreviews,
        rescan = rescan ?: base.rescan,
    )
}

private fun Map<String, Any?>?.scanOptionsOrNull(base: StashScanOptions): StashScanOptions? {
    val taskDefaults = this?.get("taskDefaults") as? Map<*, *> ?: return null
    val scan = taskDefaults["scan"] as? Map<*, *> ?: return null
    fun flag(name: String): Boolean? = scan[name] as? Boolean
    return ApiScanOptions(
        scanGenerateCovers = flag("scanGenerateCovers"),
        scanGeneratePreviews = flag("scanGeneratePreviews"),
        scanGenerateImagePreviews = flag("scanGenerateImagePreviews"),
        scanGenerateSprites = flag("scanGenerateSprites"),
        scanGeneratePhashes = flag("scanGeneratePhashes"),
        scanGenerateThumbnails = flag("scanGenerateThumbnails"),
        scanGenerateImagePhashes = flag("scanGenerateImagePhashes"),
        scanGenerateClipPreviews = flag("scanGenerateClipPreviews"),
        rescan = flag("rescan"),
    ).toDomain(base)
}

private data class FindSceneEnvelope(
    val data: FindSceneData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindSceneData(val findScene: ApiScene? = null)

private data class FindScenesEnvelope(
    val data: FindScenesData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindScenesData(val findScenes: ApiFindScenes? = null)
private data class ApiFindScenes(
    val count: Int? = null,
    val scenes: List<ApiScene> = emptyList(),
)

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

private data class FindTagsEnvelope(
    val data: FindTagsData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindTagsData(val findTags: ApiFindTags? = null)
private data class ApiFindTags(
    val count: Int? = null,
    val tags: List<ApiTag> = emptyList(),
)

private data class FindStudiosEnvelope(
    val data: FindStudiosData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindStudiosData(val findStudios: ApiFindStudios? = null)
private data class ApiFindStudios(
    val count: Int? = null,
    val studios: List<ApiNamedEntity> = emptyList(),
)

private data class FindPerformersEnvelope(
    val data: FindPerformersData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class FindPerformersData(val findPerformers: ApiFindPerformers? = null)
private data class ApiFindPerformers(
    val count: Int? = null,
    val performers: List<ApiNamedEntity> = emptyList(),
)

private data class AllTagsEnvelope(
    val data: AllTagsData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class AllTagsData(val allTags: List<ApiTag> = emptyList())

private data class ApiNamedEntity(
    val id: String,
    val name: String? = null,
) {
    fun toSelectedEntityOrNull(): StashSelectedEntity? {
        val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
        return StashSelectedEntity(id = id, name = normalizedName)
    }
}

private data class TagCreateEnvelope(
    val data: TagCreateData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class TagCreateData(val tagCreate: ApiTag? = null)

private data class SceneTagsUpdateEnvelope(
    val data: SceneTagsUpdateData? = null,
    override val errors: List<GraphQlError>? = null,
) : GraphQlEnvelope

private data class SceneTagsUpdateData(val sceneUpdate: ApiSceneId? = null)

private data class ApiSceneId(val id: String? = null)

private data class ApiTag(
    val id: String,
    val name: String? = null,
    val aliases: List<String> = emptyList(),
) {
    fun toSelectedTagOrNull(): StashSelectedTag? {
        val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
        return StashSelectedTag(id = id, name = normalizedName)
    }

    fun toKnownTagOrNull(): StashKnownTag? {
        val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
        return StashKnownTag(
            id = id,
            name = normalizedName,
            aliases = aliases.mapNotNull { alias -> normalizeStashVideoFilterText(alias).takeIf { it.isNotBlank() } },
        )
    }
}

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
    val scenes: List<ApiScene> = emptyList(),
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

    fun displayPathOrNull(): String? = path?.trim()?.takeIf { it.isNotBlank() }
}

private data class ApiScene(
    val id: String,
    val title: String? = null,
    val rating100: Int? = null,
    @Json(name = "resume_time") val resumeTime: Double? = null,
    @Json(name = "play_count") val playCount: Int? = null,
    @Json(name = "o_counter") val oCounter: Int? = null,
    val studio: ApiStudio? = null,
    val files: List<ApiVideoFile> = emptyList(),
    val paths: ApiScenePaths? = null,
    val sceneStreams: List<ApiSceneStream> = emptyList(),
    val tags: List<ApiTag> = emptyList(),
    val captions: List<ApiVideoCaption>? = null,
) {
    fun toDomain(): StashScene {
        val file = files.firstOrNull()
        val candidates = rankStashStreamCandidates(
            sceneStreams.mapNotNull { it.toCandidate() } +
                listOfNotNull(
                    paths?.stream
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?.let {
                            StashStreamCandidate(
                                url = it,
                                label = "Direct stream",
                                origin = StashStreamOrigin.PathStream,
                            )
                        },
                ),
        )
        require(candidates.isNotEmpty()) { "Scene $id has no playable stream URL" }
        return StashScene(
            id = id,
            title = displayTitle(),
            streamCandidates = candidates,
            screenshotUrl = paths?.screenshot,
            spriteVttUrl = paths?.vtt?.trim()?.takeIf { it.isNotBlank() },
            spriteImageUrl = paths?.sprite?.trim()?.takeIf { it.isNotBlank() },
            studioName = studio?.name,
            durationSeconds = file?.duration,
            resumeTimeSeconds = resumeTime,
            playCount = playCount,
            oCounter = oCounter,
            rating100 = rating100,
            fileName = file?.displayFileNameOrNull(),
            path = file?.path?.trim()?.takeIf { it.isNotBlank() },
            width = file?.width,
            height = file?.height,
            tags = tags.mapNotNull { it.toSceneCardTagChipOrNull() },
            captionBaseUrl = paths?.caption?.trim()?.takeIf { it.isNotBlank() },
            captions = captions.orEmpty().mapNotNull { it.toDomainOrNull() },
        )
    }

    fun toCard(): SceneCardModel {
        val file = files.firstOrNull()
        val duration = file?.duration ?: 0.0
        val resume = resumeTime ?: 0.0
        val progress = if (duration > 0.0) (resume / duration).toFloat().coerceIn(0f, 1f) else 0f
        val durationText = formatPlayerPosition((duration * 1000.0).toLong())
        return SceneCardModel(
            id = id,
            title = displayTitle(),
            durationText = durationText,
            studio = studio?.name ?: "Stash",
            progress = progress,
            isInWatchLater = false,
            thumbnailUrl = paths.bestThumbnailUrl(),
            playCount = playCount,
            metadataBadges = buildSceneCardMetadataBadges(
                width = file?.width,
                height = file?.height,
                durationText = durationText,
            ),
            tagChips = tags.mapNotNull { it.toSceneCardTagChipOrNull() },
        )
    }

    private fun displayTitle(): String {
        return title?.trim()?.takeIf { it.isNotBlank() }
            ?: files.firstOrNull()?.displayFileNameOrNull()
            ?: stashString(R.string.auto_kr_0168, id)
    }
}

private data class ApiStudio(val name: String? = null)
private data class ApiVideoFile(
    val duration: Double? = null,
    val width: Int? = null,
    val height: Int? = null,
    val path: String? = null,
    val basename: String? = null,
) {
    fun displayFileNameOrNull(): String? =
        basename?.toStashDisplayFileNameOrNull()
            ?: path?.toStashFileNameOrNull()
}
private data class ApiScenePaths(
    val stream: String? = null,
    val screenshot: String? = null,
    val preview: String? = null,
    val webp: String? = null,
    val vtt: String? = null,
    val sprite: String? = null,
    val caption: String? = null,
)

private fun ApiScenePaths?.bestThumbnailUrl(): String? = listOf(
    this?.screenshot,
    this?.preview,
    this?.webp,
    this?.sprite,
).firstNotBlankOrNull()

private fun List<String?>.firstNotBlankOrNull(): String? = firstNotNullOfOrNull { value ->
    value?.trim()?.takeIf { it.isNotBlank() }
}

private data class ApiVideoCaption(
    @Json(name = "language_code") val languageCode: String? = null,
    @Json(name = "caption_type") val captionType: String? = null,
) {
    fun toDomainOrNull(): StashSceneCaption? {
        val normalizedLanguage = languageCode?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val normalizedType = captionType?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return StashSceneCaption(languageCode = normalizedLanguage, captionType = normalizedType)
    }
}

private fun ApiTag.toSceneCardTagChipOrNull(): SceneCardTagChip? {
    val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedName)
}

private fun ApiNamedEntity.toSceneCardChipOrNull(): SceneCardTagChip? {
    val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedName)
}

private fun ApiScene.toGallerySceneChipOrNull(): SceneCardTagChip? {
    val normalizedTitle = normalizeStashVideoFilterText(title.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedTitle)
}

private fun ApiScene.toLinkedGallerySceneOrNull(): GalleryLinkedSceneModel? {
    val normalizedTitle = normalizeStashVideoFilterText(title.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return GalleryLinkedSceneModel(id = id, title = normalizedTitle)
}

private fun String.toStashFileNameOrNull(): String? {
    val normalizedPath = trim().substringBefore('?').substringBefore('#')
    return normalizedPath.substringAfterLast('/').substringAfterLast('\\').toStashDisplayFileNameOrNull()
}

private fun String.toStashDisplayFileNameOrNull(): String? {
    val normalizedName = trim().takeIf { it.isNotBlank() } ?: return null
    val decodedName = normalizedName.decodeStashPercentEncodedFileName()
    return decodedName.trim().takeIf { it.isNotBlank() } ?: normalizedName
}

private fun String.decodeStashPercentEncodedFileName(): String {
    if (!contains('%')) return this
    val plusSafeValue = replace("+", "%2B")
    return runCatching { URLDecoder.decode(plusSafeValue, Charsets.UTF_8.name()) }.getOrDefault(this)
}

private fun buildSceneCardMetadataBadges(
    width: Int?,
    height: Int?,
    durationText: String,
): List<SceneCardMetadataBadge> = buildList {
    formatResolutionBadge(width = width, height = height)?.let { label ->
        add(SceneCardMetadataBadge(id = "resolution", label = label))
    }
    durationText.takeIf { it.isNotBlank() && it != "00:00" }?.let { label ->
        add(SceneCardMetadataBadge(id = "duration", label = label))
    }
}

private fun formatResolutionBadge(width: Int?, height: Int?): String? {
    val normalizedHeight = height?.takeIf { it > 0 } ?: return null
    return when {
        normalizedHeight >= 2160 -> "4K"
        normalizedHeight >= 1440 -> "1440p"
        normalizedHeight >= 1080 -> "1080p"
        normalizedHeight >= 720 -> "720p"
        width != null && width > 0 -> "${normalizedHeight}p"
        else -> null
    }
}

private data class ApiSceneStream(
    val url: String? = null,
    @Json(name = "mime_type") val mimeType: String? = null,
    val label: String? = null,
) {
    fun toCandidate(): StashStreamCandidate? {
        val streamUrl = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return StashStreamCandidate(
            url = streamUrl,
            mimeType = mimeType,
            label = label,
            origin = StashStreamOrigin.SceneStreams,
        )
    }
}
