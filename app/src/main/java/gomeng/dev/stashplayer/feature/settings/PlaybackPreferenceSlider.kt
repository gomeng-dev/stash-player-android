package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Slider

@Composable
internal fun PlaybackPreferenceSlider(
    @StringRes title: Int,
    value: Float,
    valueLabel: String,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onPreview: (Float) -> Unit,
    onCommit: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(title)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val step = (range.endInclusive - range.start) / (steps + 1)
    var latest by remember(value) { mutableFloatStateOf(value) }

    fun preview(raw: Float) {
        val index = ((raw.coerceIn(range) - range.start) / step).roundToInt()
        latest = (range.start + index * step).coerceIn(range)
        onPreview(latest)
    }

    // A semantic SetProgress or keyboard step has no subsequent drag-stop callback.
    fun set(raw: Float): Boolean {
        if (!raw.isFinite()) return false
        preview(raw)
        onCommit(latest)
        return true
    }

    Slider(
        value = value,
        onValueChange = ::preview,
        onValueChangeFinished = { onCommit(latest) },
        valueRange = range,
        steps = steps,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
            .semantics {
                contentDescription = label
                stateDescription = valueLabel
                setProgress { set(it) }
            }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionLeft -> set(latest + if (rtl) step else -step)
                    Key.DirectionRight -> set(latest + if (rtl) -step else step)
                    Key.DirectionUp -> set(latest + step)
                    Key.DirectionDown -> set(latest - step)
                    Key.MoveHome -> set(range.start)
                    Key.MoveEnd -> set(range.endInclusive)
                    else -> false
                }
            }.focusable(),
    )
}
