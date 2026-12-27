package gomeng.dev.stashplayer.feature.shorts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashStreamResolver
import gomeng.dev.stashplayer.core.player.DeviceMovie
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import java.io.IOException
import kotlinx.coroutines.flow.first
import top.yukonga.miuix.kmp.basic.Text

private class DeviceStreams(clips: List<DeviceMovie>) : StashStreamResolver {
    private val streams = clips.mapIndexed { index, movie ->
        val sceneId = "device-$index"
        sceneId to StashStream(
            sceneId, stashString(R.string.playback_device_number, index + 1),
            movie.uri, durationSeconds = movie.durationMs / 1000.0,
        )
    }.toMap()
    val scenes = streams.values.mapIndexed { index, stream ->
        val duration = clips[index].durationMs
        SceneCardModel(
            stream.sceneId, stream.title, formatPlayerPosition(duration),
            stashString(R.string.playback_device_source), 0f,
        ) to duration
    }

    override suspend fun resolve(sceneId: String): StashStream = streams.getValue(sceneId)
}

@Composable
internal fun DeviceShorts(
    movies: List<DeviceMovie>,
    files: DeviceShortsFiles,
    settings: StashSettingsRepository,
    maxSeconds: Int,
    backgroundPlayback: Boolean,
    active: Boolean,
    foldLayout: Boolean,
    notify: (Int) -> Unit,
) = key(movies) {
    val context = LocalContext.current.applicationContext
    val resolver = remember { DeviceStreams(movies) }
    val deck = remember { DeviceShortsDeck(resolver.scenes, maxSeconds) }
    var muted by remember { mutableStateOf(true) }
    var background by remember { mutableStateOf(backgroundPlayback) }
    var requested by remember(deck.seed) { mutableIntStateOf(-1) }
    var sheet by remember { mutableStateOf<ShortsSheet?>(null) }
    var pending by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val pool = remember(deck.seed) {
        ShortsPlaybackControllerPool(
            context, resolver, profile = null,
            onPlaybackEnded = { id ->
                val index = deck.feed.activeIndex
                if (deck.feed.items.getOrNull(index)?.scene?.id == id && index < deck.feed.items.lastIndex) {
                    requested = index + 1
                }
            },
            onRecord = deck::record,
        )
    }
    BindShortsPool(
        pool, background,
        obscured = !active || files.busy || sheet != null || pending != null,
    )
    SideEffect { pool.setMuted(muted) }
    fun close() {
        files.clips = null
    }
    fun dismiss() {
        confirm = false
        pending = null
    }
    fun remove() {
        val id = pending ?: return
        pool.clear(id, discarded = true)
        requested = -1
        deck.remove(id)
        dismiss()
        notify(R.string.playback_device_removed)
    }
    BackHandler(enabled = active && !files.busy && sheet == null && pending == null, onBack = ::close)
    LaunchedEffect(pending) {
        if (pending != null) {
            val skip = try {
                settings.skipSceneDeleteConfirmation.first()
            } catch (_: IOException) {
                false
            }
            if (skip) remove() else confirm = true
        }
    }

    val feed = deck.feed
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        ShortsToolbar(
            Modifier.align(Alignment.TopEnd).zIndex(1f),
            loadingMore = false,
            onOpen = { sheet = it },
            muted = muted,
            onMute = { muted = !muted },
            onExit = ::close,
        )
        if (feed.items.isEmpty()) {
            ShortsMessageSurface(
                title = stashString(R.string.shorts_empty_title),
                message = stashString(R.string.playback_device_empty),
                isFoldLikeLayout = foldLayout,
                actionLabel = stashString(R.string.playback_device_open),
                onAction = files.open,
            )
        } else key(pool) {
            ShortsPager(
                feed = feed,
                profile = null,
                pool = pool,
                requestedPage = requested,
                onRequest = { requested = it },
                onSettled = deck::select,
                onFeedback = deck::toggle,
                onRemove = { pending = it },
            )
        }
        sheet?.let { page ->
            ShortsTools(
                sheet = page,
                feed = feed,
                prepared = feed.items.map { it.scene.id }.filter { pool.controllerFor(it) != null }.toSet(),
                history = deck.history,
                tags = emptyMap(),
                background = background,
                maxDuration = deck.limit,
                onBackgroundChange = { background = it },
                onDurationChange = deck::setMaxSeconds,
                onShow = { sheet = it },
                onPlay = { requested = it },
                onShuffle = deck::shuffle,
                onLoadMore = {},
                onOpenDevice = files.open,
                onResetDeviceHistory = { deck.resetHistory() },
            )
        }
        if (confirm && pending != null) {
            StashDialog(
                onDismissRequest = ::dismiss,
                title = { Text(stashString(R.string.playback_device_remove_title)) },
                text = { Text(stashString(R.string.playback_device_remove_body)) },
                confirmButton = {
                    StashAction(onClick = ::remove) { Text(stashString(R.string.playback_device_remove)) }
                },
                dismissButton = {
                    StashTextAction(onClick = ::dismiss) {
                        Text(stashString(R.string.settings_shorts_recommendation_reset_cancel_button))
                    }
                },
            )
        }
    }
}
