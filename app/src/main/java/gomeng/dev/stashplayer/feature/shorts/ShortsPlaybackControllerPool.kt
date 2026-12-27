package gomeng.dev.stashplayer.feature.shorts

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.StashStreamResolver
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.StashPlayerController
import gomeng.dev.stashplayer.core.player.shouldPausePlayerForLifecycleStop
import kotlinx.coroutines.CancellationException

internal data class ShortsPreparedPlayback(
    val sceneId: String,
    val stream: StashStream,
    val controller: StashPlayerController,
)

internal class ShortsPlaybackIntent {
    private var current: String? = null
    private var wantsPlay = false
    var allowed = false
    var obscured = false

    fun replay(sceneId: String) {
        if (sceneId == current) wantsPlay = true
    }

    fun select(sceneId: String) {
        if (current == sceneId) return
        current = sceneId
        wantsPlay = true
    }

    fun toggle(sceneId: String): Boolean {
        if (sceneId != current) return false
        wantsPlay = !wantsPlay
        return wantsPlay
    }

    fun shouldPlay(sceneId: String): Boolean = sceneId == current && wantsPlay && allowed && !obscured
}

internal class ShortsPlaybackControllerPool(
    private val context: Context,
    private val resolver: StashStreamResolver,
    private val profile: StashServerProfile,
    private val onPlaybackEnded: (String) -> Unit,
    private val onPlaybackError: (String, String?) -> Unit,
) {
    private val intent = ShortsPlaybackIntent()
    private val prepared = linkedMapOf<String, ShortsPreparedPlayback>()
    private val errors = linkedMapOf<String, String?>()
    private val listeners = linkedMapOf<String, Player.Listener>()

    fun controllerFor(sceneId: String): StashPlayerController? = prepared[sceneId]?.controller

    fun streamFor(sceneId: String): StashStream? = prepared[sceneId]?.stream

    fun errorFor(sceneId: String): String? = errors[sceneId]

    fun clear(sceneId: String) {
        val playback = prepared.remove(sceneId)
        val listener = listeners.remove(sceneId)
        if (playback != null && listener != null) {
            playback.controller.player.removeListener(listener)
        }
        playback?.controller?.release()
        errors.remove(sceneId)
    }

    fun releaseOutside(sceneIds: Set<String>) {
        val staleIds = prepared.keys.filterNot { it in sceneIds }
        staleIds.forEach(::clear)
        errors.keys.filterNot { it in sceneIds }.forEach(errors::remove)
    }

    suspend fun ensurePrepared(scene: SceneCardModel): ShortsPreparedPlayback? {
        prepared[scene.id]?.let { return it }
        return runCatching {
            val stream = resolver.resolve(scene.id)
            val controller = StashPlayerController(
                context = context,
                profile = profile,
            )
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        onPlaybackEnded(scene.id)
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    errors[scene.id] = redactStashCredentialText(error.message ?: error.errorCodeName)
                    onPlaybackError(scene.id, errors[scene.id])
                }
            }
            controller.player.addListener(listener)
            listeners[scene.id] = listener
            val play = intent.shouldPlay(scene.id)
            controller.player.volume = if (play) 1f else 0f
            controller.prepare(
                uri = stream.uri,
                title = stream.title,
                startPositionMs = 0L,
                playWhenReady = play,
                captionTracks = stream.captionTracks,
            )
            val playback = ShortsPreparedPlayback(
                sceneId = scene.id,
                stream = stream,
                controller = controller,
            )
            prepared[scene.id] = playback
            errors.remove(scene.id)
            playback
        }.onFailure { throwable ->
            if (throwable is CancellationException) throw throwable
            errors[scene.id] = redactStashCredentialText(throwable.message ?: throwable::class.simpleName.orEmpty())
        }.getOrNull()
    }

    fun activate(sceneId: String) {
        intent.select(sceneId)
        val player = controllerFor(sceneId)?.player
        if (player?.playbackState == Player.STATE_ENDED) player.seekTo(0L)
        applyPlaybackIntent()
    }

    fun observeLifecycle(lifecycle: Lifecycle, backgroundPlayback: Boolean): LifecycleEventObserver {
        fun updatePlayback() {
            val allowed = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                !shouldPausePlayerForLifecycleStop(backgroundPlayback)
            if (intent.allowed == allowed) return
            intent.allowed = allowed
            applyPlaybackIntent()
        }
        val observer = LifecycleEventObserver { _, _ -> updatePlayback() }
        lifecycle.addObserver(observer)
        updatePlayback()
        return observer
    }

    fun toggle(sceneId: String): Boolean {
        val player = controllerFor(sceneId)?.player
        if (player?.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            intent.replay(sceneId)
            applyPlaybackIntent()
            return true
        }
        val playing = intent.toggle(sceneId)
        applyPlaybackIntent()
        return playing
    }

    fun setObscured(value: Boolean) {
        if (intent.obscured == value) return
        intent.obscured = value
        applyPlaybackIntent()
    }

    fun releaseAll() {
        prepared.keys.toList().forEach(::clear)
        errors.clear()
    }

    private fun applyPlaybackIntent() {
        prepared.forEach { (id, playback) ->
            val controller = playback.controller
            val play = intent.shouldPlay(id)
            controller.player.volume = if (play) 1f else 0f
            if (play) controller.resumePlaybackIfDesired(true) else controller.pause()
        }
    }
}
