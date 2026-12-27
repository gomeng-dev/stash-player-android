package gomeng.dev.stashplayer.feature.player

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel

@OptIn(UnstableApi::class)
@Composable
fun PlayerSurface(
    controller: StashPlayerController,
    aspectRatioMode: AspectRatioMode,
    modifier: Modifier = Modifier,
    transformable: Boolean = false,
    zoom: Float = 1f,
    panX: Float = 0f,
    panY: Float = 0f,
    thumbnailUrl: String? = null,
    profile: StashServerProfile? = null,
) {
    var showPoster by remember(controller) { mutableStateOf(!thumbnailUrl.isNullOrBlank()) }
    if (showPoster) {
        DisposableEffect(controller) {
            val listener = object : Player.Listener {
                override fun onRenderedFirstFrame() {
                    showPoster = false
                }
            }
            controller.player.addListener(listener)
            onDispose { controller.player.removeListener(listener) }
        }
    }
    Box(modifier.clipToBounds()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                val view = if (transformable) {
                    LayoutInflater.from(context).inflate(R.layout.player_v5_surface, null, false) as PlayerView
                } else {
                    PlayerView(context)
                }
                view.apply {
                    player = controller.player
                    useController = false
                    keepScreenOn = true
                    subtitleView?.visibility = View.GONE
                    resizeMode = aspectRatioMode.toResizeMode()
                    if (transformable) {
                        // Let the texture fill the letterbox when zoomed. The viewport still clips overflow.
                        (videoSurfaceView?.parent as? ViewGroup)?.clipChildren = false
                    }
                }
            },
            onRelease = { it.player = null },
            update = { view ->
                view.player = controller.player
                view.resizeMode = aspectRatioMode.toResizeMode()
                if (transformable) view.videoSurfaceView?.apply {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                }
            },
        )
        if (showPoster) {
            AsyncImage(
                model = rememberStashThumbnailModel(thumbnailUrl, profile),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(UnstableApi::class)
private fun AspectRatioMode.toResizeMode(): Int = when (this) {
    AspectRatioMode.Fit -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    AspectRatioMode.Crop -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    AspectRatioMode.Stretch -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}
