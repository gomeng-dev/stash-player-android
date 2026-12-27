package gomeng.dev.stashplayer.feature.player

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.core.network.StashSettingsRepository
import gomeng.dev.stashplayer.core.network.StashStreamPreference
import gomeng.dev.stashplayer.core.player.FastPlaybackHoldSpeedPreference
import gomeng.dev.stashplayer.core.player.PlaybackEndAction
import gomeng.dev.stashplayer.core.player.PlaybackOrientationMode
import gomeng.dev.stashplayer.core.player.PlayerSideGestureLayout
import gomeng.dev.stashplayer.core.player.SubtitleLanguagePreference
import gomeng.dev.stashplayer.core.player.SubtitlePosition
import gomeng.dev.stashplayer.core.player.SubtitleTextAlignment

/** Do not prepare with a temporary stream preference or toggle the active service on reattachment. */
internal data class PlaybackPreferences(
    val playerDebugOverlayEnabled: Boolean,
    val defaultStreamPreference: StashStreamPreference,
    val playbackEndAction: PlaybackEndAction,
    val fastPlaybackHoldSpeed: FastPlaybackHoldSpeedPreference,
    val backgroundPlaybackEnabled: Boolean,
    val resumeEnabled: Boolean,
    val introSkipSeconds: Int,
    val pictureInPictureEnabled: Boolean,
    val playbackOrientationMode: PlaybackOrientationMode,
    val playerSideGestureLayout: PlayerSideGestureLayout,
    val subtitleLanguage: SubtitleLanguagePreference,
    val subtitleFontScale: Float,
    val subtitlePosition: SubtitlePosition,
    val subtitleTextAlignment: SubtitleTextAlignment,
)

@Composable
internal fun StashSettingsRepository.playbackPreferences(): PlaybackPreferences? {
    val playerDebugOverlayEnabled = this.playerDebugOverlayEnabled.collectAsStateWithLifecycle(initialValue = null)
    val defaultStreamPreference = this.defaultStreamPreference.collectAsStateWithLifecycle(initialValue = null)
    val playbackEndAction = this.playbackEndAction.collectAsStateWithLifecycle(initialValue = null)
    val fastPlaybackHoldSpeed = this.fastPlaybackHoldSpeed.collectAsStateWithLifecycle(initialValue = null)
    val backgroundPlaybackEnabled = this.backgroundPlaybackEnabled.collectAsStateWithLifecycle(initialValue = null)
    val resumeEnabled = this.resumePlaybackEnabled.collectAsStateWithLifecycle(initialValue = null)
    val introSkipSeconds = this.introSkipSeconds.collectAsStateWithLifecycle(initialValue = null)
    val pictureInPictureEnabled = this.pictureInPictureEnabled.collectAsStateWithLifecycle(initialValue = null)
    val playbackOrientationMode = this.playbackOrientationMode.collectAsStateWithLifecycle(initialValue = null)
    val playerSideGestureLayout = this.playerSideGestureLayout.collectAsStateWithLifecycle(initialValue = null)
    val subtitleLanguage = this.subtitleLanguage.collectAsStateWithLifecycle(initialValue = null)
    val subtitleFontScale = this.subtitleFontScale.collectAsStateWithLifecycle(initialValue = null)
    val subtitlePosition = this.subtitlePosition.collectAsStateWithLifecycle(initialValue = null)
    val subtitleTextAlignment = this.subtitleTextAlignment.collectAsStateWithLifecycle(initialValue = null)
    return PlaybackPreferences(
        playerDebugOverlayEnabled = playerDebugOverlayEnabled.value ?: return null,
        defaultStreamPreference = defaultStreamPreference.value ?: return null,
        playbackEndAction = playbackEndAction.value ?: return null,
        fastPlaybackHoldSpeed = fastPlaybackHoldSpeed.value ?: return null,
        backgroundPlaybackEnabled = backgroundPlaybackEnabled.value ?: return null,
        resumeEnabled = resumeEnabled.value ?: return null,
        introSkipSeconds = introSkipSeconds.value ?: return null,
        pictureInPictureEnabled = pictureInPictureEnabled.value ?: return null,
        playbackOrientationMode = playbackOrientationMode.value ?: return null,
        playerSideGestureLayout = playerSideGestureLayout.value ?: return null,
        subtitleLanguage = subtitleLanguage.value ?: return null,
        subtitleFontScale = subtitleFontScale.value ?: return null,
        subtitlePosition = subtitlePosition.value ?: return null,
        subtitleTextAlignment = subtitleTextAlignment.value ?: return null,
    )
}
