package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.PlayerOverlayTransportUiState
import gomeng.dev.stashplayer.core.player.PlayerWatchPageController
import gomeng.dev.stashplayer.core.player.playerAspectRatioToggleContentDescription
import gomeng.dev.stashplayer.core.player.playerLockButtonContentDescription
import gomeng.dev.stashplayer.core.ui.components.ReusablePlayerSeekRow
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlayerBottomControls(
    tools: PlayerTools,
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    layout: PlayerControlsLayout,
    bottomInset: Dp,
    displayedPositionMs: Long,
    sliderFraction: Float,
    transportState: PlayerOverlayTransportUiState,
    onSliderFractionChange: (Float) -> Unit,
    onSliderChangeFinished: () -> Unit,
    onPrecisionChange: (Int) -> Unit,
    onCancelSeek: () -> Unit,
    showRemainingTime: Boolean,
    onToggleTime: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = PlayerWatchPageController.buildFullscreenBottomChromeState(
        title = state.title,
        displayedPositionMs = displayedPositionMs,
        durationMs = state.durationMs,
        sliderFraction = sliderFraction,
        ratingStep = state.ratingStep,
        controlsVisible = true,
        legacyRevealFraction = 0f,
    )
    val wide = layout.width >= 680.dp
    val short = layout.combineActions || layout.height <= 355.dp
    Column(
        modifier = modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x6B060916), Color(0xCD050714))))
            .padding(bottom = bottomInset)
            .then(if (tools.fullscreen) Modifier.navigationBarsPadding().displayCutoutPadding() else Modifier)
            .padding(horizontal = if (wide) 36.dp else 15.dp)
            .padding(
                top = if (short) 0.dp else 12.dp,
                bottom = when {
                    tools.fullscreen -> 0.dp
                    short -> 4.dp
                    else -> 12.dp
                },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!layout.combineActions && state.seekPreview == null) {
            PlayerQuickBar(tools, state.quickActions, callbacks.onToggleFavorite, callbacks.onToggleWatchLater, callbacks.onAddCurrentSceneToQueue)
        }
        val seekRow: @Composable (Modifier) -> Unit = { seekModifier ->
            ReusablePlayerSeekRow(
                modifier = seekModifier,
                displayedPositionMs = displayedPositionMs,
                durationMs = state.durationMs,
                sliderFraction = chrome.sliderFraction,
                sliderEnabled = chrome.seekEnabled,
                visualPolicy = chrome.seekBarVisualPolicy,
                onSliderFractionChange = onSliderFractionChange,
                onSliderChangeFinished = onSliderChangeFinished,
                onPrecisionChange = onPrecisionChange,
                onCancel = onCancelSeek,
                showRemaining = showRemainingTime,
                onToggleTime = onToggleTime,
            )
        }
        if (layout.inlineSeek) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (layout.transportInHeader) PlayPauseButton(state, callbacks, transportState)
                else PlayerTransportButtons(state, callbacks, layout, transportState)
                seekRow(Modifier.weight(1f).padding(start = 8.dp))
            }
        } else {
            seekRow(Modifier)
            Row(
                modifier = Modifier.widthIn(max = 510.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerTransportButtons(state, callbacks, layout, transportState)
            }
        }
    }
}

@Composable
internal fun PlayerTransportButtons(
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    layout: PlayerControlsLayout,
    transportState: PlayerOverlayTransportUiState,
) {
    TransportButton(Icons.Outlined.LockOpen, playerLockButtonContentDescription(false), callbacks.onToggleLock)
    TransportButton(Icons.Filled.SkipPrevious, transportState.previousContentDescription, callbacks.onPreviousTransport)
    if (!layout.transportInHeader) PlayPauseButton(state, callbacks, transportState)
    TransportButton(Icons.Filled.SkipNext, transportState.nextContentDescription, callbacks.onNextTransport, transportState.nextEnabled)
    TransportButton(
        when (state.aspectRatioMode) {
            AspectRatioMode.Fit -> Icons.Outlined.CropFree
            AspectRatioMode.Stretch -> Icons.Outlined.AspectRatio
            AspectRatioMode.Crop -> Icons.Outlined.FitScreen
        },
        playerAspectRatioToggleContentDescription(state.aspectRatioMode), callbacks.onCycleAspectRatio,
    )
    if (state.canEnterPictureInPicture && (layout.transportInHeader || layout.width >= 340.dp)) {
        TransportButton(
            Icons.Outlined.PictureInPictureAlt, stashString(R.string.player_pip_button_content_description),
            callbacks.onEnterPictureInPicture,
        )
    }
}

@Composable
private fun PlayPauseButton(
    state: PlayerOverlayState,
    callbacks: PlayerOverlayCallbacks,
    transportState: PlayerOverlayTransportUiState,
) {
    TransportButton(
        if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
        transportState.playPauseContentDescription, callbacks.onPlayPause, emphasized = true,
    )
}

@Composable
private fun TransportButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    emphasized: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(if (emphasized) 52.dp else 48.dp)
            .background(if (emphasized) MiuixTheme.colorScheme.primary else Color.Transparent, CircleShape),
    ) {
        Icon(
            icon, description, Modifier.size(if (emphasized) 29.dp else 24.dp),
            Color.White.copy(alpha = if (enabled) 1f else .38f),
        )
    }
}
