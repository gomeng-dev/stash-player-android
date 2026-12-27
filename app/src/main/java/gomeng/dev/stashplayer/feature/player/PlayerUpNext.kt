package gomeng.dev.stashplayer.feature.player

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlaybackEndVisit
import gomeng.dev.stashplayer.core.player.PlayerAutoAdvanceDecision.Advance
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerQueueItem
import gomeng.dev.stashplayer.core.player.PlayerTransportController
import gomeng.dev.stashplayer.core.player.recommendedQueueSceneId
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal class PlayerUpNext(
    val item: PlayerQueueItem,
    val label: String,
    val progress: Float,
    val cancel: () -> Unit,
    val play: () -> Unit,
)

private data class Candidate(val origin: PlayerPlaybackQueue, val advance: Advance) {
    fun available(queue: PlayerPlaybackQueue, recommendations: List<SimilarSceneRecommendation>): Boolean {
        if (origin != queue) return false
        val next = queue.withCurrent(advance.autoAdvancedFromSceneId).nextSceneId()
        if (next != null) return next == advance.nextSceneId
        return !queue.selectionOnly && recommendations.any { it.recommendedQueueSceneId() == advance.nextSceneId }
    }
}

/** Consume the ended event only on explicit cancellation or a validated transition. */
@Composable
internal fun rememberPlayerUpNext(
    visit: PlaybackEndVisit,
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
    val ended = status == PlayerPlaybackUiStatus.Ended
    var consumed by remember(visit, ended) { mutableStateOf(ended && visit.consumed) }
    var candidate by remember(visit, ended) { mutableStateOf<Candidate?>(null) }
    val currentQueue by rememberUpdatedState(queue)
    val currentRecommendations by rememberUpdatedState(recommendations)
    val openNext by rememberUpdatedState(advance)
    LaunchedEffect(visit, ended, eligible, consumed, queue, recommendations) {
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
            status, sceneId, null, queue, recommendations.ifEmpty { loadRecommendations() },
        )
        candidate = (suggested as? Advance)?.let { Candidate(queue, it) }
    }
    val current = candidate?.takeIf {
        ended && eligible && !consumed && it.available(queue, recommendations)
    } ?: return null
    val item = current.advance.queue.items.firstOrNull { it.sceneId == current.advance.nextSceneId } ?: return null
    var remaining by remember(visit, item.sceneId) {
        mutableIntStateOf(if (visit.nextId == item.sceneId) ((visit.remainingMillis + 999L) / 1_000L).toInt() else 5)
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val paused by rememberUpdatedState(blocked || !lifecycle.isAtLeast(Lifecycle.State.RESUMED))
    val play: () -> Unit = {
        if (!paused && !consumed && candidate == current &&
            current.available(currentQueue, currentRecommendations) && visit.consume(item.sceneId)
        ) {
            consumed = true
            candidate = null
            openNext(current.advance)
        }
    }
    LaunchedEffect(current, paused) {
        visit.select(item.sceneId)
        if (paused) return@LaunchedEffect
        var previous = SystemClock.elapsedRealtime()
        while (visit.remainingMillis > 0L && !visit.consumed && visit.nextId == item.sceneId) {
            delay(minOf(100L, visit.remainingMillis))
            val now = SystemClock.elapsedRealtime()
            visit.tick(item.sceneId, now - previous)
            previous = now
            remaining = ((visit.remainingMillis + 999L) / 1_000L).toInt()
        }
        if (!visit.consumed && visit.remainingMillis == 0L) play()
    }
    val recommended = queue.nextSceneId() == null
    return PlayerUpNext(
        item = item,
        progress = remaining / 5f,
        label = stashString(if (recommended) R.string.player_v5_recommended else R.string.player_v5_up_next, remaining),
        cancel = {
            if (candidate == current && visit.consume(item.sceneId)) {
                consumed = true
                candidate = null
            }
        },
        play = play,
    )
}

@Composable
internal fun PlayerUpNextCard(next: PlayerUpNext, profile: StashServerProfile, modifier: Modifier) {
    Column(
        modifier = modifier.widthIn(max = 346.dp).fillMaxWidth()
            .background(Color(0xE614151C), RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = .14f), RoundedCornerShape(24.dp))
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            PlayerPlaylistThumbnail(next.item.thumbnailUrl, profile, next.item.title)
            Column {
                Text(
                    next.label, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = Color(0xFFADBEFF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                )
                Text(next.item.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                next.item.durationText?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = .2f))) {
            Box(Modifier.fillMaxWidth(next.progress).height(3.dp).background(Color(0xFF87B6FF)))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(R.string.player_v5_cancel to next.cancel, R.string.player_v5_now to next.play).forEach { (label, click) ->
                Box(
                    modifier = Modifier.weight(1f).height(48.dp).clip(CircleShape)
                        .background(if (label == R.string.player_v5_now) MiuixTheme.colorScheme.primary else Color.White.copy(alpha = .11f))
                        .clickable(role = Role.Button, onClick = click),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stashString(label), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
