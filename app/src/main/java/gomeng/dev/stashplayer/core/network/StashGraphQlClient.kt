package gomeng.dev.stashplayer.core.network

import gomeng.dev.stashplayer.core.model.SceneBulkDeleteResult
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.model.SceneCardTagChip
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryPage
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashImagePage
import gomeng.dev.stashplayer.core.model.StashMainTabSection
import gomeng.dev.stashplayer.core.model.StashMainTabSectionSpec
import gomeng.dev.stashplayer.core.model.StashSceneDeleteOptions
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSelectedTag
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.defaultStashMainTabSections
import java.util.Locale
import okhttp3.OkHttpClient

// Each scene and Shorts visit creates its own transport. Reuse the connection pool,
// while keeping credentials on the individual profile's requests.
private val defaultGraphQlHttpClient by lazy { OkHttpClient() }

class StashGraphQlClient(
    private val profile: StashServerProfile,
    okHttpClient: OkHttpClient = defaultGraphQlHttpClient,
) : StashPluginOperationsClient {
    private val transport = StashHttpTransport(profile, okHttpClient)

    suspend fun testConnection(): String {
        val json = execute(VERSION_QUERY)
        return parseVersionResponse(json)
    }

    suspend fun findServerLibrarySettings(): StashServerLibrarySettings {
        return parseServerLibrarySettingsResponse(execute(SERVER_LIBRARY_SETTINGS_QUERY))
    }

    suspend fun setCreateGalleriesFromFolders(enabled: Boolean): StashServerLibrarySettings {
        return parseConfigureGeneralResponse(
            execute(
                CONFIGURE_GENERAL_MUTATION,
                buildConfigureCreateGalleriesFromFoldersVariables(enabled),
            ),
        )
    }

    suspend fun setScanOptions(options: StashScanOptions) {
        parseConfigureUiSettingResponse(
            execute(
                CONFIGURE_UI_SETTING_MUTATION,
                buildConfigureScanOptionsVariables(options),
            ),
        )
    }

    suspend fun findDirectory(path: String): StashServerDirectory {
        return parseDirectoryResponse(execute(DIRECTORY_QUERY, buildDirectoryVariables(path)))
    }

    suspend fun scanMetadata(
        options: StashScanOptions = StashScanOptions(),
        paths: List<String>? = null,
    ): String {
        return parseMetadataScanResponse(
            execute(
                METADATA_SCAN_MUTATION,
                buildMetadataScanVariables(options, paths),
            ),
        )
    }

    suspend fun generateStashTagResourcesForScene(sceneId: String): String {
        return parseMetadataGenerateResponse(
            execute(
                STASH_TAG_METADATA_GENERATE_MUTATION,
                buildStashTagMetadataGenerateVariables(sceneId),
            ),
        )
    }

    suspend fun findJobStatus(jobId: String): StashJobStatus {
        return parseFindJobResponse(
            execute(
                FIND_JOB_QUERY,
                buildFindJobVariables(jobId),
            ),
            expectedJobId = jobId,
        )
    }

    suspend fun findJobQueue(): List<StashJob> = parseJobQueueResponse(execute(JOB_QUEUE_QUERY))

    suspend fun findScenes(
        perPage: Int = 25,
        page: Int = 1,
        query: String? = null,
        sort: String = "updated_at",
        direction: StashSortDirection = StashSortDirection.Desc,
        videoFilter: StashVideoFilterState = StashVideoFilterState(),
    ): List<SceneCardModel> = findSceneCardsPage(
        perPage = perPage,
        page = page,
        query = query,
        sort = sort,
        direction = direction,
        videoFilter = videoFilter,
    ).scenes

    suspend fun findSceneCardsPage(
        perPage: Int = 25,
        page: Int = 1,
        query: String? = null,
        sort: String = "updated_at",
        direction: StashSortDirection = StashSortDirection.Desc,
        videoFilter: StashVideoFilterState = StashVideoFilterState(),
    ): StashSceneCardPage {
        val variables = buildFindScenesVariables(
            perPage = perPage,
            page = page,
            query = query,
            sort = serverSortForStashVideoFilters(sort, videoFilter),
            direction = direction,
            videoFilter = videoFilter,
        )
        val parsedPage = parseFindScenesPageResponse(execute(FIND_SCENES_QUERY, variables))
        return parsedPage.copy(
            scenes = parsedPage.scenes.map { scene ->
                scene.copy(thumbnailUrl = scene.thumbnailUrl?.let(profile::authenticatedUrl))
            },
        )
    }

    suspend fun findGalleryCardsPage(
        perPage: Int = 25,
        page: Int = 1,
        query: String? = null,
        sort: String = "updated_at",
        direction: StashSortDirection = StashSortDirection.Desc,
        galleryFilter: StashGalleryFilterState = StashGalleryFilterState(),
    ): StashGalleryPage {
        val parsedPage = parseFindGalleriesPageResponse(
            execute(
                FIND_GALLERIES_QUERY,
                buildFindGalleriesVariables(
                    perPage = perPage,
                    page = page,
                    query = query,
                    sort = sort,
                    direction = direction,
                    galleryFilter = galleryFilter,
                ),
            ),
        )
        return parsedPage.copy(
            galleries = parsedPage.galleries.map { gallery ->
                gallery.copy(
                    coverUrl = gallery.coverUrl?.let(profile::authenticatedUrl),
                    previewUrl = gallery.previewUrl?.let(profile::authenticatedUrl),
                )
            },
        )
    }

    suspend fun findGalleryImagesPage(
        galleryId: String,
        perPage: Int = 50,
        page: Int = 1,
        sort: String = "title",
        direction: StashSortDirection = StashSortDirection.Asc,
    ): StashImagePage {
        val parsedPage = parseFindImagesPageResponse(
            execute(
                FIND_GALLERY_IMAGES_QUERY,
                buildFindGalleryImagesVariables(
                    galleryId = galleryId,
                    perPage = perPage,
                    page = page,
                    sort = sort,
                    direction = direction,
                ),
            ),
        )
        return parsedPage.copy(
            images = parsedPage.images.map { image ->
                image.copy(
                    thumbnailUrl = image.thumbnailUrl?.let(profile::authenticatedUrl),
                    previewUrl = image.previewUrl?.let(profile::authenticatedUrl),
                    imageUrl = image.imageUrl?.let(profile::authenticatedUrl),
                )
            },
        )
    }

    suspend fun findImagesPage(
        perPage: Int = 50,
        page: Int = 1,
        query: String? = null,
        sort: String = "title",
        direction: StashSortDirection = StashSortDirection.Asc,
        imageFilter: StashImageFilterState = StashImageFilterState(),
    ): StashImagePage {
        val parsedPage = parseFindImagesPageResponse(
            execute(
                FIND_GALLERY_IMAGES_QUERY,
                buildFindImagesVariables(
                    perPage = perPage,
                    page = page,
                    query = query,
                    sort = sort,
                    direction = direction,
                    imageFilter = imageFilter,
                ),
            ),
        )
        return parsedPage.copy(
            images = parsedPage.images.map { image ->
                image.copy(
                    thumbnailUrl = image.thumbnailUrl?.let(profile::authenticatedUrl),
                    previewUrl = image.previewUrl?.let(profile::authenticatedUrl),
                    imageUrl = image.imageUrl?.let(profile::authenticatedUrl),
                )
            },
        )
    }

    suspend fun findGalleryDetail(galleryId: String): StashGalleryDetailModel? {
        val detail = parseFindGalleryDetailResponse(
            execute(
                FIND_GALLERY_DETAIL_QUERY,
                buildFindGalleryDetailVariables(galleryId),
            ),
        ) ?: return null
        return detail.copy(
            gallery = detail.gallery.copy(
                coverUrl = detail.gallery.coverUrl?.let(profile::authenticatedUrl),
                previewUrl = detail.gallery.previewUrl?.let(profile::authenticatedUrl),
            ),
        )
    }

    suspend fun findMainTabSections(
        specs: List<StashMainTabSectionSpec> = defaultStashMainTabSections(),
    ): List<StashMainTabSection> {
        return specs.map { spec ->
            val requestedPerPage = if (spec.onlyResumable) spec.perPage.coerceAtLeast(30) else spec.perPage
            val scenes = findScenes(
                perPage = requestedPerPage,
                sort = spec.sort,
                direction = spec.direction,
            ).let { rows ->
                if (spec.onlyResumable) rows.filter { it.progress > 0f }.take(spec.perPage) else rows
            }
            StashMainTabSection(spec = spec, scenes = scenes)
        }.filter { it.shouldRender }
    }

    suspend fun findSimilarSceneRecommendations(sceneId: String, limit: Int = 10): List<SimilarSceneRecommendation> {
        val normalizedSceneId = sceneId.trim()
        if (normalizedSceneId.isBlank()) return emptyList()

        val currentScene = findScene(normalizedSceneId) ?: return emptyList()
        val safeLimit = limit.coerceIn(1, 50)
        val candidateLimit = (safeLimit * 4).coerceAtLeast(20).coerceAtMost(50)
        val currentTagIds = currentScene.tags.map { it.id }.filter { it.isNotBlank() }.distinct()
        val taggedCandidates = if (currentTagIds.isNotEmpty()) {
            val page = parseFindScenesPageResponse(
                execute(
                    FIND_SCENES_QUERY,
                    buildSimilarSceneCandidateVariables(
                        tagIds = currentTagIds,
                        perPage = candidateLimit,
                    ),
                ),
            )
            page.scenes.map { scene ->
                scene.copy(thumbnailUrl = scene.thumbnailUrl?.let(profile::authenticatedUrl))
            }
        } else {
            emptyList()
        }
        val fallbackCandidates = if (taggedCandidates.none { it.id != currentScene.id }) {
            findSceneCardsPage(perPage = (safeLimit + 1).coerceAtMost(50), sort = "updated_at").scenes
        } else {
            emptyList()
        }

        return buildSimilarRecommendationsFromSceneCards(
            currentScene = currentScene,
            candidateScenes = taggedCandidates + fallbackCandidates,
            limit = safeLimit,
        )
    }

    override suspend fun listPlugins(): List<StashPluginInfo> {
        return parseStashPluginsResponse(execute(PLUGINS_QUERY))
    }

    override suspend fun runPluginOperation(pluginId: String, args: Map<String, Any?>): String {
        return parseRunPluginOperationResponse(
            execute(
                RUN_PLUGIN_OPERATION_MUTATION,
                mapOf(
                    "pluginId" to pluginId,
                    "args" to args,
                ),
            ),
        )
    }

    suspend fun findSceneEditor(sceneId: String): StashSceneEditor =
        SceneEditorRequests(profile, transport).read(sceneId)

    suspend fun saveSceneEditor(
        original: StashSceneEditor,
        title: String,
        details: String,
        tagNames: List<String>,
    ): StashSceneEditor = SceneEditorRequests(profile, transport).save(original, title, details, tagNames)

    suspend fun findScene(sceneId: String): StashScene? {
        return parseFindSceneResponse(execute(FIND_SCENE_QUERY, mapOf("id" to sceneId)))
    }

    suspend fun suggestStashTagsForScene(
        sceneId: String,
        tagApiUrl: String = defaultStashTagApiUrl(profile),
    ): StashTagSuggestionResult {
        val scene = findScene(sceneId) ?: error("Scene $sceneId not found")
        val spriteUrl = scene.spriteImageUrl?.trim()?.takeIf { it.isNotBlank() }
            ?: throw StashTagMissingGeneratedResourceException()
        val imageDataUrl = transport.fetchDataUrl(spriteUrl, fallbackMimeType = "image/jpeg")
        val vttDataUrl = transport.fetchDataUrl(deriveStashTagThumbsVttUrl(spriteUrl), fallbackMimeType = "text/vtt")
        val response = transport.postStashTagPredict(
            tagApiUrl = tagApiUrl,
            payload = buildStashTagPredictPayload(imageDataUrl, vttDataUrl),
        )
        return StashTagSuggestionResult(
            spriteUrl = spriteUrl,
            tagApiUrl = tagApiUrl,
            predictions = parseStashTagPredictResponse(response),
        )
    }

    suspend fun applyStashTagPredictions(
        sceneId: String,
        predictions: List<StashTagPrediction>,
    ): StashTagApplyResult {
        val selectedNames = predictions.map { it.name.trim() }.filter { it.isNotBlank() }.distinct()
        if (selectedNames.isEmpty()) return StashTagApplyResult(emptyList(), emptyList())
        val scene = findScene(sceneId) ?: error("Scene $sceneId not found")
        val knownTags = parseAllTagsResponse(execute(ALL_TAGS_QUERY))
        val tagIdByNameOrAlias = knownTags.flatMap { tag ->
            (listOf(tag.name) + tag.aliases).map { key -> key.lowercase(Locale.ROOT) to tag.id }
        }.toMap().toMutableMap()
        val createdNames = mutableListOf<String>()
        val selectedIds = selectedNames.map { name ->
            val key = name.lowercase(Locale.ROOT)
            tagIdByNameOrAlias[key] ?: parseTagCreateResponse(execute(TAG_CREATE_MUTATION, buildTagCreateVariables(name))).also { tag ->
                createdNames += tag.label
                tagIdByNameOrAlias[key] = tag.id
            }.id
        }
        val existingIds = scene.tags.map { it.id }.filter { it.isNotBlank() }
        val finalTagIds = (existingIds + selectedIds).distinct()
        if (finalTagIds != existingIds) {
            val updated = parseSceneTagsUpdateResponse(
                execute(SCENE_TAGS_UPDATE_MUTATION, buildSceneTagsReplaceVariables(sceneId, finalTagIds)),
            )
            check(updated) { "Stash did not acknowledge the tag update" }
        }
        val addedNames = selectedNames.filterIndexed { index, _ -> selectedIds[index] !in existingIds }
        return StashTagApplyResult(addedTagNames = addedNames, createdTagNames = createdNames.distinct())
    }

    suspend fun findTags(
        perPage: Int = 50,
        page: Int = 1,
        query: String? = null,
    ): List<StashSelectedTag> {
        return parseFindTagsResponse(execute(FIND_TAGS_QUERY, buildFindTagsVariables(perPage, page, query)))
    }

    suspend fun findStudios(
        perPage: Int = 50,
        page: Int = 1,
        query: String? = null,
    ): List<StashSelectedEntity> {
        return parseFindStudiosResponse(execute(FIND_STUDIOS_QUERY, buildFindTagsVariables(perPage, page, query)))
    }

    suspend fun findPerformers(
        perPage: Int = 50,
        page: Int = 1,
        query: String? = null,
    ): List<StashSelectedEntity> {
        return parseFindPerformersResponse(execute(FIND_PERFORMERS_QUERY, buildFindTagsVariables(perPage, page, query)))
    }

    suspend fun findSceneEntities(
        perPage: Int = 50,
        page: Int = 1,
        query: String? = null,
    ): List<StashSelectedEntity> {
        return parseFindSceneEntitiesResponse(
            execute(
                FIND_SCENES_QUERY,
                buildFindScenesVariables(
                    perPage = perPage,
                    page = page,
                    query = query,
                    sort = "title",
                    direction = StashSortDirection.Asc,
                ),
            ),
        )
    }

    suspend fun ensureShortsTagOnScene(scene: SceneCardModel): Boolean {
        val existingShortsTag = scene.tagChips.firstOrNull { it.label.equals(SHORTS_TAG_NAME, ignoreCase = true) }
            ?: findTags(perPage = 10, query = SHORTS_TAG_NAME).firstOrNull { it.name.equals(SHORTS_TAG_NAME, ignoreCase = true) }
                ?.let { tag -> SceneCardTagChip(id = tag.id, label = tag.name) }
            ?: parseTagCreateResponse(execute(TAG_CREATE_MUTATION, buildTagCreateVariables(SHORTS_TAG_NAME)))
        if (existingShortsTag.id.isBlank()) return false
        if (scene.tagChips.any { it.id == existingShortsTag.id }) return true
        return parseSceneTagsUpdateResponse(
            execute(
                SCENE_TAGS_UPDATE_MUTATION,
                buildSceneTagUpdateVariables(
                    sceneId = scene.id,
                    existingTagIds = scene.tagChips.map { it.id },
                    shortsTagId = existingShortsTag.id,
                ),
            ),
        )
    }

    suspend fun fetchSpriteFrames(vttUrl: String): List<StashSpriteFrame> =
        transport.fetchSpriteFrames(vttUrl)

    suspend fun saveActivity(sceneId: String, resumeTimeSeconds: Double, playDurationSeconds: Double? = null) {
        val variables = buildMap<String, Any?> {
            put("id", sceneId)
            put("resume_time", resumeTimeSeconds)
            if (playDurationSeconds != null) put("playDuration", playDurationSeconds)
        }
        requireActivitySaved(execute(SAVE_ACTIVITY_MUTATION, variables))
    }

    suspend fun addPlay(sceneId: String) {
        requirePlayAdded(execute(ADD_PLAY_MUTATION, mapOf("id" to sceneId, "times" to null)))
    }

    suspend fun addO(sceneId: String): Int {
        return parseSceneAddOResponse(execute(ADD_O_MUTATION, mapOf("id" to sceneId)))
    }

    suspend fun updateSceneRating(sceneId: String, rating100: Int?): Boolean {
        return parseSceneRatingUpdateResponse(execute(SCENE_UPDATE_MUTATION, buildSceneRatingUpdateVariables(sceneId, rating100)))
    }

    suspend fun updateImageRating(imageId: String, rating100: Int?): Boolean {
        return parseImageRatingUpdateResponse(execute(IMAGE_UPDATE_MUTATION, buildImageRatingUpdateVariables(imageId, rating100)))
    }

    suspend fun incrementImageO(imageId: String): Int {
        return parseImageOCounterMutationResponse(
            execute(IMAGE_INCREMENT_O_MUTATION, mapOf("id" to imageId.trim())),
            "imageIncrementO",
        )
    }

    suspend fun decrementImageO(imageId: String): Int {
        return parseImageOCounterMutationResponse(
            execute(IMAGE_DECREMENT_O_MUTATION, mapOf("id" to imageId.trim())),
            "imageDecrementO",
        )
    }

    suspend fun resetImageO(imageId: String): Int {
        return parseImageOCounterMutationResponse(
            execute(IMAGE_RESET_O_MUTATION, mapOf("id" to imageId.trim())),
            "imageResetO",
        )
    }

    suspend fun deleteScenes(
        sceneIds: List<String>,
        deleteOptions: StashSceneDeleteOptions = StashSceneDeleteOptions(),
    ): SceneBulkDeleteResult = deleteScenesIndividually(sceneIds) { id ->
        val variables = buildScenesDestroyVariables(listOf(id), deleteOptions)
        parseScenesDestroyResponse(execute(SCENES_DESTROY_MUTATION, variables))
    }

    private suspend fun execute(query: String, variables: Map<String, Any?> = emptyMap()): String =
        transport.execute(query, variables)
}
