package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.SnackbarDuration
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarResult

internal class PlayerNotice(
    val text: String,
    val retry: Boolean = false,
    val queue: PlayerPlaybackQueue? = null,
    val action: (() -> Unit)? = null,
)

internal class PlayerNoticeState {
    var value by mutableStateOf<PlayerNotice?>(null)
    fun show(message: String) {
        value = PlayerNotice(message)
    }
}

@Composable
internal fun rememberPlayerNotices(sceneId: String, queue: PlayerPlaybackQueue): PlayerNoticeState {
    val state = remember(sceneId) { PlayerNoticeState() }
    val notice = state.value
    val host = LocalSnackbarHostState.current
    val latestQueue by rememberUpdatedState(queue)
    LaunchedEffect(notice, host) {
        notice ?: return@LaunchedEffect
        host.newestSnackbarData()?.dismiss()
        val result = async(start = CoroutineStart.UNDISPATCHED) {
            host.showSnackbar(
                message = notice.text,
                actionLabel = notice.action?.let { stashString(if (notice.retry) R.string.player_v5_retry else R.string.player_v5_undo) },
                duration = SnackbarDuration.Custom(if (notice.action == null) 2_400L else 5_000L),
            )
        }
        // MIUIX keeps entries after await() is cancelled. Dismiss only this scene's entry.
        val entry = host.newestSnackbarData()
        try {
            val selected = result.await() == SnackbarResult.ActionPerformed
            if (state.value === notice) {
                state.value = null
                if (selected && (notice.queue == null || notice.queue == latestQueue)) notice.action?.invoke()
            }
        } finally {
            withContext(NonCancellable) { entry?.dismiss() }
        }
    }
    LaunchedEffect(queue) {
        if (notice?.queue != null && notice.queue != queue && state.value === notice) state.value = null
    }
    return state
}

@Composable
internal fun PlayerNoticeBar(modifier: Modifier) {
    SnackbarHost(
        state = LocalSnackbarHostState.current,
        modifier = modifier,
    )
}

// The host stays at the system bar. Transport controls make room for the animated message.
@Composable
internal fun BoxScope.PlayerBottomNotices(onHeightChanged: (Int) -> Unit) {
    // MIUIX 0.9.4 includes 12 dp of bottom content padding even in an empty SnackbarHost.
    val emptyHostHeight = with(LocalDensity.current) { 12.dp.roundToPx() }
    PlayerNoticeBar(
        Modifier.align(Alignment.BottomCenter).widthIn(max = 560.dp).fillMaxWidth()
            .navigationBarsPadding().onSizeChanged {
                onHeightChanged(if (it.height > emptyHostHeight) it.height else 0)
            },
    )
}
