package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import gomeng.dev.stashplayer.design.StashAction
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.theme.MiuixTheme
import gomeng.dev.stashplayer.design.StashOutlineAction
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import gomeng.dev.stashplayer.core.player.PlayerErrorRecoveryAction
import gomeng.dev.stashplayer.core.player.PlayerPlaybackUiStatus
import gomeng.dev.stashplayer.core.player.PlayerStatusOverlayContent
import gomeng.dev.stashplayer.core.player.buildPlayerErrorActionUiModels
import gomeng.dev.stashplayer.core.player.playerPlaybackStatusTitle
import gomeng.dev.stashplayer.core.player.resolvePlayerStatusOverlayContent
import gomeng.dev.stashplayer.core.player.sanitizePlaybackErrorText
import gomeng.dev.stashplayer.core.ui.designsystem.StashAlpha
import gomeng.dev.stashplayer.core.ui.designsystem.StashColors
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii

private val PlayerPlaybackUiStatus.hasRecoveryActions: Boolean
    get() = this == PlayerPlaybackUiStatus.Error || this == PlayerPlaybackUiStatus.Ended

@Composable
fun PlayerStatusOverlay(
    hudText: String?,
    hasSeekPreview: Boolean,
    playbackStatus: PlayerPlaybackUiStatus,
    playbackErrorText: String?,
    canTryAlternateSource: Boolean,
    canOpenSettings: Boolean,
    canOpenNextScene: Boolean,
    onRetryPlayback: () -> Unit,
    onTryAlternateSource: () -> Unit,
    onOpenNextScene: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        // On a short player the seek bar crosses the button centers. Keep recovery actions
        // above the transport for both drawing and pointer hit testing.
        modifier = if (playbackStatus.hasRecoveryActions) modifier.zIndex(1f) else modifier,
        contentAlignment = Alignment.Center,
    ) {
        when (
            resolvePlayerStatusOverlayContent(
                status = playbackStatus,
                hasSeekPreview = hasSeekPreview,
                hasHudText = hudText != null,
            )
        ) {
            PlayerStatusOverlayContent.PlaybackStatus -> {
                PlaybackStatusCard(
                    status = playbackStatus,
                    errorText = playbackErrorText,
                    canTryAlternateSource = canTryAlternateSource,
                    canOpenSettings = canOpenSettings,
                    canOpenNextScene = canOpenNextScene,
                    onRetryPlayback = onRetryPlayback,
                    onTryAlternateSource = onTryAlternateSource,
                    onOpenNextScene = onOpenNextScene,
                    onOpenSettings = onOpenSettings,
                )
            }
            PlayerStatusOverlayContent.Hud -> hudText?.let { text ->
                Text(
                    text = text,
                    color = Color.White,
                    style = MiuixTheme.textStyles.title1,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = StashAlpha.PlayerHudSurface), gomeng.dev.stashplayer.core.ui.theme.StashShapes.medium)
                        .border(1.dp, StashColors.PlayerChromeBorder, gomeng.dev.stashplayer.core.ui.theme.StashShapes.medium)
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
            PlayerStatusOverlayContent.Hidden -> Unit
        }
    }
}

@Composable
private fun PlaybackStatusCard(
    status: PlayerPlaybackUiStatus,
    errorText: String?,
    canTryAlternateSource: Boolean,
    canOpenSettings: Boolean,
    canOpenNextScene: Boolean,
    onRetryPlayback: () -> Unit,
    onTryAlternateSource: () -> Unit,
    onOpenNextScene: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val title = playerPlaybackStatusTitle(status)
    val safeErrorText = sanitizePlaybackErrorText(errorText)
    val statusShape = RoundedCornerShape(StashRadii.Thumbnail)
    Column(
        modifier = Modifier
            .widthIn(max = 340.dp)
            .background(if (status.hasRecoveryActions) StashColors.SurfaceElevated else StashColors.ScrimStrong, statusShape)
            .border(1.dp, Color.White.copy(alpha = StashAlpha.PlayerStatusCardBorder), statusShape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (status == PlayerPlaybackUiStatus.Loading || status == PlayerPlaybackUiStatus.Buffering) {
            CircularProgressIndicator(colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(foregroundColor = StashColors.PlayerStatusAccent))
        }
        Text(
            text = title,
            color = StashColors.TextPrimary,
            style = MiuixTheme.textStyles.title3,
            textAlign = TextAlign.Center,
        )
        if (status == PlayerPlaybackUiStatus.Error && !safeErrorText.isNullOrBlank()) {
            Text(
                text = safeErrorText,
                color = StashColors.TextSecondary,
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val actions = buildPlayerErrorActionUiModels(
            status = status,
            canTryAlternateSource = canTryAlternateSource,
            canOpenSettings = canOpenSettings,
            canOpenNextScene = canOpenNextScene,
        )
        if (actions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions.forEach { actionModel ->
                    val onClick = when (actionModel.action) {
                        PlayerErrorRecoveryAction.RetryPlayback -> onRetryPlayback
                        PlayerErrorRecoveryAction.TryAlternateSource -> onTryAlternateSource
                        PlayerErrorRecoveryAction.OpenSettings -> onOpenSettings
                        PlayerErrorRecoveryAction.OpenNextScene -> onOpenNextScene
                    }
                    if (actionModel.primary) {
                        StashAction(
                            onClick = onClick,
                            modifier = Modifier
                                .sizeIn(minWidth = actionModel.minimumTouchTargetDp.dp, minHeight = actionModel.minimumTouchTargetDp.dp)
                                .semantics { contentDescription = actionModel.contentDescription },
                            colors = ButtonDefaults.buttonColors(
                                color = StashColors.PlayerStatusAccent,
                                contentColor = StashColors.Background,
                            ),
                        ) {
                            Text(actionModel.label)
                        }
                    } else {
                        StashOutlineAction(
                            onClick = onClick,
                            modifier = Modifier
                                .sizeIn(minWidth = actionModel.minimumTouchTargetDp.dp, minHeight = actionModel.minimumTouchTargetDp.dp)
                                .semantics { contentDescription = actionModel.contentDescription },
                            border = BorderStroke(1.dp, StashColors.PlayerChromeBorder),
                            colors = ButtonDefaults.buttonColors(
                                color = Color.Transparent,
                                contentColor = StashColors.TextPrimary,
                            ),
                        ) {
                            Text(actionModel.label)
                        }
                    }
                }
            }
        }
    }
}
