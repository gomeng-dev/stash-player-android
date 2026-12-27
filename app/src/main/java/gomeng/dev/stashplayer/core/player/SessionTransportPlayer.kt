package gomeng.dev.stashplayer.core.player

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/** ExoPlayer owns one stream. The route owns the queue and the controller owns exact seeks. */
@OptIn(UnstableApi::class)
internal class SessionTransportPlayer(private val controller: StashPlayerController) :
    ForwardingSimpleBasePlayer(controller.player) {
    private var previous: (() -> Unit)? = null
    private var next: (() -> Unit)? = null

    fun setQueueActions(previous: (() -> Unit)?, next: (() -> Unit)?) {
        this.previous = previous
        this.next = next
        invalidateState()
    }

    fun seekIntentChanged() = invalidateState()

    override fun getState(): State {
        val state = super.getState()
        val commands = state.availableCommands.buildUpon().removeAll(
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
        )
        if (previous != null) commands.addAll(Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
        if (next != null) commands.addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        val result = state.buildUpon().setAvailableCommands(commands.build())
        // Expose the user's intent while the renderer is held so the system pause action
        // cancels the pending resume, including when ExoPlayer is already internally paused.
        if (!state.playWhenReady && (controller.playbackRequested || controller.sourceIntent.afterReload == true)) {
            result.setPlayWhenReady(true, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            if (state.playbackState == Player.STATE_READY) result.setPlaybackState(Player.STATE_BUFFERING)
        }
        return result.build()
    }

    override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
        when {
            !playWhenReady -> controller.pause()
            controller.sourceIntent.afterReload != null -> controller.sourceIntent.afterReload = true
            else -> controller.resumePlaybackIfDesired(true)
        }
        return Futures.immediateVoidFuture()
    }

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        when (seekCommand) {
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> previous?.invoke()
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> next?.invoke()
            Player.COMMAND_SEEK_BACK -> controller.seekBy(-player.seekBackIncrement)
            Player.COMMAND_SEEK_FORWARD -> controller.seekBy(player.seekForwardIncrement)
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM -> controller.seekTo(positionMs)
            else -> return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
        return Futures.immediateVoidFuture()
    }
}
