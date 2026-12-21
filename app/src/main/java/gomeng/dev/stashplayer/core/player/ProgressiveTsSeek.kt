package gomeng.dev.stashplayer.core.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.Extractor
import androidx.media3.extractor.ExtractorOutput
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.SeekMap
import androidx.media3.extractor.ts.TsExtractor

// A PCR seek can land just after a sync sample. Cover a 10 s GOP plus timestamp/search margin.
internal fun tsReadStartUs(targetUs: Long): Long =
    if (targetUs <= 0L) targetUs else (targetUs - 12_000_000L).coerceAtLeast(0L)

@OptIn(UnstableApi::class)
internal class PlayerExtractorsFactory(
    private val delegate: ExtractorsFactory = DefaultExtractorsFactory(),
) : ExtractorsFactory by delegate {
    override fun createExtractors(): Array<Extractor> = wrap(delegate.createExtractors())

    override fun createExtractors(uri: Uri, responseHeaders: Map<String, List<String>>): Array<Extractor> =
        wrap(delegate.createExtractors(uri, responseHeaders))

    private fun wrap(extractors: Array<Extractor>): Array<Extractor> = extractors.apply {
        for (index in indices) {
            val extractor = this[index]
            if (extractor is TsExtractor) this[index] = ProgressiveTsExtractor(extractor)
        }
    }
}

// ProgressiveMediaPeriod retains the requested sample time for both tracks. Move only the
// input byte range and TS binary search together, so decoding can start at the preceding IDR.
@OptIn(UnstableApi::class)
internal class ProgressiveTsExtractor(private val delegate: Extractor) : Extractor by delegate {
    override fun init(output: ExtractorOutput) {
        delegate.init(object : ExtractorOutput by output {
            override fun seekMap(seekMap: SeekMap) {
                output.seekMap(object : SeekMap by seekMap {
                    override fun getSeekPoints(timeUs: Long): SeekMap.SeekPoints =
                        seekMap.getSeekPoints(tsReadStartUs(timeUs))
                })
            }
        })
    }

    override fun seek(position: Long, timeUs: Long) = delegate.seek(position, tsReadStartUs(timeUs))
}
