package gomeng.dev.stashplayer.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_DEFAULT
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_MAX
import gomeng.dev.stashplayer.core.player.SUBTITLE_FONT_SCALE_MIN
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment
import gomeng.dev.stashplayer.core.player.coerceSubtitleFontScale
import gomeng.dev.stashplayer.design.StashTextAction
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal fun isSubtitleSetting(target: Int?): Boolean =
    target == R.string.settings_search_subtitles ||
        target == R.string.settings_search_reset_subtitles ||
        target == SubtitleLanguageSettingCopy.title ||
        target == SubtitleFontScaleSettingCopy.title ||
        target == SubtitleFontScaleSettingCopy.resetButton ||
        target == SubtitlePositionSettingCopy.title ||
        target == SubtitleTextAlignmentSettingCopy.title ||
        SubtitleLanguageSettingCopy.options.any { it.label == target } ||
        SubtitlePositionSettingCopy.options.any { it.label == target } ||
        SubtitleTextAlignmentSettingCopy.options.any { it.label == target }

/** Shared by the playback settings page and the player. The host owns scrolling. */
@Composable
internal fun SubtitleSettingsContent() {
    val context = LocalContext.current
    val repository = context.stashSettings
    val language by repository.subtitleLanguage.collectAsStateWithLifecycle(SubtitleLanguagePreference.default)
    val position by repository.subtitlePosition.collectAsStateWithLifecycle(SubtitlePosition.default)
    val alignment by repository.subtitleTextAlignment.collectAsStateWithLifecycle(SubtitleTextAlignment.default)
    val scale by repository.subtitleFontScale.collectAsStateWithLifecycle(SUBTITLE_FONT_SCALE_DEFAULT)
    var preview by remember(scale) { mutableFloatStateOf(coerceSubtitleFontScale(scale)) }
    val write = rememberPreferenceWriter { preview = scale }
    val languageOptions = SubtitleLanguageSettingCopy.options
    val positionOptions = SubtitlePositionSettingCopy.options
    val alignmentOptions = SubtitleTextAlignmentSettingCopy.options
    val changed = language != SubtitleLanguagePreference.default || position != SubtitlePosition.default ||
        alignment != SubtitleTextAlignment.default || preview != SUBTITLE_FONT_SCALE_DEFAULT

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SubtitlePreview(language, position, alignment, preview)
        PhoneSettingCard {
            PhoneSettingChoice(
                title = SubtitleLanguageSettingCopy.title,
                labels = languageOptions.map { it.label },
                selected = SubtitleLanguageSettingCopy.labelFor(language),
            ) { label ->
                write { repository.setSubtitleLanguage(languageOptions.first { it.label == label }.language) }
            }
            SubtitleSize(
                fontScale = preview,
                onPreview = { preview = it },
                onCommit = {
                    val normalized = coerceSubtitleFontScale((it * 20).roundToInt() / 20f)
                    preview = normalized
                    write { repository.setSubtitleFontScale(normalized) }
                },
            )
            PhoneSettingChoice(
                title = SubtitlePositionSettingCopy.title,
                labels = positionOptions.asReversed().map { it.label },
                selected = SubtitlePositionSettingCopy.labelFor(position),
            ) { label ->
                write { repository.setSubtitlePosition(positionOptions.first { it.label == label }.position) }
            }
            PhoneSettingChoice(
                title = SubtitleTextAlignmentSettingCopy.title,
                labels = alignmentOptions.map { it.label },
                selected = SubtitleTextAlignmentSettingCopy.labelFor(alignment),
            ) { label ->
                write { repository.setSubtitleTextAlignment(alignmentOptions.first { it.label == label }.alignment) }
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .settingTarget(R.string.settings_search_reset_subtitles).testTag("settings-subtitle-reset-all"),
            enabled = changed,
            onClick = {
                preview = SUBTITLE_FONT_SCALE_DEFAULT
                write { repository.resetSubtitlePreferences() }
            },
        ) {
            Text(stringResource(R.string.settings_search_reset_subtitles))
        }
    }
}

@Composable
private fun SubtitleSize(fontScale: Float, onPreview: (Float) -> Unit, onCommit: (Float) -> Unit) {
    val valueLabel = stringResource(R.string.settings_subtitle_font_scale_value_format, (fontScale * 100).roundToInt())
    Column(
        modifier = Modifier.fillMaxWidth().settingTarget(SubtitleFontScaleSettingCopy.title)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(SubtitleFontScaleSettingCopy.title),
                Modifier.weight(1f),
                style = MiuixTheme.textStyles.main,
                fontWeight = FontWeight.Medium,
            )
            Text(valueLabel, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.primary)
            StashTextAction(
                enabled = fontScale != SUBTITLE_FONT_SCALE_DEFAULT,
                modifier = Modifier.heightIn(min = 48.dp).settingTarget(SubtitleFontScaleSettingCopy.resetButton),
                onClick = { onCommit(SUBTITLE_FONT_SCALE_DEFAULT) },
            ) { Text(stringResource(SubtitleFontScaleSettingCopy.resetButton)) }
        }
        PlaybackPreferenceSlider(
            title = SubtitleFontScaleSettingCopy.title,
            value = fontScale,
            valueLabel = valueLabel,
            range = SUBTITLE_FONT_SCALE_MIN..SUBTITLE_FONT_SCALE_MAX,
            steps = 24,
            onPreview = onPreview,
            onCommit = onCommit,
        )
    }
}

@Composable
private fun SubtitlePreview(
    language: SubtitleLanguagePreference,
    position: SubtitlePosition,
    alignment: SubtitleTextAlignment,
    scale: Float,
) {
    val cue = when (language) {
        SubtitleLanguagePreference.Off -> null
        SubtitleLanguagePreference.Auto -> R.string.phone_playback_sample
        SubtitleLanguagePreference.Korean -> R.string.phone_playback_sample_ko
        SubtitleLanguagePreference.English -> R.string.phone_playback_sample_en
        SubtitleLanguagePreference.Japanese -> R.string.phone_playback_sample_ja
        SubtitleLanguagePreference.Chinese -> R.string.phone_playback_sample_zh
        SubtitleLanguagePreference.Russian -> R.string.phone_playback_sample_ru
        SubtitleLanguagePreference.Spanish -> R.string.phone_playback_sample_es
    }
    val anchor = when (position) {
        SubtitlePosition.Top -> Alignment.TopCenter
        SubtitlePosition.Middle -> Alignment.Center
        SubtitlePosition.Bottom -> Alignment.BottomCenter
    }
    val offset = when (alignment) {
        SubtitleTextAlignment.Start -> TextAlign.Start
        SubtitleTextAlignment.Center -> TextAlign.Center
        SubtitleTextAlignment.End -> TextAlign.End
    }
    Box(
        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(21.dp)),
        contentAlignment = anchor,
    ) {
        // The preview is local so opening settings never requests a frame from a private library.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizon = h * 0.63f
            drawRect(Brush.verticalGradient(listOf(Color(0xFF182E52), Color(0xFF996A83), Color(0xFFFFB56F)), endY = horizon))
            drawCircle(Color(0xFFFFE4AB), h * 0.12f, Offset(w * 0.68f, h * 0.48f))
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF996E85), Color(0xFF142039)), startY = horizon),
                topLeft = Offset(0f, horizon),
                size = Size(w, h - horizon),
            )
            val hills = Path().apply {
                moveTo(0f, h * 0.3f)
                lineTo(w * 0.24f, h * 0.52f)
                lineTo(w * 0.36f, h * 0.46f)
                lineTo(w * 0.62f, horizon)
                lineTo(w * 0.83f, h * 0.54f)
                lineTo(w, h * 0.34f)
                lineTo(w, horizon)
                lineTo(0f, horizon)
                close()
            }
            drawPath(hills, Color(0xFF222D49))
        }
        if (cue != null) {
            Text(
                text = stringResource(cue),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
                    .background(Color.Black.copy(alpha = 0.56f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = Color.White,
                fontSize = (18f * scale).sp,
                lineHeight = (22f * scale).sp,
                fontWeight = FontWeight.Medium,
                textAlign = offset,
                maxLines = 3,
            )
        }
    }
}
