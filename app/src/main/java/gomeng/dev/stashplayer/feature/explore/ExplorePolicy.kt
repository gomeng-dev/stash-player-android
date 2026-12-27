package gomeng.dev.stashplayer.feature.explore

import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.StashExplorePageState
import gomeng.dev.stashplayer.core.model.StashExploreSortOption
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.defaultStashExploreSortOptions
import gomeng.dev.stashplayer.core.model.withoutStashRandomShuffle
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueueContinuation

/** Pagination, errors, display density and a saved filter's name do not change the result set. */
internal data class ExploreCriteria(
    val query: String,
    val filter: StashVideoFilterState,
    val sort: StashExploreSortOption,
    val direction: StashSortDirection,
    val pageSize: Int,
    val hideCompleted: Boolean,
    val recommended: Boolean,
)

internal fun StashExplorePageState.criteria(hideCompleted: Boolean, recommended: Boolean): ExploreCriteria =
    ExploreCriteria(query, videoFilter.copy(savedFilter = null), sortOption, sortDirection, pageSize, hideCompleted, recommended)

internal fun StashExplorePageState.withFilterLinkOrResults(filter: StashVideoFilterState): StashExplorePageState =
    if (videoFilter.copy(savedFilter = null) == filter.copy(savedFilter = null)) copy(videoFilter = filter)
    else withVideoFilter(filter)

internal fun StashExplorePageState.withServerSort(option: StashExploreSortOption): StashExplorePageState {
    if (sortOption == option && option.sort != "random" && !videoFilter.randomShuffle) return this
    val sorted = forSort(option)
    return sorted.copy(videoFilter = sorted.videoFilter.withoutStashRandomShuffle())
}

internal fun StashExplorePageState.withoutRandomSort(): StashExplorePageState =
    if (sortOption.id == "random") withServerSort(defaultStashExploreSortOptions().first())
    else withVideoFilter(videoFilter.withoutStashRandomShuffle())

internal fun StashExplorePageState.continuation(
    hideCompleted: Boolean,
    recommended: Boolean,
): PlayerPlaybackQueueContinuation? = when {
    recommended || !hasMore -> null
    query.isBlank() -> PlayerPlaybackQueueContinuation.Browse(
        sortOption.sort, sortDirection, videoFilter, nextPage, pageSize, hasMore, hideCompleted,
    )
    else -> PlayerPlaybackQueueContinuation.Explore(
        query, sortOption.sort, sortDirection, videoFilter, nextPage, pageSize, hasMore, hideCompleted,
    )
}

internal fun SceneCardModel.fastScrollLabel(sort: String): String = when (sort) {
    "date" -> metadataBadges.firstOrNull { it.id == "date" }?.label
    "duration" -> durationText
    "studio" -> studio
    else -> null
}.orEmpty().ifBlank { title }

internal fun StashExplorePageState.withoutDeletedItems(deletedIds: Set<String>): StashExplorePageState {
    if (deletedIds.isEmpty()) return this
    val remaining = results.filterNot { it.id in deletedIds }
    val removed = results.size - remaining.size
    if (removed == 0) return this
    return copy(
        results = remaining,
        totalCount = totalCount?.let { (it - removed).coerceAtLeast(remaining.size) },
    )
}
