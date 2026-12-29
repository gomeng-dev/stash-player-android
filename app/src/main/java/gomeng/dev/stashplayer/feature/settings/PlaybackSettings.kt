package gomeng.dev.stashplayer.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.stashSettings
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class PlaybackPanel { Subtitles, Shorts }

/** Also hosted by the player, which supplies its own scroll container. */
@Composable
internal fun PlaybackSettingsContent(
    onOpenSubtitles: (() -> Unit)? = null,
    onCloseSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val repository = context.stashSettings
    val write = rememberPreferenceWriter()
    val target = LocalSettingTarget.current
    var panel by rememberSaveable(target) {
        mutableStateOf(if (isSubtitleSetting(target)) PlaybackPanel.Subtitles else null)
    }
    val resume by repository.resumePlaybackEnabled.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_RESUME_PLAYBACK_ENABLED,
    )
    val language by repository.subtitleLanguage.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_SUBTITLE_LANGUAGE,
    )
    val duration by repository.shortsMaxDurationSeconds.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_SHORTS_MAX_DURATION_SECONDS,
    )
    val debug by repository.playerDebugOverlayEnabled.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_PLAYER_DEBUG_OVERLAY_ENABLED,
    )

    PhoneSettingCard {
        PhoneSettingSwitch(R.string.settings_resume_playback_title, resume, icon = StashIcons.History) {
            write { repository.setResumePlaybackEnabled(it) }
        }
        PhoneSettingDivider()
        PhoneSettingAction(
            title = R.string.settings_search_subtitles,
            value = stringResource(
                if (language == SubtitleLanguagePreference.Auto) {
                    R.string.settings_stream_preference_auto_label
                } else SubtitleLanguageSettingCopy.labelFor(language),
            ),
            icon = StashIcons.Captions,
        ) {
            if (onOpenSubtitles != null) onOpenSubtitles()
            else panel = PlaybackPanel.Subtitles
        }
    }
    PlaybackChoices(repository)
    PlaybackControls(repository)
    PhoneSettingHeader(R.string.settings_category_shorts_title)
    PhoneSettingCard {
        PhoneSettingAction(
            title = R.string.shorts_settings,
            value = stringResource(R.string.phone_playback_shorts_limit, duration),
            icon = StashIcons.Clapperboard,
        ) { panel = PlaybackPanel.Shorts }
    }
    PhoneSettingHeader(R.string.settings_search_advanced, Modifier.settingTarget(R.string.settings_search_advanced))
    PhoneSettingCard {
        PhoneSettingSwitch(
            title = R.string.phone_playback_stream,
            checked = debug,
            modifier = Modifier.settingTarget(PlayerDebugOverlaySettingCopy.title),
            icon = StashIcons.Info,
        ) { write { repository.setPlayerDebugOverlayEnabled(it) } }
    }
    DeleteConfirmationSetting(repository)

    panel?.let { current ->
        val title = if (current == PlaybackPanel.Subtitles) R.string.settings_search_subtitles else R.string.shorts_settings
        PhoneSettingsSheet(
            title,
            onBack = { panel = null },
            onClose = {
                panel = null
                onCloseSettings?.invoke()
            },
        ) {
            when (current) {
                PlaybackPanel.Subtitles -> SubtitleSettingsContent()
                PlaybackPanel.Shorts -> ShortsSettingsContent()
            }
        }
    }
}

@Composable
private fun PlaybackChoices(repository: StashSettingsRepository) {
    val stream by repository.defaultStreamPreference.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_STREAM_PREFERENCE,
    )
    val end by repository.playbackEndAction.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_PLAYBACK_END_ACTION,
    )
    val speed by repository.fastPlaybackHoldSpeed.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_FAST_PLAYBACK_HOLD_SPEED,
    )
    val write = rememberPreferenceWriter()
    val streams = DefaultStreamPreferenceSettingCopy.options
    val actions = PlaybackEndActionSettingCopy.options
    val speeds = FastPlaybackHoldSpeedSettingCopy.options
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PhoneSettingChoice(
            standalone = true,
            title = DefaultStreamPreferenceSettingCopy.title,
            labels = streams.map { it.label },
            selected = DefaultStreamPreferenceSettingCopy.labelFor(stream),
        ) { label ->
            write { repository.setDefaultStreamPreference(streams.first { it.label == label }.preference) }
        }
        PhoneSettingChoice(
            standalone = true,
            title = PlaybackEndActionSettingCopy.title,
            labels = actions.map { it.label },
            selected = PlaybackEndActionSettingCopy.labelFor(end),
        ) { label ->
            write { repository.setPlaybackEndAction(actions.first { it.label == label }.action) }
        }
        PhoneSettingChoice(
            standalone = true,
            title = FastPlaybackHoldSpeedSettingCopy.title,
            labels = speeds.map { it.label },
            selected = FastPlaybackHoldSpeedSettingCopy.labelFor(speed),
        ) { label ->
            write { repository.setFastPlaybackHoldSpeed(speeds.first { it.label == label }.speedPreference) }
        }
    }
}

@Composable
private fun PlaybackControls(repository: StashSettingsRepository) {
    val layout by repository.playerSideGestureLayout.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_PLAYER_SIDE_GESTURE_LAYOUT,
    )
    val pip by repository.pictureInPictureEnabled.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_PICTURE_IN_PICTURE_ENABLED,
    )
    val write = rememberPreferenceWriter()
    PhoneSettingHeader(R.string.phone_playback_controls)
    PhoneSettingCard {
        PhoneSettingSwitch(
            title = R.string.phone_playback_reverse,
            checked = layout == PlayerSideGestureLayout.Reversed,
            modifier = Modifier.settingTarget(PlayerSideGestureLayoutSettingCopy.title),
            description = PlayerSideGestureLayoutSettingCopy.labelFor(layout),
            icon = StashIcons.MoveHorizontal,
        ) { reversed ->
            write {
                repository.setPlayerSideGestureLayout(
                    if (reversed) PlayerSideGestureLayout.Reversed else PlayerSideGestureLayout.Default,
                )
            }
        }
        PhoneSettingDivider()
        BackgroundPlaybackSwitch(repository)
        PhoneSettingDivider()
        PhoneSettingSwitch(PictureInPictureSettingCopy.title, pip, icon = StashIcons.PictureInPicture2) {
            write { repository.setPictureInPictureEnabled(it) }
        }
    }
}

@Composable
internal fun BackgroundPlaybackSwitch(
    repository: StashSettingsRepository,
    @StringRes title: Int = BackgroundPlaybackSettingCopy.title,
) {
    val enabled by repository.backgroundPlaybackEnabled.collectAsStateWithLifecycle(
        StashSettingsRepository.DEFAULT_BACKGROUND_PLAYBACK_ENABLED,
    )
    val write = rememberPreferenceWriter()
    PhoneSettingSwitch(title, enabled, icon = StashIcons.Headphones) {
        write { repository.setBackgroundPlaybackEnabled(it) }
    }
}

@Composable
internal fun PhoneSettingsSheet(
    @StringRes title: Int,
    onBack: () -> Unit,
    onClose: () -> Unit = onBack,
    content: @Composable ColumnScope.() -> Unit,
) {
    val maxHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * .91f
    ModalBottomSheet(
        onDismissRequest = onBack,
        modifier = Modifier.fillMaxWidth().heightIn(max = maxHeight),
        containerColor = MiuixTheme.colorScheme.background,
    ) {
        SettingsSheetHeader(title, onClose, onBack)
        val scroll = rememberScrollState()
        val viewport = remember(scroll) { SettingsViewport(scroll) }
        CompositionLocalProvider(LocalSettingsViewport provides viewport, LocalMediaSettingsSheet provides true) {
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .onGloballyPositioned { viewport.coordinates = it }
                    .verticalScroll(scroll).padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
internal fun SettingsSheetHeader(
    @StringRes title: Int,
    onClose: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = Modifier.size(36.dp).background(MiuixTheme.colorScheme.surfaceContainerHighest, CircleShape).padding(8.dp)
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(StashIcons.ChevronLeft, stringResource(R.string.settings_back_button), icon)
            }
        } else Spacer(Modifier.size(48.dp))
        Text(
            stringResource(title), Modifier.weight(1f).semantics { heading() },
            fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
            Icon(StashIcons.X, stringResource(R.string.renewal_close), icon)
        }
    }
}
