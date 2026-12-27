package gomeng.dev.stashplayer.core.network

internal val VERSION_QUERY = """
    query Version { version { version } }
"""

internal val SERVER_LIBRARY_SETTINGS_QUERY = """
    query ServerLibrarySettings {
      configuration {
        general {
          createGalleriesFromFolders
          stashes { path }
        }
        defaults {
          scan {
            rescan
            scanGenerateCovers
            scanGeneratePreviews
            scanGenerateImagePreviews
            scanGenerateSprites
            scanGeneratePhashes
            scanGenerateThumbnails
            scanGenerateImagePhashes
            scanGenerateClipPreviews
          }
        }
        ui
      }
    }
"""

internal val CONFIGURE_GENERAL_MUTATION = """
    mutation ConfigureGeneral(${'$'}input: ConfigGeneralInput!) {
      configureGeneral(input: ${'$'}input) {
        createGalleriesFromFolders
      }
    }
"""

internal val METADATA_SCAN_MUTATION = """
    mutation MetadataScan(${'$'}input: ScanMetadataInput!) {
      metadataScan(input: ${'$'}input)
    }
"""

internal val CONFIGURE_UI_SETTING_MUTATION = """
    mutation ConfigureUISetting(${'$'}key: String!, ${'$'}value: Any) {
      configureUISetting(key: ${'$'}key, value: ${'$'}value)
    }
"""

internal val DIRECTORY_QUERY = """
    query Directory(${'$'}path: String!) {
      directory(path: ${'$'}path) {
        path
        parent
        directories
      }
    }
"""

internal val STASH_TAG_METADATA_GENERATE_MUTATION = """
    mutation MetadataGenerate(${'$'}input: GenerateMetadataInput!) {
      metadataGenerate(input: ${'$'}input)
    }
"""

internal val FIND_JOB_QUERY = """
    query FindJob(${'$'}input: FindJobInput!) {
      findJob(input: ${'$'}input) {
        id
        status
      }
    }
"""

internal val JOB_QUEUE_QUERY = """
    query JobQueue {
      jobQueue {
        id
        status
        description
        progress
        subTasks
        error
      }
    }
"""

internal val FIND_SCENES_QUERY = """
    query FindScenes(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!, ${'$'}sceneFilter: SceneFilterType) {
      findScenes(filter: { per_page: ${'$'}perPage, page: ${'$'}page, sort: ${'$'}sort, direction: ${'$'}direction, q: ${'$'}q }, scene_filter: ${'$'}sceneFilter) {
        count
        scenes {
          id
          title
          date
          rating100
          resume_time
          play_count
          studio { name }
          files {
            ... on VideoFile {
              duration
              width
              height
              path
              basename
            }
          }
          paths { screenshot preview webp sprite }
          tags { id name }
        }
      }
    }
"""

internal val FIND_GALLERIES_QUERY = """
    query FindGalleries(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!, ${'$'}galleryFilter: GalleryFilterType) {
      findGalleries(filter: { per_page: ${'$'}perPage, page: ${'$'}page, q: ${'$'}q, sort: ${'$'}sort, direction: ${'$'}direction }, gallery_filter: ${'$'}galleryFilter) {
        count
        galleries {
          id
          title
          date
          rating100
          image_count
          details
          organized
          studio { name }
          tags { id name }
          performers { id name }
          scenes { id title }
          folder { path basename }
          files {
            path
            basename
            size
          }
          paths { cover preview }
        }
      }
    }
"""

internal val FIND_GALLERY_IMAGES_QUERY = """
    query FindGalleryImages(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!, ${'$'}imageFilter: ImageFilterType) {
      findImages(filter: { per_page: ${'$'}perPage, page: ${'$'}page, q: ${'$'}q, sort: ${'$'}sort, direction: ${'$'}direction }, image_filter: ${'$'}imageFilter) {
        count
        images {
          id
          title
          date
          rating100
          details
          photographer
          organized
          o_counter
          paths { thumbnail preview image }
          visual_files {
            ... on ImageFile {
              path
              basename
              width
              height
              size
            }
          }
          studio { name }
          tags { id name }
          performers { id name }
          galleries { id title }
        }
      }
    }
"""

internal val FIND_GALLERY_DETAIL_QUERY = """
    query FindGalleryDetail(${'$'}id: ID!) {
      findGallery(id: ${'$'}id) {
        id
        title
        date
        rating100
        image_count
        details
        code
        photographer
        organized
        studio { name }
        tags { id name }
        performers { id name }
        scenes { id title }
        folder { path basename }
        files {
          path
          basename
          size
        }
        chapters {
          id
          title
          image_index
        }
        paths { cover preview }
      }
    }
"""

internal val FIND_SCENE_QUERY = """
    query FindScene(${'$'}id: ID!) {
      findScene(id: ${'$'}id) {
        id
        title
        rating100
        resume_time
        play_count
        o_counter
        studio { name }
        files {
          ... on VideoFile {
            duration
            width
            height
            path
            basename
          }
        }
        paths { stream screenshot vtt sprite caption }
        captions { language_code caption_type }
        tags { id name }
        sceneStreams { url mime_type label }
      }
    }
"""

internal val FIND_TAGS_QUERY = """
    query FindTags(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!) {
      findTags(filter: { per_page: ${'$'}perPage, page: ${'$'}page, q: ${'$'}q, sort: ${'$'}sort, direction: ${'$'}direction }) {
        count
        tags {
          id
          name
        }
      }
    }
"""

internal val FIND_STUDIOS_QUERY = """
    query FindStudios(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!) {
      findStudios(filter: { per_page: ${'$'}perPage, page: ${'$'}page, q: ${'$'}q, sort: ${'$'}sort, direction: ${'$'}direction }) {
        count
        studios {
          id
          name
        }
      }
    }
"""

internal val FIND_PERFORMERS_QUERY = """
    query FindPerformers(${'$'}perPage: Int!, ${'$'}page: Int!, ${'$'}q: String, ${'$'}sort: String!, ${'$'}direction: SortDirectionEnum!) {
      findPerformers(filter: { per_page: ${'$'}perPage, page: ${'$'}page, q: ${'$'}q, sort: ${'$'}sort, direction: ${'$'}direction }) {
        count
        performers {
          id
          name
        }
      }
    }
"""

internal val ALL_TAGS_QUERY = """
    query AllTags {
      allTags {
        id
        name
        aliases
      }
    }
"""

internal val TAG_CREATE_MUTATION = """
    mutation TagCreate(${'$'}input: TagCreateInput!) {
      tagCreate(input: ${'$'}input) { id name }
    }
"""

internal val SCENE_TAGS_UPDATE_MUTATION = """
    mutation SceneTagsUpdate(${'$'}input: SceneUpdateInput!) {
      sceneUpdate(input: ${'$'}input) { id tags { id name } }
    }
"""

internal val PLUGINS_QUERY = """
    query Plugins {
      plugins {
        id
        name
        enabled
      }
    }
"""

internal val RUN_PLUGIN_OPERATION_MUTATION = """
    mutation RunPluginOperation(${'$'}pluginId: ID!, ${'$'}args: Map!) {
      runPluginOperation(plugin_id: ${'$'}pluginId, args: ${'$'}args)
    }
"""

internal val SAVE_ACTIVITY_MUTATION = """
    mutation SceneSaveActivity(${'$'}id: ID!, ${'$'}resume_time: Float, ${'$'}playDuration: Float) {
      sceneSaveActivity(id: ${'$'}id, resume_time: ${'$'}resume_time, playDuration: ${'$'}playDuration)
    }
"""

internal val ADD_PLAY_MUTATION = """
    mutation SceneAddPlay(${'$'}id: ID!, ${'$'}times: [Timestamp!]) {
      sceneAddPlay(id: ${'$'}id, times: ${'$'}times) { count history }
    }
"""

internal val ADD_O_MUTATION = """
    mutation SceneAddO(${'$'}id: ID!) {
      sceneAddO(id: ${'$'}id) { count history }
    }
"""

internal val SCENE_UPDATE_MUTATION = """
    mutation SceneUpdate(${'$'}input: SceneUpdateInput!) {
      sceneUpdate(input: ${'$'}input) { id rating100 o_counter }
    }
"""

internal val IMAGE_UPDATE_MUTATION = """
    mutation ImageUpdate(${'$'}input: ImageUpdateInput!) {
      imageUpdate(input: ${'$'}input) { id rating100 o_counter }
    }
"""

internal val IMAGE_INCREMENT_O_MUTATION = """
    mutation ImageIncrementO(${'$'}id: ID!) {
      imageIncrementO(id: ${'$'}id)
    }
"""

internal val IMAGE_DECREMENT_O_MUTATION = """
    mutation ImageDecrementO(${'$'}id: ID!) {
      imageDecrementO(id: ${'$'}id)
    }
"""

internal val IMAGE_RESET_O_MUTATION = """
    mutation ImageResetO(${'$'}id: ID!) {
      imageResetO(id: ${'$'}id)
    }
"""

internal val SCENES_DESTROY_MUTATION = """
    mutation ScenesDestroy(${'$'}input: ScenesDestroyInput!) {
      scenesDestroy(input: ${'$'}input)
    }
"""

internal const val SHORTS_TAG_NAME = "shorts"

internal fun findSceneQueryForTesting(): String = FIND_SCENE_QUERY

internal fun findScenesQueryForTesting(): String = FIND_SCENES_QUERY

internal fun findGalleriesQueryForTesting(): String = FIND_GALLERIES_QUERY

internal fun findGalleryImagesQueryForTesting(): String = FIND_GALLERY_IMAGES_QUERY

internal fun findGalleryDetailQueryForTesting(): String = FIND_GALLERY_DETAIL_QUERY

internal fun serverLibrarySettingsQueryForTesting(): String = SERVER_LIBRARY_SETTINGS_QUERY

internal fun configureGeneralMutationForTesting(): String = CONFIGURE_GENERAL_MUTATION

internal fun metadataScanMutationForTesting(): String = METADATA_SCAN_MUTATION

internal fun configureUiSettingMutationForTesting(): String = CONFIGURE_UI_SETTING_MUTATION

internal fun directoryQueryForTesting(): String = DIRECTORY_QUERY

internal fun stashTagMetadataGenerateMutationForTesting(): String = STASH_TAG_METADATA_GENERATE_MUTATION

internal fun findJobQueryForTesting(): String = FIND_JOB_QUERY

internal fun jobQueueQueryForTesting(): String = JOB_QUEUE_QUERY

internal fun allTagsQueryForTesting(): String = ALL_TAGS_QUERY

internal fun imageUpdateMutationForTesting(): String = IMAGE_UPDATE_MUTATION

internal fun imageIncrementOMutationForTesting(): String = IMAGE_INCREMENT_O_MUTATION

internal fun imageDecrementOMutationForTesting(): String = IMAGE_DECREMENT_O_MUTATION

internal fun imageResetOMutationForTesting(): String = IMAGE_RESET_O_MUTATION

internal fun findTagsQueryForTesting(): String = FIND_TAGS_QUERY
