package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun StashMark(modifier: Modifier = Modifier) {
    val accent = MiuixTheme.colorScheme.primary
    Image(
        painter = painterResource(R.drawable.ic_stash_play),
        contentDescription = null,
        modifier = modifier.size(33.dp).drawWithCache {
            val mark = Path().apply {
                moveTo(0f, 20f)
                cubicTo(0f, 4f, 4f, 0f, 20f, 0f)
                cubicTo(36f, 0f, 40f, 4f, 40f, 20f)
                cubicTo(40f, 36f, 36f, 40f, 20f, 40f)
                cubicTo(4f, 40f, 0f, 36f, 0f, 20f)
                close()
            }
            val gradient = Brush.linearGradient(
                listOf(lerp(accent, Color.White, .3f), accent),
                end = Offset(29.6f, 40f),
            )
            onDrawBehind {
                scale(size.width / 40f, pivot = Offset.Zero) { drawPath(mark, gradient) }
            }
        },
    )
}
