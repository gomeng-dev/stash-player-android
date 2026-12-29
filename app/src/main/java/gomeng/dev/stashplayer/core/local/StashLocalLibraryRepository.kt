package gomeng.dev.stashplayer.core.local

import android.content.Context
import androidx.room3.withWriteTransaction
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedBrowseFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedSearchFilterState
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.model.toGallerySavedFilterPayload
import gomeng.dev.stashplayer.core.model.toImageSavedFilterPayload
import gomeng.dev.stashplayer.core.model.toSavedFilterPayload
import gomeng.dev.stashplayer.core.network.StashSceneEditor
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class SavedSceneChange(val added: Boolean, val undo: suspend () -> Boolean)

internal class StashLocalLibraryRepository(
    context: Context,
    val storage: LibraryStorage,
    private val database: StashLocalDatabase = StashLocalDatabase.get(context, storage.databaseName),
) {
    private val dao = database.localLibraryDao()
    private val saved = database.savedScenes
    private val preferences = LocalLibraryPreferences(context, storage)

    val completedSceneIds = preferences.completedSceneIds
    val persistedBrowseFilterState = preferences.persistedBrowseFilterState
    val persistedSearchFilterState = preferences.persistedSearchFilterState
    val persistedExploreFilterState = preferences.persistedExploreFilterState
    val persistedPlaybackQueue = preferences.persistedPlaybackQueue
    val recentSearchTerms = preferences.recentSearchTerms
    val recentBrowseVideoFilters = preferences.recentBrowseVideoFilters
    val recentSearchVideoFilters = preferences.recentSearchVideoFilters
    val recentExploreVideoFilters = preferences.recentExploreVideoFilters
    val recentGalleryFilters = preferences.recentGalleryFilters
    val recentImageFilters = preferences.recentImageFilters

    val favoriteSceneIds: Flow<Set<String>> = dao.observeFavoriteSceneIds().map { it.toSet() }
    val favoriteScenes: Flow<List<SceneCardModel>> = dao.observeFavoriteScenes().map { scenes ->
        scenes.map { it.toSceneCardModel(isInWatchLater = false) }
    }
    val watchLaterSceneIds: Flow<Set<String>> = dao.observeSceneListIds(LocalSceneListType.WatchLater.id).map { it.toSet() }
    val queueSceneIds: Flow<Set<String>> = dao.observeSceneListIds(LocalSceneListType.Queue.id).map { it.toSet() }
    val queueScenes: Flow<List<SceneCardModel>> = dao.observeSceneListItems(LocalSceneListType.Queue.id).map { items ->
        items.map { it.toSceneCardModel(isInWatchLater = false) }
    }
    val watchLaterScenes: Flow<List<SceneCardModel>> = dao.observeSceneListItems(LocalSceneListType.WatchLater.id).map { items ->
        items.map { it.toSceneCardModel(isInWatchLater = true) }
    }
    val playbackHistoryScenes: Flow<List<SceneCardModel>> = dao.observeSceneListItems(LocalSceneListType.PlaybackHistory.id).map { items ->
        items.map { it.toSceneCardModel(isInWatchLater = false) }
    }
    val savedVideoFilters: Flow<List<LocalSavedVideoFilter>> = dao.observeSavedVideoFilters().map { filters ->
        filters.map { it.toModel() }
    }
    val savedGalleryFilters: Flow<List<LocalSavedGalleryFilter>> = dao.observeSavedGalleryFilters().map { filters ->
        filters.map { it.toModel() }
    }
    val savedImageFilters: Flow<List<LocalSavedImageFilter>> = dao.observeSavedImageFilters().map { filters ->
        filters.map { it.toModel() }
    }
    val shortsInteractions: Flow<List<ShortsInteractionRecord>> = dao.observeShortsInteractions().map { interactions ->
        interactions.map { it.toModel() }
    }

    suspend fun setFavorite(scene: SceneCardModel, isFavorite: Boolean, nowMillis: Long = System.currentTimeMillis()) =
        database.withWriteTransaction {
            if (isFavorite) {
                dao.upsertFavoriteScene(saved.favorite(scene, nowMillis))
            } else {
                dao.deleteFavoriteScene(scene.id)
            }
            saved.favoriteRemovals.invalidate(scene.id)
        }

    suspend fun setWatchLater(scene: SceneCardModel, isInWatchLater: Boolean, nowMillis: Long = System.currentTimeMillis()) =
        database.withWriteTransaction {
            if (isInWatchLater) {
                dao.upsertSceneListItem(saved.listItem(scene, LocalSceneListType.WatchLater, nowMillis))
            } else {
                dao.deleteSceneListItem(LocalSceneListType.WatchLater.id, scene.id)
            }
            saved.watchLaterRemovals.invalidate(scene.id)
        }

    // Decide and apply together. Undo must preserve the original row's order and must never
    // replace or remove another screen's later save of the same scene.
    suspend fun toggleFavoriteForUndo(scene: SceneCardModel): SavedSceneChange = database.withWriteTransaction {
        val previous = dao.favoriteScene(scene.id)
        if (previous == null) {
            val added = saved.favorite(scene, System.currentTimeMillis())
            dao.upsertFavoriteScene(added)
            saved.favoriteRemovals.invalidate(scene.id)
            SavedSceneChange(true) { dao.deleteFavoriteAt(added.sceneId, added.createdAt) == 1 }
        } else {
            dao.deleteFavoriteScene(scene.id)
            removalChange(saved.favoriteRemovals, scene.id) { dao.insertMissingFavorite(previous) != -1L }
        }
    }

    suspend fun toggleWatchLaterForUndo(scene: SceneCardModel): SavedSceneChange = database.withWriteTransaction {
        val type = LocalSceneListType.WatchLater
        val previous = dao.sceneListItem(type.id, scene.id)
        if (previous == null) {
            val added = saved.listItem(scene, type, System.currentTimeMillis())
            dao.upsertSceneListItem(added)
            saved.watchLaterRemovals.invalidate(scene.id)
            SavedSceneChange(true) { dao.deleteSceneListItemAddedAt(type.id, added.sceneId, added.createdAt) == 1 }
        } else {
            removeWatchLaterRow(previous)
        }
    }

    suspend fun addToQueueIfMissing(scene: SceneCardModel, nowMillis: Long = System.currentTimeMillis()): Long? {
        val item = saved.listItem(scene, LocalSceneListType.Queue, nowMillis)
        return item.createdAt.takeIf { dao.insertMissingSceneListItem(item) != -1L }
    }

    suspend fun addToQueue(scene: SceneCardModel, nowMillis: Long = System.currentTimeMillis()) {
        dao.upsertSceneListItem(saved.listItem(scene, LocalSceneListType.Queue, nowMillis))
    }

    suspend fun recordPlaybackHistory(scene: SceneCardModel, nowMillis: Long = System.currentTimeMillis()) = database.withWriteTransaction {
        dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.PlaybackHistory, nowMillis))
        dao.trimSceneListToLimit(LocalSceneListType.PlaybackHistory.id, localPlaybackHistoryDisplayLimit())
    }

    /** A delayed checkpoint may update only the visit that inserted this row. */
    internal suspend fun updatePlaybackHistory(
        sceneId: String, openedAt: Long, durationText: String, progress: Float,
    ): Boolean = dao.updateSceneVisitProgress(
        LocalSceneListType.PlaybackHistory.id, sceneId, openedAt, durationText, progress,
    ) == 1

    suspend fun addAllToQueue(scenes: List<SceneCardModel>, nowMillis: Long = System.currentTimeMillis()) {
        val items = saved.queue(scenes, nowMillis)
        if (items.isNotEmpty()) dao.upsertSceneListItems(items)
    }

    suspend fun removeFromQueue(sceneId: String) {
        dao.deleteSceneListItem(LocalSceneListType.Queue.id, sceneId)
    }

    /** Match the original insertion atomically so a later queue change wins over an old snackbar. */
    suspend fun undoQueueAddition(sceneId: String, addedAt: Long): Boolean =
        dao.deleteSceneListItemAddedAt(LocalSceneListType.Queue.id, sceneId, addedAt) == 1

    suspend fun removeFromWatchLater(sceneId: String) = database.withWriteTransaction {
        dao.deleteSceneListItem(LocalSceneListType.WatchLater.id, sceneId)
        saved.watchLaterRemovals.invalidate(sceneId)
    }

    suspend fun removeWatchLaterForUndo(sceneId: String): SavedSceneChange? = database.withWriteTransaction {
        dao.sceneListItem(LocalSceneListType.WatchLater.id, sceneId)?.let { removeWatchLaterRow(it) }
    }

    private suspend fun removeWatchLaterRow(previous: LocalSceneListItemEntity): SavedSceneChange {
        dao.deleteSceneListItem(LocalSceneListType.WatchLater.id, previous.sceneId)
        return removalChange(saved.watchLaterRemovals, previous.sceneId) { dao.insertMissingSceneListItem(previous) != -1L }
    }

    private fun removalChange(
        removals: PendingSceneRemovals, sceneId: String, insert: suspend () -> Boolean,
    ): SavedSceneChange {
        val restore = removals.remember(sceneId, insert)
        return SavedSceneChange(false) { database.withWriteTransaction { restore() } }
    }

    suspend fun clearQueue() {
        dao.clearSceneList(LocalSceneListType.Queue.id)
    }

    suspend fun queueSceneCount(): Int = dao.sceneListCount(LocalSceneListType.Queue.id)

    suspend fun restoreQueue(scenes: List<SceneCardModel>, nowMillis: Long = System.currentTimeMillis()) {
        addAllToQueue(scenes, nowMillis)
    }

    /** Patch only existing snapshots. Editing metadata must not reorder saved lists or playback history. */
    suspend fun updateSceneMetadataSnapshots(scene: StashSceneEditor) {
        if (storage.id != scene.ownerScope || scene.id.isBlank() || scene.title.isBlank()) return
        database.withWriteTransaction {
            dao.updateFavoriteTitle(scene.id, scene.title)
            dao.updateListTitles(scene.id, scene.title)
            dao.updateShortsTags(scene.id, scene.tags.joinToString("\n") { it.id })
        }
        preferences.updateSceneTitle(scene.id, scene.title)
    }

    suspend fun removeScenesFromLocalSnapshots(sceneIds: Collection<String>) {
        val ids = sceneIds.toSet()
        if (ids.isEmpty()) return
        database.withWriteTransaction {
            // Older Android SQLite drivers allow at most 999 bound parameters.
            for (batch in ids.chunked(999)) {
                dao.deleteFavoriteScenes(batch)
                dao.deleteSceneListItemsForScenes(batch)
                dao.deleteShortsInteractionsForScenes(batch)
            }
            saved.favoriteRemovals.invalidateAll(ids)
            saved.watchLaterRemovals.invalidateAll(ids)
        }
        preferences.removeDeletedScenes(ids)
    }

    suspend fun saveVideoFilter(
        name: String,
        filterState: StashVideoFilterState,
        nowMillis: Long = System.currentTimeMillis(),
        overwriteExisting: Boolean = true,
    ): LocalSavedVideoFilter {
        val normalizedName = normalizeStashVideoFilterText(name).ifBlank { stashString(R.string.auto_kr_0017) }
        val id = buildLocalSavedVideoFilterIdForSave(
            name = normalizedName,
            nowMillis = nowMillis,
            savedFilter = filterState.savedFilter,
            overwriteExisting = overwriteExisting,
        )
        val payload = filterState.toSavedFilterPayload().serializeForStorage()
        val entity = LocalSavedVideoFilterEntity(
            id = id,
            name = normalizedName,
            serializedFilter = payload,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        dao.upsertSavedVideoFilter(entity)
        return entity.toModel()
    }

    suspend fun deleteSavedVideoFilter(id: String) {
        dao.deleteSavedVideoFilter(id)
    }

    suspend fun saveGalleryFilter(
        name: String,
        filterState: StashGalleryFilterState,
        nowMillis: Long = System.currentTimeMillis(),
        overwriteExisting: Boolean = true,
    ): LocalSavedGalleryFilter {
        val normalizedName = normalizeStashVideoFilterText(name).ifBlank { stashString(R.string.auto_kr_0017) }
        val id = buildLocalSavedVideoFilterIdForSave(
            name = normalizedName,
            nowMillis = nowMillis,
            savedFilter = filterState.savedFilter,
            overwriteExisting = overwriteExisting,
        )
        val payload = filterState.toGallerySavedFilterPayload().serializeForStorage()
        val entity = LocalSavedGalleryFilterEntity(
            id = id,
            name = normalizedName,
            serializedFilter = payload,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        dao.upsertSavedGalleryFilter(entity)
        return entity.toModel()
    }

    suspend fun deleteSavedGalleryFilter(id: String) {
        dao.deleteSavedGalleryFilter(id)
    }

    suspend fun saveImageFilter(
        name: String,
        filterState: StashImageFilterState,
        nowMillis: Long = System.currentTimeMillis(),
        overwriteExisting: Boolean = true,
    ): LocalSavedImageFilter {
        val normalizedName = normalizeStashVideoFilterText(name).ifBlank { stashString(R.string.auto_kr_0017) }
        val id = buildLocalSavedImageFilterIdForSave(
            name = normalizedName,
            nowMillis = nowMillis,
            savedFilter = filterState.savedFilter,
            overwriteExisting = overwriteExisting,
        )
        val payload = filterState.toImageSavedFilterPayload().serializeForStorage()
        val entity = LocalSavedImageFilterEntity(
            id = id,
            name = normalizedName,
            serializedFilter = payload,
            createdAt = nowMillis,
            updatedAt = nowMillis,
        )
        dao.upsertSavedImageFilter(entity)
        return entity.toModel()
    }

    suspend fun deleteSavedImageFilter(id: String) {
        dao.deleteSavedImageFilter(id)
    }

    // Use the database transaction across repository instances for read-modify-write.
    suspend fun recordShortsInteraction(
        scene: SceneCardModel,
        outcome: ShortsInteractionOutcome,
        watchMs: Long,
        progress: Float,
        nowMillis: Long = System.currentTimeMillis(),
    ) = database.withWriteTransaction {
        val existing = dao.shortsInteraction(scene.id)
        val currentFeedback = ShortsExplicitFeedback.fromStorageValue(existing?.explicitFeedback)
        val updated = (existing ?: scene.toShortsInteractionEntity(nowMillis)).copy(
            explicitFeedback = currentFeedback.storageValue,
            impressionCount = (existing?.impressionCount ?: 0) + 1,
            completedCount = (existing?.completedCount ?: 0) + if (outcome == ShortsInteractionOutcome.Completed) 1 else 0,
            skipCount = (existing?.skipCount ?: 0) + if (outcome == ShortsInteractionOutcome.Skipped) 1 else 0,
            replayCount = (existing?.replayCount ?: 0) + if (outcome == ShortsInteractionOutcome.Replay) 1 else 0,
            totalWatchMs = (existing?.totalWatchMs ?: 0L) + watchMs.coerceAtLeast(0L),
            lastProgress = progress.coerceIn(0f, 1f),
            tagIdsSnapshot = scene.tagChips.joinToString("\n") { it.id },
            studioSnapshot = scene.studio.takeIf { it.isNotBlank() },
            updatedAt = nowMillis,
        )
        dao.upsertShortsInteraction(updated)
    }

    suspend fun setShortsExplicitFeedback(
        scene: SceneCardModel,
        feedback: ShortsExplicitFeedback,
        nowMillis: Long = System.currentTimeMillis(),
    ) = database.withWriteTransaction {
        val existing = dao.shortsInteraction(scene.id)
        val updated = (existing ?: scene.toShortsInteractionEntity(nowMillis)).copy(
            explicitFeedback = feedback.storageValue,
            tagIdsSnapshot = scene.tagChips.joinToString("\n") { it.id },
            studioSnapshot = scene.studio.takeIf { it.isNotBlank() },
            updatedAt = nowMillis,
        )
        dao.upsertShortsInteraction(updated)
    }

    suspend fun clearShortsRecommendationHistory() = dao.clearShortsInteractions()

    suspend fun setSceneCompleted(sceneId: String, completed: Boolean) =
        preferences.setSceneCompleted(sceneId, completed)

    suspend fun recordSearchTerm(query: String, favorite: Boolean? = null) =
        preferences.recordSearchTerm(query, favorite)

    suspend fun savePlaybackQueue(queue: PlayerPlaybackQueue) = preferences.savePlaybackQueue(queue)

    fun savedPlaybackQueues(profile: StashServerProfile) = preferences.savedPlaybackQueues(profile)

    suspend fun savePlaybackQueueCopy(
        profile: StashServerProfile,
        queue: PlayerPlaybackQueue,
        positionMs: Long,
        name: String? = null,
    ) =
        preferences.savePlaybackQueueCopy(profile, queue, positionMs, name)

    suspend fun updateSavedPlaybackQueuePosition(id: String, sceneId: String, positionMs: Long) =
        preferences.updateSavedPlaybackQueuePosition(id, sceneId, positionMs)

    suspend fun deleteSavedPlaybackQueue(id: String) = preferences.deleteSavedPlaybackQueue(id)

    suspend fun saveBrowseFilterState(state: StashPersistedBrowseFilterState) =
        preferences.saveBrowseFilterState(state)

    suspend fun saveSearchFilterState(state: StashPersistedSearchFilterState) =
        preferences.saveSearchFilterState(state)

    suspend fun saveExploreFilterState(state: StashPersistedExploreFilterState) =
        preferences.saveExploreFilterState(state)

    suspend fun saveRecentBrowseVideoFilter(filterState: StashVideoFilterState) =
        preferences.saveRecentBrowseVideoFilter(filterState)

    suspend fun saveRecentSearchVideoFilter(filterState: StashVideoFilterState) =
        preferences.saveRecentSearchVideoFilter(filterState)

    suspend fun saveRecentExploreVideoFilter(filterState: StashVideoFilterState) =
        preferences.saveRecentExploreVideoFilter(filterState)

    suspend fun saveRecentGalleryFilter(filterState: StashGalleryFilterState) =
        preferences.saveRecentGalleryFilter(filterState)

    suspend fun saveRecentImageFilter(filterState: StashImageFilterState) =
        preferences.saveRecentImageFilter(filterState)
}
