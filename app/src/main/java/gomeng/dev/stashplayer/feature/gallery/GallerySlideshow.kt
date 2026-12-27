package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import coil3.SingletonImageLoader
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.model.GalleryPhotoSlideshowTrigger
import gomeng.dev.stashplayer.core.model.GalleryPhotoViewerPagePolicy
import gomeng.dev.stashplayer.core.model.resolveGalleryPhotoSlideshowAction
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.buildStashThumbnailRequestSpec
import gomeng.dev.stashplayer.core.ui.components.thumbnailRequest
import kotlinx.coroutines.delay

internal val slideIntervals = listOf(1, 3, 5, 10)

/** One timer per decoded and settled image. Any change cancels the pending delay. */
@Composable
internal fun GallerySlideshow(
    playing: Boolean,
    seconds: Int,
    page: GalleryPhotoViewerPagePolicy,
    ready: Boolean,
    onAdvance: (Int) -> Unit,
    onEnd: () -> Unit,
) {
    val latestAdvance by rememberUpdatedState(onAdvance)
    val latestEnd by rememberUpdatedState(onEnd)
    LaunchedEffect(playing, seconds, page.image?.id, page.currentIndex, page.totalCount, ready) {
        if (!playing || !ready || page.image == null) return@LaunchedEffect
        delay(seconds * 1_000L)
        when (val action = resolveGalleryPhotoSlideshowAction(
            playing = true,
            currentIndex = page.currentIndex,
            totalCount = page.totalCount,
            trigger = GalleryPhotoSlideshowTrigger.Timer,
        )) {
            is GalleryPhotoSlideshowAction.AdvanceTo -> latestAdvance(action.index)
            GalleryPhotoSlideshowAction.PauseAtBoundary -> latestEnd()
            else -> Unit
        }
    }
}

@Composable
internal fun GalleryPreloadNextPhoto(
    url: String?,
    profile: StashServerProfile,
    viewportSize: IntSize,
) {
    val context = LocalContext.current
    DisposableEffect(url, profile, viewportSize) {
        val spec = url?.takeIf { viewportSize.width > 0 && viewportSize.height > 0 }
            ?.let { buildStashThumbnailRequestSpec(it, profile) }
        val preload = spec?.let {
            val request = it.thumbnailRequest(context)
                .size(viewportSize.width, viewportSize.height)
                .build()
            SingletonImageLoader.get(context).enqueue(request)
        }
        onDispose { preload?.dispose() }
    }
}
