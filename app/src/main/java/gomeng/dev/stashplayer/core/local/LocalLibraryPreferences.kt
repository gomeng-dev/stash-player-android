package gomeng.dev.stashplayer.core.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedBrowseFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedSearchFilterState
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashGalleryFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashImageFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedBrowseFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedSearchFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashVideoFilterState
import gomeng.dev.stashplayer.core.model.mergeRecentExploreVideoFilters
import gomeng.dev.stashplayer.core.model.promoteStashRecentGalleryFilter
import gomeng.dev.stashplayer.core.model.promoteStashRecentImageFilter
import gomeng.dev.stashplayer.core.model.promoteStashRecentVideoFilter
import gomeng.dev.stashplayer.core.model.toRecentGalleryFilterSnapshot
import gomeng.dev.stashplayer.core.model.toRecentImageFilterSnapshot
import gomeng.dev.stashplayer.core.model.withGeneratedStashRandomShuffleSeedIfNeeded
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.player.applyPlayerPlaylistDeleteResult
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

private const val LOCAL_RECENT_FILTER_LIMIT = 5

private val Context.savedPlaybackQueuesDataStore by preferencesDataStore(name = "stash_saved_playback_queues")

internal class LocalLibraryPreferences(context: Context, private val storage: LibraryStorage) {
    private val appContext = context.applicationContext
    private val keys = LocalFilterKeys(storage.prefix)
    private val savedQueuePrefix = "queue_${storage.id}_"

    val completedSceneIds: Flow<Set<String>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        prefs[keys.CompletedScenes].orEmpty()
    }

    suspend fun setSceneCompleted(sceneId: String, completed: Boolean) {
        if (sceneId.isBlank()) return
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val current = prefs[keys.CompletedScenes].orEmpty()
            if ((sceneId in current) != completed) {
                prefs[keys.CompletedScenes] = if (completed) current + sceneId else current - sceneId
            }
        }
    }

    suspend fun removeDeletedScenes(ids: Set<String>) {
        val result = SceneBulkDeleteResult(requestedSceneIds = ids.toList(), deletedSceneIds = ids)
        updatePlaybackSnapshots(ids) { queue -> queue.afterDeletion(result) }
    }

    suspend fun updateSceneTitle(sceneId: String, title: String) {
        updatePlaybackSnapshots { queue ->
            queue.withSceneTitle(sceneId, title).takeUnless { it === queue }
        }
    }

    /** Null skips a queue completely so unrelated snapshots are never re-encoded. */
    private suspend fun updatePlaybackSnapshots(
        deletedIds: Set<String> = emptySet(),
        transform: (PlayerPlaybackQueue) -> PlayerPlaybackQueue?,
    ) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            if (deletedIds.isNotEmpty()) prefs[keys.CompletedScenes]?.let { prefs[keys.CompletedScenes] = it - deletedIds }
            val queue = prefs[keys.PlaybackQueue]?.let(::deserializePlayerPlaybackQueue) ?: return@edit
            val remaining = transform(queue) ?: return@edit
            if (remaining.items.isEmpty()) prefs.remove(keys.PlaybackQueue)
            else prefs[keys.PlaybackQueue] = serializePlayerPlaybackQueue(remaining)
        }
        appContext.savedPlaybackQueuesDataStore.edit { prefs ->
            // Iterate a snapshot, since removing the last item also removes the copy.
            for ((key, value) in prefs.asMap().toList()) {
                if (!key.name.startsWith(savedQueuePrefix) || value !is String) continue
                val (queue, position, name) = deserializeSavedPlaybackQueue(value) ?: continue
                val remaining = transform(queue) ?: continue
                val savedKey = stringPreferencesKey(key.name)
                if (remaining.items.isEmpty()) {
                    prefs.remove(savedKey)
                } else {
                    val updatedPosition = if (remaining.currentSceneId == queue.currentSceneId) position else 0L
                    prefs[savedKey] = serializeSavedPlaybackQueue(remaining, updatedPosition, name)
                }
            }
        }
    }

    private fun PlayerPlaybackQueue.afterDeletion(result: SceneBulkDeleteResult): PlayerPlaybackQueue? {
        val current = currentSceneId ?: return null
        if (items.none { it.sceneId in result.deletedSceneIds }) return null
        return applyPlayerPlaylistDeleteResult(this, current, result).queue
    }

    val persistedBrowseFilterState: Flow<StashPersistedBrowseFilterState?> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        deserializeStashPersistedBrowseFilterState(prefs[keys.Browse].orEmpty())
    }
    val persistedSearchFilterState: Flow<StashPersistedSearchFilterState?> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        deserializeStashPersistedSearchFilterState(prefs[keys.Search].orEmpty())
    }
    val persistedExploreFilterState: Flow<StashPersistedExploreFilterState?> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        val explicitExploreState = prefs[keys.Explore]
        if (!explicitExploreState.isNullOrBlank()) {
            deserializeStashPersistedExploreFilterState(explicitExploreState)
        } else {
            val search = deserializeStashPersistedSearchFilterState(prefs[keys.Search].orEmpty())
            val browse = deserializeStashPersistedBrowseFilterState(prefs[keys.Browse].orEmpty())
            val searchHasIntent = search.query.isNotBlank() || !search.videoFilter.isEmpty
            if (searchHasIntent) {
                StashPersistedExploreFilterState(
                    query = search.query,
                    sortOptionId = search.sortOptionId,
                    sortDirection = search.sortDirection,
                    pageSize = search.pageSize,
                    videoFilter = search.videoFilter,
                )
            } else {
                StashPersistedExploreFilterState(
                    sortOptionId = browse.sortOptionId,
                    sortDirection = browse.sortDirection,
                    pageSize = browse.pageSize,
                    videoFilter = browse.videoFilter,
                )
            }
        }
    }
    val persistedPlaybackQueue: Flow<PlayerPlaybackQueue?> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        deserializePlayerPlaybackQueue(prefs[keys.PlaybackQueue].orEmpty())
    }
    val recentSearchTerms: Flow<List<RecentSearchTerm>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        decodeRecentSearchTerms(prefs[keys.SearchTerms].orEmpty())
    }

    suspend fun recordSearchTerm(query: String, favorite: Boolean? = null) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val key = keys.SearchTerms
            prefs[key] = decodeRecentSearchTerms(prefs[key].orEmpty())
                .recordSearchTerm(query, favorite).encodeRecentSearchTerms()
        }
    }

    val recentBrowseVideoFilters: Flow<List<StashVideoFilterState>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        prefs[keys.RecentBrowse]
            .orEmpty()
            .parseRecentFilters()
    }
    val recentSearchVideoFilters: Flow<List<StashVideoFilterState>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        prefs[keys.RecentSearch]
            .orEmpty()
            .parseRecentFilters()
    }
    val recentExploreVideoFilters: Flow<List<StashVideoFilterState>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        val explicitExploreFilters = prefs[keys.RecentExplore]
            .orEmpty()
            .parseRecentFilters()
        if (explicitExploreFilters.isNotEmpty()) {
            explicitExploreFilters
        } else {
            mergeRecentExploreVideoFilters(
                recentSearch = prefs[keys.RecentSearch].orEmpty().parseRecentFilters(),
                recentBrowse = prefs[keys.RecentBrowse].orEmpty().parseRecentFilters(),
                limit = LOCAL_RECENT_FILTER_LIMIT,
            )
        }
    }
    val recentGalleryFilters: Flow<List<StashGalleryFilterState>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        prefs[keys.RecentGallery]
            .orEmpty()
            .parseRecentGalleryFilters()
    }
    val recentImageFilters: Flow<List<StashImageFilterState>> = appContext.stashLocalFilterDataStore.data.map { prefs ->
        prefs[keys.RecentImage]
            .orEmpty()
            .parseRecentImageFilters()
    }

    suspend fun savePlaybackQueue(queue: PlayerPlaybackQueue) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val serialized = serializePlayerPlaybackQueue(queue)
            if (serialized.isBlank()) {
                prefs.remove(keys.PlaybackQueue)
            } else {
                prefs[keys.PlaybackQueue] = serialized
            }
        }
    }

    fun savedPlaybackQueues(profile: StashServerProfile): Flow<List<SavedPlaybackQueue>> {
        require(profile.localStorageScope() == storage.id)
        val prefix = savedQueuePrefix
        return appContext.savedPlaybackQueuesDataStore.data.map { prefs ->
            prefs.asMap().mapNotNull { (key, value) ->
                if (!key.name.startsWith(prefix) || value !is String) return@mapNotNull null
                val savedAt = key.name.removePrefix(prefix).substringBefore('-').toLongOrNull()
                    ?: return@mapNotNull null
                val (queue, positionMs, name) = deserializeSavedPlaybackQueue(value) ?: return@mapNotNull null
                SavedPlaybackQueue(key.name, savedAt, queue, positionMs, name)
            }.sortedByDescending { it.savedAt }
        }.flowOn(Dispatchers.Default)
    }

    suspend fun savePlaybackQueueCopy(
        profile: StashServerProfile,
        queue: PlayerPlaybackQueue,
        positionMs: Long,
        name: String? = null,
    ): Boolean {
        require(profile.localStorageScope() == storage.id)
        val prefix = savedQueuePrefix
        val key = stringPreferencesKey("$prefix${System.currentTimeMillis()}-${UUID.randomUUID()}")
        return appContext.savedPlaybackQueuesDataStore.edit { prefs ->
            val serialized = serializeSavedPlaybackQueue(queue, positionMs, name)
            require(serialized.isNotEmpty())
            prefs.saveQueueCopy(prefix, key, serialized)
        }[key] != null
    }

    suspend fun updateSavedPlaybackQueuePosition(id: String, sceneId: String, positionMs: Long) {
        require(id.startsWith(savedQueuePrefix))
        val key = stringPreferencesKey(id)
        appContext.savedPlaybackQueuesDataStore.edit { prefs ->
            val (queue, _, name) = prefs[key]?.let(::deserializeSavedPlaybackQueue) ?: return@edit
            if (queue.items.any { it.sceneId == sceneId }) {
                prefs[key] = serializeSavedPlaybackQueue(queue.withCurrent(sceneId), positionMs, name)
            }
        }
    }

    suspend fun deleteSavedPlaybackQueue(id: String) {
        require(id.startsWith(savedQueuePrefix))
        appContext.savedPlaybackQueuesDataStore.edit { it.remove(stringPreferencesKey(id)) }
    }

    suspend fun saveBrowseFilterState(state: StashPersistedBrowseFilterState) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            prefs[keys.Browse] = state.serializeForStorage()
        }
    }

    suspend fun saveSearchFilterState(state: StashPersistedSearchFilterState) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            prefs[keys.Search] = state.serializeForStorage()
        }
    }

    suspend fun saveExploreFilterState(state: StashPersistedExploreFilterState) {
        appContext.stashLocalFilterDataStore.edit { prefs ->
            prefs[keys.Explore] = state.serializeForStorage()
        }
    }

    suspend fun saveRecentBrowseVideoFilter(filterState: StashVideoFilterState) {
        saveRecentFilter(keys.RecentBrowse, filterState)
    }

    suspend fun saveRecentSearchVideoFilter(filterState: StashVideoFilterState) {
        saveRecentFilter(keys.RecentSearch, filterState)
    }

    suspend fun saveRecentExploreVideoFilter(filterState: StashVideoFilterState) {
        saveRecentFilter(keys.RecentExplore, filterState)
    }

    suspend fun saveRecentGalleryFilter(filterState: StashGalleryFilterState) {
        val recentSnapshot = filterState.toRecentGalleryFilterSnapshot()
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val updated = promoteStashRecentGalleryFilter(
                existing = prefs[keys.RecentGallery].orEmpty().parseRecentGalleryFilters(),
                candidate = recentSnapshot,
                limit = LOCAL_RECENT_FILTER_LIMIT,
            )
            prefs[keys.RecentGallery] = updated.joinToString("\n") { it.serializeForStorage() }
        }
    }

    suspend fun saveRecentImageFilter(filterState: StashImageFilterState) {
        val recentSnapshot = filterState.toRecentImageFilterSnapshot()
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val updated = promoteStashRecentImageFilter(
                existing = prefs[keys.RecentImage].orEmpty().parseRecentImageFilters(),
                candidate = recentSnapshot,
                limit = LOCAL_RECENT_FILTER_LIMIT,
            )
            prefs[keys.RecentImage] = updated.joinToString("\n") { it.serializeForStorage() }
        }
    }

    private suspend fun saveRecentFilter(
        key: Preferences.Key<String>,
        filterState: StashVideoFilterState,
    ) {
        val recentSnapshot = filterState
            .copy(savedFilter = null)
            .withGeneratedStashRandomShuffleSeedIfNeeded()
        appContext.stashLocalFilterDataStore.edit { prefs ->
            val updated = promoteStashRecentVideoFilter(
                existing = prefs[key].orEmpty().parseRecentFilters(),
                candidate = recentSnapshot,
                limit = LOCAL_RECENT_FILTER_LIMIT,
            )
            prefs[key] = updated.joinToString("\n") { it.serializeForStorage() }
        }
    }

    private class LocalFilterKeys(prefix: String) {
        val CompletedScenes = stringSetPreferencesKey(prefix + "completed_scene_ids")
        val Browse = stringPreferencesKey(prefix + "browse_filter_state")
        val Search = stringPreferencesKey(prefix + "search_filter_state")
        val SearchTerms = stringPreferencesKey(prefix + "recent_search_terms")
        val Explore = stringPreferencesKey(prefix + "explore_filter_state")
        val RecentBrowse = stringPreferencesKey(prefix + "recent_browse_filter_state")
        val RecentSearch = stringPreferencesKey(prefix + "recent_search_filter_state")
        val RecentExplore = stringPreferencesKey(prefix + "recent_explore_filter_state")
        val RecentGallery = stringPreferencesKey(prefix + "recent_gallery_filter_state")
        val RecentImage = stringPreferencesKey(prefix + "recent_image_filter_state")
        val PlaybackQueue = stringPreferencesKey(prefix + "player_playback_queue")
    }
}

private fun String.parseRecentGalleryFilters(): List<StashGalleryFilterState> = lineSequence()
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .map(::deserializeStashGalleryFilterState)
    .toList()

private fun String.parseRecentImageFilters(): List<StashImageFilterState> = lineSequence()
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .map(::deserializeStashImageFilterState)
    .toList()

private fun String.parseRecentFilters(): List<StashVideoFilterState> = lineSequence()
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .map(::deserializeStashVideoFilterState)
    .toList()
