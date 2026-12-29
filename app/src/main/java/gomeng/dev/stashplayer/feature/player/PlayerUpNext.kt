package gomeng.dev.stashplayer.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.player.PlaybackEndVisit
import gomeng.dev.stashplayer.core.player.PlayerAutoAdvanceDecision.Advance
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerTransportController

/** Follow the queue even when the controls are locked or the activity is in PiP. */
@Composable
internal fun PlayerAutoAdvanceEffect(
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
) {
    val ended = status == PlayerPlaybackUiStatus.Ended
    var checkedPage by remember(visit, ended, queue) { mutableStateOf(false) }
    val openNext by rememberUpdatedState(advance)
    LaunchedEffect(visit, ended, eligible, blocked, queue, recommendations, checkedPage) {
        if (!ended || !eligible || blocked || visit.consumed) return@LaunchedEffect
        val queued = PlayerTransportController.resolveEndedAutoAdvance(status, sceneId, null, queue)
        if (queued is Advance) {
            if (visit.consume()) openNext(queued)
            return@LaunchedEffect
        }
        if (queue.selectionOnly || queue.currentSceneId != sceneId) return@LaunchedEffect
        if (!checkedPage) {
            // Let a newly appended queue page recompose before choosing a recommendation.
            ensurePage(sceneId, 1)
            checkedPage = true
            return@LaunchedEffect
        }
        val suggested = PlayerTransportController.resolveEndedRecommendedAutoAdvance(
            status, sceneId, null, queue, recommendations.ifEmpty { loadRecommendations() },
        )
        if (suggested is Advance && visit.consume()) openNext(suggested)
    }
}
