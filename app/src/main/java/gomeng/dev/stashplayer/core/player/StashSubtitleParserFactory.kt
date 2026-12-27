package gomeng.dev.stashplayer.core.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.Consumer
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.CuesWithTiming
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleParser

internal const val STASH_CAPTION_ID_PREFIX = "stash-caption-"

@OptIn(UnstableApi::class)
internal class StashSubtitleParserFactory(
    private val delegate: SubtitleParser.Factory = DefaultSubtitleParserFactory(),
) : SubtitleParser.Factory by delegate {
    override fun create(format: Format): SubtitleParser {
        val parser = delegate.create(format)
        // Only a complete external file has a known final cue. Leave embedded tracks
        // and segmented subtitles to the standard Media3 parser.
        if (format.id?.startsWith(STASH_CAPTION_ID_PREFIX) != true ||
            (format.sampleMimeType != MimeTypes.TEXT_VTT && format.sampleMimeType != MimeTypes.APPLICATION_SUBRIP)
        ) return parser
        return object : SubtitleParser by parser {
            override fun parse(
                data: ByteArray,
                offset: Int,
                length: Int,
                outputOptions: SubtitleParser.OutputOptions,
                output: Consumer<CuesWithTiming>,
            ) {
                var lastStart = C.TIME_UNSET
                var lastEnd = C.TIME_UNSET
                parser.parse(data, offset, length, outputOptions) { group ->
                    lastStart = maxOf(lastStart, group.startTimeUs)
                    lastEnd = maxOf(lastEnd, group.endTimeUs)
                    output.accept(group)
                }
                // Media3 1.11.2 can skip the last sample on a seek after its start.
                // Index the actual end of the text without extending its duration.
                if (lastEnd > lastStart && lastEnd > 0L) {
                    output.accept(CuesWithTiming(emptyList(), lastEnd, 0L))
                }
            }
        }
    }
}
