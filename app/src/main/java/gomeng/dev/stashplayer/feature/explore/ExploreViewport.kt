package gomeng.dev.stashplayer.feature.explore

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import gomeng.dev.stashplayer.core.model.LibraryAnchor
import gomeng.dev.stashplayer.core.model.StashExplorePageState
import gomeng.dev.stashplayer.core.model.StashScenesViewMode
import gomeng.dev.stashplayer.core.model.orderedLibraryAnchors
import gomeng.dev.stashplayer.core.model.resolveLibraryAnchor
import gomeng.dev.stashplayer.core.model.toPersistedFilterState
import kotlinx.coroutines.flow.first
import okio.ByteString.Companion.encodeUtf8

private const val MAX_SAVED_ANCHORS = 20

/** Item offsets are relative to the results viewport, below the controls and system bars. */
internal class ExploreViewport(
    private val grid: LazyGridState,
    private val list: LazyListState,
) {
    private var userMoved = false
    internal var bookmark: ExploreBookmark? = null
        private set

    fun cancelRestoration() {
        userMoved = true
        bookmark = null
    }

    fun restoreBookmark(saved: ExploreBookmark) {
        bookmark = saved
    }

    fun restoreSort(page: StashExplorePageState): StashExplorePageState {
        val saved = bookmark ?: return page
        if (!saved.matches(page)) {
            bookmark = null
            return page
        }
        // The server assigns a new order for every unseeded random request.
        return if (page.sortOption.id == "random" && saved.sort.startsWith("random_")) {
            page.copy(sortOption = page.sortOption.copy(sort = saved.sort))
        } else page
    }

    fun capture(route: ExploreRouteStateViewModel): ExploreBookmark? {
        bookmark?.let { return it }
        val page = route.pageState
        if (!route.didApplyPersistedExploreState || route.showingRecommendations || page.results.isEmpty()) return null
        val visible = route.returnAnchors.ifEmpty { anchors(route.viewMode, null) }
        return ExploreBookmark(page.searchKey(), page.nextPage - 1, page.sortOption.sort, visible.take(MAX_SAVED_ANCHORS))
    }

    fun restored() {
        bookmark = null
    }

    fun reset() {
        grid.requestScrollToItem(0)
        list.requestScrollToItem(0)
    }

    fun anchors(
        mode: StashScenesViewMode,
        ids: List<String>?,
        preferred: String? = null,
    ): List<LibraryAnchor> {
        val positions = if (mode == StashScenesViewMode.Grid) {
            grid.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                val key = item.key as? String ?: return@mapNotNull null
                if (ids != null && ids.getOrNull(item.index) != key) return@mapNotNull null
                LibraryAnchor(key, item.index, item.offset.y)
            }
        } else {
            list.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                val key = item.key as? String ?: return@mapNotNull null
                if (ids != null && ids.getOrNull(item.index) != key) return@mapNotNull null
                LibraryAnchor(key, item.index, item.offset)
            }
        }
        return orderedLibraryAnchors(positions, preferred)
    }

    fun retainGridRow(ids: List<String>) {
        anchors(StashScenesViewMode.Grid, ids).firstOrNull()?.let {
            grid.requestScrollToItem(it.index, -it.offset)
        }
    }

    suspend fun restore(mode: StashScenesViewMode, target: LibraryAnchor) {
        val inGrid = mode == StashScenesViewMode.Grid
        snapshotFlow {
            if (inGrid) grid.layoutInfo.totalItemsCount else list.layoutInfo.totalItemsCount
        }.first { it > target.index }
        fun interrupted() = userMoved || if (inGrid) grid.isScrollInProgress else list.isScrollInProgress
        if (interrupted()) return
        if (inGrid) grid.scrollToItem(target.index, -target.offset)
        else list.scrollToItem(target.index, -target.offset)

        // Lazy measurement may adjust a row after the first pass, particularly on a density change.
        withFrameNanos { }
        if (interrupted()) return
        val actual = if (inGrid) {
            grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == target.sceneId }?.offset?.y
        } else {
            list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == target.sceneId }?.offset
        } ?: return
        val correction = (actual - target.offset).toFloat()
        if (correction == 0f) return
        if (inGrid) grid.scrollBy(correction) else list.scrollBy(correction)
    }
}

internal fun Modifier.cancelRestoreOnInput(viewport: ExploreViewport): Modifier = pointerInput(viewport) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.type == PointerEventType.Press || event.type == PointerEventType.Scroll) {
                viewport.cancelRestoration()
                break
            }
        }
    }
}

// Keep only the paging depth and visible neighbors. Reload cards from the scoped server
// after process death instead of persisting a potentially large and stale result list.
internal data class ExploreBookmark(
    val searchKey: String,
    val lastPage: Int,
    val sort: String,
    val anchors: List<LibraryAnchor>,
) {
    fun matches(page: StashExplorePageState) = page.searchKey() == searchKey
}

// Match the full search without putting the query text in the saved activity state.
private fun StashExplorePageState.searchKey() =
    toPersistedFilterState().serializeForStorage().encodeUtf8().sha256().hex()

@Composable
internal fun rememberExploreViewport(
    route: ExploreRouteStateViewModel,
    library: String,
    grid: LazyGridState,
    list: LazyListState,
): ExploreViewport {
    val saver = listSaver<ExploreViewport, Any>(
        save = { viewport ->
            val saved = viewport.capture(route) ?: return@listSaver emptyList()
            buildList {
                add(library)
                add(saved.searchKey)
                add(saved.lastPage)
                add(saved.sort)
                for (item in saved.anchors) {
                    add(item.sceneId)
                    add(item.index)
                    add(item.offset)
                }
            }
        },
        restore = { values ->
            if (values.size < 4 || values[0] != library || (values.size - 4) % 3 != 0) return@listSaver null
            val searchKey = values[1] as? String ?: return@listSaver null
            val anchors = values.drop(4).chunked(3).map { LibraryAnchor(it[0] as String, it[1] as Int, it[2] as Int) }
            ExploreViewport(grid, list).apply {
                restoreBookmark(ExploreBookmark(searchKey, values[2] as Int, values[3] as String, anchors))
            }
        },
    )
    return rememberSaveable(grid, list, library, saver = saver) { ExploreViewport(grid, list) }
}

@Composable
internal fun RestoreExploreViewport(
    viewport: ExploreViewport,
    route: ExploreRouteStateViewModel,
    criteria: ExploreCriteria,
    visibleIds: List<String>,
    ready: Boolean,
    loadMore: () -> Unit,
) {
    val pending = remember(viewport) { route.returnAnchors }
    val mode = route.viewMode
    val page = route.pageState
    LaunchedEffect(criteria, route.didApplyPersistedExploreState) {
        if (!route.didApplyPersistedExploreState) return@LaunchedEffect
        if (route.lastCriteria != null && route.lastCriteria != criteria) {
            route.returnAnchors = emptyList()
            route.selection = route.selection.clear()
            viewport.restored()
            viewport.reset()
        }
        route.lastCriteria = criteria
    }
    LaunchedEffect(ready, visibleIds, pending, mode, page.nextPage, page.isLoading, page.error) {
        if (!ready || page.isLoading || page.totalCount == null || page.error != null) return@LaunchedEffect
        val saved = viewport.bookmark?.takeIf { !criteria.recommended && it.matches(page) }
        if (saved != null && page.hasMore && page.nextPage <= saved.lastPage) {
            loadMore()
            return@LaunchedEffect
        }
        val candidates = pending.takeIf { it.isNotEmpty() && route.returnAnchors == it } ?: saved?.anchors.orEmpty()
        val target = resolveLibraryAnchor(candidates, visibleIds)
        if (target != null) viewport.restore(mode, target)
        viewport.restored()
        if (route.returnAnchors == pending) route.returnAnchors = emptyList()
    }
}
