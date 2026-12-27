package gomeng.dev.stashplayer.core.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.model.deserializeStashGalleryFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashImageFilterState
import gomeng.dev.stashplayer.core.model.deserializeStashVideoFilterState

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

internal fun LocalSavedVideoFilterEntity.toModel(): LocalSavedVideoFilter = LocalSavedVideoFilter(
    id = id,
    name = name,
    filterState = deserializeStashVideoFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LocalSavedGalleryFilterEntity.toModel(): LocalSavedGalleryFilter = LocalSavedGalleryFilter(
    id = id,
    name = name,
    filterState = deserializeStashGalleryFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LocalSavedImageFilterEntity.toModel(): LocalSavedImageFilter = LocalSavedImageFilter(
    id = id,
    name = name,
    filterState = deserializeStashImageFilterState(serializedFilter),
    createdAt = createdAt,
    updatedAt = updatedAt,
)

internal fun LocalShortsInteractionEntity.toModel(): ShortsInteractionRecord = ShortsInteractionRecord(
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

internal fun SceneCardModel.toShortsInteractionEntity(nowMillis: Long): LocalShortsInteractionEntity = LocalShortsInteractionEntity(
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

internal fun SceneCardModel.toFavoriteEntity(nowMillis: Long, insertedAt: Long): LocalFavoriteSceneEntity = LocalFavoriteSceneEntity(
    sceneId = id,
    title = title,
    studio = studio,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
    progress = progress,
    createdAt = insertedAt,
    updatedAt = nowMillis,
)

internal fun SceneCardModel.toListItemEntity(
    type: LocalSceneListType,
    nowMillis: Long,
    insertedAt: Long = nowMillis,
): LocalSceneListItemEntity = LocalSceneListItemEntity(
    listType = type.id,
    sceneId = id,
    title = title,
    studio = studio,
    durationText = durationText,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
    progress = progress,
    position = nowMillis,
    createdAt = insertedAt,
    updatedAt = nowMillis,
)

internal fun LocalFavoriteSceneEntity.toSceneCardModel(isInWatchLater: Boolean): SceneCardModel = SceneCardModel(
    id = sceneId,
    title = title,
    durationText = durationText,
    studio = studio,
    progress = progress,
    isInWatchLater = isInWatchLater,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
)

internal fun LocalSceneListItemEntity.toSceneCardModel(isInWatchLater: Boolean): SceneCardModel = SceneCardModel(
    id = sceneId,
    title = title,
    durationText = durationText,
    studio = studio,
    progress = progress,
    isInWatchLater = isInWatchLater,
    thumbnailUrl = thumbnailUrl.scrubLocalCredentialQueryParameters(),
)
