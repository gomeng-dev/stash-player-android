package gomeng.dev.stashplayer.core.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import gomeng.dev.stashplayer.core.network.StashCaptionTrack
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.withStashOriginGuard
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import java.io.File

private val mediaHttpClient by lazy { OkHttpClient() }

@OptIn(UnstableApi::class)
class StashPlayerController(
    context: Context,
    profile: StashServerProfile,
) {
    private val preloadPolicy = stashPlayerPreloadPolicy()
    private val appContext = context.applicationContext
    private val cacheScope = profile.localStorageScope()
    private val origin = profile.normalizedBaseUrl().toHttpUrl()
    private val client = mediaHttpClient.withStashOriginGuard(origin, profile.authHeadersFor(origin.toString()))
    private val dataSource = CacheDataSource.Factory()
        .setCache(StashPlayerMediaCache.get(appContext, preloadPolicy))
        .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(client))
        .setCacheKeyFactory { spec -> "$cacheScope:" + sanitizedStashMediaCacheKey(spec.uri.toString()) }
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    private val loadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            preloadPolicy.minBufferMs,
            preloadPolicy.maxBufferMs,
            preloadPolicy.bufferForPlaybackMs,
            preloadPolicy.bufferForPlaybackAfterRebufferMs,
        )
        .setTargetBufferBytes(preloadPolicy.targetBufferBytes)
        .setPrioritizeTimeOverSizeThresholds(preloadPolicy.prioritizeTimeOverSizeThresholds)
        .build()

    val player: ExoPlayer = ExoPlayer.Builder(appContext)
        .setLoadControl(loadControl)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource, PlayerExtractorsFactory()))
        .build()

    var lastError: PlaybackException? = null
        private set

    private val handler = Handler(player.applicationLooper)
    private var pendingResume: SeekResumeGate? = null
    private var waitingForFrameSinceMs: Long? = null
    val seekPlaybackConfirmed: Boolean
        get() = player.playbackState == Player.STATE_READY &&
            (waitingForFrameSinceMs == null || !player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO))

    private val frameTimeout = Runnable { resumeIfReady(timedOut = true) }

    val playbackRequested: Boolean
        get() = hasPlaybackIntent(player.isPlaying, player.playWhenReady, pendingResume != null)

    private val listener = object : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            cancelResume()
            lastError = error
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> resumeIfReady()
                Player.STATE_BUFFERING -> handler.removeCallbacks(frameTimeout)
                Player.STATE_ENDED, Player.STATE_IDLE -> cancelResume()
            }
        }
    }

    private val videoListener = object : AnalyticsListener {
        override fun onRenderedFirstFrame(eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) {
            if (renderTimeMs >= (waitingForFrameSinceMs ?: Long.MAX_VALUE)) waitingForFrameSinceMs = null
            val pending = pendingResume ?: return
            pending.onFrame(renderTimeMs)
            resumeIfReady()
        }
    }

    init {
        player.setSeekParameters(SeekParameters.EXACT)
        player.addListener(listener)
        player.addAnalyticsListener(videoListener)
    }

    fun prepare(
        uri: Uri,
        title: String,
        startPositionMs: Long = C.TIME_UNSET,
        playWhenReady: Boolean = true,
        captionTracks: List<StashCaptionTrack> = emptyList(),
    ) {
        lastError = null
        waitingForFrameSinceMs = null
        cancelResume()
        val item = MediaItem.Builder()
            .setUri(uri)
            .setSubtitleConfigurations(captionTracks.mapNotNull { it.toSubtitleConfigurationOrNull() })
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(title)
                    .build(),
            )
            .build()
        player.setMediaItem(item)
        player.setSeekParameters(SeekParameters.EXACT)
        if (startPositionMs != C.TIME_UNSET && startPositionMs > 0L) {
            player.seekTo(startPositionMs)
        }
        player.prepare()
        player.playWhenReady = playWhenReady
    }

    fun playPause() {
        if (playbackRequested) pause() else player.play()
    }

    fun pause() {
        cancelResume()
        player.pause()
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun seekTo(positionMs: Long, resumePlayback: Boolean = playbackRequested) {
        val target = coerceSeekRequestPosition(positionMs, player.duration)
        if (target == player.currentPosition && player.playbackState == Player.STATE_READY) {
            if (resumePlayback) resumePlaybackIfDesired(true) else pause()
            return
        }
        pause()
        val requestedAt = SystemClock.elapsedRealtime()
        waitingForFrameSinceMs = requestedAt
        if (resumePlayback) pendingResume = SeekResumeGate(requestedAt)
        player.seekTo(target)
        resumeIfReady()
    }

    fun resumePlaybackIfDesired(resumePlayback: Boolean) {
        if (resumePlayback && pendingResume == null) player.play()
    }

    private fun resumeIfReady(timedOut: Boolean = false) {
        val pending = pendingResume ?: return
        val ready = player.playbackState == Player.STATE_READY
        if (pending.canResume(ready, player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO), timedOut)) {
            cancelResume()
            player.play()
        } else if (ready && !handler.hasCallbacks(frameTimeout)) {
            // A detached surface or coalesced seek may not produce a first-frame callback.
            handler.postDelayed(frameTimeout, 750L)
        }
    }

    private fun cancelResume() {
        pendingResume = null
        handler.removeCallbacks(frameTimeout)
    }

    fun clearLastError() {
        lastError = null
    }

    fun setPlaybackSpeed(speed: Float) {
        player.playbackParameters = PlaybackParameters(coercePlayerPlaybackSpeed(speed))
    }

    private fun StashCaptionTrack.toSubtitleConfigurationOrNull(): MediaItem.SubtitleConfiguration? {
        val mimeType = stashCaptionMimeType(captionType) ?: return null
        val language = languageCode.trim().takeIf { it.isNotBlank() }
        return MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
            .setMimeType(mimeType)
            .setLanguage(language)
            .build()
    }

    fun applySubtitleLanguagePreference(
        preference: SubtitleLanguagePreference,
        languageCode: String?,
    ) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, shouldDisableSubtitleTrack(preference))
            .setPreferredTextLanguage(languageCode)
            .build()
    }

    fun release() {
        cancelResume()
        player.removeAnalyticsListener(videoListener)
        player.removeListener(listener)
        player.release()
    }
}

fun coercePlayerPlaybackSpeed(speed: Float): Float = speed.coerceIn(0.25f, 4f)

fun stashCaptionMimeType(captionType: String?): String? = when (captionType?.trim()?.lowercase()) {
    "vtt" -> MimeTypes.TEXT_VTT
    "srt" -> MimeTypes.APPLICATION_SUBRIP
    else -> null
}

@OptIn(UnstableApi::class)
private object StashPlayerMediaCache {
    private var sharedCache: SimpleCache? = null

    fun get(context: Context, policy: StashPlayerPreloadPolicy): SimpleCache = synchronized(this) {
        sharedCache ?: SimpleCache(
            File(context.cacheDir, policy.cacheDirectoryName),
            LeastRecentlyUsedCacheEvictor(policy.cacheSizeBytes),
            StandaloneDatabaseProvider(context),
        ).also { sharedCache = it }
    }
}
