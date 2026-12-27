package gomeng.dev.stashplayer.core.player

import android.content.Context
import android.graphics.Rect
import android.net.Uri
import android.os.Handler
import android.os.SystemClock
import android.view.View
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.ui.PlayerView
import gomeng.dev.stashplayer.core.network.StashCaptionTrack
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.withStashOriginGuard
import java.io.File
import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

private val mediaHttpClient by lazy { OkHttpClient() }

@OptIn(UnstableApi::class)
class StashPlayerController(
    context: Context,
    profile: StashServerProfile?,
    bufferSharingPlayerCount: Int = 1,
) {
    private val preloadPolicy = stashPlayerPreloadPolicy(playerCount = bufferSharingPlayerCount)
    private val appContext = context.applicationContext
    private val deviceOnly = profile == null
    private val mediaSourceFactory: MediaSource.Factory = if (profile == null) {
        // Local previews are strictly progressive. No manifests, server authentication or disk cache.
        ProgressiveMediaSource.Factory(DataSource.Factory { ContentDataSource(appContext) }, PlayerExtractorsFactory())
    } else {
        val cacheScope = profile.localStorageScope()
        val origin = profile.normalizedBaseUrl().toHttpUrl()
        val client = mediaHttpClient.withStashOriginGuard(origin, profile.authHeadersFor(origin.toString()))
        val dataSource = CacheDataSource.Factory()
            .setCache(StashPlayerMediaCache.get(appContext, preloadPolicy))
            .setUpstreamDataSourceFactory(OkHttpDataSource.Factory(client))
            .setCacheKeyFactory { spec -> "$cacheScope:" + sanitizedStashMediaCacheKey(spec.uri.toString()) }
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        DefaultMediaSourceFactory(dataSource, PlayerExtractorsFactory())
            .setSubtitleParserFactory(StashSubtitleParserFactory())
    }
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

    private val decoderRecovery = VideoDecoderRecovery()
    private var recovering: PlaybackException? = null
    private val renderers = DefaultRenderersFactory(appContext)
        .setEnableDecoderFallback(true)
        .setMediaCodecSelector(decoderRecovery.selector())

    val player: ExoPlayer = ExoPlayer.Builder(appContext, renderers)
        .setLoadControl(loadControl)
        .setAudioAttributes(AudioAttributes.DEFAULT, true)
        .setHandleAudioBecomingNoisy(true)
        .setMediaSourceFactory(mediaSourceFactory)
        .build()

    var lastError: PlaybackException? = null
        private set

    private val handler = Handler(player.applicationLooper)
    private var attached: WeakReference<PlayerView>? = null
    private var generation = 0L
    private var released = false
    private val eventWindow = Timeline.Window()
    private val transport = lazy(LazyThreadSafetyMode.NONE) { SessionTransportPlayer(this) }
    internal val systemPlayer by transport
    private var pendingResume: SeekResumeGate? = null
        set(value) {
            val changed = (field == null) != (value == null)
            field = value
            if (!released && changed && transport.isInitialized()) systemPlayer.seekIntentChanged()
        }
    internal val sourceIntent = PlaybackSourceIntent()
    private var waitingForFrameSinceMs: Long? = null
    val seekPlaybackConfirmed: Boolean
        get() = player.playbackState == Player.STATE_READY &&
            (waitingForFrameSinceMs == null || !player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO))

    private val frameTimeout = Runnable { resumeIfReady(timedOut = true) }

    val playbackRequested: Boolean
        get() = hasPlaybackIntent(player.isPlaying, player.playWhenReady, pendingResume != null)

    // A seek temporarily pauses ExoPlayer. An error during that seek must retain
    // the requested play state, while a paused seek must never start the next source.
    internal val resumeWithReplacementSource: Boolean
        get() = sourceIntent.replacement(playbackRequested)

    internal fun isRecovering(error: PlaybackException): Boolean = recovering === error

    // A newly attached TextureView can still have no Surface. Starting a visible video then
    // makes Media3 switch from a placeholder after decoding has already begun.
    private val surfaceReady = MutableStateFlow(false)

    internal suspend fun awaitVideoSurface() {
        surfaceReady.first { it }
    }

    private val listener = object : Player.Listener {
        override fun onSurfaceSizeChanged(width: Int, height: Int) {
            surfaceReady.value = width > 0 && height > 0
        }

        override fun onPlayerError(error: PlaybackException) {
            if (!released && decoderRecovery.retry(error)) {
                val source = generation
                recovering = error
                // Media3 dispatches this just before STATE_IDLE. Retry once after the transition,
                // preserving the media item, position and current user or lifecycle pause intent.
                handler.post {
                    if (released || source != generation || recovering !== error) return@post
                    recovering = null
                    if (pendingResume != null) {
                        val now = SystemClock.elapsedRealtime()
                        pendingResume = SeekResumeGate(now)
                        waitingForFrameSinceMs = now
                    }
                    player.prepare()
                }
                return
            }
            recovering = null
            sourceIntent.failed(player.isPlaying, player.playWhenReady, pendingResume != null)
            cancelResume()
            lastError = error
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> resumeIfReady()
                Player.STATE_BUFFERING -> handler.removeCallbacks(frameTimeout)
                Player.STATE_ENDED -> cancelResume()
                Player.STATE_IDLE -> if (recovering == null) cancelResume()
            }
        }
    }

    private val videoListener = object : AnalyticsListener {
        override fun onRenderedFirstFrame(eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) {
            if (released || eventTime.windowIndex !in 0 until eventTime.timeline.windowCount) return
            val eventItem = eventTime.timeline.getWindow(eventTime.windowIndex, eventWindow).mediaItem
            if (eventItem.mediaId != generation.toString()) return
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

    /** Compose can release the outgoing PlayerView after the replacement has already attached. */
    internal fun attach(view: PlayerView) {
        if (released || (attached?.get() === view && view.player === player)) return
        attached?.get()?.player = null
        view.player = player
        attached = WeakReference(view)
    }

    internal fun detach(view: PlayerView) {
        if (attached?.get() === view) attached = null
        if (view.player === player) view.player = null
    }

    /** Media3 rounds the fitted texture and accepts small aspect mismatches without resizing. */
    internal fun fittedAspectRatio(viewportWidth: Int, viewportHeight: Int): Float? {
        val host = attached?.get()?.takeIf { it.width == viewportWidth && it.height == viewportHeight } ?: return null
        val surface = host.videoSurfaceView?.takeIf { it.width > 0 && it.height > 0 } ?: return null
        return surface.width.toFloat() / surface.height
    }

    /** The actual surface excludes letterboxing and clips a transformed texture to its viewport. */
    internal fun visibleVideoBounds(): Rect? {
        val host = attached?.get()?.takeIf { it.isAttachedToWindow && it.isShown } ?: return null
        val view = host.videoSurfaceView ?: host
        val viewport = Rect().takeIf { host.getGlobalVisibleRect(it) } ?: return null
        return Rect().takeIf { view.getGlobalVisibleRect(it) && it.intersect(viewport) }
    }

    fun prepare(
        uri: Uri,
        title: String,
        startPositionMs: Long = C.TIME_UNSET,
        playWhenReady: Boolean = true,
        captionTracks: List<StashCaptionTrack> = emptyList(),
    ) {
        if (released) return
        if (deviceOnly) require(uri.scheme == android.content.ContentResolver.SCHEME_CONTENT && captionTracks.isEmpty())
        recovering = null
        decoderRecovery.reset()
        lastError = null
        waitingForFrameSinceMs = null
        cancelResume()
        val item = MediaItem.Builder()
            .setMediaId((++generation).toString())
            .setUri(uri)
            .setSubtitleConfigurations(
                captionTracks.mapIndexedNotNull { index, track -> track.toSubtitleConfigurationOrNull(index) },
            )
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
        if (playbackRequested) pause() else resumePlaybackIfDesired(true)
    }

    fun pause() = pause(preserveReload = false)

    internal fun pause(preserveReload: Boolean) {
        sourceIntent.pause(preserveReload)
        cancelResume()
        player.pause()
    }

    fun seekBy(deltaMs: Long) {
        seekTo(player.currentPosition + deltaMs)
    }

    fun seekTo(positionMs: Long, resumePlayback: Boolean = playbackRequested) {
        val target = coerceSeekRequestPosition(positionMs, player.duration)
        // Media3 can coalesce an identical seek while its READY and first-frame callbacks
        // are still queued. Keep that frame's timestamp eligible for the original request.
        if (target == player.currentPosition &&
            (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
        ) {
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
        if (!resumePlayback || released || pendingResume != null) return
        val waitingSince = waitingForFrameSinceMs
        if (waitingSince == null) {
            player.play()
        } else {
            // A paused seek can be resumed manually or by a lifecycle transition
            // before the new frame has arrived. It needs the same output barrier.
            pendingResume = SeekResumeGate(waitingSince)
            resumeIfReady()
        }
    }

    private fun resumeIfReady(timedOut: Boolean = false) {
        val pending = pendingResume ?: return
        val ready = player.playbackState == Player.STATE_READY
        val video = player.currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)
        val visible = attached?.get()?.let { it.isShown && it.windowVisibility == View.VISIBLE } == true
        if (pending.canResume(ready, video, timedOut, visible)) {
            cancelResume()
            player.play()
        } else if (ready && !handler.hasCallbacks(frameTimeout)) {
            // Recheck only while the frame is outstanding. A background session may
            // detach its surface after the initial grace period has elapsed.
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
        if (released) return
        player.playbackParameters = PlaybackParameters(coercePlayerPlaybackSpeed(speed))
    }

    private fun StashCaptionTrack.toSubtitleConfigurationOrNull(index: Int): MediaItem.SubtitleConfiguration? {
        val mimeType = stashCaptionMimeType(captionType) ?: return null
        val language = languageCode.trim().takeIf { it.isNotBlank() }
        return MediaItem.SubtitleConfiguration.Builder(url.toUri())
            .setId(STASH_CAPTION_ID_PREFIX + index)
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
        if (released) return
        released = true
        recovering = null
        attached?.get()?.let(::detach)
        cancelResume()
        player.removeAnalyticsListener(videoListener)
        player.removeListener(listener)
        // Media3 can reschedule its end-of-stream watchdog while draining the last
        // listener event. Clear play intent first so release cannot retain the player.
        player.pause()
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
