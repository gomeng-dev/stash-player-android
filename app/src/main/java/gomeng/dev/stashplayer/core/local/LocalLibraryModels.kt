package gomeng.dev.stashplayer.core.local

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSavedFilterRef
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.model.withGeneratedStashRandomShuffleSeedIfNeeded
import gomeng.dev.stashplayer.core.model.withSavedFilterReference
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.ui.i18n.stashString

data class SavedPlaybackQueue(
    val id: String,
    val savedAt: Long,
    val queue: PlayerPlaybackQueue,
    val positionMs: Long,
    val name: String? = null,
)

enum class LocalSceneListType(val id: String, val label: String) {
    Queue("queue", stashString(R.string.auto_kr_0004)),
    WatchLater("watch_later", stashString(R.string.auto_kr_0016)),
    PlaybackHistory("playback_history", stashString(R.string.queue_playback_history_title)),
}

data class LocalSavedVideoFilter(
    val id: String,
    val name: String,
    val filterState: StashVideoFilterState,
    val createdAt: Long,
    val updatedAt: Long,
)

data class LocalSavedGalleryFilter(
    val id: String,
    val name: String,
    val filterState: StashGalleryFilterState,
    val createdAt: Long,
    val updatedAt: Long,
)

data class LocalSavedImageFilter(
    val id: String,
    val name: String,
    val filterState: StashImageFilterState,
    val createdAt: Long,
    val updatedAt: Long,
)

fun buildLocalSavedVideoFilterId(name: String, nowMillis: Long): String {
    val slug = normalizeStashVideoFilterText(name)
        .lowercase()
        .replace(Regex(stashString(R.string.auto_kr_0018)), "-")
        .trim('-')
        .ifBlank { "filter" }
        .take(40)
    return "local-$nowMillis-$slug"
}

fun buildLocalSavedVideoFilterIdForSave(
    name: String,
    nowMillis: Long,
    savedFilter: StashSavedFilterRef?,
    overwriteExisting: Boolean,
): String = if (overwriteExisting && savedFilter != null) {
    savedFilter.id
} else {
    buildLocalSavedVideoFilterId(name, nowMillis)
}

fun buildLocalSavedImageFilterId(name: String, nowMillis: Long): String {
    val slug = normalizeStashVideoFilterText(name)
        .lowercase()
        .replace(Regex(stashString(R.string.auto_kr_0018)), "-")
        .trim('-')
        .ifBlank { "image-filter" }
        .take(40)
    return "image-local-$nowMillis-$slug"
}

fun buildLocalSavedImageFilterIdForSave(
    name: String,
    nowMillis: Long,
    savedFilter: StashSavedFilterRef?,
    overwriteExisting: Boolean,
): String = if (overwriteExisting && savedFilter != null) {
    savedFilter.id
} else {
    buildLocalSavedImageFilterId(name, nowMillis)
}

fun LocalSavedVideoFilter.appliedFilterState(): StashVideoFilterState = filterState
    .withSavedFilterReference(StashSavedFilterRef(id = id, name = name))
    .withGeneratedStashRandomShuffleSeedIfNeeded()

fun LocalSavedGalleryFilter.appliedFilterState(): StashGalleryFilterState = filterState
    .withSavedFilterReference(StashSavedFilterRef(id = id, name = name))

fun LocalSavedImageFilter.appliedFilterState(): StashImageFilterState = filterState
    .withSavedFilterReference(StashSavedFilterRef(id = id, name = name))

fun List<SceneCardModel>.applyLocalFavoriteFilter(
    favoriteOnly: Boolean,
    favoriteSceneIds: Set<String>,
): List<SceneCardModel> = if (favoriteOnly) {
    filter { it.id in favoriteSceneIds }
} else {
    this
}
