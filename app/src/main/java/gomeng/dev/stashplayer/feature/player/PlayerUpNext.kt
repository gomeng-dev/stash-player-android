package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlayerAutoAdvanceDecision.Advance
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerQueueItem
import gomeng.dev.stashplayer.core.player.PlayerTransportController
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.delay

internal class PlayerUpNext(
    val item: PlayerQueueItem,
    val label: String,
    val progress: Float,
    val cancel: () -> Unit,
    val play: () -> Unit,
)

private data class Candidate(val origin: PlayerPlaybackQueue, val advance: Advance)

/** Consume the ended event only on explicit cancellation or a validated transition. */
@Composable
internal fun rememberPlayerUpNext(
    sceneId: String,
    status: PlayerPlaybackUiStatus,
    eligible: Boolean,
    blocked: Boolean,
    queue: PlayerPlaybackQueue,
    recommendations: List<SimilarSceneRecommendation>,
    ensurePage: suspend (String, Int) -> Unit,
    loadRecommendations: suspend () -> List<SimilarSceneRecommendation>,
    advance: (Advance) -> Unit,
): PlayerUpNext? {
    var consumed by remember(sceneId) { mutableStateOf(false) }
    var candidate by remember(sceneId) { mutableStateOf<Candidate?>(null) }
    val currentQueue by rememberUpdatedState(queue)
    val openNext by rememberUpdatedState(advance)
    val ended = status == PlayerPlaybackUiStatus.Ended
    LaunchedEffect(ended, eligible, consumed, queue, recommendations) {
        if (!ended) consumed = false
        if (!ended || !eligible || consumed) {
            candidate = null
            return@LaunchedEffect
        }
        val queued = PlayerTransportController.resolveEndedAutoAdvance(status, sceneId, null, queue)
        if (queued is Advance) {
            candidate = Candidate(queue, queued)
            return@LaunchedEffect
        }
        if (queue.selectionOnly || queue.currentSceneId != sceneId) return@LaunchedEffect
        ensurePage(sceneId, 1)
        if (currentQueue != queue) return@LaunchedEffect
        val suggested = PlayerTransportController.resolveEndedRecommendedAutoAdvance(
            status, sceneId, null, queue, loadRecommendations(),
        )
        candidate = (suggested as? Advance)?.let { Candidate(queue, it) }
    }
    val current = candidate?.takeIf { it.origin == queue && ended && eligible && !consumed } ?: return null
    val item = current.advance.queue.items.firstOrNull { it.sceneId == current.advance.nextSceneId } ?: return null
    var remaining by remember(sceneId, item.sceneId) { mutableIntStateOf(5) }
    val play: () -> Unit = {
        if (!consumed && candidate == current && currentQueue == current.origin) {
            consumed = true
            candidate = null
            openNext(current.advance)
        }
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val paused = blocked || !lifecycle.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(current, paused) {
        if (paused) return@LaunchedEffect
        while (remaining > 0) {
            delay(1_000)
            remaining--
        }
        play()
    }
    val recommended = queue.nextSceneId() == null
    return PlayerUpNext(
        item = item,
        progress = 1f - remaining / 5f,
        label = stashString(if (recommended) R.string.player_v5_recommended else R.string.player_v5_up_next, remaining),
        cancel = {
            consumed = true
            candidate = null
        },
        play = play,
    )
}

@Composable
internal fun PlayerUpNextCard(next: PlayerUpNext, profile: StashServerProfile, modifier: Modifier) {
    Column(
        modifier = modifier.widthIn(max = 420.dp).fillMaxWidth()
            .background(Color(0xEE191A1E), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayerPlaylistThumbnail(next.item.thumbnailUrl, profile, next.item.title)
            Column {
                Text(next.label, color = Color(0xFF87B6FF), style = MaterialTheme.typography.labelLarge)
                Text(next.item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                next.item.durationText?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .2f))) {
            Box(Modifier.fillMaxWidth(next.progress).height(3.dp).background(Color(0xFF87B6FF)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = next.cancel) { Text(stashString(R.string.player_v5_cancel), color = Color.White) }
            Button(onClick = next.play) { Text(stashString(R.string.player_v5_now)) }
        }
    }
}
