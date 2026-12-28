package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp

/** Keep two equal-width buttons together only if each fits its own half of the row. */
@Composable
internal fun AdaptiveActionPair(content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { buttons, constraints ->
        require(buttons.size == 2)
        val gap = 8.dp.roundToPx()
        val widest = buttons.maxOf { it.maxIntrinsicWidth(Constraints.Infinity) }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else widest * 2 + gap
        val half = (width - gap) / 2
        // A weighted FlowRow can put both buttons on one line, then wrap the longer label.
        val stacked = widest > half
        val buttonWidth = if (stacked) width else half
        val sizes = constraints.copy(minWidth = buttonWidth, maxWidth = buttonWidth, minHeight = 0)
        val (first, second) = buttons.map { it.measure(sizes) }
        val height = if (stacked) first.height + gap + second.height else maxOf(first.height, second.height)
        layout(width, constraints.constrainHeight(height)) {
            if (stacked) {
                first.placeRelative(0, 0)
                second.placeRelative(0, first.height + gap)
            } else {
                first.placeRelative(0, (height - first.height) / 2)
                second.placeRelative(width - second.width, (height - second.height) / 2)
            }
        }
    }
}
