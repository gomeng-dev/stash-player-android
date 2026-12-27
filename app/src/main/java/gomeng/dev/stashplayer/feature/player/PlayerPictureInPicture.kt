package gomeng.dev.stashplayer.feature.player

import android.app.Activity
import android.graphics.Rect
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.player.PlaybackSession
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.StashPictureInPictureActionHandler
import gomeng.dev.stashplayer.core.player.StashPictureInPictureController
import gomeng.dev.stashplayer.core.player.StashPictureInPictureRequest
import gomeng.dev.stashplayer.core.player.resolvePlayerPictureInPictureAspectRatio
import gomeng.dev.stashplayer.core.player.shouldExposePictureInPictureButton
import kotlin.math.roundToInt

/** Register only the visible owner. A menu click waits for its sheet to close before entering PiP. */
@Composable
internal fun rememberPlayerPictureInPicture(
    session: PlaybackSession,
    activity: Activity?,
    stream: StashStream,
    enabled: Boolean,
    active: Boolean,
    suspended: Boolean,
    status: PlayerPlaybackUiStatus,
    playing: Boolean,
    locked: Boolean,
    modal: Boolean,
    toggle: () -> Unit,
    previous: (() -> Unit)?,
    next: (() -> Unit)?,
    unavailable: () -> Unit,
): (() -> Unit)? {
    var sourceRect by remember(activity, session) { mutableStateOf<Rect?>(null) }
    DisposableEffect(session, activity, enabled, suspended, active) {
        val root = activity?.window?.decorView?.takeIf { enabled && !suspended && !active }
        val observer = root?.viewTreeObserver
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            sourceRect = session.controller.visibleVideoBounds()
        }
        if (observer != null) {
            observer.addOnGlobalLayoutListener(listener)
            listener.onGlobalLayout()
        }
        onDispose {
            if (observer?.isAlive == true) observer.removeOnGlobalLayoutListener(listener)
        }
    }
    // A transcoded stream or a rotated file can differ from the server metadata.
    val player = session.controller.player
    var decoded by remember(player) { mutableStateOf(player.videoSize) }
    DisposableEffect(player, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) { decoded = videoSize }
        }
        decoded = player.videoSize
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    val request = remember(
        enabled, suspended, status, playing, locked, modal, previous != null, next != null,
        stream.width, stream.height, decoded, sourceRect,
    ) {
        val size = decoded.takeIf { it.width > 0 && it.height > 0 && it.pixelWidthHeightRatio > 0f }
        StashPictureInPictureRequest(
            enabled = enabled && !suspended,
            playbackReady = status == PlayerPlaybackUiStatus.Ready || status == PlayerPlaybackUiStatus.Buffering,
            isPlaying = playing,
            locked = locked,
            modalSurfaceOpen = modal,
            canPlayPrevious = previous != null,
            canPlayNext = next != null,
            aspectRatio = resolvePlayerPictureInPictureAspectRatio(
                size?.let { (it.width * it.pixelWidthHeightRatio).roundToInt() } ?: stream.width,
                size?.height ?: stream.height,
            ).toAndroidRational(),
            sourceRectHint = sourceRect,
        )
    }
    // Updating the frame or controls should replace the params atomically, without toggling
    // automatic entry off between consecutive layouts during a presentation transition.
    key(session, activity) { RegisterPlayerPictureInPicture(request, activity) }
    val latestToggle by rememberUpdatedState(toggle)
    val latestPrevious by rememberUpdatedState(previous)
    val latestNext by rememberUpdatedState(next)
    DisposableEffect(session, suspended) {
        val handler = object : StashPictureInPictureActionHandler {
            override fun onPlayPause() = latestToggle()
            override fun onPrevious() { latestPrevious?.invoke() }
            override fun onNext() { latestNext?.invoke() }
        }
        if (!suspended) StashPictureInPictureController.registerActionHandler(handler)
        onDispose { StashPictureInPictureController.unregisterActionHandler(handler) }
    }
    var requested by remember(session, suspended) { mutableStateOf(false) }
    LaunchedEffect(requested, modal, active) {
        if (!requested || modal) return@LaunchedEffect
        requested = false
        if (!active && !StashPictureInPictureController.enterIfEligible(activity)) unavailable()
    }
    val supported = StashPictureInPictureController.isSupported(activity)
    if (!shouldExposePictureInPictureButton(enabled && !suspended, supported)) return null
    return { requested = true }
}

@Composable
internal fun RegisterPlayerPictureInPicture(request: StashPictureInPictureRequest, activity: Activity?) {
    // Equal layout updates can retain the previous instance. The controller checks identity
    // on disposal to avoid unregistering a replacement player, so use the same instance twice.
    val latestRequest by rememberUpdatedState(request)
    SideEffect { StashPictureInPictureController.register(latestRequest, activity) }
    DisposableEffect(Unit) {
        onDispose { StashPictureInPictureController.unregister(latestRequest, activity) }
    }
}
