package gomeng.dev.stashplayer.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.theme.StashAccentColor
import gomeng.dev.stashplayer.core.ui.theme.StashUiScale
import gomeng.dev.stashplayer.core.ui.theme.stashThemeColorSnapshot
import gomeng.dev.stashplayer.design.StashTextAction
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AppearanceSettingsContent() {
    val context = LocalContext.current
    val repository = context.stashSettings
    val themeMode by repository.themeMode.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_THEME_MODE,
    )
    val accentColor by repository.accentColor.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_ACCENT_COLOR,
    )
    val uiScale by repository.uiScale.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_UI_SCALE,
    )
    val save = rememberPreferenceWriter()
    val modes = ThemeModeSettingCopy.options
    PhoneSettingCard {
        PhoneSettingChoice(
            title = R.string.renewal_preferences_theme,
            labels = modes.map { it.label },
            selected = modes.first { it.mode == themeMode }.label,
            modifier = Modifier.settingTarget(ThemeModeSettingCopy.title),
        ) { label ->
            val selected = modes.first { it.label == label }
            save { repository.setThemeMode(selected.mode) }
        }
    }
    PhoneSettingHeader(R.string.renewal_preferences_accent, Modifier.settingTarget(AccentColorSettingCopy.title))
    AccentSwatches(accentColor) { selected -> save { repository.setAccentColor(selected) } }
    ScaleControl(uiScale, repository::setUiScale)
}

@Composable
private fun AccentSwatches(current: StashAccentColor, onSelect: (StashAccentColor) -> Unit) {
    val colors = MiuixTheme.colorScheme
    PhoneSettingCard {
        Row(
            Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            AccentColorSettingCopy.options.forEach { option ->
                val active = current == option.accentColor
                val swatch = Color(stashThemeColorSnapshot(darkTheme = false, accentColor = option.accentColor).primaryArgb)
                Column(
                    Modifier.weight(1f).settingTarget(option.label)
                        .selectable(selected = active, role = Role.RadioButton) {
                            onSelect(option.accentColor)
                        }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val outline = if (active) Modifier.border(2.dp, colors.primary, CircleShape) else Modifier
                    Box(Modifier.size(43.dp).then(outline), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(35.dp).background(swatch, CircleShape), contentAlignment = Alignment.Center) {
                            if (active) Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = Color.White)
                        }
                    }
                    Text(
                        stringResource(option.label), color = colors.onSurface, fontSize = 13.sp,
                        lineHeight = 16.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ScaleControl(uiScale: StashUiScale, onCommit: suspend (StashUiScale) -> Unit) {
    val colors = MiuixTheme.colorScheme
    val control = UiScaleSettingCopy
    var preview by remember(uiScale) { mutableFloatStateOf(control.sliderValueFor(uiScale)) }
    val save = rememberPreferenceWriter { preview = control.sliderValueFor(uiScale) }
    val scale = control.optionForSliderValue(preview).uiScale
    val title = stringResource(R.string.renewal_preferences_scale)
    val value = stringResource(R.string.renewal_preferences_scale_value, (scale.multiplier * 100).roundToInt())
    val showReset = uiScale != StashUiScale.default || LocalSettingTarget.current == control.resetButton

    fun commit(position: Float) {
        val selected = control.optionForSliderValue(position).uiScale
        preview = control.sliderValueFor(selected)
        // A prior write can still be in flight when the user returns to the original size.
        save { onCommit(selected) }
    }

    PhoneSettingCard(Modifier.settingTarget(control.title)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title, Modifier.weight(1f).semantics { heading() },
                    style = MiuixTheme.textStyles.main, color = colors.onSurface, fontWeight = FontWeight.Medium,
                )
                Text(value, style = MiuixTheme.textStyles.main, color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
            Slider(
                value = preview,
                onValueChange = { preview = it },
                onValueChangeFinished = { commit(preview) },
                valueRange = control.sliderValueRange,
                steps = control.sliderSteps,
                // MIUIX 0.9.4 does not call onValueChangeFinished for accessibility actions.
                modifier = Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft, Key.DirectionDown -> commit(preview - 1f)
                        Key.DirectionRight, Key.DirectionUp -> commit(preview + 1f)
                        else -> return@onPreviewKeyEvent false
                    }
                    true
                }.focusable().clearAndSetSemantics {
                    contentDescription = title
                    stateDescription = value
                    progressBarRangeInfo = ProgressBarRangeInfo(preview, control.sliderValueRange, control.sliderSteps)
                    setProgress { target ->
                        if (!target.isFinite()) return@setProgress false
                        commit(target)
                        true
                    }
                },
            )
            Text(
                stringResource(R.string.renewal_preferences_player_scale),
                style = MiuixTheme.textStyles.body2, color = colors.onSurfaceVariantSummary,
            )
            if (showReset) {
                StashTextAction(
                    modifier = Modifier.fillMaxWidth().settingTarget(control.resetButton),
                    enabled = uiScale != StashUiScale.default,
                    onClick = { commit(control.sliderValueFor(StashUiScale.default)) },
                ) {
                    Text(stringResource(R.string.renewal_preferences_reset_scale))
                }
            }
        }
    }
}

@Composable
internal fun InterfaceSettingsContent() {
    val context = LocalContext.current
    val repository = context.stashSettings
    val appLanguage by repository.appLanguage.collectAsStateWithLifecycle(
        initialValue = StashSettingsRepository.DEFAULT_APP_LANGUAGE,
    )
    val save = rememberPreferenceWriter()
    val colors = MiuixTheme.colorScheme
    val width = currentWindowSizeDp().width
    val compact = width < 370.dp

    DeleteConfirmationSetting(repository)
    PhoneSettingHeader(LanguageSettingCopy.title, Modifier.settingTarget(LanguageSettingCopy.title))
    PhoneSettingCard(Modifier.selectableGroup()) {
        LanguageSettingCopy.options.forEach { option ->
            val active = appLanguage == option.language
            val tint = if (active) colors.primary else colors.onSurface
            Row(
                Modifier.fillMaxWidth().settingTarget(option.label)
                    .selectable(selected = active, role = Role.RadioButton) {
                        save { repository.setAppLanguage(option.language) }
                    }.heightIn(min = if (width >= 600.dp) 66.dp else 60.dp)
                    .padding(horizontal = if (compact) 13.dp else 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Translate, null, Modifier.size(22.dp), tint = tint)
                Text(
                    stringResource(option.label), Modifier.weight(1f), color = tint,
                    style = MiuixTheme.textStyles.main, fontWeight = FontWeight.Medium,
                )
                if (active) Icon(Icons.Outlined.Check, null, Modifier.size(22.dp), tint = tint)
            }
        }
    }
    Text(
        stringResource(R.string.renewal_preferences_subtitles), Modifier.padding(horizontal = 10.dp),
        color = colors.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2,
    )
}
