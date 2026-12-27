package gomeng.dev.stashplayer.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlayerPlaylistOverflowMenuState
import gomeng.dev.stashplayer.core.player.PlayerPlaylistRowAction
import gomeng.dev.stashplayer.core.player.PlayerPlaylistSwipeRevealState
import gomeng.dev.stashplayer.core.player.PlayerPlaylistUiItem
import gomeng.dev.stashplayer.core.player.closePlayerPlaylistDeleteAction
import gomeng.dev.stashplayer.core.player.closePlayerPlaylistOverflowMenu
import gomeng.dev.stashplayer.core.player.openPlayerPlaylistOverflowMenu
import gomeng.dev.stashplayer.core.player.playerPlaylistCurrentItemScrollIndex
import gomeng.dev.stashplayer.core.player.playerPlaylistDragHandleContentDescription
import gomeng.dev.stashplayer.core.player.playerPlaylistDragTargetIndex
import gomeng.dev.stashplayer.core.player.playerPlaylistMoveDownAccessibilityLabel
import gomeng.dev.stashplayer.core.player.playerPlaylistMoveUpAccessibilityLabel
import gomeng.dev.stashplayer.core.player.playerPlaylistOverflowMenuContentDescription
import gomeng.dev.stashplayer.core.player.playerPlaylistSheetItemSubtitle
import gomeng.dev.stashplayer.core.player.playerPlaylistSheetItemTitle
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistDeleteButtonTap
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistLiveReorderPreviewPolicy
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistRowMotionPolicy
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistRowTap
import gomeng.dev.stashplayer.core.player.resolvePlayerPlaylistSwipeEnd
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerPlaylistDrawer(
    items: List<PlayerPlaylistUiItem>,
    shuffleEnabled: Boolean,
    serverProfile: StashServerProfile?,
    onDismiss: () -> Unit,
    onSave: (() -> Unit)?,
    saving: Boolean,
    onSelectScene: (String) -> Unit,
    onReorderScene: (String, Int) -> Unit = { _, _ -> },
    onRemoveScene: (PlayerPlaylistUiItem) -> Unit = {},
    onRequestDeleteScene: (PlayerPlaylistUiItem) -> Unit = {},
    onPlayNext: (PlayerPlaylistUiItem) -> Unit,
    nextSceneId: String?,
    onShuffle: () -> Unit,
    notice: @Composable () -> Unit,
    currentProgress: String,
    fraction: Float,
    playing: Boolean,
    fullscreen: Boolean,
) {
    val currentItemScrollIndex = playerPlaylistCurrentItemScrollIndex(items)
    val currentSceneId = items.firstOrNull { it.isCurrent }?.sceneId
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = currentItemScrollIndex)
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    // Reordering, centering and layout must all use the same stride, even with enlarged text.
    val rowHeightPx = with(LocalDensity.current) {
        val standard = if (landscape) 72.dp else 75.dp
        maxOf(standard.toPx(), 20.sp.toPx() + 16.sp.toPx() + 8.dp.toPx()).roundToInt().toFloat()
    }
    var swipeRevealState by remember { mutableStateOf(PlayerPlaylistSwipeRevealState()) }
    var overflowMenuState by remember { mutableStateOf(PlayerPlaylistOverflowMenuState()) }
    var reorderDraggingSceneId by remember { mutableStateOf<String?>(null) }
    var reorderDragPx by remember { mutableFloatStateOf(0f) }
    val liveReorderPreviewPolicy = resolvePlayerPlaylistLiveReorderPreviewPolicy(
        visibleItems = items,
        draggingSceneId = reorderDraggingSceneId,
        verticalDragPx = reorderDragPx,
        rowHeightPx = rowHeightPx,
    )

    LaunchedEffect(currentSceneId, shuffleEnabled, fullscreen, landscape, rowHeightPx) {
        if (currentSceneId == null) return@LaunchedEffect
        // Keep the previous and next choices in view. Do not recenter during
        // reordering or when an undo message changes the list height.
        val offset = if (fullscreen) {
            val height = snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
            ((height - rowHeightPx).coerceAtLeast(0f) / 2f).roundToInt()
        } else 0
        listState.scrollToItem(currentItemScrollIndex, -offset)
    }
    val colors = MiuixTheme.colorScheme
    val surface = if (fullscreen) Color(0xFF17181D) else colors.surfaceContainer
    val foreground = if (fullscreen) Color(0xFFF8F9FA) else colors.onSurface
    val accent = if (fullscreen) Color(0xFF9EB5FF) else colors.primary
    val anyOpen = overflowMenuState.openSceneId != null || swipeRevealState.revealedSceneId != null
    val closeTop: () -> Unit = {
        when {
            overflowMenuState.openSceneId != null -> overflowMenuState = closePlayerPlaylistOverflowMenu(overflowMenuState)
            swipeRevealState.revealedSceneId != null -> swipeRevealState = closePlayerPlaylistDeleteAction(swipeRevealState)
            else -> onDismiss()
        }
    }
    BackHandler(enabled = anyOpen, onBack = closeTop)
    val latestClose by rememberUpdatedState(closeTop)
    val dismissDrawer by rememberUpdatedState(onDismiss)
    val bounds = playerWindowSize()
    Box(
        modifier = Modifier.fillMaxSize()
            .background(if (fullscreen) Color.Transparent else Color.Black.copy(alpha = .42f))
            .pointerInput(Unit) { detectTapGestures { latestClose() } },
        contentAlignment = if (landscape) Alignment.CenterEnd else Alignment.BottomCenter,
    ) {
        val panel = if (landscape) {
            Modifier.width(playlistPanelWidth(bounds.width.value.toInt())).fillMaxHeight()
        } else {
            Modifier.fillMaxWidth().fillMaxHeight(if (fullscreen) .56f else .72f)
                .clip(RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp))
        }
        // A clickable container would merge the list's scroll actions with the header and snackbar.
        Column(
            modifier = panel.background(surface).then(if (landscape) Modifier.statusBarsPadding() else Modifier)
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding().padding(horizontal = 10.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().pointerInput(Unit) {
                    var drag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { drag = 0f },
                        onVerticalDrag = { _, delta -> drag += delta },
                        onDragEnd = { if (drag > 48.dp.toPx()) dismissDrawer() },
                    )
                },
            ) {
                if (!landscape) {
                    Box(
                        Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).size(38.dp, 4.dp)
                            .background(foreground.copy(alpha = .27f), RoundedCornerShape(2.dp)),
                    )
                }
                FlowRow(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp),
                    verticalArrangement = Arrangement.Center,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    val current = items.firstOrNull { it.isCurrent }?.index?.toString() ?: "–"
                    Text(
                        stashString(R.string.player_v5_playlist), Modifier.padding(start = 9.dp),
                        color = foreground, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1,
                    )
                    Text(
                        current + " / " + items.size, Modifier.padding(start = 8.dp),
                        color = foreground.copy(alpha = .72f), fontSize = 13.sp, maxLines = 1,
                    )
                    // Keep the controls together when a larger title or count requires another line.
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            modifier = Modifier.size(48.dp).semantics { selected = shuffleEnabled },
                            enabled = items.size > 1 || shuffleEnabled, onClick = onShuffle,
                        ) {
                            Icon(Icons.Outlined.Shuffle, stashString(R.string.player_v5_shuffle), tint = if (shuffleEnabled) accent else foreground)
                        }
                        if (onSave != null) {
                            IconButton(onClick = onSave, modifier = Modifier.size(48.dp), enabled = items.isNotEmpty() && !saving) {
                                Icon(Icons.Outlined.Save, stashString(R.string.saved_queues_save), tint = foreground)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp), backgroundColor = foreground.copy(alpha = .07f)) {
                            Icon(Icons.Outlined.Close, stashString(R.string.player_v5_close), tint = foreground)
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(bottom = 16.dp),
                ) {
                    itemsIndexed(items, key = { _, item -> item.sceneId }) { _, item ->
                        PlayerPlaylistDrawerItem(
                            modifier = Modifier.animateItem(),
                            item = item,
                            serverProfile = serverProfile,
                            visibleItems = items,
                            shuffleEnabled = shuffleEnabled,
                            swipeRevealState = swipeRevealState,
                            rowHeightPx = rowHeightPx,
                            reorderPreviewOffsetPx = liveReorderPreviewPolicy.rowOffsetsBySceneId[item.sceneId] ?: 0f,
                            isReorderDragging = reorderDraggingSceneId == item.sceneId,
                            onSwipeRevealStateChange = {
                                swipeRevealState = it
                                if (it.revealedSceneId != null) overflowMenuState = closePlayerPlaylistOverflowMenu(overflowMenuState)
                            },
                            onReorderPreviewChange = { sceneId, dragPx ->
                                reorderDraggingSceneId = sceneId
                                reorderDragPx = dragPx
                            },
                            onReorderPreviewEnd = {
                                reorderDraggingSceneId = null
                                reorderDragPx = 0f
                            },
                            onSelectScene = onSelectScene,
                            onReorderScene = onReorderScene,
                            overflowMenuState = overflowMenuState,
                            onOverflowMenuStateChange = {
                                overflowMenuState = it
                                swipeRevealState = closePlayerPlaylistDeleteAction(swipeRevealState)
                            },
                            onRemoveScene = onRemoveScene,
                            onRequestDeleteScene = onRequestDeleteScene,
                            canPlayNext = !item.isCurrent && item.sceneId != nextSceneId,
                            currentProgress = if (item.isCurrent && fullscreen) {
                                val status = stashString(if (playing) R.string.playback_playing else R.string.playback_paused)
                                stashString(R.string.player_v5_status_with_time, status, currentProgress)
                            } else currentProgress,
                            fraction = fraction,
                            playing = playing,
                            fullscreen = fullscreen,
                            onPlayNext = onPlayNext,
                        )
                    }
                }
            }
            // Let the list scroll above the snackbar, including expanded row actions in landscape.
            notice()
        }
    }
}

@Composable
private fun PlayerPlaylistDrawerItem(
    modifier: Modifier = Modifier,
    item: PlayerPlaylistUiItem,
    serverProfile: StashServerProfile?,
    visibleItems: List<PlayerPlaylistUiItem>,
    shuffleEnabled: Boolean,
    swipeRevealState: PlayerPlaylistSwipeRevealState,
    rowHeightPx: Float,
    reorderPreviewOffsetPx: Float,
    isReorderDragging: Boolean,
    onSwipeRevealStateChange: (PlayerPlaylistSwipeRevealState) -> Unit,
    onReorderPreviewChange: (String, Float) -> Unit,
    onReorderPreviewEnd: () -> Unit,
    onSelectScene: (String) -> Unit,
    onReorderScene: (String, Int) -> Unit,
    overflowMenuState: PlayerPlaylistOverflowMenuState,
    onOverflowMenuStateChange: (PlayerPlaylistOverflowMenuState) -> Unit,
    currentProgress: String,
    fraction: Float,
    playing: Boolean,
    fullscreen: Boolean,
    onRemoveScene: (PlayerPlaylistUiItem) -> Unit,
    onRequestDeleteScene: (PlayerPlaylistUiItem) -> Unit,
    canPlayNext: Boolean,
    onPlayNext: (PlayerPlaylistUiItem) -> Unit,
) {
    val deleteRevealWidth = 98.dp
    val density = LocalDensity.current
    val deleteRevealWidthPx = with(density) { deleteRevealWidth.toPx() }
    val isDeleteRevealed = swipeRevealState.revealedSceneId == item.sceneId
    var horizontalDragPx by remember(item.sceneId) { mutableFloatStateOf(0f) }
    val motionPolicy = resolvePlayerPlaylistRowMotionPolicy(
        isDeleteRevealed = isDeleteRevealed,
        horizontalDragPx = horizontalDragPx,
        verticalDragPx = 0f,
        deleteRevealWidthPx = deleteRevealWidthPx,
        reorderDragPx = reorderPreviewOffsetPx,
        liftForReorderDrag = isReorderDragging && reorderPreviewOffsetPx != 0f,
    )
    val motionOffsetXDp = with(density) { motionPolicy.rowOffsetXPx.toDp() }
    val animatedOffsetXDp by animateDpAsState(
        targetValue = motionOffsetXDp,
        label = "playlistDeleteRevealOffset",
    )
    val rowOffsetXDp = if (motionPolicy.usesSettledOffsetAnimation) animatedOffsetXDp else motionOffsetXDp
    val motionOffsetYDp = with(density) { motionPolicy.rowOffsetYPx.toDp() }
    val animatedOffsetYDp by animateDpAsState(
        targetValue = motionOffsetYDp,
        label = "playlistLiveReorderGapOffset",
    )
    val rowOffsetYDp = if (isReorderDragging) motionOffsetYDp else animatedOffsetYDp
    val colors = MiuixTheme.colorScheme
    val surface = if (fullscreen) Color(0xFF17181D) else colors.surfaceContainer
    val foreground = if (fullscreen) Color(0xFFF8F9FA) else colors.onSurface
    val accent = if (fullscreen) Color(0xFFB8C3FF) else colors.primary
    val background = when {
        !item.isCurrent -> surface
        fullscreen -> Color(0xFF30344D)
        else -> androidx.compose.ui.graphics.lerp(surface, accent, .12f)
    }
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(with(density) { rowHeightPx.toDp() })) {
            androidx.compose.animation.AnimatedVisibility(
                visible = motionPolicy.deleteActionVisible,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(deleteRevealWidth),
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it / 2 }) + fadeOut(),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(15.dp))
                        .background(Color(0xFFDB3C38)).clickable(role = Role.Button) {
                            val result = resolvePlayerPlaylistDeleteButtonTap(swipeRevealState, item)
                            onSwipeRevealStateChange(result.state)
                            if (result.action is PlayerPlaylistRowAction.RequestDeleteConfirmation) onRequestDeleteScene(item)
                        }.padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stashString(R.string.player_v5_server_delete), color = Color.White, fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            Row(
                modifier = Modifier
                    .zIndex(motionPolicy.zIndex)
                    .offset(x = rowOffsetXDp, y = rowOffsetYDp)
                    .pointerInput(item.sceneId, swipeRevealState.revealedSceneId) {
                        detectHorizontalDragGestures(
                            onDragStart = { horizontalDragPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                horizontalDragPx += dragAmount
                                change.consume()
                            },
                            onDragEnd = {
                                val result = resolvePlayerPlaylistSwipeEnd(
                                    state = swipeRevealState,
                                    sceneId = item.sceneId,
                                    horizontalDragPx = horizontalDragPx,
                                    verticalDragPx = 0f,
                                )
                                onSwipeRevealStateChange(result.state)
                                horizontalDragPx = 0f
                            },
                            onDragCancel = { horizontalDragPx = 0f },
                        )
                    }
                    .fillMaxSize().clip(RoundedCornerShape(16.dp)).background(background),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerPlaylistDragHandle(
                    item = item,
                    visibleItems = visibleItems,
                    rowHeightPx = rowHeightPx,
                    onDragPreviewOffsetChange = { onReorderPreviewChange(item.sceneId, it) },
                    onDragPreviewEnd = onReorderPreviewEnd,
                    onReorderScene = onReorderScene,
                )
                Row(
                    Modifier.weight(1f).fillMaxHeight().clickable(role = Role.Button) {
                        val result = resolvePlayerPlaylistRowTap(swipeRevealState, item)
                        onSwipeRevealStateChange(result.state)
                        if (result.action is PlayerPlaylistRowAction.SelectScene) onSelectScene(item.sceneId)
                    }.semantics { selected = item.isCurrent },
                    horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.clip(RoundedCornerShape(11.dp))) {
                        PlayerPlaylistThumbnail(item.thumbnailUrl, serverProfile, item.title)
                        if (item.isCurrent) {
                            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .42f)), contentAlignment = Alignment.Center) {
                                Icon(
                                    if (playing) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    if (fullscreen) null else stashString(if (playing) R.string.playback_playing else R.string.playback_paused),
                                    tint = Color.White,
                                )
                                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(fraction).height(3.dp).background(accent))
                            }
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            playerPlaylistSheetItemTitle(item), fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
                            color = if (item.isCurrent) accent else foreground, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (item.isCurrent) currentProgress else item.durationText?.takeIf { it.isNotBlank() }
                                ?: playerPlaylistSheetItemSubtitle(item, shuffleEnabled),
                            fontSize = 12.sp, color = if (item.isCurrent) accent else foreground.copy(alpha = .67f),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        onOverflowMenuStateChange(
                            if (overflowMenuState.openSceneId == item.sceneId) closePlayerPlaylistOverflowMenu(overflowMenuState)
                            else openPlayerPlaylistOverflowMenu(overflowMenuState, item.sceneId),
                        )
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.MoreVert, playerPlaylistOverflowMenuContentDescription(item), tint = foreground.copy(alpha = .66f))
                }
            }
        }
        AnimatedVisibility(overflowMenuState.openSceneId == item.sceneId) {
            PlaylistRowOptions(
                item, canPlayNext, onPlayNext, onRemoveScene, onRequestDeleteScene, onReorderScene,
                onCollapse = { onOverflowMenuStateChange(closePlayerPlaylistOverflowMenu(overflowMenuState)) },
            )
        }
    }
}

internal fun playlistPanelWidth(screenWidthDp: Int) = (screenWidthDp * .39f).dp.coerceIn(306.dp, 406.dp)

@Composable
private fun PlaylistRowOptions(
    item: PlayerPlaylistUiItem,
    canPlayNext: Boolean,
    onPlayNext: (PlayerPlaylistUiItem) -> Unit,
    onRemove: (PlayerPlaylistUiItem) -> Unit,
    onDelete: (PlayerPlaylistUiItem) -> Unit,
    onReorder: (String, Int) -> Unit,
    onCollapse: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(Modifier.padding(horizontal = 6.dp, vertical = 5.dp)) {
        @Composable
        fun option(label: Int, modifier: Modifier, enabled: Boolean = true, action: () -> Unit) {
            val color = when (label) {
                R.string.player_v5_server_delete -> Color(0xFFF55D6E)
                R.string.player_v5_play_next -> colors.primary
                else -> colors.onSurface
            }
            Box(
                modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (label == R.string.player_v5_play_next) color.copy(alpha = .1f) else Color.Transparent)
                    .clickable(enabled = enabled, role = Role.Button) { onCollapse(); action() },
                contentAlignment = Alignment.Center,
            ) {
                Text(stashString(label), color = color.copy(alpha = if (enabled) 1f else .38f), fontSize = 13.sp)
            }
        }
        option(R.string.player_v5_play_next, Modifier.fillMaxWidth(), canPlayNext) { onPlayNext(item) }
        Row(Modifier.fillMaxWidth()) {
            option(R.string.player_v5_move_up, Modifier.weight(1f), item.index > 1) { onReorder(item.sceneId, item.index - 2) }
            option(R.string.player_v5_move_down, Modifier.weight(1f), item.index < item.total) { onReorder(item.sceneId, item.index) }
        }
        Row(Modifier.fillMaxWidth()) {
            option(R.string.playback_removed, Modifier.weight(1f)) { onRemove(item) }
            option(R.string.player_v5_server_delete, Modifier.weight(1f)) { onDelete(item) }
        }
    }
}

@Composable
private fun PlayerPlaylistDragHandle(
    item: PlayerPlaylistUiItem,
    visibleItems: List<PlayerPlaylistUiItem>,
    rowHeightPx: Float,
    onDragPreviewOffsetChange: (Float) -> Unit,
    onDragPreviewEnd: () -> Unit,
    onReorderScene: (String, Int) -> Unit,
) {
    val canMoveUp = item.index > 1
    val canMoveDown = item.index < item.total
    val customActions = buildList {
        if (canMoveUp) {
            add(
                CustomAccessibilityAction(playerPlaylistMoveUpAccessibilityLabel(item)) {
                    onReorderScene(item.sceneId, item.index - 2)
                    true
                },
            )
        }
        if (canMoveDown) {
            add(
                CustomAccessibilityAction(playerPlaylistMoveDownAccessibilityLabel(item)) {
                    onReorderScene(item.sceneId, item.index)
                    true
                },
            )
        }
    }

    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 64.dp)
            .semantics {
                contentDescription = playerPlaylistDragHandleContentDescription(item)
                this.customActions = customActions
            }
            .pointerInput(item.sceneId, item.index, item.total, rowHeightPx) {
                var accumulatedVerticalDragPx = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        accumulatedVerticalDragPx = 0f
                        onDragPreviewOffsetChange(0f)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        accumulatedVerticalDragPx += dragAmount
                        onDragPreviewOffsetChange(accumulatedVerticalDragPx)
                        change.consume()
                    },
                    onDragEnd = {
                        playerPlaylistDragTargetIndex(
                            visibleItems = visibleItems,
                            sceneId = item.sceneId,
                            verticalDragPx = accumulatedVerticalDragPx,
                            rowHeightPx = rowHeightPx,
                        )?.let { toIndex -> onReorderScene(item.sceneId, toIndex) }
                        accumulatedVerticalDragPx = 0f
                        onDragPreviewEnd()
                    },
                    onDragCancel = {
                        accumulatedVerticalDragPx = 0f
                        onDragPreviewEnd()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Outlined.DragIndicator, null, Modifier.size(19.dp), MiuixTheme.colorScheme.onSurfaceSecondary)
    }
}

@Composable
internal fun PlayerPlaylistThumbnail(
    thumbnailUrl: String?,
    serverProfile: StashServerProfile?,
    title: String,
) {
    val thumbnailModel = rememberStashThumbnailModel(thumbnailUrl, serverProfile)
    Box(
        modifier = Modifier
            .size(width = 80.dp, height = 51.dp)
            .clip(RoundedCornerShape(StashRadii.Thumbnail))
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = .08f)),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnailModel != null) {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = stashString(R.string.auto_kr_0468),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
}
