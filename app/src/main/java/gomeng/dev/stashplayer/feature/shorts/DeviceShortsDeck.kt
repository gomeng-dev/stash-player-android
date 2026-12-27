package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.model.buildShortsRecommendationSignals
import gomeng.dev.stashplayer.core.model.coerceShortsMaxDurationSeconds
import gomeng.dev.stashplayer.core.model.nextStashRandomSortSeed
import gomeng.dev.stashplayer.core.model.rankShortsCandidates
import gomeng.dev.stashplayer.core.model.rerankShortsTail
import gomeng.dev.stashplayer.core.model.toggleShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.withoutShortsItems
import gomeng.dev.stashplayer.core.player.deviceMovieAllowed

/** Device IDs, feedback, exclusions and viewing history expire with this selection. */
internal class DeviceShortsDeck(
    private val sources: List<Pair<SceneCardModel, Long>>,
    initialMaxSeconds: Int,
) {
    private val removed = mutableSetOf<String>()
    private var records by mutableStateOf(emptyMap<String, ShortsInteractionRecord>())
    val history get() = records.values.sortedByDescending { it.updatedAt }
    var limit by mutableIntStateOf(coerceShortsMaxDurationSeconds(initialMaxSeconds))
        private set
    var seed by mutableIntStateOf(nextStashRandomSortSeed())
        private set
    var feed by mutableStateOf(buildFeed())
        private set

    private fun buildFeed(): ShortsFeedState {
        val eligible = sources.mapNotNull { (scene, duration) ->
            scene.takeIf { it.id !in removed && deviceMovieAllowed(duration, limit) }
        }
        return ShortsFeedState(
            items = rankShortsCandidates(eligible, buildShortsRecommendationSignals(history), seed),
            status = if (eligible.isEmpty()) ShortsFeedStatus.Empty else ShortsFeedStatus.Ready,
            hasMore = false,
        )
    }

    fun setMaxSeconds(seconds: Int) {
        val next = coerceShortsMaxDurationSeconds(seconds)
        if (next == limit) return
        limit = next
        shuffle()
    }

    fun shuffle() {
        seed = nextStashRandomSortSeed()
        feed = buildFeed()
    }

    fun select(index: Int) {
        if (index in feed.items.indices) feed = feed.copy(activeIndex = index)
    }

    fun remove(id: String) {
        removed += id
        records -= id
        feed = feed.withoutShortsItems(setOf(id))
    }

    private fun recordFor(scene: SceneCardModel) = records[scene.id] ?: ShortsInteractionRecord(
        sceneId = scene.id, explicitFeedback = ShortsExplicitFeedback.None, impressionCount = 0,
        completedCount = 0, skipCount = 0, replayCount = 0, totalWatchMs = 0, lastProgress = 0f,
        tagIdsSnapshot = emptyList(), studioSnapshot = scene.studio, updatedAt = 0,
    )

    fun record(scene: SceneCardModel, outcome: ShortsInteractionOutcome, watchMs: Long, progress: Float) {
        if (scene.id in removed) return
        val old = recordFor(scene)
        records += scene.id to old.copy(
            impressionCount = old.impressionCount + 1,
            completedCount = old.completedCount + if (outcome == ShortsInteractionOutcome.Completed) 1 else 0,
            skipCount = old.skipCount + if (outcome == ShortsInteractionOutcome.Skipped) 1 else 0,
            replayCount = old.replayCount + if (outcome == ShortsInteractionOutcome.Replay) 1 else 0,
            totalWatchMs = old.totalWatchMs + watchMs.coerceAtLeast(0L),
            lastProgress = progress.coerceIn(0f, 1f),
            updatedAt = System.currentTimeMillis(),
        )
        refreshOrder()
    }

    fun toggle(item: ShortsFeedItem, requested: ShortsExplicitFeedback) {
        val id = item.scene.id
        if (id in removed) return
        val old = recordFor(item.scene)
        records += id to old.copy(
            explicitFeedback = toggleShortsExplicitFeedback(old.explicitFeedback, requested),
            updatedAt = System.currentTimeMillis(),
        )
        refreshOrder()
    }

    fun resetHistory() {
        records = emptyMap()
        refreshOrder()
    }

    private fun refreshOrder() {
        val updated = feed.items.map { item ->
            item.copy(explicitFeedback = records[item.scene.id]?.explicitFeedback ?: ShortsExplicitFeedback.None)
        }
        feed = rerankShortsTail(feed.copy(items = updated), buildShortsRecommendationSignals(history), seed = seed)
    }
}
