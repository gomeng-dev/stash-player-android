package gomeng.dev.stashplayer.core.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StashLocalLibraryDao {
    @Query("UPDATE local_favorite_scenes SET title = :title WHERE sceneId = :sceneId AND title != :title")
    suspend fun updateFavoriteTitle(sceneId: String, title: String)

    @Query("UPDATE local_scene_list_items SET title = :title WHERE sceneId = :sceneId AND title != :title")
    suspend fun updateListTitles(sceneId: String, title: String)

    @Query("UPDATE local_shorts_interactions SET tagIdsSnapshot = :tags WHERE sceneId = :sceneId AND tagIdsSnapshot != :tags")
    suspend fun updateShortsTags(sceneId: String, tags: String)

    @Query("SELECT sceneId FROM local_favorite_scenes ORDER BY updatedAt DESC, createdAt DESC")
    fun observeFavoriteSceneIds(): Flow<List<String>>

    @Query("SELECT * FROM local_favorite_scenes ORDER BY updatedAt DESC, createdAt DESC")
    fun observeFavoriteScenes(): Flow<List<LocalFavoriteSceneEntity>>

    @Query("SELECT * FROM local_favorite_scenes WHERE sceneId = :sceneId")
    suspend fun favoriteScene(sceneId: String): LocalFavoriteSceneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteScene(scene: LocalFavoriteSceneEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingFavorite(scene: LocalFavoriteSceneEntity): Long

    @Query("DELETE FROM local_favorite_scenes WHERE sceneId = :sceneId AND createdAt = :addedAt")
    suspend fun deleteFavoriteAt(sceneId: String, addedAt: Long): Int

    @Query("DELETE FROM local_favorite_scenes WHERE sceneId = :sceneId")
    suspend fun deleteFavoriteScene(sceneId: String)

    @Query("DELETE FROM local_favorite_scenes WHERE sceneId IN (:sceneIds)")
    suspend fun deleteFavoriteScenes(sceneIds: List<String>)

    @Query("SELECT sceneId FROM local_scene_list_items WHERE listType = :listType ORDER BY position DESC, updatedAt DESC, createdAt DESC")
    fun observeSceneListIds(listType: String): Flow<List<String>>

    @Query("SELECT * FROM local_scene_list_items WHERE listType = :listType ORDER BY position DESC, updatedAt DESC, createdAt DESC")
    fun observeSceneListItems(listType: String): Flow<List<LocalSceneListItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneListItem(item: LocalSceneListItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingSceneListItem(item: LocalSceneListItemEntity): Long

    @Query("SELECT * FROM local_scene_list_items WHERE listType = :listType AND sceneId = :sceneId")
    suspend fun sceneListItem(listType: String, sceneId: String): LocalSceneListItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSceneListItems(items: List<LocalSceneListItemEntity>)

    @Query("""
        UPDATE local_scene_list_items SET durationText = :durationText, progress = :progress
        WHERE listType = :listType AND sceneId = :sceneId AND position = :openedAt
    """)
    suspend fun updateSceneVisitProgress(
        listType: String, sceneId: String, openedAt: Long, durationText: String, progress: Float,
    ): Int

    @Query("DELETE FROM local_scene_list_items WHERE listType = :listType AND sceneId = :sceneId")
    suspend fun deleteSceneListItem(listType: String, sceneId: String)

    @Query("DELETE FROM local_scene_list_items WHERE listType = :listType AND sceneId = :sceneId AND createdAt = :addedAt")
    suspend fun deleteSceneListItemAddedAt(listType: String, sceneId: String, addedAt: Long): Int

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
