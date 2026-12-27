package gomeng.dev.stashplayer.core.local

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import java.util.concurrent.TimeUnit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsInteractionOutcome
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedBrowseFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.StashPersistedSearchFilterState
import gomeng.dev.stashplayer.core.model.StashSavedFilterRef
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedBrowseFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedExploreFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashPersistedSearchFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashVideoFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashGalleryFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashImageFilterState
import gomeng.dev.stashplayer.core.model.mergeRecentExploreVideoFilters
import gomeng.dev.stashplayer.core.model.normalizeStashVideoFilterText
import gomeng.dev.stashplayer.core.model.promoteStashRecentGalleryFilter
import gomeng.dev.stashplayer.core.model.promoteStashRecentImageFilter
import gomeng.dev.stashplayer.core.model.promoteStashRecentVideoFilter
import gomeng.dev.stashplayer.core.model.toGallerySavedFilterPayload
import gomeng.dev.stashplayer.core.model.toImageSavedFilterPayload
import gomeng.dev.stashplayer.core.model.toSavedFilterPayload
import gomeng.dev.stashplayer.core.model.toRecentGalleryFilterSnapshot
import gomeng.dev.stashplayer.core.model.toRecentImageFilterSnapshot
import gomeng.dev.stashplayer.core.model.withSavedFilterReference
import gomeng.dev.stashplayer.core.model.withGeneratedStashRandomShuffleSeedIfNeeded
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.player.PlayerPlaybackQueue
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString

private val LOCAL_DATABASE_NAME = "stash-local-library.db"
private val LOCAL_RECENT_FILTER_LIMIT = 5

private val Context.stashLocalFilterDataStore by preferencesDataStore(name = "stash_local_filter_state")

// ponytail: DataStore rewrites the file on edits; move snapshots to Room if large libraries make this noticeable.
private val Context.savedPlaybackQueuesDataStore by preferencesDataStore(name = "stash_saved_playback_queues")

private fun StashServerProfile.savedPlaybackQueuesPrefix() = "queue_${localStorageScope()}_"

data class SavedPlaybackQueue(
    val id: String,
    val savedAt: Long,
    val queue: PlayerPlaybackQueue,
    val positionMs: Long,
)

enum class LocalSceneListType(val id: String, val label: String) {
    Queue("queue", stashString(R.string.auto_kr_0004)),
    WatchLater("watch_later", stashString(R.string.auto_kr_0016)),
    PlaybackHistory("playback_history", "최근 재생 기록"),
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

@Entity(tableName = "local_favorite_scenes")
data class LocalFavoriteSceneEntity(
    @PrimaryKey val sceneId: String,
    val title: String,
    val studio: String,
    val durationText: String,
    val thumbnailUrl: String?,
    val progress: Float,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "local_scene_list_items", primaryKeys = ["listType", "sceneId"])
data class LocalSceneListItemEntity(
    val listType: String,
    val sceneId: String,
    val title: String,
    val studio: String,
    val durationText: String,
    val thumbnailUrl: String?,
    val progress: Float,
    val position: Long,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "local_saved_video_filters")
data class LocalSavedVideoFilterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serializedFilter: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "local_saved_gallery_filters")
data class LocalSavedGalleryFilterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serializedFilter: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "local_saved_image_filters")
data class LocalSavedImageFilterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val serializedFilter: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "local_shorts_interactions")
data class LocalShortsInteractionEntity(
    @PrimaryKey val sceneId: String,
    val explicitFeedback: String,
    val impressionCount: Int,
    val completedCount: Int,
    val skipCount: Int,
    val replayCount: Int,
    val totalWatchMs: Long,
    val lastProgress: Float,
    val tagIdsSnapshot: String,
    val studioSnapshot: String?,
    val updatedAt: Long,
)

@Dao
interface StashLocalLibraryDao {
    @Query("SELECT sceneId FROM local_favorite_scenes ORDER BY updatedAt DESC")
    fun observeFavoriteSceneIds(): Flow<List<String>>

    @Query("SELECT * FROM local_favorite_scenes ORDER BY updatedAt DESC")
    fun observeFavoriteScenes(): Flow<List<LocalFavoriteSceneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteScene(scene: LocalFavoriteSceneEntity)

    @Query("DELETE FROM local_favorite_scenes WHERE sceneId = :sceneId")
    suspend fun deleteFavoriteScene(sceneId: String)

    @Query("DELETE FROM local_favorite_scenes WHERE sceneId IN (:sceneIds)")
    suspend fun deleteFavoriteScenes(sceneIds: List<String>)

    @Query("SELECT sceneId FROM local_scene_list_items WHERE listType = :listType ORDER BY position DESC, updatedAt DESC")
    fun observeSceneListIds(listType: String): Flow<List<String>>

    @Query("SELECT * FROM local_scene_list_items WHERE listType = :listType ORDER BY position DESC, updatedAt DESC")
    fun observeSceneListItems(listType: String): Flow<List<LocalSceneListItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneListItem(item: LocalSceneListItemEntity)

    @Query("DELETE FROM local_scene_list_items WHERE listType = :listType AND sceneId = :sceneId")
    suspend fun deleteSceneListItem(listType: String, sceneId: String)

    @Query("DELETE FROM local_scene_list_items WHERE sceneId IN (:sceneIds)")
    suspend fun deleteSceneListItemsForScenes(sceneIds: List<String>)

    @Query("DELETE FROM local_shorts_interactions WHERE sceneId IN (:sceneIds)")
    suspend fun deleteShortsInteractionsForScenes(sceneIds: List<String>)

    @Query("DELETE FROM local_scene_list_items WHERE listType = :listType")
    suspend fun clearSceneList(listType: String)

    @Query("DELETE FROM local_scene_list_items WHERE listType = :listType AND sceneId NOT IN (SELECT sceneId FROM local_scene_list_items WHERE listType = :listType ORDER BY position DESC, updatedAt DESC LIMIT :limit)")
    suspend fun trimSceneListToLimit(listType: String, limit: Int)

    @Query("SELECT COUNT(*) FROM local_scene_list_items WHERE listType = :listType")
    suspend fun sceneListCount(listType: String): Int

    @Query("SELECT * FROM local_saved_video_filters ORDER BY updatedAt DESC")
    fun observeSavedVideoFilters(): Flow<List<LocalSavedVideoFilterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedVideoFilter(filter: LocalSavedVideoFilterEntity)

    @Query("DELETE FROM local_saved_video_filters WHERE id = :id")
    suspend fun deleteSavedVideoFilter(id: String)

    @Query("SELECT * FROM local_saved_gallery_filters ORDER BY updatedAt DESC")
    fun observeSavedGalleryFilters(): Flow<List<LocalSavedGalleryFilterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedGalleryFilter(filter: LocalSavedGalleryFilterEntity)

    @Query("DELETE FROM local_saved_gallery_filters WHERE id = :id")
    suspend fun deleteSavedGalleryFilter(id: String)

    @Query("SELECT * FROM local_saved_image_filters ORDER BY updatedAt DESC")
    fun observeSavedImageFilters(): Flow<List<LocalSavedImageFilterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedImageFilter(filter: LocalSavedImageFilterEntity)

    @Query("DELETE FROM local_saved_image_filters WHERE id = :id")
    suspend fun deleteSavedImageFilter(id: String)

    @Query("SELECT * FROM local_shorts_interactions ORDER BY updatedAt DESC")
    fun observeShortsInteractions(): Flow<List<LocalShortsInteractionEntity>>

    @Query("SELECT * FROM local_shorts_interactions WHERE sceneId = :sceneId")
    suspend fun shortsInteraction(sceneId: String): LocalShortsInteractionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertShortsInteraction(interaction: LocalShortsInteractionEntity)

    @Query("DELETE FROM local_shorts_interactions")
    suspend fun clearShortsInteractions()
}

@Database(
    entities = [
        LocalFavoriteSceneEntity::class,
        LocalSceneListItemEntity::class,
        LocalSavedVideoFilterEntity::class,
        LocalSavedGalleryFilterEntity::class,
        LocalSavedImageFilterEntity::class,
        LocalShortsInteractionEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class StashLocalDatabase : RoomDatabase() {
    abstract fun localLibraryDao(): StashLocalLibraryDao

    companion object {
        private val databases = mutableMapOf<String, StashLocalDatabase>()

        // Release idle SQLite handles when switching between profiles.
        @androidx.annotation.OptIn(androidx.room.ExperimentalRoomApi::class)
        @Synchronized
        internal fun get(context: Context, name: String): StashLocalDatabase = databases.getOrPut(name) {
            Room.databaseBuilder(context.applicationContext, StashLocalDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .setAutoCloseTimeout(1, TimeUnit.MINUTES)
                .build()
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_shorts_interactions (
                        sceneId TEXT NOT NULL PRIMARY KEY,
                        explicitFeedback TEXT NOT NULL,
                        impressionCount INTEGER NOT NULL,
                        completedCount INTEGER NOT NULL,
                        skipCount INTEGER NOT NULL,
                        replayCount INTEGER NOT NULL,
                        totalWatchMs INTEGER NOT NULL,
                        lastProgress REAL NOT NULL,
                        tagIdsSnapshot TEXT NOT NULL,
                        studioSnapshot TEXT,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_saved_gallery_filters (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        serializedFilter TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS local_saved_image_filters (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        serializedFilter TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}

private val legacyOwnerKey = stringPreferencesKey("legacy_library_owner")

internal data class LibraryStorage(val id: String, val legacy: Boolean) {
    val databaseName = if (legacy) LOCAL_DATABASE_NAME else "stash-local-library-$id.db"
    val prefix = if (legacy) "" else "${id}_"
}

// Pin the old unscoped files before showing setup or allowing profile edits.
// A signed-out upgrade has no safe owner. Never assign it on a later login.
internal suspend fun Context.libraryStorage(profile: StashServerProfile?): LibraryStorage {
    val id = profile?.localStorageScope()
    val prefs = applicationContext.stashLocalFilterDataStore.edit { it.pinLegacyLibrary(id) }
    return LibraryStorage(id ?: "offline", legacy = prefs.ownsLegacyLibrary(id))
}

internal fun MutablePreferences.pinLegacyLibrary(id: String?) {
    if (this[legacyOwnerKey] == null) this[legacyOwnerKey] = id ?: "unassigned"
}

internal fun Preferences.ownsLegacyLibrary(id: String?): Boolean =
    id != null && id == this[legacyOwnerKey]

internal class StashLocalLibraryRepository(context: Context, val storage: LibraryStorage) {
    private val appContext = context.applicationContext
    private val dao = StashLocalDatabase.get(appContext, storage.databaseName).localLibraryDao()
    private val keys = LocalFilterKeys(storage.prefix)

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

    suspend fun setFavorite(scene: SceneCardModel, isFavorite: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        if (isFavorite) {
            dao.upsertFavoriteScene(scene.toFavoriteEntity(nowMillis))
        } else {
            dao.deleteFavoriteScene(scene.id)
        }
    }

    suspend fun setWatchLater(scene: SceneCardModel, isInWatchLater: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        if (isInWatchLater) {
            dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.WatchLater, nowMillis))
        } else {
            dao.deleteSceneListItem(LocalSceneListType.WatchLater.id, scene.id)
        }
    }

    suspend fun addToQueue(scene: SceneCardModel, nowMillis: Long = System.currentTimeMillis()) {
        dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.Queue, nowMillis))
    }

    suspend fun recordPlaybackHistory(scene: SceneCardModel, nowMillis: Long = System.currentTimeMillis()) {
        dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.PlaybackHistory, nowMillis))
        dao.trimSceneListToLimit(LocalSceneListType.PlaybackHistory.id, localPlaybackHistoryDisplayLimit())
    }

    suspend fun addAllToQueue(scenes: List<SceneCardModel>, nowMillis: Long = System.currentTimeMillis()) {
        scenes.distinctBy { it.id }.forEachIndexed { index, scene ->
            dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.Queue, nowMillis - index))
        }
    }

    suspend fun removeFromQueue(sceneId: String) {
        dao.deleteSceneListItem(LocalSceneListType.Queue.id, sceneId)
    }

    suspend fun removeFromWatchLater(sceneId: String) {
        dao.deleteSceneListItem(LocalSceneListType.WatchLater.id, sceneId)
    }

    suspend fun clearQueue() {
        dao.clearSceneList(LocalSceneListType.Queue.id)
    }

    suspend fun queueSceneCount(): Int = dao.sceneListCount(LocalSceneListType.Queue.id)

    suspend fun restoreQueue(scenes: List<SceneCardModel>, nowMillis: Long = System.currentTimeMillis()) {
        scenes.distinctBy { it.id }.forEachIndexed { index, scene ->
            dao.upsertSceneListItem(scene.toListItemEntity(LocalSceneListType.Queue, nowMillis - index))
        }
    }

    suspend fun removeScenesFromLocalSnapshots(sceneIds: Collection<String>) {
        val ids = sceneIds.distinct()
        if (ids.isEmpty()) return
        dao.deleteFavoriteScenes(ids)
        dao.deleteSceneListItemsForScenes(ids)
        dao.deleteShortsInteractionsForScenes(ids)
        appContext.stashLocalFilterDataStore.edit { prefs ->
            prefs[keys.CompletedScenes]?.let { prefs[keys.CompletedScenes] = it - ids.toSet() }
        }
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

    // Feedback and a view completion can update the same Room row in the same frame.
    private val shortsWrites = Mutex()

    suspend fun recordShortsInteraction(
        scene: SceneCardModel,
        outcome: ShortsInteractionOutcome,
        watchMs: Long,
        progress: Float,
        nowMillis: Long = System.currentTimeMillis(),
    ) = shortsWrites.withLock {
        val existing = dao.shortsInteraction(scene.id)
        val currentFeedback = ShortsExplicitFeedback.fromStorageValue(existing?.explicitFeedback)
        val updated = (existing ?: scene.toShortsInteractionEntity(nowMillis)).copy(
            explicitFeedback = currentFeedback.storageValue,
            impressionCount = (existing?.impressionCount ?: 0) + 1,
            completedCount = (existing?.completedCount ?: 0) + if (outcome == ShortsInteractionOutcome.Completed) 1 else 0,
            skipCount = (existing?.skipCount ?: 0) + if (outcome == ShortsInteractionOutcome.Skipped || outcome == ShortsInteractionOutcome.PlaybackError) 1 else 0,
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
    ) = shortsWrites.withLock {
        val existing = dao.shortsInteraction(scene.id)
        val updated = (existing ?: scene.toShortsInteractionEntity(nowMillis)).copy(
            explicitFeedback = feedback.storageValue,
            tagIdsSnapshot = scene.tagChips.joinToString("\n") { it.id },
            studioSnapshot = scene.studio.takeIf { it.isNotBlank() },
            updatedAt = nowMillis,
        )
        dao.upsertShortsInteraction(updated)
    }

    suspend fun clearShortsRecommendationHistory() = shortsWrites.withLock {
        dao.clearShortsInteractions()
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
        val prefix = profile.savedPlaybackQueuesPrefix()
        return appContext.savedPlaybackQueuesDataStore.data.map { prefs ->
            prefs.asMap().mapNotNull { (key, value) ->
                if (!key.name.startsWith(prefix) || value !is String) return@mapNotNull null
                val savedAt = key.name.removePrefix(prefix).substringBefore('-').toLongOrNull()
                    ?: return@mapNotNull null
                val (queue, positionMs) = deserializeSavedPlaybackQueue(value) ?: return@mapNotNull null
                SavedPlaybackQueue(key.name, savedAt, queue, positionMs)
            }.sortedByDescending { it.savedAt }
        }.flowOn(Dispatchers.Default)
    }

    suspend fun savePlaybackQueueCopy(profile: StashServerProfile, queue: PlayerPlaybackQueue, positionMs: Long): Boolean {
        require(profile.localStorageScope() == storage.id)
        val prefix = profile.savedPlaybackQueuesPrefix()
        val key = stringPreferencesKey("$prefix${System.currentTimeMillis()}-${UUID.randomUUID()}")
        return appContext.savedPlaybackQueuesDataStore.edit { prefs ->
            val serialized = serializeSavedPlaybackQueue(queue, positionMs)
            require(serialized.isNotEmpty())
            prefs.saveQueueCopy(prefix, key, serialized)
        }[key] != null
    }

    suspend fun updateSavedPlaybackQueuePosition(id: String, sceneId: String, positionMs: Long) {
        require(id.startsWith("queue_${storage.id}_"))
        val key = stringPreferencesKey(id)
        appContext.savedPlaybackQueuesDataStore.edit { prefs ->
            val (queue, _) = prefs[key]?.let(::deserializeSavedPlaybackQueue) ?: return@edit
            if (queue.items.any { it.sceneId == sceneId }) {
                prefs[key] = serializeSavedPlaybackQueue(queue.withCurrent(sceneId), positionMs)
            }
        }
    }

    suspend fun deleteSavedPlaybackQueue(id: String) {
        require(id.startsWith("queue_${storage.id}_"))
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
        key: androidx.datastore.preferences.core.Preferences.Key<String>,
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

private fun LocalSavedVideoFilterEntity.toModel(): LocalSavedVideoFilter = LocalSavedVideoFilter(
    id = id,
    name = name,
    filterState = deserializeStashVideoFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun LocalSavedGalleryFilterEntity.toModel(): LocalSavedGalleryFilter = LocalSavedGalleryFilter(
    id = id,
    name = name,
    filterState = deserializeStashGalleryFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun LocalSavedImageFilterEntity.toModel(): LocalSavedImageFilter = LocalSavedImageFilter(
    id = id,
    name = name,
    filterState = deserializeStashImageFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

private fun LocalShortsInteractionEntity.toModel(): ShortsInteractionRecord = ShortsInteractionRecord(
    sceneId = sceneId,
    explicitFeedback = ShortsExplicitFeedback.fromStorageValue(explicitFeedback),
    impressionCount = impressionCount,
    completedCount = completedCount,
    skipCount = skipCount,
    replayCount = replayCount,
    totalWatchMs = totalWatchMs,
    lastProgress = lastProgress,
    tagIdsSnapshot = tagIdsSnapshot
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .toList(),
    studioSnapshot = studioSnapshot,
    updatedAt = updatedAt,
)

private fun SceneCardModel.toShortsInteractionEntity(nowMillis: Long): LocalShortsInteractionEntity = LocalShortsInteractionEntity(
    sceneId = id,
    explicitFeedback = ShortsExplicitFeedback.None.storageValue,
    impressionCount = 0,
    completedCount = 0,
    skipCount = 0,
    replayCount = 0,
    totalWatchMs = 0L,
    lastProgress = progress,
    tagIdsSnapshot = tagChips.joinToString("\n") { it.id },
    studioSnapshot = studio.takeIf { it.isNotBlank() },
    updatedAt = nowMillis,
)

private fun SceneCardModel.toFavoriteEntity(nowMillis: Long): LocalFavoriteSceneEntity = LocalFavoriteSceneEntity(
    sceneId = id,
    title = title,
    studio = studio,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
    progress = progress,
    createdAt = nowMillis,
    updatedAt = nowMillis,
)

private fun SceneCardModel.toListItemEntity(type: LocalSceneListType, nowMillis: Long): LocalSceneListItemEntity = LocalSceneListItemEntity(
    listType = type.id,
    sceneId = id,
    title = title,
    studio = studio,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
    progress = progress,
    position = nowMillis,
    createdAt = nowMillis,
    updatedAt = nowMillis,
)

private fun LocalFavoriteSceneEntity.toSceneCardModel(isInWatchLater: Boolean): SceneCardModel = SceneCardModel(
    id = sceneId,
    title = title,
    durationText = durationText,
    studio = studio,
    progress = progress,
    isInWatchLater = isInWatchLater,
    thumbnailUrl = thumbnailUrl,
)

private fun LocalSceneListItemEntity.toSceneCardModel(isInWatchLater: Boolean): SceneCardModel = SceneCardModel(
    id = sceneId,
    title = title,
    durationText = durationText,
    studio = studio,
    progress = progress,
    isInWatchLater = isInWatchLater,
    thumbnailUrl = thumbnailUrl,
)

fun List<SceneCardModel>.applyLocalFavoriteFilter(
    favoriteOnly: Boolean,
    favoriteSceneIds: Set<String>,
): List<SceneCardModel> = if (favoriteOnly) {
    filter { it.id in favoriteSceneIds }
} else {
    this
}

fun String?.scrubLocalCredentialQueryParameters(): String? = this?.replace(
    Regex("([?&])apikey=[^&#]*", RegexOption.IGNORE_CASE),
    "$1",
)?.replace("&&", "&")
    ?.replace("?&", "?")
    ?.replace(Regex("[?&](#|$)"), "$1")
