package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlayerDebugInfoUiState
import gomeng.dev.stashplayer.core.player.PlayerExpandedStashActionRowItem
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragRelease
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragSession
import gomeng.dev.stashplayer.core.player.PlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.PlayerPresentationGestureMode
import gomeng.dev.stashplayer.core.player.PlayerPresentationGestureStartArea
import gomeng.dev.stashplayer.core.player.PlayerPresentationMode
import gomeng.dev.stashplayer.core.player.SceneWatchPageContentState
import gomeng.dev.stashplayer.core.player.buildPlayerPresentationDragUpdate
import gomeng.dev.stashplayer.core.player.dragBy
import gomeng.dev.stashplayer.core.player.playerLockedTouchHint
import gomeng.dev.stashplayer.core.player.release
import gomeng.dev.stashplayer.core.player.startPlayerPresentationDragSession
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.ModalBottomSheet
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PlayerWatchPageContent(
    state: SceneWatchPageContentState,
    actionItems: List<PlayerExpandedStashActionRowItem>,
    onManage: () -> Unit,
    currentIndex: Int?,
    nextTitle: String?,
    shuffled: Boolean,
    debugInfoUiState: PlayerDebugInfoUiState,
    ratingStep: Int,
    ratingMessage: String?,
    ratingUpdating: Boolean,
    sceneId: String,
    similarRecommendations: List<SimilarSceneRecommendation>,
    similarRecommendationsLoading: Boolean,
    similarRecommendationsError: String?,
    similarRecommendationsSource: SimilarVideosRecommendationSource,
    queuedSceneIds: Set<String>,
    serverProfile: StashServerProfile?,
    onSelectRatingStep: (Int) -> Unit,
    onAddCurrentSceneToQueue: () -> Unit,
    onIncrementOCounter: () -> Unit,
    onOpenStashTag: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onPlaySimilarScene: (String) -> Unit,
    onAddSimilarSceneToQueue: (String) -> Unit,
    onOpenPlaylist: () -> Unit,
    onDetailsVisible: (Boolean) -> Unit,
    playlistSize: Int,
    onPlayNext: (String) -> Unit,
    nextSceneId: String?,
    onRetrySimilarRecommendations: () -> Unit,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onGestureHudText: (String?) -> Unit,
    presentationGestureLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    var detailsDialogOpen by remember { mutableStateOf(false) }
    var ratingControlsInteracting by remember { mutableStateOf(false) }
    var contentContainerHeightPx by remember { mutableFloatStateOf(0f) }
    val scrollState = rememberScrollState()
    val latestRatingControlsInteracting by rememberUpdatedState(ratingControlsInteracting)
    val latestContentContainerHeightPx by rememberUpdatedState(contentContainerHeightPx)
    val latestOnPresentationDragUpdate by rememberUpdatedState(onPresentationDragUpdate)
    val latestOnPresentationDragRelease by rememberUpdatedState(onPresentationDragRelease)
    val latestOnGestureHudText by rememberUpdatedState(onGestureHudText)
    val latestPresentationGestureLocked by rememberUpdatedState(presentationGestureLocked)
    Column(
        modifier = modifier.fillMaxWidth()
            .background(MiuixTheme.colorScheme.background)
            .onSizeChanged { size -> contentContainerHeightPx = size.height.toFloat() }
            .navigationBarsPadding()
            .verticalScroll(state = scrollState, enabled = !ratingControlsInteracting)
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        WatchHeading(
            state = state,
            onManage = onManage,
            onDetails = { detailsDialogOpen = true },
            modifier = Modifier.watchPageContentPullToFullscreenGesture(
                contentScrolledToTop = { !scrollState.canScrollBackward },
                locked = { latestPresentationGestureLocked },
                blocked = { latestRatingControlsInteracting },
                containerHeightPx = { latestContentContainerHeightPx },
                onPresentationDragUpdate = latestOnPresentationDragUpdate,
                onPresentationDragRelease = latestOnPresentationDragRelease,
                onHudText = latestOnGestureHudText,
            ),
        )
        WatchSaveActions(actionItems, onToggleFavorite, onToggleWatchLater, onAddCurrentSceneToQueue)
        WatchReactions(state.tagLabels, actionItems, onOpenStashTag, onIncrementOCounter) {
            PlayerRatingControls(
                ratingStep = ratingStep,
                ratingMessage = ratingMessage,
                ratingUpdating = ratingUpdating,
                onSelectRatingStep = onSelectRatingStep,
                onRatingInteractionStart = { ratingControlsInteracting = true },
                onRatingInteractionEnd = { ratingControlsInteracting = false },
            )
        }
        if (playlistSize > 1 || nextTitle != null) {
            WatchNowPlaying(currentIndex, playlistSize, nextTitle, shuffled, onOpenPlaylist)
        }
        if (state.hasSimilarScenes) {
            WatchRecommendations(
                currentSceneId = sceneId,
                recommendations = similarRecommendations,
                isLoading = similarRecommendationsLoading,
                errorMessage = similarRecommendationsError,
                onPlayScene = onPlaySimilarScene,
                onAddToQueue = onAddSimilarSceneToQueue,
                onPlayNext = onPlayNext,
                nextSceneId = nextSceneId,
                onRetry = onRetrySimilarRecommendations,
                recommendationSource = similarRecommendationsSource,
                queuedSceneIds = queuedSceneIds,
                serverProfile = serverProfile,
            )
        }
    }
    if (detailsDialogOpen) {
        DisposableEffect(Unit) {
            onDetailsVisible(true)
            onDispose { onDetailsVisible(false) }
        }
        PlayerWatchPageDebugInfoDialog(debugInfoUiState) { detailsDialogOpen = false }
    }
}

private fun Modifier.watchPageContentPullToFullscreenGesture(
    contentScrolledToTop: () -> Boolean,
    locked: () -> Boolean,
    blocked: () -> Boolean,
    containerHeightPx: () -> Float,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onHudText: (String?) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        if (blocked()) return@awaitEachGesture
        awaitWatchPageContentPullGesture(
            down = firstDown,
            contentScrolledToTop = contentScrolledToTop,
            locked = locked,
            blocked = blocked,
            containerHeight = containerHeightPx().takeIf { it > 0f } ?: size.height.toFloat(),
            onPresentationDragUpdate = onPresentationDragUpdate,
            onPresentationDragRelease = onPresentationDragRelease,
            onHudText = onHudText,
            width = size.width.toFloat(),
        )
    }
}

private suspend fun AwaitPointerEventScope.awaitWatchPageContentPullGesture(
    down: PointerInputChange,
    contentScrolledToTop: () -> Boolean,
    locked: () -> Boolean,
    blocked: () -> Boolean,
    containerHeight: Float,
    onPresentationDragUpdate: (PlayerPresentationDragUpdate?) -> Unit,
    onPresentationDragRelease: (PlayerPresentationDragRelease) -> Unit,
    onHudText: (String?) -> Unit,
    width: Float,
) {
    var presentationSession: PlayerPresentationDragSession? = startPlayerPresentationDragSession(
        currentMode = PlayerPresentationMode.WatchPage,
        startArea = PlayerPresentationGestureStartArea.WatchPageContent,
        startXPx = down.position.x,
        widthPx = width,
        containerHeightPx = containerHeight,
        uptimeMs = down.uptimeMillis,
    )
    var latestPosition = down.position
    try {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
                ?: event.changes.firstOrNull { it.pressed }
                ?: return
            if (blocked()) {
                return
            }
            if (!change.pressed) {
                val activeSession = presentationSession?.takeIf { it.isPresentationActive }
                if (activeSession != null) {
                    onPresentationDragRelease(activeSession.release())
                    presentationSession = null
                }
                return
            }
            val dragAmount = change.position - latestPosition
            latestPosition = change.position
            if (dragAmount == Offset.Zero) {
                continue
            }
            presentationSession = presentationSession?.dragBy(
                deltaX = dragAmount.x,
                deltaY = dragAmount.y,
                uptimeMs = change.uptimeMillis,
                locked = locked(),
                contentScrolledToTop = contentScrolledToTop(),
            )
            when (val gestureMode = presentationSession?.gestureMode ?: PlayerPresentationGestureMode.None) {
                PlayerPresentationGestureMode.EnterFullscreen -> {
                    presentationSession
                        ?.let(::buildPlayerPresentationDragUpdate)
                        ?.let(onPresentationDragUpdate)
                    change.consume()
                }
                PlayerPresentationGestureMode.Locked -> {
                    onHudText(playerLockedTouchHint())
                    change.consume()
                }
                PlayerPresentationGestureMode.None,
                PlayerPresentationGestureMode.ExitFullscreen,
                PlayerPresentationGestureMode.ReservedPlaybackGesture -> Unit
            }
        }
    } finally {
        presentationSession?.takeIf { it.isPresentationActive }?.let { session ->
            onPresentationDragRelease(session.release())
        }
    }
}

@Composable
private fun PlayerWatchPageDebugInfoDialog(state: PlayerDebugInfoUiState, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stashString(R.string.playback_information), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            state.rows.forEach { row ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(row.label, fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary)
                    Text(row.value, fontSize = 15.sp)
                }
            }
            Text(
                state.dismissLabel,
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(onClick = onDismiss).padding(vertical = 12.dp),
                color = MiuixTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
