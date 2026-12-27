package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun BoxScope.PlayerSubtitleOverlay(
    cueText: String?,
    fontScale: Float,
    position: SubtitlePosition,
    alignment: SubtitleTextAlignment,
    modifier: Modifier = Modifier,
    topControlsPx: Float = 0f,
    bottomControlsPx: Float = 0f,
) {
    val cue = cueText?.trim()?.takeIf(String::isNotEmpty) ?: return
    BoxWithConstraints(modifier.matchParentSize()) {
        val density = LocalDensity.current
        val margin = maxHeight * .1f
        val top = if (topControlsPx > 0f) with(density) { topControlsPx.toDp() } + 4.dp else margin
        val bottom = if (bottomControlsPx > 0f) with(density) { bottomControlsPx.toDp() } + 4.dp else margin
        val requestedSize = (18f * fontScale).sp
        val lineHeight = (27f * fontScale).sp
        // A wrapped snackbar can leave less than two lines above the timeline.
        // Fit the text only while the controls are crowding it. The saved size stays intact.
        val constrained = (topControlsPx > 0f || bottomControlsPx > 0f) &&
            maxHeight - top - bottom < with(density) { lineHeight.toDp() } * 3 + 6.dp
        val fit = if (constrained) {
            TextAutoSize.StepBased(
                minFontSize = with(density) { minOf(requestedSize.value, 16.dp.toSp().value).sp },
                maxFontSize = requestedSize,
                stepSize = .25.sp,
            )
        } else null
        val vertical = when (position) {
            SubtitlePosition.Top -> Alignment.Top
            SubtitlePosition.Middle -> Alignment.CenterVertically
            SubtitlePosition.Bottom -> Alignment.Bottom
        }
        val horizontal = when (alignment) {
            SubtitleTextAlignment.Start -> Alignment.Start
            SubtitleTextAlignment.Center -> Alignment.CenterHorizontally
            SubtitleTextAlignment.End -> Alignment.End
        }
        Box(
            Modifier.fillMaxSize()
                .padding(start = maxWidth * .05f, end = maxWidth * .05f, top = top, bottom = bottom)
                .wrapContentHeight(vertical).wrapContentWidth(horizontal),
        ) {
            Text(
                text = cue,
                modifier = Modifier.background(Color(0x88000000), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                color = Color.White, fontSize = requestedSize,
                autoSize = fit,
                lineHeight = if (constrained) 1.25.em else lineHeight, fontWeight = FontWeight.Medium,
                style = TextStyle(shadow = Shadow(Color.Black, blurRadius = 4f)),
                textAlign = when (alignment) {
                    SubtitleTextAlignment.Start -> TextAlign.Start
                    SubtitleTextAlignment.Center -> TextAlign.Center
                    SubtitleTextAlignment.End -> TextAlign.End
                },
            )
        }
    }
}
