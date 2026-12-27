package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryPhotoZoomPolicy
import gomeng.dev.stashplayer.core.model.GalleryPhotoZoomState
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomOnDoubleTap
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomShouldHandleTransform
import gomeng.dev.stashplayer.core.model.galleryPhotoZoomTransform
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel

@Composable
internal fun GalleryPhotoCanvas(
    image: GalleryImageModel,
    profile: StashServerProfile,
    contentScale: ContentScale,
    attempt: Int,
    zoomStates: MutableMap<String, GalleryPhotoZoomState>,
    decoded: MutableMap<String, Boolean>,
    onTap: (x: Float, width: Float) -> Unit,
    onZoom: () -> Unit,
) {
    val model = rememberStashThumbnailModel(image.bestViewerImageUrl, profile)
    val tap by rememberUpdatedState(onTap)
    val zoom by rememberUpdatedState(onZoom)
    val id = image.id
    DisposableEffect(id, model, attempt) {
        onDispose { decoded.remove(id) }
    }
    if (model == null) {
        LaunchedEffect(id, attempt) { decoded[id] = false }
        return
    }

    Box(
        modifier = Modifier.fillMaxSize()
            .pointerInput(id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.type != PointerEventType.Scroll) continue
                        val wheel = event.changes.firstOrNull { !it.isConsumed && it.scrollDelta.y != 0f } ?: continue
                        val state = zoomStates[id] ?: GalleryPhotoZoomState()
                        // Mouse deltas are wheel steps, unlike touch distances in pixels.
                        zoomStates[id] = galleryZoomAt(
                            state, state.scale - wheel.scrollDelta.y * 0.5f,
                            wheel.position.x, wheel.position.y, size.width.toFloat(), size.height.toFloat(),
                        )
                        wheel.consume()
                        zoom()
                    }
                }
            }
            .pointerInput(id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var pinching = false
                    var transforming = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val count = event.changes.count { it.pressed }
                        val state = zoomStates[id] ?: GalleryPhotoZoomState()
                        pinching = pinching || count > 1
                        if (pinching || (galleryPhotoZoomShouldHandleTransform(count, state) &&
                                event.changes.any { it.positionChanged() })
                        ) {
                            if (!transforming) zoom()
                            transforming = true
                            val pan = event.calculatePan()
                            val focus = event.calculateCentroid(useCurrent = false).takeIf { it.isSpecified }
                            zoomStates[id] = galleryZoomAt(
                                state,
                                state.scale * event.calculateZoom(),
                                focus?.x ?: size.width / 2f,
                                focus?.y ?: size.height / 2f,
                                size.width.toFloat(), size.height.toFloat(),
                                pan.x, pan.y,
                            )
                            event.changes.forEach { it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(id) {
                detectTapGestures(
                    onTap = { position -> tap(position.x, size.width.toFloat()) },
                    onDoubleTap = { position ->
                        zoomStates[id] = galleryDoubleTapZoom(
                            zoomStates[id] ?: GalleryPhotoZoomState(),
                            position.x,
                            position.y,
                            size.width.toFloat(),
                            size.height.toFloat(),
                        )
                        zoom()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        key(attempt) {
            AsyncImage(
                model = model,
                contentDescription = image.title,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    val state = zoomStates[id] ?: GalleryPhotoZoomState()
                    scaleX = state.scale
                    scaleY = state.scale
                    translationX = state.offsetX
                    translationY = state.offsetY
                },
                contentScale = contentScale,
                onSuccess = { decoded[id] = true },
                onError = { decoded[id] = false },
            )
        }
    }
}

internal fun galleryDoubleTapZoom(
    state: GalleryPhotoZoomState,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
): GalleryPhotoZoomState {
    val target = galleryPhotoZoomOnDoubleTap(state)
    return if (target.scale <= 1f) target else galleryZoomAt(state, target.scale, x, y, width, height)
}

/** Keep the photo under the pointer or the pinch midpoint while scaling around the layer center. */
internal fun galleryZoomAt(
    state: GalleryPhotoZoomState,
    targetScale: Float,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    panX: Float = 0f,
    panY: Float = 0f,
): GalleryPhotoZoomState {
    if (!targetScale.isFinite() || !x.isFinite() || !y.isFinite()) return state
    val policy = GalleryPhotoZoomPolicy()
    val ratio = targetScale.coerceIn(policy.minScale, policy.maxScale) / state.scale
    return galleryPhotoZoomTransform(
        state = state,
        zoomChange = ratio,
        panX = panX + (width / 2f + state.offsetX - x) * (ratio - 1f),
        panY = panY + (height / 2f + state.offsetY - y) * (ratio - 1f),
        viewportWidth = width,
        viewportHeight = height,
        policy = policy,
    )
}
