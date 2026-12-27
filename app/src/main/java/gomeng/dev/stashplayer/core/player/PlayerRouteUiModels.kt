package gomeng.dev.stashplayer.core.player

import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashStream

const val PLAYER_RESUME_PROMPT_MIN_POSITION_MS = 10_000L

enum class PlayerResumePromptPlacement {
    BottomStart,
}

data class ResumePlaybackPromptState(
    val resumePositionMs: Long,
    val placement: PlayerResumePromptPlacement,
    val restartLabel: String,
    val showResumeButton: Boolean,
    val defaultActionResumesPlayback: Boolean,
)

data class PlayerPictureInPictureAspectRatio(
    val width: Int,
    val height: Int,
)

fun resolvePlayerResumeStartPositionMs(
    startPositionMs: Long,
    durationSeconds: Double?,
    savedQueuePositionMs: Long? = null,
    resumeEnabled: Boolean = true,
): Long {
    if (!resumeEnabled) return 0L
    if (savedQueuePositionMs != null) {
        return savedQueuePositionMs.takeUnless { position ->
            durationSeconds?.let { it > 0.0 && position / 1000.0 >= it } == true
        }?.coerceAtLeast(0L) ?: 0L
    }
    val durationMs = ((durationSeconds ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
    return if (isPlayerWatchedAtPosition(positionMs = startPositionMs, durationMs = durationMs)) {
        0L
    } else {
        startPositionMs.coerceAtLeast(0L)
    }
}

fun resolvePlayerOpeningPositionMs(
    resumePositionMs: Long,
    introSkipSeconds: Int,
    durationSeconds: Double?,
): Long {
    if (resumePositionMs > 0L) return resumePositionMs
    return if (introSkipSeconds > 0 && durationSeconds != null && durationSeconds.isFinite() &&
        introSkipSeconds < durationSeconds
    ) {
        introSkipSeconds * 1000L
    } else {
        0L
    }
}

fun shouldPromptForPlayerResumePosition(
    startPositionMs: Long,
    durationSeconds: Double? = null,
    minimized: Boolean = false,
    pictureInPicture: Boolean = false,
): Boolean =
    !minimized && !pictureInPicture &&
        startPositionMs >= PLAYER_RESUME_PROMPT_MIN_POSITION_MS &&
        resolvePlayerResumeStartPositionMs(startPositionMs, durationSeconds) > 0L

fun buildResumePlaybackPromptState(
    resumePositionMs: Long,
    restartLabel: String = "처음부터 재생",
): ResumePlaybackPromptState = ResumePlaybackPromptState(
    resumePositionMs = resumePositionMs,
    placement = PlayerResumePromptPlacement.BottomStart,
    restartLabel = restartLabel,
    showResumeButton = false,
    defaultActionResumesPlayback = true,
)

fun resolvePlayerPictureInPictureAspectRatio(
    width: Int?,
    height: Int?,
): PlayerPictureInPictureAspectRatio {
    if (width == null || height == null || width <= 0 || height <= 0) return PlayerPictureInPictureAspectRatio(16, 9)
    // Android limits the ratio, not the two dimensions independently.
    return when {
        width * 100L > height * 239L -> PlayerPictureInPictureAspectRatio(239, 100)
        height * 100L > width * 239L -> PlayerPictureInPictureAspectRatio(100, 239)
        else -> PlayerPictureInPictureAspectRatio(width, height)
    }
}

fun buildPlayerOverlayTitle(
    streamTitle: String,
    sourceLabel: String,
    isFoldLikeLayout: Boolean,
): String = buildList {
    add(streamTitle)
    add(sourceLabel)
    if (isFoldLikeLayout) add("Fold layout")
}.joinToString(" · ")

fun StashStream.toPlayerSceneCardModel(
    currentPositionMs: Long,
    durationMs: Long,
    isInWatchLater: Boolean,
): SceneCardModel = buildPlayerSceneCardModel(
    sceneId = sceneId,
    title = title,
    durationSeconds = durationSeconds,
    currentPositionMs = currentPositionMs,
    durationMs = durationMs,
    isInWatchLater = isInWatchLater,
    thumbnailUrl = thumbnailUrl,
    spriteImageUrl = spriteImageUrl,
    playCount = playCount,
)

fun buildPlayerSceneCardModel(
    sceneId: String,
    title: String,
    durationSeconds: Double?,
    currentPositionMs: Long,
    durationMs: Long,
    isInWatchLater: Boolean,
    thumbnailUrl: String?,
    spriteImageUrl: String?,
    playCount: Int?,
): SceneCardModel {
    val effectiveDurationMs = durationMs.takeIf { it > 0L }
        ?: ((durationSeconds ?: 0.0) * 1000.0).toLong().coerceAtLeast(0L)
    val progress = if (effectiveDurationMs > 0L) {
        (currentPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    return SceneCardModel(
        id = sceneId,
        title = title,
        durationText = formatPlayerPosition(effectiveDurationMs),
        studio = "Stash",
        progress = progress,
        isInWatchLater = isInWatchLater,
        thumbnailUrl = thumbnailUrl ?: spriteImageUrl,
        playCount = playCount,
    )
}
