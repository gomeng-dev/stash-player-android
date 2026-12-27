package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.adjustedGridColumns
import gomeng.dev.stashplayer.core.model.fastScrollIndex
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlin.math.roundToInt

@Composable
fun StashGridDensity(columns: Int, onColumnsChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.selectableGroup().clip(shape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (count in 2..4) {
            val selected = columns == count
            Box(
                Modifier.height(48.dp).widthIn(min = 48.dp)
                    .selectable(selected, role = Role.RadioButton, onClick = { onColumnsChange(count) })
                    .padding(4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .then(if (selected) Modifier.background(MaterialTheme.colorScheme.surface) else Modifier)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stashString(R.string.library_column_count, count),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Take over only after the second pointer. Consuming it in Initial cancels the card's pending hold. */
@Composable
fun Modifier.stashGridPinch(
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    state: LazyGridState? = null,
): Modifier {
    val latestColumns by rememberUpdatedState(columns)
    val changeColumns by rememberUpdatedState(onColumnsChange)
    return pointerInput(state) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var distance = 0f
            var changed = false
            val startColumns = latestColumns
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val fingers = event.changes.filter { it.pressed }
                if (fingers.size >= 2 || distance != 0f) {
                    event.changes.forEach { it.consume() }
                    if (fingers.size == 2 && !changed) {
                        val first = fingers[0].position
                        val second = fingers[1].position
                        val gap = (first - second).getDistance().coerceAtLeast(1f)
                        if (distance == 0f) distance = gap
                        val newCount = adjustedGridColumns(startColumns, gap / distance)
                        if (newCount != startColumns) {
                            changed = true
                            val center = (first + second) / 2f
                            val anchor = state?.layoutInfo?.visibleItemsInfo?.minByOrNull {
                                val dx = it.offset.x + it.size.width / 2f - center.x
                                val dy = it.offset.y + it.size.height / 2f - center.y
                                dx * dx + dy * dy
                            }
                            changeColumns(newCount)
                            if (state != null && anchor != null) state.requestScrollToItem(anchor.index, -anchor.offset.y)
                        }
                    }
                }
            } while (event.changes.any { it.pressed })
        }
    }
}

@Composable
fun StashFastScrollRail(
    state: LazyGridState,
    itemCount: Int,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    firstItemIndex: Int = 0,
) {
    val index by remember(state) { derivedStateOf { state.firstVisibleItemIndex } }
    val scrollable by remember(state) { derivedStateOf { state.canScrollBackward || state.canScrollForward } }
    if (!scrollable || itemCount < 8) return
    FastScrollThumb(
        itemCount, label, modifier,
        if (state.canScrollForward) index - firstItemIndex else itemCount - 1,
    ) { state.requestScrollToItem(it + firstItemIndex) }
}

@Composable
fun StashFastScrollRail(
    state: LazyListState,
    itemCount: Int,
    label: (Int) -> String,
    modifier: Modifier = Modifier,
    firstItemIndex: Int = 0,
) {
    val index by remember(state) { derivedStateOf { state.firstVisibleItemIndex } }
    val scrollable by remember(state) { derivedStateOf { state.canScrollBackward || state.canScrollForward } }
    if (!scrollable || itemCount < 8) return
    FastScrollThumb(
        itemCount, label, modifier,
        if (state.canScrollForward) index - firstItemIndex else itemCount - 1,
    ) { state.requestScrollToItem(it + firstItemIndex) }
}

@Composable
private fun FastScrollThumb(
    count: Int,
    label: (Int) -> String,
    modifier: Modifier,
    position: Int,
    scroll: (Int) -> Unit,
) {
    var height by remember { mutableIntStateOf(0) }
    val thumbHeight = 52.dp
    val track = (height - with(LocalDensity.current) { thumbHeight.roundToPx() }).coerceAtLeast(1)
    var dragging by remember(count) { mutableStateOf<Float?>(null) }
    val index = position.coerceIn(0, count - 1)
    val fraction = dragging ?: (index.toFloat() / (count - 1))
    val target = fastScrollIndex(fraction, count)
    val current = stashString(R.string.library_fast_scroll_position, label(target), target + 1, count)
    val title = stashString(R.string.library_fast_scroll)
    val latestScroll by rememberUpdatedState(scroll)
    val latestFraction by rememberUpdatedState(fraction)

    Box(modifier.fillMaxHeight().onSizeChanged { height = it.height }) {
        Row(
            Modifier.align(Alignment.TopEnd).offset { IntOffset(0, (track * fraction).roundToInt()) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (dragging != null) {
                Surface(
                    modifier = Modifier.widthIn(max = 220.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        current,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Box(
                Modifier.width(48.dp).height(thumbHeight)
                    .semantics {
                        contentDescription = title
                        stateDescription = current
                        progressBarRangeInfo = ProgressBarRangeInfo(target.toFloat(), 0f..(count - 1).toFloat(), count - 2)
                        setProgress { requested ->
                            latestScroll(requested.roundToInt().coerceIn(0, count - 1))
                            true
                        }
                    }
                    .pointerInput(track, count) {
                        detectVerticalDragGestures(
                            onDragStart = { dragging = latestFraction },
                            onDragCancel = { dragging = null },
                            onDragEnd = { dragging = null },
                            onVerticalDrag = { change, dy ->
                                change.consume()
                                val next = ((dragging ?: latestFraction) + dy / track).coerceIn(0f, 1f)
                                dragging = next
                                latestScroll(fastScrollIndex(next, count))
                            },
                        )
                    },
                contentAlignment = Alignment.CenterEnd,
            ) {
                val color = if (dragging == null) MaterialTheme.colorScheme.inverseSurface.copy(alpha = .72f)
                    else MaterialTheme.colorScheme.primary
                Icon(
                    Icons.Outlined.UnfoldMore,
                    contentDescription = null,
                    tint = if (dragging == null) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(width = 22.dp, height = 42.dp)
                        .background(color, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)),
                )
            }
        }
    }
}
