package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.shortsControllerWindowSceneIds
import gomeng.dev.stashplayer.core.model.shortsPrewarmSceneIds
import gomeng.dev.stashplayer.core.model.shouldLoadMoreShorts
import gomeng.dev.stashplayer.core.network.StashServerProfile
import kotlinx.coroutines.launch

@Composable
internal fun BindShortsPool(
    pool: ShortsPlaybackControllerPool?,
    backgroundPlayback: Boolean,
    obscured: Boolean,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val libraryId = LocalStashSession.current.library.storage.id
    val sessions = (LocalContext.current.applicationContext as StashPlayerApp).playbackSessions
    DisposableEffect(lifecycle, pool, backgroundPlayback) {
        val observer = pool?.observeLifecycle(lifecycle, backgroundPlayback)
        onDispose { observer?.let(lifecycle::removeObserver) }
    }
    DisposableEffect(pool, sessions, libraryId) {
        val listener: (Boolean) -> Unit = { available -> pool?.setMediaAvailable(available) }
        pool?.setSessionSink { controller -> sessions.updateShortsSession(listener, controller) }
        sessions.attachShorts(listener, libraryId, deviceOnly = pool?.deviceOnly == true)
        onDispose {
            sessions.detachShorts(listener)
            pool?.releaseAll()
        }
    }
    SideEffect { pool?.setObscured(obscured) }
}

/** The pager never owns the feed. The server and device sources have separate side effects. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ShortsPager(
    feed: ShortsFeedState,
    profile: StashServerProfile?,
    pool: ShortsPlaybackControllerPool,
    requestedPage: Int,
    onRequest: (Int) -> Unit,
    onSettled: (Int) -> Unit,
    onFeedback: (ShortsFeedItem, ShortsExplicitFeedback) -> Unit,
    onRemove: (String) -> Unit,
    onLoadNext: () -> Unit = {},
) {
    val pager = rememberPagerState(initialPage = feed.activeIndex) { feed.items.size }
    var retry by remember(pool) { mutableIntStateOf(0) }
    val latestRequest by rememberUpdatedState(requestedPage)
    val settled = pager.settledPage
    LaunchedEffect(pager, settled, feed.items.size, feed.hasMore, feed.nextPage) {
        if (settled !in feed.items.indices) return@LaunchedEffect
        if (settled != feed.activeIndex) {
            if (latestRequest != settled) onRequest(-1)
            onSettled(settled)
        }
        if (shouldLoadMoreShorts(settled, feed.items.size, feed.hasMore)) onLoadNext()
    }
    LaunchedEffect(requestedPage, feed.items.size, feed.hasMore) {
        when {
            requestedPage < 0 -> Unit
            requestedPage in feed.items.indices -> try {
                pager.animateScrollToPage(requestedPage)
            } finally {
                if (latestRequest == requestedPage) onRequest(-1)
            }
            requestedPage == feed.items.size && feed.hasMore && feed.status != ShortsFeedStatus.Error -> onLoadNext()
            !feed.hasMore -> onRequest(-1)
        }
    }

    val active = feed.items.getOrNull(feed.activeIndex)?.scene
    val window = remember(feed.items, feed.activeIndex) { shortsControllerWindowSceneIds(feed.items, feed.activeIndex) }
    LaunchedEffect(active?.id, window, retry, pool) {
        if (active == null) return@LaunchedEffect
        pool.releaseOutside(window.toSet())
        pool.activate(active)
        pool.ensurePrepared(active)
        val warm = shortsPrewarmSceneIds(feed.items, feed.activeIndex).toSet()
        feed.items.filter { it.scene.id in warm }.forEach { item ->
            launch { pool.ensurePrepared(item.scene) }
        }
    }

    VerticalPager(state = pager, key = { feed.items[it].scene.id }, modifier = Modifier.fillMaxSize()) { page ->
        val item = feed.items[page]
        val id = item.scene.id
        val current = page == feed.activeIndex
        ShortsPage(
            item = item,
            serverProfile = profile,
            activeController = if (current) pool.controllerFor(id) else null,
            streamTitle = if (current) pool.streamFor(id)?.title else null,
            errorMessage = if (current) pool.errorFor(id) else null,
            isActive = current,
            onLike = { onFeedback(item, ShortsExplicitFeedback.Liked) },
            onNotInterested = { onFeedback(item, ShortsExplicitFeedback.NotInterested) },
            onDelete = { onRemove(id) },
            onTogglePlayback = { pool.toggle(id) },
            onSeekTo = { pool.seekTo(id, it) },
            onRetry = {
                pool.clear(id)
                retry++
            },
            onSkip = if (page < feed.items.lastIndex || feed.hasMore) {
                { onRequest(page + 1) }
            } else null,
        )
    }
}
