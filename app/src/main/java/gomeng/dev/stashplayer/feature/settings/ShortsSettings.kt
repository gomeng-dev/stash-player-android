package gomeng.dev.stashplayer.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.designsystem.StashVisibilityFilterChip
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ShortsSettingsContent() {
    val context = LocalContext.current
    val repository = context.stashSettings
    val duration by repository.shortsMaxDurationSeconds.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    var failedWrite by remember { mutableIntStateOf(0) }
    val write = rememberPreferenceWriter { failedWrite++ }
    key(failedWrite) {
        ShortsMaxDurationSliderCard(duration) { seconds ->
            write { repository.setShortsMaxDurationSeconds(seconds) }
        }
    }
    PhoneSettingHeader(R.string.settings_category_playback_title)
    PhoneSettingCard {
        BackgroundPlaybackSwitch(repository, R.string.settings_shorts_background_playback_title)
    }
    PhoneSettingHeader(R.string.phone_playback_shorts_history)
    ShortsHistoryReset()
}

@Composable
internal fun ShortsMaxDurationSliderCard(
    maxDurationSeconds: Int,
    onMaxDurationChange: (Int) -> Unit,
) {
    val copy = ShortsMaxDurationSettingCopy
    var preview by remember(maxDurationSeconds) { mutableFloatStateOf(maxDurationSeconds.toFloat()) }
    val duration = preview.roundToInt()
    val valueLabel = stringResource(copy.valueLabel, duration)
    fun commit(seconds: Int) {
        preview = seconds.toFloat()
        // The flow may still report an earlier value while a previous write is in flight.
        onMaxDurationChange(seconds)
    }

    PhoneSettingCard(Modifier.settingTarget(copy.title)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(copy.title), Modifier.weight(1f), style = MiuixTheme.textStyles.main)
                Text(valueLabel, style = MiuixTheme.textStyles.title3, color = MiuixTheme.colorScheme.primary)
            }
            PlaybackPreferenceSlider(
                title = copy.title,
                value = preview,
                valueLabel = valueLabel,
                range = copy.sliderValueRange,
                steps = copy.sliderSteps,
                onPreview = { preview = it },
                onCommit = { commit(it.roundToInt()) },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(copy.sliderValueRange.start, copy.sliderValueRange.endInclusive).forEach {
                    Text(
                        stringResource(copy.valueLabel, it.roundToInt()),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(60, 90, 120, 180).forEach { seconds ->
                    StashVisibilityFilterChip(
                        modifier = Modifier.testTag("shorts-preset-$seconds").heightIn(min = 44.dp),
                        selected = duration == seconds,
                        onClick = { commit(seconds) },
                        label = { Text(stringResource(copy.valueLabel, seconds), style = MiuixTheme.textStyles.body1) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShortsHistoryReset(onReset: (suspend () -> Unit)? = null) {
    val library = if (onReset == null) LocalStashSession.current.library else null
    // Switching accounts must invalidate both the confirmation and its in-flight feedback.
    key(library) {
        val copy = ShortsRecommendationResetSettingCopy
        val resources = LocalResources.current
        val scope = rememberCoroutineScope()
        val host = LocalSnackbarHostState.current
        var showDialog by remember { mutableStateOf(false) }
        var clearing by remember { mutableStateOf(false) }

        PhoneSettingCard {
            PhoneSettingAction(copy.title, enabled = !clearing, icon = Icons.Outlined.RestartAlt) {
                showDialog = true
            }
        }
        if (showDialog) {
            StashDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(stringResource(copy.confirmTitle)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(copy.description))
                        Text(stringResource(copy.confirmMessage), color = MiuixTheme.colorScheme.onSurfaceSecondary)
                    }
                },
                confirmButton = {
                    StashTextAction(
                        onClick = {
                            if (clearing) return@StashTextAction
                            showDialog = false
                            clearing = true
                            scope.launch {
                                val result = try {
                                    if (onReset != null) onReset()
                                    else checkNotNull(library).clearShortsRecommendationHistory()
                                    copy.success
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (_: Exception) {
                                    R.string.phone_playback_reset_failed
                                } finally {
                                    clearing = false
                                }
                                host.showSnackbar(resources.getString(result))
                            }
                        },
                    ) {
                        Text(stringResource(copy.confirm), color = MiuixTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    StashTextAction(onClick = { showDialog = false }) { Text(stringResource(copy.cancel)) }
                },
            )
        }
    }
}
