package gomeng.dev.stashplayer.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.StashPlayerApp
import gomeng.dev.stashplayer.core.network.StashStream
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.player.PlaybackSession
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerOverlayQuickActionState
import gomeng.dev.stashplayer.core.player.PlayerRatingState
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.buildPlayerOverlayQuickActionStates
import gomeng.dev.stashplayer.core.player.toPlayerSceneCardModel
import gomeng.dev.stashplayer.core.ui.i18n.stashQuantityString
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class PlayerSceneActions(
    val rating: PlayerRatingState,
    val quick: List<PlayerOverlayQuickActionState>,
    val controls: List<PlayerExpandedStashActionRowItem>,
    val addToQueue: () -> Unit,
    val toggleFavorite: () -> Unit,
    val toggleWatchLater: () -> Unit,
    val setRating: (Int) -> Unit,
    val incrementCounter: () -> Unit,
)

/** Watch and fullscreen use the same Room membership, optimistic rating and undo actions. */
@Composable
internal fun rememberPlayerSceneActions(
    session: PlaybackSession,
    stream: StashStream,
    positionMs: Long,
    durationMs: Long,
    notices: PlayerNoticeState,
    tags: PlayerStashTags,
    onInteraction: () -> Unit,
): PlayerSceneActions {
    val sceneId = session.sceneId
    val localRepository = session.library
    val client = session.client
    val scope = rememberCoroutineScope()
    val ratingWrites = remember(session) { Mutex() }
    var savedRating by remember(session, stream.rating100) { mutableStateOf(stream.rating100) }
    var ratingState by remember(stream.sceneId, stream.rating100) { mutableStateOf(PlayerRatingState(stream.rating100)) }
    var ratingSaveRequestId by remember(stream.sceneId) { mutableLongStateOf(0L) }
    var oCounter by remember(stream.sceneId, stream.oCounter) {
        mutableIntStateOf((stream.oCounter ?: 0).coerceAtLeast(0))
    }
    var oCounterUpdating by remember(stream.sceneId) { mutableStateOf(false) }
    val favoriteSceneIds by localRepository.favoriteSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val watchLaterSceneIds by localRepository.watchLaterSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val queueSceneIds by localRepository.queueSceneIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val currentSceneCard = remember(stream, positionMs / 1000L, durationMs, watchLaterSceneIds) {
        stream.toPlayerSceneCardModel(
            currentPositionMs = positionMs,
            durationMs = durationMs,
            isInWatchLater = sceneId in watchLaterSceneIds,
        )
    }
    val quickActions = buildPlayerOverlayQuickActionStates(
        isQueued = sceneId in queueSceneIds,
        isFavorite = sceneId in favoriteSceneIds,
        isInWatchLater = sceneId in watchLaterSceneIds,
    )
    // A committed tap must outlive the source screen, even while waiting for Room's writer.
    // Both the destination library and the feedback state stay tied to the original scene.
    val saveScope = (LocalContext.current.applicationContext as StashPlayerApp).applicationScope
    val saves = remember(session, notices) { PlayerQuickSaves(localRepository, saveScope, notices) }
    val selectRatingStep: (Int) -> Unit = selectRatingStep@{ ratingStep ->
        onInteraction()
        if (ratingStep == ratingState.ratingStep && !ratingState.isUpdating) {
            return@selectRatingStep
        }
        val requestId = ratingSaveRequestId + 1L
        ratingSaveRequestId = requestId
        val optimisticState = ratingState.optimisticallySelectRatingStep(ratingStep)
        ratingState = optimisticState
        scope.launch {
            ratingWrites.withLock {
                // A slower previous response must never overwrite a newer gesture on the server.
                if (ratingSaveRequestId != requestId) return@withLock
                val failure = try {
                    if (client.updateSceneRating(sceneId, optimisticState.rating100)) {
                        savedRating = optimisticState.rating100
                        null
                    } else {
                        stashString(R.string.auto_kr_0474)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    redactStashCredentialText(error.message ?: stashString(R.string.auto_kr_0474))
                }
                if (ratingSaveRequestId == requestId) {
                    ratingState = if (failure == null) optimisticState.completeUpdate()
                    else optimisticState.copy(previousRating100 = savedRating).failUpdate(failure)
                    ratingState.message?.let(notices::show)
                }
            }
        }
    }
    val incrementOCounter: () -> Unit = {
        if (!oCounterUpdating) {
            onInteraction()
            val previousCount = oCounter
            val optimisticCount = previousCount + 1
            oCounter = optimisticCount
            oCounterUpdating = true
            scope.launch {
                runCatching { client.addO(sceneId) }
                    .onSuccess { savedCount ->
                        oCounter = savedCount
                        notices.show(stashQuantityString(R.plurals.player_o_counter_saved, savedCount, savedCount))
                    }
                    .onFailure { throwable ->
                        if (throwable is CancellationException) throw throwable
                        oCounter = previousCount
                        notices.show(
                            stashString(R.string.player_o_counter_save_failed, redactStashCredentialText(throwable.message)),
                        )
                    }
                oCounterUpdating = false
            }
        }
    }
    val watchPageActionItems = PlayerWatchPageController.buildSceneWatchPageActionRowItems(
        ratingStep = ratingState.ratingStep,
        ratingUpdating = ratingState.isUpdating,
        isQueued = sceneId in queueSceneIds,
        isFavorite = sceneId in favoriteSceneIds,
        isInWatchLater = sceneId in watchLaterSceneIds,
        oCounter = oCounter,
        oCounterUpdating = oCounterUpdating,
        ratingMessage = ratingState.message,
    ).map { item ->
        if (item.action == gomeng.dev.stashplayer.core.player.PlayerExpandedStashAction.StashTag) {
            PlayerWatchPageController.buildPlayerStashTagActionRowItem(
                enabled = PlayerWatchPageController.isStashTagActionEnabled(
                    predictionRunning = tags.predicting,
                    resourceGenerationRunning = tags.generating,
                ),
                loading = tags.predicting || tags.generating,
            )
        } else {
            item
        }
    }
    return PlayerSceneActions(
        rating = ratingState,
        quick = quickActions,
        controls = watchPageActionItems,
        addToQueue = {
            onInteraction()
            saves.queue(currentSceneCard)
        },
        toggleFavorite = {
            onInteraction()
            saves.favorite(currentSceneCard)
        },
        toggleWatchLater = {
            onInteraction()
            saves.watchLater(currentSceneCard)
        },
        setRating = selectRatingStep,
        incrementCounter = incrementOCounter,
    )
}
