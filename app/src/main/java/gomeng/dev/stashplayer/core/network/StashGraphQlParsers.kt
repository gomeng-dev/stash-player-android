package gomeng.dev.stashplayer.core.network

import com.squareup.moshi.Json
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardMetadataBadge
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSelectedTag
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.model.sceneResolutionLabel
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.net.URLDecoder
import java.util.Locale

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

internal data class ApiNamedEntity(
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

internal data class ApiTag(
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

private data class ApiScene(
    val id: String,
    val date: String? = null,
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
                date = date,
                fileName = file?.displayFileNameOrNull(),
                rating100 = rating100,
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

internal data class ApiStudio(val name: String? = null)
internal data class ApiVideoFile(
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

internal fun ApiTag.toSceneCardTagChipOrNull(): SceneCardTagChip? {
    val normalizedName = normalizeStashVideoFilterText(name.orEmpty()).takeIf { it.isNotBlank() } ?: return null
    return SceneCardTagChip(id = id, label = normalizedName)
}

internal fun String.toStashFileNameOrNull(): String? {
    val normalizedPath = trim().substringBefore('?').substringBefore('#')
    return normalizedPath.substringAfterLast('/').substringAfterLast('\\').toStashDisplayFileNameOrNull()
}

internal fun String.toStashDisplayFileNameOrNull(): String? {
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
    date: String?,
    fileName: String?,
    rating100: Int?,
): List<SceneCardMetadataBadge> = buildList {
    sceneResolutionLabel(width = width, height = height)?.let { label ->
        add(SceneCardMetadataBadge(id = "resolution", label = label))
    }
    durationText.takeIf { it.isNotBlank() && it != "00:00" }?.let { label ->
        add(SceneCardMetadataBadge(id = "duration", label = label))
    }
    fileName?.substringAfterLast('.', "")?.takeIf { it.length in 1..10 && it.all(Char::isLetterOrDigit) }?.let {
        add(SceneCardMetadataBadge(id = "format", label = it.uppercase(Locale.ROOT)))
    }
    date?.trim()?.takeIf { it.isNotEmpty() }?.let {
        add(SceneCardMetadataBadge(id = "date", label = it))
    }
    rating100?.takeIf { it in 1..100 }?.let {
        add(SceneCardMetadataBadge(id = "rating", label = "%.1f".format(Locale.ROOT, it / 20.0)))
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
