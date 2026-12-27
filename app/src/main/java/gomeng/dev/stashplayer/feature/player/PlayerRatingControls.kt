package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StarHalf
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerStarFillState
import gomeng.dev.stashplayer.core.player.formatPlayerInfoDrawerRating
import gomeng.dev.stashplayer.core.player.playerStarRatingContentDescription
import gomeng.dev.stashplayer.core.player.ratingStepFromTouchPosition
import gomeng.dev.stashplayer.core.player.starFillStatesForRatingStep
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PlayerRatingControls(
    ratingStep: Int,
    ratingMessage: String?,
    ratingUpdating: Boolean,
    onSelectRatingStep: (Int) -> Unit,
    onRatingInteractionStart: () -> Unit = {},
    onRatingInteractionEnd: () -> Unit = {},
) {
    val select by rememberUpdatedState(onSelectRatingStep)
    val begin by rememberUpdatedState(onRatingInteractionStart)
    val end by rememberUpdatedState(onRatingInteractionEnd)
    var preview by remember { mutableStateOf<Int?>(null) }
    val step = preview ?: ratingStep
    val label = stashString(R.string.playback_rating)
    val value = playerStarRatingContentDescription(step)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    .semantics(mergeDescendants = true) {
                        contentDescription = label
                        stateDescription = value
                        progressBarRangeInfo = ProgressBarRangeInfo(step / 2f, 0f..5f, 9)
                        setProgress {
                            select((it * 2).roundToInt().coerceIn(0, 10))
                            true
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            begin()
                            try {
                                down.consume()
                                preview = ratingStepFromTouchPosition(down.position.x, size.width.toFloat())
                                // Preview every half step, but send only the final value to Stash.
                                while (true) {
                                    val change = awaitPointerEvent().changes.singleOrNull() ?: break
                                    if (change.id != down.id || change.isConsumed) break
                                    val target = ratingStepFromTouchPosition(change.position.x, size.width.toFloat())
                                    preview = target
                                    change.consume()
                                    if (!change.pressed) {
                                        select(target)
                                        break
                                    }
                                }
                            } finally {
                                preview = null
                                end()
                            }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                starFillStatesForRatingStep(step).forEach { fill ->
                    Icon(
                        when (fill) {
                            PlayerStarFillState.Empty -> Icons.Outlined.StarBorder
                            PlayerStarFillState.Half -> Icons.AutoMirrored.Outlined.StarHalf
                            PlayerStarFillState.Full -> Icons.Outlined.Star
                        },
                        contentDescription = null,
                        modifier = Modifier.size(25.dp),
                        tint = if (fill == PlayerStarFillState.Empty) MiuixTheme.colorScheme.onSurface.copy(alpha = .25f)
                        else Color(0xFFEBAD38),
                    )
                }
            }
            Box(
                modifier = Modifier.size(48.dp)
                    .clickable(enabled = step > 0, onClickLabel = stashString(R.string.playback_clear_rating)) { select(0) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    formatPlayerInfoDrawerRating(step * 10),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (ratingUpdating) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
            }
        }
        if (ratingMessage?.startsWith(stashString(R.string.auto_kr_0233)) == true) {
            Text(ratingMessage, color = Color(0xFFDA4442), fontSize = 13.sp)
        }
    }
}
