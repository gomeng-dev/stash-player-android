package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerFullscreenSeekBarVisualPolicy
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.buildReusablePlayerSeekRowState
import gomeng.dev.stashplayer.core.player.precisionDivisor
import gomeng.dev.stashplayer.core.player.precisionSeek
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlin.math.abs
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ReusablePlayerSeekRow(
    displayedPositionMs: Long,
    durationMs: Long,
    sliderFraction: Float,
    sliderEnabled: Boolean,
    visualPolicy: PlayerFullscreenSeekBarVisualPolicy,
    onSliderFractionChange: (Float) -> Unit,
    onSliderChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    onPrecisionChange: ((Int) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    showRemaining: Boolean = true,
    onToggleTime: (() -> Unit)? = null,
) {
    val rowState = buildReusablePlayerSeekRowState(
        displayedPositionMs = displayedPositionMs,
        durationMs = durationMs,
        sliderFraction = sliderFraction,
        sliderEnabled = sliderEnabled,
        showRemaining = showRemaining,
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Long hour labels must not consume the drag target, even in split screen.
        val gap = 10.dp
        val labelWidth = ((maxWidth - 72.dp - gap * 2) / 2).coerceAtLeast(48.dp)
        val labelFloor = with(LocalDensity.current) { minOf(10f, 12.dp.toSp().value).sp }
        val timestamp: @Composable (String) -> Unit = { label ->
            Text(
                text = label,
                modifier = Modifier.widthIn(max = labelWidth),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                autoSize = TextAutoSize.StepBased(minFontSize = labelFloor, maxFontSize = 12.sp, stepSize = .25.sp),
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            timestamp(rowState.currentLabel)
            Box(modifier = Modifier.weight(1f)) {
                ReusableThinPlayerSeekBar(
                    fraction = rowState.sliderFraction,
                    enabled = rowState.sliderEnabled,
                    visualPolicy = visualPolicy,
                    onFractionChange = onSliderFractionChange,
                    onChangeFinished = onSliderChangeFinished,
                    onPrecisionChange = onPrecisionChange,
                    onCancel = onCancel,
                    keyboardStep = if (durationMs > 0L) 10_000f / durationMs else 0f,
                )
            }
            val toggle = if (onToggleTime == null || durationMs <= 0) Modifier else {
                val label = stashString(
                    if (showRemaining) R.string.player_v5_show_duration else R.string.player_v5_show_remaining,
                )
                Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(role = Role.Button, onClickLabel = label, onClick = onToggleTime)
            }
            Box(toggle, contentAlignment = Alignment.CenterEnd) {
                timestamp(rowState.endLabel)
            }
        }
    }
}

@Composable
fun ReusableThinPlayerSeekBar(
    fraction: Float,
    enabled: Boolean,
    visualPolicy: PlayerFullscreenSeekBarVisualPolicy,
    onFractionChange: (Float) -> Unit,
    onChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
    onPrecisionChange: ((Int) -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    keyboardStep: Float = .05f,
) {
    val activeTint = MiuixTheme.colorScheme.primary
    val coercedFraction = fraction.coerceIn(0f, 1f)
    val currentFraction by rememberUpdatedState(coercedFraction)
    val updateFraction by rememberUpdatedState(onFractionChange)
    val finish by rememberUpdatedState(onChangeFinished)
    val cancel by rememberUpdatedState(onCancel)
    val precision by rememberUpdatedState(onPrecisionChange)
    val accessibilityState = PlayerWatchPageController.buildPlayerSeekBarAccessibilityState(
        fraction = coercedFraction,
        enabled = enabled,
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(visualPolicy.touchTargetHeightDp.dp.coerceAtLeast(48.dp))
            .semantics {
                contentDescription = accessibilityState.contentDescription
                stateDescription = accessibilityState.stateDescription
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = accessibilityState.progressFraction,
                    range = 0f..1f,
                    steps = 0,
                )
                if (!accessibilityState.enabled) {
                    disabled()
                }
                if (accessibilityState.enabled) {
                    setProgress { targetFraction ->
                        onFractionChange(targetFraction.coerceIn(0f, 1f))
                        onChangeFinished()
                        true
                    }
                }
            }
            .onKeyEvent { event ->
                if (!enabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                val target = when (event.key) {
                    Key.DirectionLeft -> currentFraction - keyboardStep
                    Key.DirectionRight -> currentFraction + keyboardStep
                    Key.MoveHome -> 0f
                    Key.MoveEnd -> 1f
                    else -> return@onKeyEvent false
                }
                updateFraction(target.coerceIn(0f, 1f))
                finish()
                true
            }
            .focusable(enabled)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    var lastX = down.position.x
                    var target = if (precision != null && abs(lastX - currentFraction * width) <= 12.dp.toPx()) {
                        currentFraction
                    } else {
                        (lastX / width).coerceIn(0f, 1f)
                    }
                    var released = false
                    try {
                        down.consume()
                        precision?.invoke(1)
                        updateFraction(target)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.singleOrNull() ?: break
                            if (change.id != down.id || change.isConsumed) break
                            val x = change.position.x
                            target = if (precision != null) {
                                val lift = (down.position.y - change.position.y) / density
                                precision?.invoke(precisionDivisor(lift))
                                precisionSeek(target, (x - lastX) / width, lift)
                            } else {
                                (x / width).coerceIn(0f, 1f)
                            }
                            if (x != lastX) {
                                updateFraction(target)
                            }
                            lastX = x
                            change.consume()
                            if (change.pressed) {
                                continue
                            }
                            released = true
                            finish()
                            break
                        }
                    } finally {
                        if (!released) cancel?.invoke()
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(visualPolicy.restingTrackHeightDp.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = .34f)),
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(maxWidth * coercedFraction)
                .height(visualPolicy.activeTrackHeightDp.dp)
                .clip(CircleShape)
                .background(activeTint),
        )
        if (enabled) {
            val thumbSize = visualPolicy.thumbDiameterDp.dp.coerceAtLeast(13.dp)
            val ringSize = thumbSize + 6.dp
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = maxWidth * coercedFraction - ringSize / 2)
                    .size(ringSize)
                    .background(activeTint.copy(alpha = .35f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = maxWidth * coercedFraction - (thumbSize / 2))
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(Color.White),
            )
        }
    }
}
