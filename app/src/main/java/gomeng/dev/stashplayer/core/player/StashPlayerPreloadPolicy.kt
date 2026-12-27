package gomeng.dev.stashplayer.core.player

import java.net.URI

private const val MIB_BYTES = 1024L * 1024L
private const val MAX_FORWARD_BYTES = 192L * MIB_BYTES

/**
 * A suspended watch page and the active Shorts window can coexist. The window shares
 * one buffer budget between the current clip and the clips being prepared.
 */
data class StashPlayerPreloadPolicy(
    val minBufferMs: Int,
    val maxBufferMs: Int,
    val bufferForPlaybackMs: Int,
    val bufferForPlaybackAfterRebufferMs: Int,
    val targetBufferBytes: Int,
    val cacheSizeBytes: Long,
    val cacheDirectoryName: String,
    val prioritizeTimeOverSizeThresholds: Boolean,
)

fun stashPlayerPreloadPolicy(
    maxHeapBytes: Long = Runtime.getRuntime().maxMemory(),
    playerCount: Int = 1,
): StashPlayerPreloadPolicy {
    require(playerCount > 0)
    // Leave room for UI, thumbnails, loaders and samples already in flight. On a
    // 48 MiB heap the watch page gets 6 MiB and three Shorts get 2 MiB each.
    val reserve = minOf(32L * MIB_BYTES, maxHeapBytes / 2)
    val budget = ((maxHeapBytes - reserve) / 4).coerceIn(MIB_BYTES, MAX_FORWARD_BYTES)
    val perPlayer = (budget / playerCount).toInt()
    return StashPlayerPreloadPolicy(
        minBufferMs = 60_000,
        maxBufferMs = 180_000,
        bufferForPlaybackMs = 750,
        bufferForPlaybackAfterRebufferMs = 1_000,
        targetBufferBytes = perPlayer,
        cacheSizeBytes = 1024L * MIB_BYTES,
        cacheDirectoryName = "stash-player-media-cache",
        prioritizeTimeOverSizeThresholds = perPlayer.toLong() == MAX_FORWARD_BYTES,
    )
}

fun sanitizedStashMediaCacheKey(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return trimmed
    return runCatching { sanitizeParsedCacheKey(URI(trimmed)) }
        .getOrElse { sanitizeMalformedCacheKey(trimmed) }
}

private fun sanitizeParsedCacheKey(uri: URI): String {
    val sanitizedQuery = sanitizeRawQuery(uri.rawQuery)
    return buildString {
        uri.scheme?.let { append(it).append(':') }
        uri.rawAuthority?.let { append("//").append(it) }
        append(uri.rawPath.orEmpty())
        if (!sanitizedQuery.isNullOrBlank()) {
            append('?').append(sanitizedQuery)
        }
    }.ifBlank { sanitizeMalformedCacheKey(uri.toString()) }
}

private fun sanitizeMalformedCacheKey(rawUrl: String): String {
    val withoutFragment = rawUrl.substringBefore('#')
    val base = withoutFragment.substringBefore('?')
    val rawQuery = withoutFragment.substringAfter('?', missingDelimiterValue = "")
    val sanitizedQuery = sanitizeRawQuery(rawQuery)
    return buildString {
        append(base)
        if (!sanitizedQuery.isNullOrBlank()) {
            append('?').append(sanitizedQuery)
        }
    }
}

private fun sanitizeRawQuery(rawQuery: String?): String? {
    if (rawQuery.isNullOrBlank()) return null
    return rawQuery
        .split('&')
        .filter { pair ->
            val key = pair.substringBefore('=').lowercase()
            key.isNotBlank() && !key.isSensitiveMediaCacheKey()
        }
        .joinToString("&")
        .takeIf { it.isNotBlank() }
}

private fun String.isSensitiveMediaCacheKey(): Boolean = when (this) {
    "apikey",
    "api_key",
    "key",
    "token",
    "access_token",
    "auth",
    "authorization",
    "signature",
    "sig",
    "expires",
    -> true
    else -> false
}
