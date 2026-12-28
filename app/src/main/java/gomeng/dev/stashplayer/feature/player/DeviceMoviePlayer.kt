package gomeng.dev.stashplayer.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.Player
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.findHostActivity
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.BrightnessController
import gomeng.dev.stashplayer.core.player.DeviceMovie
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.VideoZoom
import gomeng.dev.stashplayer.core.player.VolumeController
import gomeng.dev.stashplayer.core.player.defaultPlayerFullscreenSeekBarVisualPolicy
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.player.playerAspectRatioToggleContentDescription
import gomeng.dev.stashplayer.core.player.playerFastPlaybackHoldHudText
import gomeng.dev.stashplayer.core.ui.components.ReusablePlayerSeekRow
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text

/** A temporary local surface. No Stash ID, progress report, preload, playlist or background service. */
@Composable
internal fun DeviceMoviePlayer(movie: DeviceMovie, files: PlayerDeviceFiles, settings: PlaybackPreferences) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val controller = remember(movie, lifecycle) { StashPlayerController(context.applicationContext, profile = null) }
    val brightness = remember(context) { context.findHostActivity()?.let(::BrightnessController) }
    val volume = remember(context) { VolumeController(context) }
    val title = stashString(R.string.playback_device_title)
    var muted by remember(movie) { mutableStateOf(true) }
    var position by remember(movie) { mutableLongStateOf(0L) }
    var playing by remember(movie) { mutableStateOf(false) }
    var ended by remember(movie) { mutableStateOf(false) }
    var failed by remember(movie) { mutableStateOf(false) }
    var buffering by remember(movie) { mutableStateOf(true) }
    var controls by remember(movie) { mutableStateOf(true) }
    var interaction by remember(movie) { mutableIntStateOf(0) }
    var ratio by remember(movie) { mutableStateOf(AspectRatioMode.Fit) }
    var viewport by remember(movie) { mutableStateOf(IntSize.Zero) }
    var zoom by remember(movie, ratio, viewport) { mutableStateOf(VideoZoom()) }
    var preview by remember(movie) { mutableStateOf<Long?>(null) }
    var precision by remember(movie) { mutableIntStateOf(1) }
    var hint by remember(movie) { mutableStateOf<String?>(null) }
    var lower by remember { mutableStateOf(IntSize.Zero) }
    var noticeHeightPx by remember { mutableIntStateOf(0) }
    var upper by remember { mutableStateOf(IntSize.Zero) }
    val track = files.captions.takeUnless { settings.subtitleLanguage == SubtitleLanguagePreference.Off }
    val line = rememberDeviceCue(controller, track)
    fun exit() {
        if (zoom.scale > 1f) zoom = VideoZoom() else files.movie = null
    }
    fun toggle() {
        interaction++
        if (ended) controller.seekTo(0L, resumePlayback = true) else controller.playPause()
    }
    LaunchedEffect(controller, failed) {
        if (failed) return@LaunchedEffect
        controller.awaitVideoSurface()
        controller.player.volume = if (muted) 0f else 1f
        controller.prepare(movie.uri, title, playWhenReady = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    BackHandler(enabled = files.panel == null) { exit() }
    DisposableEffect(controller, lifecycle) {
        var resume = !lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    resume = controller.playbackRequested
                    controller.pause()
                }
                Lifecycle.Event.ON_START -> if (resume) {
                    resume = false
                    controller.resumePlaybackIfDesired(true)
                }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            brightness?.restore()
            controller.release()
        }
    }
    LaunchedEffect(controller) {
        val player = controller.player
        while (true) {
            position = player.currentPosition.coerceIn(0L, movie.durationMs)
            ended = player.playbackState == Player.STATE_ENDED
            playing = controller.playbackRequested && !ended
            buffering = player.playbackState == Player.STATE_BUFFERING
            failed = controller.lastError != null
            delay(160)
        }
    }
    val touchExploration = rememberPlayerTouchExploration()
    LaunchedEffect(touchExploration) {
        if (touchExploration) controls = true
    }
    LaunchedEffect(controls, playing, buffering, files.panel, preview, hint, interaction, touchExploration) {
        if (!touchExploration && controls && playing && !buffering && preview == null && files.panel == null && hint == null) {
            delay(3_000)
            controls = false
        }
    }
    LaunchedEffect(hint) {
        if (hint != null) {
            delay(1_200)
            hint = null
        }
    }
    if (failed) {
        PlayerActionMessage(
            stashString(R.string.playback_device_error), stashString(R.string.player_v5_retry), {
                controller.clearLastError()
                failed = false
            },
            stashString(R.string.playback_device_back), { files.movie = null },
        )
        return
    }

    Box(Modifier.fillMaxSize().background(Color.Black).displayCutoutPadding().onSizeChanged { viewport = it }) {
        PlayerSurface(
            controller, ratio, Modifier.fillMaxSize(), transformable = true,
            zoom = zoom.scale, panX = zoom.x, panY = zoom.y,
        )
        PlayerGestureLayer(
            locked = false, currentPositionMs = position, durationMs = movie.durationMs,
            onToggleOverlay = { controls = !controls }, onPlayPause = ::toggle,
            onSeekBy = controller::seekBy, onSeekTo = { controller.seekTo(it) },
            brightnessFraction = { brightness?.currentFraction() ?: .5f },
            volumeFraction = volume::currentFraction,
            onBrightnessFraction = { brightness?.label(brightness.setFraction(it)).orEmpty() },
            onVolumeFraction = { volume.label(volume.setFraction(it)) },
            onHudText = { hint = it }, onSeekPreview = { preview = it?.targetPositionMs },
            fastPlaybackHoldEnabled = settings.fastPlaybackHoldSpeed.enabled,
            onFastPlaybackHoldStart = {
                val speed = settings.fastPlaybackHoldSpeed.playbackSpeed ?: 1f
                controller.setPlaybackSpeed(speed)
                hint = playerFastPlaybackHoldHudText(speed)
            },
            onFastPlaybackHoldEnd = {
                controller.setPlaybackSpeed(1f)
                hint = null
            },
            sideGestureLayout = settings.playerSideGestureLayout,
            previewFrameFor = { null }, allowPresentationDrag = false, zoomed = zoom.scale > 1f,
            onTransform = { factor, shift, focal ->
                val size = controller.player.videoSize
                val center = Offset(viewport.width / 2f, viewport.height / 2f)
                zoom = zoom.transform(
                    factor, shift.x, shift.y, focal.x - center.x, focal.y - center.y,
                    viewport.width.toFloat(), viewport.height.toFloat(),
                    controller.fittedAspectRatio(viewport.width, viewport.height)
                        ?: (size.width * size.pixelWidthHeightRatio / size.height.coerceAtLeast(1)),
                    ratio,
                )
            },
            gesturesSuspendedByModalSurface = files.panel != null,
        )
        val visible = controls || !playing
        PlayerSubtitleOverlay(
            line, settings.subtitleFontScale, settings.subtitlePosition, settings.subtitleTextAlignment,
            topControlsPx = if (visible) upper.height.toFloat() else 0f,
            bottomControlsPx = if (visible) lower.height.toFloat() else noticeHeightPx.toFloat(),
        )
        if (visible) {
            Row(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().onSizeChanged { upper = it }
                    .background(Color(0x77000000)).statusBarsPadding().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DeviceButton(Icons.AutoMirrored.Outlined.ArrowBack, R.string.playback_device_back, ::exit)
                Text(title, Modifier.weight(1f), fontSize = 16.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                DeviceButton(
                    if (muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                    if (muted) R.string.playback_device_sound else R.string.playback_device_mute,
                ) {
                    interaction++
                    muted = !muted
                    controller.player.volume = if (muted) 0f else 1f
                }
                DeviceButton(Icons.Outlined.Subtitles, R.string.settings_search_subtitles) {
                    files.panel = PlayerSettingsPanel.Subtitles
                }
                IconButton(onClick = {
                    interaction++
                    ratio = ratio.next()
                }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.AspectRatio, playerAspectRatioToggleContentDescription(ratio), tint = Color.White)
                }
            }
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().onSizeChanged { lower = it }
                    .background(Color(0x77000000))
                    .padding(bottom = with(LocalDensity.current) { noticeHeightPx.toDp() })
                    .navigationBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val displayed = preview ?: position
                ReusablePlayerSeekRow(
                    displayed, movie.durationMs, displayed.toFloat() / movie.durationMs, true,
                    defaultPlayerFullscreenSeekBarVisualPolicy(),
                    onSliderFractionChange = { preview = (it * movie.durationMs).toLong() },
                    onSliderChangeFinished = {
                        interaction++
                        preview?.let { controller.seekTo(it) }
                        preview = null
                        precision = 1
                    },
                    onPrecisionChange = { precision = it },
                    onCancel = {
                        preview = null
                        precision = 1
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                    DeviceButton(Icons.Outlined.Replay10, R.string.playback_back_ten) {
                        interaction++
                        controller.seekBy(-10_000)
                    }
                    DeviceButton(
                        when {
                            ended -> Icons.Outlined.Replay
                            playing -> Icons.Filled.Pause
                            else -> Icons.Filled.PlayArrow
                        },
                        when {
                            ended -> R.string.playback_shorts_replay
                            playing -> R.string.shorts_pause_content_description
                            else -> R.string.shorts_play_content_description
                        },
                        ::toggle,
                    )
                    DeviceButton(Icons.Outlined.Forward10, R.string.playback_forward_ten) {
                        interaction++
                        controller.seekBy(10_000)
                    }
                }
            }
        }
        val hud = preview?.let {
            val positionLabel = formatPlayerPosition(it)
            if (precision > 1) positionLabel + "  ·  " + stashString(R.string.player_v5_precision, precision)
            else positionLabel
        } ?: hint
        if (hud != null) {
            Text(
                hud, Modifier.align(Alignment.Center).background(Color(0xCC12141B), RoundedCornerShape(18.dp)).padding(16.dp),
                color = Color.White, fontSize = 18.sp,
            )
        } else if (buffering) CircularProgressIndicator(Modifier.align(Alignment.Center))
        PlayerBottomNotices { noticeHeightPx = it }
    }
}

@Composable
internal fun DeviceButton(icon: ImageVector, description: Int, click: () -> Unit) {
    IconButton(onClick = click, modifier = Modifier.size(48.dp)) {
        Icon(icon, stashString(description), Modifier.size(24.dp), tint = Color.White)
    }
}
