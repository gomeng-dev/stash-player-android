package gomeng.dev.stashplayer.core.network

import android.net.Uri
import androidx.core.net.toUri
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.net.URLEncoder

data class StashStream(
    val sceneId: String,
    val title: String,
    val uri: Uri,
    val startPositionMs: Long = 0L,
    val sourceCategory: StashStreamSourceCategory = StashStreamSourceCategory.Unknown,
    val sourceType: StashStreamSourceType = StashStreamSourceType.Unknown,
    val sourceLabel: String = sourceType.displayName,
    val sourceMimeType: String? = null,
    val sourceUrlExtensionHint: String = "stream",
    val sourceIsHlsManifest: Boolean = false,
    val streamCandidates: List<StashStreamCandidate> = emptyList(),
    val resolvedCandidates: List<ResolvedStashStreamCandidate> = emptyList(),
    val thumbnailUrl: String? = null,
    val spriteVttUrl: String? = null,
    val spriteImageUrl: String? = null,
    val spriteFrames: List<StashSpriteFrame> = emptyList(),
    val captionBaseUrl: String? = null,
    val captionTracks: List<StashCaptionTrack> = emptyList(),
    val durationSeconds: Double? = null,
    val studioName: String? = null,
    val playCount: Int? = null,
    val oCounter: Int? = null,
    val rating100: Int? = null,
    val fileName: String? = null,
    val path: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val tags: List<gomeng.dev.stashplayer.core.model.SceneCardTagChip> = emptyList(),
)

data class StashCaptionTrack(
    val languageCode: String,
    val captionType: String,
    val url: String,
)

data class ResolvedStashStreamCandidate(
    val uri: Uri,
    val sourceCategory: StashStreamSourceCategory = StashStreamSourceCategory.Unknown,
    val sourceType: StashStreamSourceType,
    val sourceLabel: String,
    val mimeType: String? = null,
    val urlExtensionHint: String = "stream",
    val isHlsManifest: Boolean = false,
)

interface StashStreamResolver {
    suspend fun resolve(sceneId: String): StashStream
}

class DevStashStreamResolver : StashStreamResolver {
    override suspend fun resolve(sceneId: String): StashStream = StashStream(
        sceneId = sceneId,
        title = stashString(R.string.auto_kr_0173, sceneId),
        uri = DEMO_STREAM_URL.toUri(),
        sourceType = StashStreamSourceType.Mp4,
        sourceLabel = "Demo MP4",
    )

    private companion object {
        val DEMO_STREAM_URL = "https://storage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    }
}

class GraphQlStashStreamResolver(
    private val client: StashGraphQlClient,
    private val profile: StashServerProfile,
) : StashStreamResolver {
    override suspend fun resolve(sceneId: String): StashStream {
        val scene = client.findScene(sceneId) ?: error("Scene $sceneId not found")
        val spriteFrames = scene.spriteVttUrl
            ?.let { vttUrl -> runCatching { client.fetchSpriteFrames(vttUrl) }.getOrDefault(emptyList()) }
            .orEmpty()
        return buildStashStream(profile, scene).copy(spriteFrames = spriteFrames)
    }
}

fun buildStashStream(profile: StashServerProfile, scene: StashScene): StashStream {
    val selectedStream = scene.preferredStream ?: error("Scene ${scene.id} has no playable stream URL")
    val resolvedCandidates = scene.streamCandidates.map { candidate ->
        ResolvedStashStreamCandidate(
            uri = profile.absoluteUrl(candidate.url).toUri(),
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
        uri = profile.absoluteUrl(selectedStream.url).toUri(),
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
