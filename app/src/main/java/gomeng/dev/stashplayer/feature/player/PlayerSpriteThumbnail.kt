package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.BitmapImage
import coil3.ImageLoader
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Size
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashSpriteFrame
import gomeng.dev.stashplayer.core.network.fitsSpriteSheet
import gomeng.dev.stashplayer.core.network.spritePreviewCacheKey
import gomeng.dev.stashplayer.core.network.spritePreviewHeadersFor
import gomeng.dev.stashplayer.core.ui.components.withStashHeaders
import kotlin.math.roundToInt

@Composable
internal fun rememberPlayerSpriteSheet(
    frame: StashSpriteFrame?,
    serverProfile: StashServerProfile?,
    imageLoader: ImageLoader,
    seeking: Boolean,
): ImageBitmap? {
    if (frame == null) return null
    val context = LocalContext.current
    // Key the request to the sheet, not the tile: scrubbing reuses Coil's decoded bitmap.
    val request = remember(context, frame.url, serverProfile) {
        val headers = serverProfile?.spritePreviewHeadersFor(frame).orEmpty()
        val cacheKey = spritePreviewCacheKey(frame.url, headers)
        ImageRequest.Builder(context)
            .data(frame.url)
            .size(Size.ORIGINAL)
            .allowHardware(false)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .withStashHeaders(headers)
            .build()
    }
    return key(request) {
        val painter = rememberAsyncImagePainter(request, imageLoader)
        LaunchedEffect(seeking) {
            if (seeking && painter.state.value is AsyncImagePainter.State.Error) painter.restart()
        }
        val state = painter.state.collectAsStateWithLifecycle().value
        val bitmap = ((state as? AsyncImagePainter.State.Success)?.result?.image as? BitmapImage)?.bitmap
        remember(bitmap) { bitmap?.asImageBitmap() }
    }
}

@Composable
internal fun PlayerSpriteThumbnail(frame: StashSpriteFrame, image: ImageBitmap) {
    if (!frame.fitsSpriteSheet(image.width, image.height)) return
    val window = playerWindowSize()
    val compact = window.width <= 370.dp || window.height <= 355.dp
    val tile = if (compact) Modifier.size(108.dp, 55.dp) else Modifier.size(140.dp, 74.dp)
    Canvas(tile.clip(RoundedCornerShape(14.dp))) {
        val scale = minOf(size.width / frame.width, size.height / frame.height)
        val width = (frame.width * scale).roundToInt().coerceAtLeast(1)
        val height = (frame.height * scale).roundToInt().coerceAtLeast(1)
        drawImage(
            image = image,
            srcOffset = IntOffset(frame.x, frame.y),
            srcSize = IntSize(frame.width, frame.height),
            dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), ((size.height - height) / 2).roundToInt()),
            dstSize = IntSize(width, height),
        )
    }
}
