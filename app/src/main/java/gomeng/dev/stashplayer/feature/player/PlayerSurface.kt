package gomeng.dev.stashplayer.feature.player

import android.os.Build
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.scale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.BitmapImage
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.allowHardware
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import kotlin.math.roundToInt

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
    posterScale: ContentScale = ContentScale.Fit,
    showBackdrop: Boolean = transformable,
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
    // Share the poster request with the letterbox. Reuse it on aspect changes and never read video frames.
    val artwork = if (showBackdrop && !thumbnailUrl.isNullOrBlank()) {
        val request = rememberStashThumbnailModel(thumbnailUrl, profile)
        request?.let { model ->
            val bounded = remember(model) {
                model.newBuilder().size(1280).allowHardware(Build.VERSION.SDK_INT >= 31).build()
            }
            rememberAsyncImagePainter(bounded)
        }
    } else null
    Box(modifier.clipToBounds()) {
        if (artwork != null && aspectRatioMode == AspectRatioMode.Fit) PlayerBackdrop(artwork)
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                val view = if (transformable) {
                    LayoutInflater.from(context).inflate(R.layout.player_v5_surface, FrameLayout(context), false) as PlayerView
                } else {
                    PlayerView(context)
                }
                view.apply {
                    useController = false
                    keepScreenOn = true
                    subtitleView?.visibility = View.GONE
                    resizeMode = aspectRatioMode.toResizeMode()
                    if (transformable) {
                        // Both the fitted frame and its parent must allow the transformed texture
                        // into the letterbox. The outer Compose viewport still clips overflow.
                        clipChildren = false
                        (videoSurfaceView?.parent as? ViewGroup)?.clipChildren = false
                    }
                }
            },
            onRelease = controller::detach,
            update = { view ->
                controller.attach(view)
                view.resizeMode = aspectRatioMode.toResizeMode()
                if (transformable) view.videoSurfaceView?.apply {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                }
            },
        )
        if (showPoster && artwork != null) {
            Image(artwork, null, Modifier.fillMaxSize(), contentScale = posterScale)
        } else if (showPoster) {
            AsyncImage(
                model = rememberStashThumbnailModel(thumbnailUrl, profile),
                contentDescription = null,
                contentScale = posterScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun PlayerBackdrop(painter: AsyncImagePainter) {
    val fill = Modifier.fillMaxSize().graphicsLayer {
        alpha = .45f
        scaleX = 1.18f
        scaleY = 1.18f
    }
    if (Build.VERSION.SDK_INT >= 31) {
        Image(painter, null, fill.blur(20.dp), contentScale = ContentScale.Crop)
    } else {
        // Android 10 and 11 have no RenderEffect. Bilinear enlargement of a tiny preview
        // softens the same cached cover without a second download or a per-frame filter.
        val state by painter.state.collectAsStateWithLifecycle()
        val image = (state as? AsyncImagePainter.State.Success)?.result?.image as? BitmapImage ?: return
        val preview = remember(image) {
            val bitmap = image.bitmap
            val scale = 16f / maxOf(bitmap.width, bitmap.height)
            bitmap.scale(
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
            ).asImageBitmap()
        }
        Image(preview, null, fill, contentScale = ContentScale.Crop)
    }
}

@OptIn(UnstableApi::class)
private fun AspectRatioMode.toResizeMode(): Int = when (this) {
    AspectRatioMode.Fit -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    AspectRatioMode.Crop -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    AspectRatioMode.Stretch -> AspectRatioFrameLayout.RESIZE_MODE_FILL
}
