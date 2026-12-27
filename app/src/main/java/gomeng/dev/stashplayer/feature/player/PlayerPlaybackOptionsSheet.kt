package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.AspectRatioMode
import gomeng.dev.stashplayer.core.player.FastPlaybackHoldSpeedPreference
import gomeng.dev.stashplayer.core.player.PlayerSeparatedPlaybackOptionSheet
import gomeng.dev.stashplayer.core.player.PlayerStreamPreferenceOption
import gomeng.dev.stashplayer.core.player.PlayerStreamSourceOption
import gomeng.dev.stashplayer.core.player.buildPlayerAspectRatioQuickOptions
import gomeng.dev.stashplayer.core.player.buildPlayerPlaybackSpeedQuickOptions
import gomeng.dev.stashplayer.core.player.canChoosePlayerStreamSource
import gomeng.dev.stashplayer.core.player.formatPlayerPlaybackSpeed
import gomeng.dev.stashplayer.core.player.playerAspectRatioLabel
import gomeng.dev.stashplayer.core.player.playerPlaybackModeLabel
import gomeng.dev.stashplayer.core.player.playerSeparatedPlaybackOptionSheetTitle
import gomeng.dev.stashplayer.core.ui.components.LibraryAction
import gomeng.dev.stashplayer.core.ui.components.LibraryActionGroup
import gomeng.dev.stashplayer.core.ui.components.LibraryMenuSheet
import gomeng.dev.stashplayer.core.ui.components.isShortLandscapeMenu
import gomeng.dev.stashplayer.core.ui.designsystem.StashActionPill
import gomeng.dev.stashplayer.core.ui.designsystem.StashSheetOptionRow
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerPlaybackOptionsSheet(
    sheet: PlayerSeparatedPlaybackOptionSheet,
    currentStreamInfoText: String?,
    streamPreferenceOptions: List<PlayerStreamPreferenceOption>,
    streamSourceOptions: List<PlayerStreamSourceOption>,
    playbackSpeed: Float,
    holdSpeed: FastPlaybackHoldSpeedPreference,
    onOpenPlayerPreferences: () -> Unit,
    aspectRatioMode: AspectRatioMode,
    canShuffleQueue: Boolean,
    shuffleEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectStreamSource: (Int) -> Unit,
    onSelectStreamPreference: (String) -> Unit,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onSelectAspectRatioMode: (AspectRatioMode) -> Unit,
    onSelectShuffleEnabled: (Boolean) -> Unit,
) {
    LibraryMenuSheet(playerSeparatedPlaybackOptionSheetTitle(sheet), onDismiss) {
        when (sheet) {
            PlayerSeparatedPlaybackOptionSheet.Speed ->
                PlaybackSpeedOptions(playbackSpeed, holdSpeed, onSelectPlaybackSpeed, onOpenPlayerPreferences)
            PlayerSeparatedPlaybackOptionSheet.Stream -> PlaybackOptionGroup(currentStreamInfoText) {
                streamPreferenceOptions.forEach { option ->
                    StashSheetOptionRow(
                        title = option.title,
                        subtitle = option.subtitle,
                        selected = option.selected,
                        enabled = option.enabled,
                        onClick = { onSelectStreamPreference(option.id) },
                    )
                }
                if (canChoosePlayerStreamSource(streamSourceOptions.size)) {
                    Text(stashString(R.string.auto_kr_0186), style = MiuixTheme.textStyles.title3)
                    streamSourceOptions.forEach { option ->
                        StashSheetOptionRow(
                            title = option.title,
                            subtitle = option.subtitle,
                            leadingLabel = "#${option.index + 1}",
                            selected = option.selected,
                            onClick = { onSelectStreamSource(option.index) },
                        )
                    }
                }
            }
            PlayerSeparatedPlaybackOptionSheet.AspectRatio -> PlaybackOptionGroup(
                stashString(R.string.auto_kr_0460, playerAspectRatioLabel(aspectRatioMode)),
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    buildPlayerAspectRatioQuickOptions(aspectRatioMode).forEach { option ->
                        StashActionPill(
                            label = option.label,
                            selected = option.selected,
                            onClick = { onSelectAspectRatioMode(option.mode) },
                        )
                    }
                }
            }
            PlayerSeparatedPlaybackOptionSheet.PlaybackMode -> PlaybackOptionGroup(
                stashString(R.string.auto_kr_0461, playerPlaybackModeLabel(shuffleEnabled)),
            ) {
                StashSheetOptionRow(
                    title = stashString(R.string.auto_kr_0216),
                    subtitle = stashString(R.string.auto_kr_0463),
                    selected = !shuffleEnabled,
                    enabled = true,
                    onClick = { onSelectShuffleEnabled(false) },
                )
                StashSheetOptionRow(
                    title = stashString(R.string.auto_kr_0215),
                    subtitle = if (canShuffleQueue) {
                        stashString(R.string.auto_kr_0464)
                    } else {
                        stashString(R.string.auto_kr_0465)
                    },
                    selected = shuffleEnabled,
                    enabled = canShuffleQueue,
                    onClick = { onSelectShuffleEnabled(true) },
                )
            }
        }
    }
}

@Composable
private fun PlaybackOptionGroup(subtitle: String?, content: @Composable ColumnScope.() -> Unit) {
    subtitle?.let { Text(it, color = MiuixTheme.colorScheme.onSurfaceSecondary) }
    LibraryActionGroup {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun PlaybackSpeedOptions(
    playbackSpeed: Float,
    holdSpeed: FastPlaybackHoldSpeedPreference,
    onSelectPlaybackSpeed: (Float) -> Unit,
    onOpenPlayerPreferences: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val shortLandscape = isShortLandscapeMenu()
    val currentSpeed = stashString(R.string.auto_kr_0459, "${formatPlayerPlaybackSpeed(playbackSpeed)}×")
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (shortLandscape) 40.dp else 56.dp)
            .clearAndSetSemantics { contentDescription = currentSpeed },
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Speed, null, Modifier.size(26.dp), tint = colors.primary)
        Text("${formatPlayerPlaybackSpeed(playbackSpeed)}×", fontSize = 31.sp, color = colors.primary, fontWeight = FontWeight.Bold)
    }
    LibraryActionGroup {
        buildPlayerPlaybackSpeedQuickOptions(playbackSpeed).forEach { option ->
            LibraryAction(
                label = option.label,
                onClick = { onSelectPlaybackSpeed(option.speed) },
                checked = option.selected,
                minHeight = if (shortLandscape) 52.dp else 58.dp,
            )
        }
    }
    LibraryAction(
        label = stashString(R.string.settings_fast_playback_hold_speed_title),
        onClick = onOpenPlayerPreferences,
        icon = Icons.Outlined.TouchApp,
    ) {
        val multiplier = holdSpeed.playbackSpeed
        val value = if (multiplier == null) stashString(R.string.settings_fast_playback_hold_speed_off_label)
            else "${formatPlayerPlaybackSpeed(multiplier)}×"
        Text(value, color = colors.onSurfaceSecondary, fontSize = 14.sp)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.onSurfaceSecondary)
    }
}
