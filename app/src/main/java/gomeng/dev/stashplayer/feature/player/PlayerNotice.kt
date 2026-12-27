package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.delay

internal class PlayerNotice(
    val text: String,
    val retry: Boolean = false,
    val queue: PlayerPlaybackQueue? = null,
    val action: (() -> Unit)? = null,
)

internal class PlayerNoticeState {
    var value by mutableStateOf<PlayerNotice?>(null)
}

@Composable
internal fun rememberPlayerNotices(sceneId: String, queue: PlayerPlaybackQueue): PlayerNoticeState {
    val state = remember(sceneId) { PlayerNoticeState() }
    val notice = state.value
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(accessibility?.calculateRecommendedTimeoutMillis(5_000L, false, true, notice.action != null) ?: 5_000L)
            if (state.value == notice) state.value = null
        }
    }
    LaunchedEffect(queue) {
        if (notice?.queue != null && notice.queue != queue) state.value = null
    }
    return state
}

@Composable
internal fun PlayerNoticeBar(state: PlayerNoticeState, modifier: Modifier) {
    val notice = state.value ?: return
    Row(
        modifier.widthIn(max = 420.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(Color(0xEE202126), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            notice.text, color = Color.White, style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f, fill = false).padding(vertical = 8.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (notice.action != null) {
            TextButton(onClick = {
                if (state.value == notice) {
                    state.value = null
                    notice.action.invoke()
                }
            }) {
                Text(
                    stashString(if (notice.retry) R.string.player_v5_retry else R.string.player_v5_undo),
                    color = Color(0xFF88B6FF),
                )
            }
        }
    }
}
