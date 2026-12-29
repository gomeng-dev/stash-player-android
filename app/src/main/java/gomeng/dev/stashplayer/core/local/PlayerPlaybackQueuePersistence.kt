package gomeng.dev.stashplayer.core.local

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.PlayerQueueItem
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private const val PLAYER_QUEUE_SNAPSHOT_VERSION = "1"
private const val VALUE_PREFIX = "v"
private const val NULL_VALUE = "n"

internal const val SAVED_PLAYBACK_QUEUE_LIMIT = 10

/** Keep the playing order and its pre-shuffle order in sync without moving the current item. */
fun PlayerPlaybackQueue.withSceneTitle(sceneId: String, title: String): PlayerPlaybackQueue {
    if (sceneId.isBlank() || title.isBlank()) return this
    fun List<PlayerQueueItem>.withTitle(): List<PlayerQueueItem> {
        if (none { it.sceneId == sceneId && it.title != title }) return this
        return map { if (it.sceneId == sceneId) it.copy(title = title) else it }
    }
    val updated = items.withTitle()
    val sequential = sequentialItems?.withTitle()
    if (updated === items && sequential === sequentialItems) return this
    return copy(items = updated, sequentialItems = sequential)
}

internal fun MutablePreferences.saveQueueCopy(prefix: String, key: Preferences.Key<String>, snapshot: String) {
    if (asMap().keys.count { it.name.startsWith(prefix) } < SAVED_PLAYBACK_QUEUE_LIMIT) this[key] = snapshot
}

internal const val PLAYLIST_NAME_LIMIT = 40

/** The sheet, stored position and library row must agree even after removing the playing item. */
internal fun PlayerPlaybackQueue.resumeItem(): PlayerQueueItem? =
    items.firstOrNull { it.sceneId == currentSceneId } ?: items.firstOrNull()

internal fun serializeSavedPlaybackQueue(queue: PlayerPlaybackQueue, positionMs: Long, name: String? = null): String {
    val current = queue.resumeItem() ?: return ""
    val position = if (current.sceneId == queue.currentSceneId) positionMs.coerceAtLeast(0) else 0L
    val snapshot = serializePlayerPlaybackQueue(queue.withCurrent(current.sceneId))
    val suffix = name?.trim()?.takeIf { it.isNotEmpty() }?.let { "\t${encodeValue(it)}" }.orEmpty()
    return "$position$suffix\n$snapshot"
}

// Pre-1.17.6 snapshots contain only the position on the first line.
internal data class SavedQueueSnapshot(val queue: PlayerPlaybackQueue, val positionMs: Long, val name: String? = null)

internal fun deserializeSavedPlaybackQueue(serialized: String): SavedQueueSnapshot? {
    val header = serialized.substringBefore('\n')
    val positionMs = header.substringBefore('\t').toLongOrNull()?.takeIf { it >= 0 } ?: return null
    val queue = deserializePlayerPlaybackQueue(serialized.substringAfter('\n', "")) ?: return null
    val name = runCatching { decodeValue(header.substringAfter('\t', "")) }.getOrNull()?.takeIf { it.isNotBlank() }
    return SavedQueueSnapshot(queue, positionMs, name)
}

fun serializePlayerPlaybackQueue(queue: PlayerPlaybackQueue): String {
    val items = queue.items.distinctBy { it.sceneId }
    // Removing the playing row leaves playback attached to its old position until it ends.
    // A cold start can only resume an item that is still in the list.
    val currentSceneId = queue.currentSceneId?.takeIf { current ->
        current.isNotBlank() && items.any { it.sceneId == current }
    } ?: queue.nextSceneId() ?: queue.previousSceneId() ?: return ""
    val sequentialItems = if (queue.shuffleEnabled) {
        // The saved sequence supplies the order. The visible queue has the most
        // recent titles, including edits made while shuffle was enabled.
        val current = items.associateBy { it.sceneId }
        (queue.sequentialItems ?: items).distinctBy { it.sceneId }.map { original ->
            current[original.sceneId]?.let { original.copy(title = it.title) } ?: original
        }
    } else {
        emptyList()
    }

    return buildList {
        val scope = if (queue.selectionOnly) "\tselection" else ""
        add("$PLAYER_QUEUE_SNAPSHOT_VERSION\t${encodeValue(currentSceneId)}\t${if (queue.shuffleEnabled) 1 else 0}$scope")
        items.forEach { add(it.toSnapshotLine("p")) }
        sequentialItems.forEach { add(it.toSnapshotLine("s")) }
    }.joinToString("\n")
}

fun deserializePlayerPlaybackQueue(serialized: String): PlayerPlaybackQueue? = runCatching {
    val lines = serialized.lineSequence().filter { it.isNotBlank() }.toList()
    val header = lines.firstOrNull()?.split('\t') ?: return null
    val selectionOnly = header.size == 4 && header.last() == "selection"
    if ((header.size != 3 && !selectionOnly) || header[0] != PLAYER_QUEUE_SNAPSHOT_VERSION) return null
    val currentSceneId = decodeValue(header[1])?.takeIf { it.isNotBlank() } ?: return null
    val shuffleEnabled = when (header[2]) {
        "0" -> false
        "1" -> true
        else -> return null
    }
    val parsedLines = lines.drop(1).map { line ->
        val fields = line.split('\t')
        if (fields.size !in 4..5 || fields[0] !in setOf("p", "s")) return null
        fields[0] to PlayerQueueItem(
            sceneId = decodeValue(fields[1])?.takeIf { it.isNotBlank() } ?: return null,
            title = decodeValue(fields[2]) ?: return null,
            thumbnailUrl = decodeNullableValue(fields[3]).scrubLocalCredentialQueryParameters(),
            durationText = fields.getOrNull(4)?.let(::decodeNullableValue),
        )
    }
    val items = parsedLines.filter { it.first == "p" }.map { it.second }
    if (items.isEmpty() || items.distinctBy { it.sceneId }.size != items.size) return null
    if (items.none { it.sceneId == currentSceneId }) return null

    val sequentialItems = parsedLines.filter { it.first == "s" }.map { it.second }
    if (shuffleEnabled) {
        if (
            sequentialItems.size != items.size ||
            sequentialItems.map { it.sceneId }.toSet() != items.map { it.sceneId }.toSet()
        ) {
            return null
        }
    } else if (sequentialItems.isNotEmpty()) {
        return null
    }

    PlayerPlaybackQueue(
        items = items,
        currentSceneId = currentSceneId,
        shuffleEnabled = shuffleEnabled,
        sequentialItems = sequentialItems.takeIf { shuffleEnabled },
        selectionOnly = selectionOnly,
    )
}.getOrNull()

private fun PlayerQueueItem.toSnapshotLine(type: String): String = listOf(
    type,
    encodeValue(sceneId),
    encodeValue(title),
    encodeNullableValue(thumbnailUrl.scrubLocalCredentialQueryParameters()),
).plus(durationText?.let { listOf(encodeValue(it)) }.orEmpty()).joinToString("\t")

private fun encodeValue(value: String): String = VALUE_PREFIX + URLEncoder.encode(
    value,
    StandardCharsets.UTF_8.name(),
)

private fun decodeValue(value: String): String? = value
    .takeIf { it.startsWith(VALUE_PREFIX) }
    ?.removePrefix(VALUE_PREFIX)
    ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }

private fun encodeNullableValue(value: String?): String = value?.let(::encodeValue) ?: NULL_VALUE

private fun decodeNullableValue(value: String): String? = when (value) {
    NULL_VALUE -> null
    else -> decodeValue(value)
}

// Both Room and v1 DataStore snapshots can predate credential stripping. Keep the
// original escaping of all other parameters so signed thumbnail URLs remain valid.
fun String?.scrubLocalCredentialQueryParameters(): String? {
    val url = this ?: return null
    val path = url.substringBefore('#')
    val query = path.substringAfter('?', missingDelimiterValue = "")
    if (query.isEmpty()) return url
    val parameters = query.split('&')
    val retained = parameters.filterNot { parameter ->
        val key = parameter.substringBefore('=')
        val decoded = runCatching { URLDecoder.decode(key, "UTF-8") }.getOrDefault(key)
        decoded.equals("apikey", ignoreCase = true)
    }
    if (retained.size == parameters.size) return url
    return buildString {
        append(path.substringBefore('?'))
        if (retained.isNotEmpty()) append('?').append(retained.joinToString("&"))
        append(url.substring(path.length))
    }
}
