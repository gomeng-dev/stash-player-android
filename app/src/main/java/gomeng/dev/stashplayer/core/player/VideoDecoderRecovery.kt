package gomeng.dev.stashplayer.core.player

import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.mediacodec.MediaCodecDecoderException
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector

/** Selection happens on the renderer thread. Preparation and error callbacks use the app looper. */
internal class VideoDecoderRecovery {
    private data class Candidates(val names: List<String>, val software: List<String>)
    private val candidates = mutableMapOf<String, Candidates>()
    private var replacement: Pair<String, String>? = null

    @Synchronized
    fun reset() {
        candidates.clear()
        replacement = null
    }

    @Synchronized
    fun offered(mime: String, names: List<String>, software: List<String>) {
        candidates[mime] = Candidates(names, software)
    }

    @Synchronized
    fun retry(mime: String, failed: String): Boolean {
        val available = candidates[mime] ?: return false
        if (replacement != null || failed !in available.names) return false
        val next = available.software.firstOrNull { it != failed && it in available.names } ?: return false
        replacement = mime to next
        return true
    }

    @Synchronized
    fun selected(mime: String): String? = replacement?.takeIf { it.first == mime }?.second
}

@OptIn(UnstableApi::class)
internal fun VideoDecoderRecovery.selector(): MediaCodecSelector = MediaCodecSelector { mime, secure, tunneling ->
    val infos = MediaCodecSelector.DEFAULT.getDecoderInfos(mime, secure, tunneling)
    if (!MimeTypes.isVideo(mime) || secure || tunneling) return@MediaCodecSelector infos
    offered(mime, infos.map { it.name }, infos.filter { it.softwareOnly }.map { it.name })
    val choice = selected(mime) ?: return@MediaCodecSelector infos
    infos.filter { it.name == choice }.ifEmpty { infos }
}

/** Constructor fallback is handled by Media3. Only a runtime video codec failure gets this retry. */
@OptIn(UnstableApi::class)
internal fun VideoDecoderRecovery.retry(error: PlaybackException): Boolean {
    if (error.errorCode != PlaybackException.ERROR_CODE_DECODING_FAILED) return false
    val renderer = error as? ExoPlaybackException ?: return false
    val mime = renderer.rendererFormat?.sampleMimeType ?: return false
    if (!MimeTypes.isVideo(mime)) return false
    val codec = (renderer.cause as? MediaCodecDecoderException)?.codecInfo ?: return false
    if (codec.secure || renderer.rendererFormat?.drmInitData != null) return false
    return retry(mime, codec.name)
}
