package gomeng.dev.stashplayer.core.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashThumbnailRequestSpec
import gomeng.dev.stashplayer.core.network.buildStashThumbnailRequestSpec
import gomeng.dev.stashplayer.core.network.spritePreviewCacheKey

internal fun ImageRequest.Builder.withStashHeaders(headers: Map<String, String>): ImageRequest.Builder {
    if (headers.isEmpty()) return this
    return httpHeaders(NetworkHeaders.Builder().apply {
        headers.forEach { (name, value) -> set(name, value) }
    }.build())
}

// Use the same identity for gallery prefetch and display. Never reuse a response across sessions.
internal fun StashThumbnailRequestSpec.thumbnailRequest(context: Context): ImageRequest.Builder {
    val key = spritePreviewCacheKey(url, requestHeaders)
    return ImageRequest.Builder(context)
        .data(url)
        .withStashHeaders(requestHeaders)
        .memoryCacheKey(key)
        .diskCacheKey(key)
}

@Composable
fun rememberStashThumbnailModel(
    thumbnailUrl: String?,
    serverProfile: StashServerProfile?,
): ImageRequest? {
    val context = LocalContext.current
    return remember(context, thumbnailUrl, serverProfile) {
        buildStashThumbnailRequestSpec(thumbnailUrl, serverProfile)?.thumbnailRequest(context)?.build()
    }
}
