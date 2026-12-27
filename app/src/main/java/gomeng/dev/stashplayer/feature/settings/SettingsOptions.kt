package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.STASH_ANDROID_LATEST_RELEASE_API_URL
import gomeng.dev.stashplayer.core.network.STASH_ANDROID_RELEASES_URL
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.player.FastPlaybackHoldSpeedPreference
import gomeng.dev.stashplayer.core.player.PlaybackEndAction
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment
import gomeng.dev.stashplayer.core.ui.i18n.StashAppLanguage
import gomeng.dev.stashplayer.core.ui.theme.StashAccentColor
import gomeng.dev.stashplayer.core.ui.theme.StashThemeMode
import gomeng.dev.stashplayer.core.ui.theme.StashUiScale
import kotlin.math.roundToInt

object PlayerDebugOverlaySettingCopy {
    @StringRes val sectionTitle = R.string.settings_category_development_title
    @StringRes val title = R.string.settings_player_debug_overlay_title
    @StringRes val description = R.string.settings_player_debug_overlay_description
}

object BiometricAppLockSettingCopy {
    @StringRes val sectionTitle = R.string.settings_category_security_title
    @StringRes val title = R.string.settings_biometric_app_lock_title
    @StringRes val description = R.string.settings_biometric_app_lock_description
}

object RecentAppsPrivacySettingCopy {
    @StringRes val sectionTitle = R.string.settings_category_security_title
    @StringRes val title = R.string.settings_recent_apps_privacy_title
    @StringRes val description = R.string.settings_recent_apps_privacy_description
}

object SupportSettingCopy {
    const val releasesUrl = STASH_ANDROID_RELEASES_URL
    const val latestReleaseApiUrl = STASH_ANDROID_LATEST_RELEASE_API_URL
    const val issuesUrl = "https://github.com/gomeng-dev/stash-player-android/issues"

    @StringRes val versionTitle = R.string.settings_support_version_title
    @StringRes val updateCheckTitle = R.string.settings_support_update_check_title
    @StringRes val issueTitle = R.string.settings_support_issue_title
}

object DebugLogSettingCopy {
    @StringRes val title = R.string.settings_debug_log_title
    @StringRes val description = R.string.settings_debug_log_description
    @StringRes val empty = R.string.settings_debug_log_empty
    @StringRes val copy = R.string.settings_debug_log_copy_button
    @StringRes val clear = R.string.settings_debug_log_clear_button
}

object PlaybackEndActionSettingCopy {
    @StringRes val title = R.string.settings_playback_end_action_title
    @StringRes val description = R.string.settings_playback_end_action_description

    val options: List<PlaybackEndActionOption> = listOf(
        PlaybackEndActionOption(PlaybackEndAction.Stop, labelFor(PlaybackEndAction.Stop), descriptionFor(PlaybackEndAction.Stop)),
        PlaybackEndActionOption(PlaybackEndAction.Repeat, labelFor(PlaybackEndAction.Repeat), descriptionFor(PlaybackEndAction.Repeat)),
        PlaybackEndActionOption(PlaybackEndAction.PlayNext, labelFor(PlaybackEndAction.PlayNext), descriptionFor(PlaybackEndAction.PlayNext)),
    )

    @StringRes
    fun labelFor(action: PlaybackEndAction): Int = when (action) {
        PlaybackEndAction.Stop -> R.string.settings_playback_end_action_stop_label
        PlaybackEndAction.Repeat -> R.string.settings_playback_end_action_repeat_label
        PlaybackEndAction.PlayNext -> R.string.settings_playback_end_action_play_next_label
    }

    @StringRes
    fun descriptionFor(action: PlaybackEndAction): Int = when (action) {
        PlaybackEndAction.Stop -> R.string.settings_playback_end_action_stop_description
        PlaybackEndAction.Repeat -> R.string.settings_playback_end_action_repeat_description
        PlaybackEndAction.PlayNext -> R.string.settings_playback_end_action_play_next_description
    }
}

data class PlaybackEndActionOption(
    val action: PlaybackEndAction,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object BackgroundPlaybackSettingCopy {
    @StringRes val title = R.string.settings_background_playback_title
    @StringRes val description = R.string.settings_background_playback_description
}

object PictureInPictureSettingCopy {
    @StringRes val title = R.string.settings_pip_title
    @StringRes val description = R.string.settings_pip_description
}

object ShortsMaxDurationSettingCopy {
    @StringRes val title = R.string.settings_shorts_max_duration_title
    @StringRes val description = R.string.settings_shorts_max_duration_description
    @StringRes val valueLabel = R.string.settings_shorts_max_duration_value_label
    val sliderValueRange = 60f..180f
    val sliderSteps = 119
}

object ShortsRecommendationResetSettingCopy {
    @StringRes val title = R.string.settings_shorts_recommendation_reset_title
    @StringRes val description = R.string.settings_shorts_recommendation_reset_description
    @StringRes val button = R.string.settings_shorts_recommendation_reset_button
    @StringRes val confirmTitle = R.string.settings_shorts_recommendation_reset_confirm_title
    @StringRes val confirmMessage = R.string.settings_shorts_recommendation_reset_confirm_message
    @StringRes val confirm = R.string.settings_shorts_recommendation_reset_confirm_button
    @StringRes val cancel = R.string.settings_shorts_recommendation_reset_cancel_button
    @StringRes val success = R.string.settings_shorts_recommendation_reset_success
}

object ShortsSettingsCopy {
    val visibleCardTitles = listOf(ShortsMaxDurationSettingCopy.title, ShortsRecommendationResetSettingCopy.title)
}

object PlaybackSettingsCopy {
    val visibleCardTitles: List<Int> = listOf(
        DefaultStreamPreferenceSettingCopy.title,
        PlaybackEndActionSettingCopy.title,
        FastPlaybackHoldSpeedSettingCopy.title,
        PlayerSideGestureLayoutSettingCopy.title,
        BackgroundPlaybackSettingCopy.title,
        PictureInPictureSettingCopy.title,
        SubtitleLanguageSettingCopy.title,
        SubtitleFontScaleSettingCopy.title,
        SubtitlePositionSettingCopy.title,
        SubtitleTextAlignmentSettingCopy.title,
    )
}

object FastPlaybackHoldSpeedSettingCopy {
    @StringRes val title = R.string.settings_fast_playback_hold_speed_title
    @StringRes val description = R.string.settings_fast_playback_hold_speed_description

    val options: List<FastPlaybackHoldSpeedOption> = listOf(
        FastPlaybackHoldSpeedOption(FastPlaybackHoldSpeedPreference.Off, labelFor(FastPlaybackHoldSpeedPreference.Off), descriptionFor(FastPlaybackHoldSpeedPreference.Off)),
        FastPlaybackHoldSpeedOption(FastPlaybackHoldSpeedPreference.OnePointTwentyFive, labelFor(FastPlaybackHoldSpeedPreference.OnePointTwentyFive), descriptionFor(FastPlaybackHoldSpeedPreference.OnePointTwentyFive)),
        FastPlaybackHoldSpeedOption(FastPlaybackHoldSpeedPreference.OnePointFive, labelFor(FastPlaybackHoldSpeedPreference.OnePointFive), descriptionFor(FastPlaybackHoldSpeedPreference.OnePointFive)),
        FastPlaybackHoldSpeedOption(FastPlaybackHoldSpeedPreference.OnePointSeventyFive, labelFor(FastPlaybackHoldSpeedPreference.OnePointSeventyFive), descriptionFor(FastPlaybackHoldSpeedPreference.OnePointSeventyFive)),
        FastPlaybackHoldSpeedOption(FastPlaybackHoldSpeedPreference.TwoPointZero, labelFor(FastPlaybackHoldSpeedPreference.TwoPointZero), descriptionFor(FastPlaybackHoldSpeedPreference.TwoPointZero)),
    )

    @StringRes
    fun labelFor(speedPreference: FastPlaybackHoldSpeedPreference): Int = when (speedPreference) {
        FastPlaybackHoldSpeedPreference.Off -> R.string.settings_fast_playback_hold_speed_off_label
        FastPlaybackHoldSpeedPreference.OnePointTwentyFive -> R.string.settings_fast_playback_hold_speed_125_label
        FastPlaybackHoldSpeedPreference.OnePointFive -> R.string.settings_fast_playback_hold_speed_150_label
        FastPlaybackHoldSpeedPreference.OnePointSeventyFive -> R.string.settings_fast_playback_hold_speed_175_label
        FastPlaybackHoldSpeedPreference.TwoPointZero -> R.string.settings_fast_playback_hold_speed_200_label
    }

    @StringRes
    fun descriptionFor(speedPreference: FastPlaybackHoldSpeedPreference): Int = when (speedPreference) {
        FastPlaybackHoldSpeedPreference.Off -> R.string.settings_fast_playback_hold_speed_off_description
        FastPlaybackHoldSpeedPreference.OnePointTwentyFive -> R.string.settings_fast_playback_hold_speed_125_description
        FastPlaybackHoldSpeedPreference.OnePointFive -> R.string.settings_fast_playback_hold_speed_150_description
        FastPlaybackHoldSpeedPreference.OnePointSeventyFive -> R.string.settings_fast_playback_hold_speed_175_description
        FastPlaybackHoldSpeedPreference.TwoPointZero -> R.string.settings_fast_playback_hold_speed_200_description
    }
}

data class FastPlaybackHoldSpeedOption(
    val speedPreference: FastPlaybackHoldSpeedPreference,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object PlayerSideGestureLayoutSettingCopy {
    @StringRes val title = R.string.settings_player_side_gesture_layout_title
    @StringRes val description = R.string.settings_player_side_gesture_layout_description

    val options: List<PlayerSideGestureLayoutOption> = listOf(
        PlayerSideGestureLayoutOption(
            PlayerSideGestureLayout.Default,
            labelFor(PlayerSideGestureLayout.Default),
            descriptionFor(PlayerSideGestureLayout.Default),
        ),
        PlayerSideGestureLayoutOption(
            PlayerSideGestureLayout.Reversed,
            labelFor(PlayerSideGestureLayout.Reversed),
            descriptionFor(PlayerSideGestureLayout.Reversed),
        ),
    )

    @StringRes
    fun labelFor(layout: PlayerSideGestureLayout): Int = when (layout) {
        PlayerSideGestureLayout.Default -> R.string.settings_player_side_gesture_layout_default_label
        PlayerSideGestureLayout.Reversed -> R.string.settings_player_side_gesture_layout_reversed_label
    }

    @StringRes
    fun descriptionFor(layout: PlayerSideGestureLayout): Int = when (layout) {
        PlayerSideGestureLayout.Default -> R.string.settings_player_side_gesture_layout_default_description
        PlayerSideGestureLayout.Reversed -> R.string.settings_player_side_gesture_layout_reversed_description
    }
}

data class PlayerSideGestureLayoutOption(
    val layout: PlayerSideGestureLayout,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object PlaybackOrientationSettingCopy {
    @StringRes val title = R.string.settings_playback_orientation_title
    @StringRes val description = R.string.settings_playback_orientation_description

    val options: List<PlaybackOrientationModeOption> = listOf(
        PlaybackOrientationModeOption(PlaybackOrientationMode.Off, labelFor(PlaybackOrientationMode.Off), descriptionFor(PlaybackOrientationMode.Off)),
        PlaybackOrientationModeOption(PlaybackOrientationMode.Sensor, labelFor(PlaybackOrientationMode.Sensor), descriptionFor(PlaybackOrientationMode.Sensor)),
        PlaybackOrientationModeOption(PlaybackOrientationMode.Landscape, labelFor(PlaybackOrientationMode.Landscape), descriptionFor(PlaybackOrientationMode.Landscape)),
    )

    @StringRes
    fun labelFor(mode: PlaybackOrientationMode): Int = when (mode) {
        PlaybackOrientationMode.Off -> R.string.settings_playback_orientation_off_label
        PlaybackOrientationMode.Sensor -> R.string.settings_playback_orientation_sensor_label
        PlaybackOrientationMode.Landscape -> R.string.settings_playback_orientation_landscape_label
    }

    @StringRes
    fun descriptionFor(mode: PlaybackOrientationMode): Int = when (mode) {
        PlaybackOrientationMode.Off -> R.string.settings_playback_orientation_off_description
        PlaybackOrientationMode.Sensor -> R.string.settings_playback_orientation_sensor_description
        PlaybackOrientationMode.Landscape -> R.string.settings_playback_orientation_landscape_description
    }
}

data class PlaybackOrientationModeOption(
    val mode: PlaybackOrientationMode,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object SubtitleLanguageSettingCopy {
    @StringRes val title = R.string.settings_subtitle_language_title
    @StringRes val description = R.string.settings_subtitle_language_description

    val options: List<SubtitleLanguageOption> = listOf(
        SubtitleLanguageOption(SubtitleLanguagePreference.Auto, labelFor(SubtitleLanguagePreference.Auto), descriptionFor(SubtitleLanguagePreference.Auto)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Off, labelFor(SubtitleLanguagePreference.Off), descriptionFor(SubtitleLanguagePreference.Off)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Korean, labelFor(SubtitleLanguagePreference.Korean), descriptionFor(SubtitleLanguagePreference.Korean)),
        SubtitleLanguageOption(SubtitleLanguagePreference.English, labelFor(SubtitleLanguagePreference.English), descriptionFor(SubtitleLanguagePreference.English)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Japanese, labelFor(SubtitleLanguagePreference.Japanese), descriptionFor(SubtitleLanguagePreference.Japanese)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Chinese, labelFor(SubtitleLanguagePreference.Chinese), descriptionFor(SubtitleLanguagePreference.Chinese)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Russian, labelFor(SubtitleLanguagePreference.Russian), descriptionFor(SubtitleLanguagePreference.Russian)),
        SubtitleLanguageOption(SubtitleLanguagePreference.Spanish, labelFor(SubtitleLanguagePreference.Spanish), descriptionFor(SubtitleLanguagePreference.Spanish)),
    )

    @StringRes
    fun labelFor(language: SubtitleLanguagePreference): Int = when (language) {
        SubtitleLanguagePreference.Auto -> R.string.settings_subtitle_language_auto_label
        SubtitleLanguagePreference.Off -> R.string.settings_subtitle_language_off_label
        SubtitleLanguagePreference.Korean -> R.string.settings_subtitle_language_korean_label
        SubtitleLanguagePreference.English -> R.string.settings_subtitle_language_english_label
        SubtitleLanguagePreference.Japanese -> R.string.settings_subtitle_language_japanese_label
        SubtitleLanguagePreference.Chinese -> R.string.settings_subtitle_language_chinese_label
        SubtitleLanguagePreference.Russian -> R.string.settings_subtitle_language_russian_label
        SubtitleLanguagePreference.Spanish -> R.string.settings_subtitle_language_spanish_label
    }

    @StringRes
    fun descriptionFor(language: SubtitleLanguagePreference): Int = when (language) {
        SubtitleLanguagePreference.Auto -> R.string.settings_subtitle_language_auto_description
        SubtitleLanguagePreference.Off -> R.string.settings_subtitle_language_off_description
        SubtitleLanguagePreference.Korean -> R.string.settings_subtitle_language_korean_description
        SubtitleLanguagePreference.English -> R.string.settings_subtitle_language_english_description
        SubtitleLanguagePreference.Japanese -> R.string.settings_subtitle_language_japanese_description
        SubtitleLanguagePreference.Chinese -> R.string.settings_subtitle_language_chinese_description
        SubtitleLanguagePreference.Russian -> R.string.settings_subtitle_language_russian_description
        SubtitleLanguagePreference.Spanish -> R.string.settings_subtitle_language_spanish_description
    }
}

data class SubtitleLanguageOption(
    val language: SubtitleLanguagePreference,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object SubtitleFontScaleSettingCopy {
    @StringRes val title = R.string.settings_subtitle_font_scale_title
    @StringRes val description = R.string.settings_subtitle_font_scale_description
    @StringRes val resetButton = R.string.settings_subtitle_font_scale_reset_button
}

object SubtitlePositionSettingCopy {
    @StringRes val title = R.string.settings_subtitle_position_title
    @StringRes val description = R.string.settings_subtitle_position_description

    val options: List<SubtitlePositionOption> = listOf(
        SubtitlePositionOption(SubtitlePosition.Bottom, labelFor(SubtitlePosition.Bottom), descriptionFor(SubtitlePosition.Bottom)),
        SubtitlePositionOption(SubtitlePosition.Middle, labelFor(SubtitlePosition.Middle), descriptionFor(SubtitlePosition.Middle)),
        SubtitlePositionOption(SubtitlePosition.Top, labelFor(SubtitlePosition.Top), descriptionFor(SubtitlePosition.Top)),
    )

    @StringRes
    fun labelFor(position: SubtitlePosition): Int = when (position) {
        SubtitlePosition.Bottom -> R.string.settings_subtitle_position_bottom_label
        SubtitlePosition.Middle -> R.string.settings_subtitle_position_middle_label
        SubtitlePosition.Top -> R.string.settings_subtitle_position_top_label
    }

    @StringRes
    fun descriptionFor(position: SubtitlePosition): Int = when (position) {
        SubtitlePosition.Bottom -> R.string.settings_subtitle_position_bottom_description
        SubtitlePosition.Middle -> R.string.settings_subtitle_position_middle_description
        SubtitlePosition.Top -> R.string.settings_subtitle_position_top_description
    }
}

data class SubtitlePositionOption(
    val position: SubtitlePosition,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object SubtitleTextAlignmentSettingCopy {
    @StringRes val title = R.string.settings_subtitle_text_alignment_title
    @StringRes val description = R.string.settings_subtitle_text_alignment_description

    val options: List<SubtitleTextAlignmentOption> = listOf(
        SubtitleTextAlignmentOption(SubtitleTextAlignment.Start, labelFor(SubtitleTextAlignment.Start), descriptionFor(SubtitleTextAlignment.Start)),
        SubtitleTextAlignmentOption(SubtitleTextAlignment.Center, labelFor(SubtitleTextAlignment.Center), descriptionFor(SubtitleTextAlignment.Center)),
        SubtitleTextAlignmentOption(SubtitleTextAlignment.End, labelFor(SubtitleTextAlignment.End), descriptionFor(SubtitleTextAlignment.End)),
    )

    @StringRes
    fun labelFor(alignment: SubtitleTextAlignment): Int = when (alignment) {
        SubtitleTextAlignment.Start -> R.string.settings_subtitle_text_alignment_start_label
        SubtitleTextAlignment.Center -> R.string.settings_subtitle_text_alignment_center_label
        SubtitleTextAlignment.End -> R.string.settings_subtitle_text_alignment_end_label
    }

    @StringRes
    fun descriptionFor(alignment: SubtitleTextAlignment): Int = when (alignment) {
        SubtitleTextAlignment.Start -> R.string.settings_subtitle_text_alignment_start_description
        SubtitleTextAlignment.Center -> R.string.settings_subtitle_text_alignment_center_description
        SubtitleTextAlignment.End -> R.string.settings_subtitle_text_alignment_end_description
    }
}

data class SubtitleTextAlignmentOption(
    val alignment: SubtitleTextAlignment,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object DefaultStreamPreferenceSettingCopy {
    @StringRes val title = R.string.settings_default_stream_preference_title
    @StringRes val description = R.string.settings_default_stream_preference_description

    val options: List<DefaultStreamPreferenceOption> = listOf(
        DefaultStreamPreferenceOption(StashStreamPreference.Auto, labelFor(StashStreamPreference.Auto), descriptionFor(StashStreamPreference.Auto)),
        DefaultStreamPreferenceOption(StashStreamPreference.DirectFirst, labelFor(StashStreamPreference.DirectFirst), descriptionFor(StashStreamPreference.DirectFirst)),
        DefaultStreamPreferenceOption(StashStreamPreference.HlsFirst, labelFor(StashStreamPreference.HlsFirst), descriptionFor(StashStreamPreference.HlsFirst)),
    )

    @StringRes
    fun labelFor(preference: StashStreamPreference): Int = when (preference) {
        StashStreamPreference.Auto -> R.string.settings_stream_preference_auto_label
        StashStreamPreference.DirectFirst -> R.string.settings_stream_preference_direct_label
        StashStreamPreference.HlsFirst -> R.string.settings_stream_preference_hls_label
    }

    @StringRes
    fun descriptionFor(preference: StashStreamPreference): Int = when (preference) {
        StashStreamPreference.Auto -> R.string.settings_stream_preference_auto_description
        StashStreamPreference.DirectFirst -> R.string.settings_stream_preference_direct_description
        StashStreamPreference.HlsFirst -> R.string.settings_stream_preference_hls_description
    }
}

data class DefaultStreamPreferenceOption(
    val preference: StashStreamPreference,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object ThemeModeSettingCopy {
    @StringRes val sectionTitle = R.string.settings_category_appearance_title
    @StringRes val title = R.string.settings_theme_mode_title
    @StringRes val description = R.string.settings_theme_mode_description

    val options: List<ThemeModeOption> = listOf(
        ThemeModeOption(StashThemeMode.SYSTEM, labelFor(StashThemeMode.SYSTEM), descriptionFor(StashThemeMode.SYSTEM)),
        ThemeModeOption(StashThemeMode.DARK, labelFor(StashThemeMode.DARK), descriptionFor(StashThemeMode.DARK)),
        ThemeModeOption(StashThemeMode.LIGHT, labelFor(StashThemeMode.LIGHT), descriptionFor(StashThemeMode.LIGHT)),
    )

    @StringRes
    fun labelFor(mode: StashThemeMode): Int = when (mode) {
        StashThemeMode.SYSTEM -> R.string.settings_theme_mode_system_label
        StashThemeMode.DARK -> R.string.settings_theme_mode_dark_label
        StashThemeMode.LIGHT -> R.string.settings_theme_mode_light_label
    }

    @StringRes
    fun descriptionFor(mode: StashThemeMode): Int = when (mode) {
        StashThemeMode.SYSTEM -> R.string.settings_theme_mode_system_description
        StashThemeMode.DARK -> R.string.settings_theme_mode_dark_description
        StashThemeMode.LIGHT -> R.string.settings_theme_mode_light_description
    }
}

data class ThemeModeOption(
    val mode: StashThemeMode,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object AccentColorSettingCopy {
    @StringRes val title = R.string.settings_accent_color_title
    @StringRes val description = R.string.settings_accent_color_description

    val options: List<AccentColorOption> = listOf(
        AccentColorOption(StashAccentColor.Purple, labelFor(StashAccentColor.Purple), descriptionFor(StashAccentColor.Purple)),
        AccentColorOption(StashAccentColor.Blue, labelFor(StashAccentColor.Blue), descriptionFor(StashAccentColor.Blue)),
        AccentColorOption(StashAccentColor.Cyan, labelFor(StashAccentColor.Cyan), descriptionFor(StashAccentColor.Cyan)),
        AccentColorOption(StashAccentColor.Amber, labelFor(StashAccentColor.Amber), descriptionFor(StashAccentColor.Amber)),
        AccentColorOption(StashAccentColor.Rose, labelFor(StashAccentColor.Rose), descriptionFor(StashAccentColor.Rose)),
    )

    @StringRes
    fun labelFor(accentColor: StashAccentColor): Int = when (accentColor) {
        StashAccentColor.Purple -> R.string.settings_accent_color_purple_label
        StashAccentColor.Blue -> R.string.settings_accent_color_blue_label
        StashAccentColor.Cyan -> R.string.settings_accent_color_cyan_label
        StashAccentColor.Amber -> R.string.settings_accent_color_amber_label
        StashAccentColor.Rose -> R.string.settings_accent_color_rose_label
    }

    @StringRes
    fun descriptionFor(accentColor: StashAccentColor): Int = when (accentColor) {
        StashAccentColor.Purple -> R.string.settings_accent_color_purple_description
        StashAccentColor.Blue -> R.string.settings_accent_color_blue_description
        StashAccentColor.Cyan -> R.string.settings_accent_color_cyan_description
        StashAccentColor.Amber -> R.string.settings_accent_color_amber_description
        StashAccentColor.Rose -> R.string.settings_accent_color_rose_description
    }
}

data class AccentColorOption(
    val accentColor: StashAccentColor,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object UiScaleSettingCopy {
    @StringRes val title = R.string.settings_ui_scale_title
    @StringRes val description = R.string.settings_ui_scale_description
    @StringRes val resetButton = R.string.settings_ui_scale_reset_button

    val options: List<UiScaleOption> = listOf(
        UiScaleOption(StashUiScale.Compact, labelFor(StashUiScale.Compact), descriptionFor(StashUiScale.Compact)),
        UiScaleOption(StashUiScale.Default, labelFor(StashUiScale.Default), descriptionFor(StashUiScale.Default)),
        UiScaleOption(StashUiScale.Comfortable, labelFor(StashUiScale.Comfortable), descriptionFor(StashUiScale.Comfortable)),
        UiScaleOption(StashUiScale.Large, labelFor(StashUiScale.Large), descriptionFor(StashUiScale.Large)),
    )

    val sliderValueRange: ClosedFloatingPointRange<Float> = 0f..(options.lastIndex.toFloat())
    val sliderSteps: Int = (options.size - 2).coerceAtLeast(0)

    @StringRes
    fun labelFor(uiScale: StashUiScale): Int = when (uiScale) {
        StashUiScale.Compact -> R.string.settings_ui_scale_compact_label
        StashUiScale.Default -> R.string.settings_ui_scale_default_label
        StashUiScale.Comfortable -> R.string.settings_ui_scale_comfortable_label
        StashUiScale.Large -> R.string.settings_ui_scale_large_label
    }

    @StringRes
    fun descriptionFor(uiScale: StashUiScale): Int = when (uiScale) {
        StashUiScale.Compact -> R.string.settings_ui_scale_compact_description
        StashUiScale.Default -> R.string.settings_ui_scale_default_description
        StashUiScale.Comfortable -> R.string.settings_ui_scale_comfortable_description
        StashUiScale.Large -> R.string.settings_ui_scale_large_description
    }

    fun sliderValueFor(uiScale: StashUiScale): Float =
        options.indexOfFirst { it.uiScale == uiScale }
            .takeIf { it >= 0 }
            ?.toFloat()
            ?: sliderValueFor(StashUiScale.default)

    fun optionForSliderValue(value: Float): UiScaleOption =
        options[value.roundToInt().coerceIn(0, options.lastIndex)]
}

data class UiScaleOption(
    val uiScale: StashUiScale,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object LanguageSettingCopy {
    @StringRes val sectionTitle = R.string.settings_category_interface_title
    @StringRes val title = R.string.settings_language_title
    @StringRes val description = R.string.settings_language_description

    val options: List<LanguageOption> = listOf(
        LanguageOption(StashAppLanguage.SYSTEM, labelFor(StashAppLanguage.SYSTEM), descriptionFor(StashAppLanguage.SYSTEM)),
        LanguageOption(StashAppLanguage.KOREAN, labelFor(StashAppLanguage.KOREAN), descriptionFor(StashAppLanguage.KOREAN)),
        LanguageOption(StashAppLanguage.ENGLISH, labelFor(StashAppLanguage.ENGLISH), descriptionFor(StashAppLanguage.ENGLISH)),
        LanguageOption(
            StashAppLanguage.CHINESE_SIMPLIFIED,
            labelFor(StashAppLanguage.CHINESE_SIMPLIFIED),
            descriptionFor(StashAppLanguage.CHINESE_SIMPLIFIED),
        ),
        LanguageOption(
            StashAppLanguage.CHINESE_TRADITIONAL,
            labelFor(StashAppLanguage.CHINESE_TRADITIONAL),
            descriptionFor(StashAppLanguage.CHINESE_TRADITIONAL),
        ),
    )

    @StringRes
    fun labelFor(language: StashAppLanguage): Int = when (language) {
        StashAppLanguage.SYSTEM -> R.string.settings_language_system_label
        StashAppLanguage.KOREAN -> R.string.settings_language_korean_label
        StashAppLanguage.ENGLISH -> R.string.settings_language_english_label
        StashAppLanguage.CHINESE_SIMPLIFIED -> R.string.settings_language_chinese_simplified_label
        StashAppLanguage.CHINESE_TRADITIONAL -> R.string.settings_language_chinese_traditional_label
    }

    @StringRes
    fun descriptionFor(language: StashAppLanguage): Int = when (language) {
        StashAppLanguage.SYSTEM -> R.string.settings_language_system_description
        StashAppLanguage.KOREAN -> R.string.settings_language_korean_description
        StashAppLanguage.ENGLISH -> R.string.settings_language_english_description
        StashAppLanguage.CHINESE_SIMPLIFIED -> R.string.settings_language_chinese_simplified_description
        StashAppLanguage.CHINESE_TRADITIONAL -> R.string.settings_language_chinese_traditional_description
    }
}

data class LanguageOption(
    val language: StashAppLanguage,
    @StringRes val label: Int,
    @StringRes val description: Int,
)

object HybridRecommendationSettingCopy {
    @StringRes val sectionTitle = R.string.settings_recommendation_section_title
    @StringRes val statusDescription = R.string.settings_recommendation_status_description
    @StringRes val fallbackDescription = R.string.settings_recommendation_fallback_description
    @StringRes val testButton = R.string.settings_recommendation_test_button
}

object ServerLibrarySettingsCopy {
    @StringRes val sectionTitle = R.string.settings_server_library_section_title
    @StringRes val createGalleriesTitle = R.string.settings_server_create_galleries_from_folders_title
    @StringRes val createGalleriesDescription = R.string.settings_server_create_galleries_from_folders_description
    @StringRes val scanButton = R.string.settings_server_metadata_scan_button
    @StringRes val scanConfirmTitle = R.string.settings_server_metadata_scan_confirm_title
    @StringRes val scanConfirm = R.string.settings_server_metadata_scan_confirm_button
    @StringRes val scanCancel = R.string.settings_server_metadata_scan_cancel_button
}
