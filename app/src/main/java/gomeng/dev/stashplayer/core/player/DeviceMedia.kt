package gomeng.dev.stashplayer.core.player

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser
import java.io.ByteArrayOutputStream
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A SAF grant is transient. It must never be serialized as a server scene, log, playlist or cache key. */
internal class DeviceMovie(val uri: Uri, val durationMs: Long)

internal fun deviceMovieAllowed(durationMs: Long, maxSeconds: Int?): Boolean =
    durationMs > 0L && (maxSeconds == null || durationMs < maxSeconds * 1_000L)

internal suspend fun Context.readDeviceMovie(uri: Uri, maxSeconds: Int? = null): DeviceMovie =
    withContext(Dispatchers.IO) {
        require(uri.scheme == ContentResolver.SCHEME_CONTENT)
        val probe = MediaMetadataRetriever()
        try {
            probe.setDataSource(applicationContext, uri)
            val duration = probe.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            require(probe.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes")
            require(deviceMovieAllowed(duration, maxSeconds))
            DeviceMovie(uri, duration)
        } finally {
            probe.release()
        }
    }

internal const val MAX_DEVICE_CAPTION_BYTES = 4 * 1024 * 1024

/** Providers may not publish a document size. Bound the actual read as well. */
internal fun readCaptionBytes(input: InputStream): ByteArray {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    val output = ByteArrayOutputStream()
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(count > 0 && output.size() + count <= MAX_DEVICE_CAPTION_BYTES)
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

internal class DeviceCaptions(private val cues: List<Line>) {
    internal data class Line(val startUs: Long, val endUs: Long, val text: String)
    private val endBounds = LongArray(cues.size)
    val count get() = cues.size

    init {
        require(cues.isNotEmpty())
        for (i in cues.indices) {
            endBounds[i] = maxOf(cues[i].endUs, if (i > 0) endBounds[i - 1] else 0L)
        }
    }

    /** Binary search keeps the common single-cue case cheap and retains overlapping captions. */
    fun at(positionMs: Long): String? {
        val target = positionMs * 1_000L
        var left = 0
        var right = cues.size
        while (left < right) {
            val mid = (left + right) ushr 1
            if (endBounds[mid] <= target) left = mid + 1 else right = mid
        }
        var first: String? = null
        var overlap: StringBuilder? = null
        while (left < cues.size && cues[left].startUs <= target) {
            val cue = cues[left++]
            if (cue.endUs <= target) continue
            if (first == null) {
                first = cue.text
            } else {
                val lines = overlap ?: StringBuilder(first).also { overlap = it }
                lines.append('\n').append(cue.text)
            }
        }
        return overlap?.toString() ?: first
    }
}

@OptIn(UnstableApi::class)
internal fun parseDeviceCaptions(bytes: ByteArray): DeviceCaptions {
    require(bytes.size in 1..MAX_DEVICE_CAPTION_BYTES)
    val text = bytes.decodeToString(throwOnInvalidSequence = true).removePrefix("\uFEFF").trimStart()
    require("-->" in text)
    val mime = when {
        text.startsWith("WEBVTT") -> MimeTypes.TEXT_VTT
        text.lineSequence().firstOrNull()?.trim()?.toIntOrNull() != null -> MimeTypes.APPLICATION_SUBRIP
        else -> throw IllegalArgumentException("Unsupported subtitle format")
    }
    val parser = DefaultSubtitleParserFactory().create(Format.Builder().setSampleMimeType(mime).build())
    val lines = mutableListOf<DeviceCaptions.Line>()
    val data = text.toByteArray()
    parser.parse(data, 0, data.size, SubtitleParser.OutputOptions.allCues()) { group ->
        val cues = group.cues.mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotBlank) }
        if (group.startTimeUs >= 0L && group.durationUs > 0L && cues.isNotEmpty()) {
            lines += DeviceCaptions.Line(group.startTimeUs, group.startTimeUs + group.durationUs, cues.joinToString("\n"))
        }
    }
    return DeviceCaptions(lines.sortedBy { it.startUs })
}

internal suspend fun Context.readDeviceCaptions(uri: Uri): DeviceCaptions = withContext(Dispatchers.IO) {
    require(uri.scheme == ContentResolver.SCHEME_CONTENT)
    val input = requireNotNull(contentResolver.openInputStream(uri))
    parseDeviceCaptions(input.use(::readCaptionBytes))
}
