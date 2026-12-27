package gomeng.dev.stashplayer.core.player

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.debug.StashDebugLogBuffer
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.model.formatSimilarSceneDuration
import gomeng.dev.stashplayer.core.network.SimilarScenesRepository
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class PlaybackSuggestions(
    val source: SimilarVideosRecommendationSource = SimilarVideosRecommendationSource.HybridBackend,
    val items: List<SimilarSceneRecommendation> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
) {
    /** Resolve all three actions against the latest server result, including any local deletions. */
    fun queueItem(id: String): PlayerQueueItem? {
        val requested = id.trim().takeIf(String::isNotEmpty) ?: return null
        val suggestion = items.firstOrNull {
            it.sceneId.trim() == requested || it.scene.id.trim() == requested
        } ?: return null
        val scene = suggestion.scene
        return PlayerQueueItem(
            sceneId = requested,
            title = scene.title.ifBlank { scene.fileName?.takeIf(String::isNotBlank) ?: requested },
            thumbnailUrl = scene.thumbnailUrl ?: scene.spriteImageUrl,
            durationText = formatSimilarSceneDuration(scene.durationSeconds),
        )
    }
}

/** One request per playback session. A fullscreen transition only detaches a waiter. */
internal class PlaybackRecommendations(
    private val scope: CoroutineScope,
    private val sceneId: String,
    private val repository: SimilarScenesRepository,
) {
    private val suggestions = MutableStateFlow(PlaybackSuggestions())
    val state = suggestions.asStateFlow()
    private var requests = PlayerSimilarRecommendationsRequestState()
    private var retryKey = 0L
    private var inFlight: Deferred<List<SimilarSceneRecommendation>>? = null
    private val deleted = mutableSetOf<String>()

    fun discardDeleted(ids: Set<String>) {
        if (ids.isEmpty()) return
        deleted += ids
        suggestions.value = state.value.copy(items = available(state.value.items))
    }

    private fun available(items: List<SimilarSceneRecommendation>) =
        items.filterNot { it.sceneId in deleted || it.scene.id in deleted }

    suspend fun load(retry: Boolean = false): List<SimilarSceneRecommendation> {
        inFlight?.let { return it.await() }
        if (retry) retryKey++
        if (!shouldRequestSimilarRecommendationsForWatchPage(sceneId, true, requests, retryKey)) {
            return state.value.items
        }
        val key = PlayerSimilarRecommendationsRequestKey(sceneId.trim(), retryKey)
        requests = requests.markSimilarRecommendationsRequestStarted(key)
        suggestions.value = PlaybackSuggestions(loading = true)
        val request = scope.async(start = CoroutineStart.LAZY) {
            try {
                StashDebugLogBuffer.record("Player", playerSimilarRecommendationsRequestStartLogMessage(sceneId, retryKey))
                val result = repository.getSimilarScenesWithSource(sceneId, limit = 10).getOrThrow()
                requests = requests.markSimilarRecommendationsRequestCompleted(key)
                val items = available(result.recommendations)
                suggestions.value = PlaybackSuggestions(result.source, items)
                StashDebugLogBuffer.record(
                    "Player", playerSimilarRecommendationsLoadedLogMessage(sceneId, result.source, items.size),
                )
                items
            } catch (cancelled: CancellationException) {
                requests = requests.markSimilarRecommendationsRequestCancelled(key)
                suggestions.value = PlaybackSuggestions()
                throw cancelled
            } catch (error: Exception) {
                requests = requests.markSimilarRecommendationsRequestCompleted(key)
                suggestions.value = PlaybackSuggestions(
                    error = sanitizePlaybackErrorText(error.message) ?: stashString(R.string.auto_kr_0473),
                )
                StashDebugLogBuffer.record("Player", "Similar recommendations request failed")
                emptyList()
            } finally {
                inFlight = null
            }
        }
        inFlight = request
        return request.await()
    }
}
