package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import gomeng.dev.stashplayer.core.model.GallerySelectionState
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState

internal const val GALLERY_GRID_DEFAULT_PAGE_SIZE = 24
internal const val GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE = 60

internal data class GalleryRouteResetLoadKey(
    val profile: StashServerProfile,
    val browseMode: StashGalleryBrowseMode,
    val query: String,
    val sortOption: StashGallerySortOption,
    val sortDirection: StashSortDirection,
    val filterIdentity: String,
    val randomSeed: Int?,
    val pageSize: Int,
    val reloadToken: Long,
)

internal data class GalleryDetailRouteResetLoadKey(
    val profile: StashServerProfile,
    val galleryId: String,
    val pageSize: Int,
    val reloadToken: Long,
)

internal class GalleryRouteStateViewModel : ViewModel() {
    var photoSource by mutableStateOf<GalleryPhotoSource?>(null)
    var galleryInputText by mutableStateOf("")
    var imageInputText by mutableStateOf("")
    var browseMode by mutableStateOf(StashGalleryBrowseMode.Galleries)
    var reloadToken by mutableLongStateOf(0L)
    var imageReloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var imageRequestSerial by mutableLongStateOf(0L)
    var pageState by mutableStateOf(StashGalleryGridPageState.initial().copy(pageSize = GALLERY_GRID_DEFAULT_PAGE_SIZE))
    var imagePageState by mutableStateOf(StashGalleryGlobalImageGridPageState.initial().copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE))
    var galleryToolbarPreferencesRestored by mutableStateOf(false)
    var imageToolbarPreferencesRestored by mutableStateOf(false)
    var galleryBrowseModeRestored by mutableStateOf(false)
    var filterDraft by mutableStateOf<GalleryFilterDraft?>(null)
    var showSavedFilterSheet by mutableStateOf(false)
    var showSavedImageFilterSheet by mutableStateOf(false)
    var savedGalleryFilterName by mutableStateOf("")
    var savedImageFilterName by mutableStateOf("")
    var gallerySelectionState by mutableStateOf(GallerySelectionState())
    var previousVisibleGalleryIds by mutableStateOf(emptyList<String>())
    var lastGalleryResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)
    var lastImageResetLoadKey by mutableStateOf<GalleryRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        requestSerial += 1L
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
        imageRequestSerial += 1L
        if (imagePageState.isLoading) imagePageState = imagePageState.copy(isLoading = false)
    }
}

internal class GalleryDetailRouteStateViewModel : ViewModel() {
    var photoSource by mutableStateOf<GalleryPhotoSource?>(null)
    private var activeGalleryId: String? = null
    var reloadToken by mutableLongStateOf(0L)
    var requestSerial by mutableLongStateOf(0L)
    var detailGridFirstVisibleItemIndex by mutableIntStateOf(0)
    var detailGridFirstVisibleItemScrollOffset by mutableIntStateOf(0)
    var pageState by mutableStateOf(
        StashGalleryImageGridPageState.initial("").copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE),
    )
    var lastDetailResetLoadKey by mutableStateOf<GalleryDetailRouteResetLoadKey?>(null)

    fun clearTransientLoading() {
        requestSerial += 1L
        if (pageState.isLoading) pageState = pageState.copy(isLoading = false)
    }

    fun ensureGallery(galleryId: String) {
        if (activeGalleryId == galleryId) return
        activeGalleryId = galleryId
        photoSource = null
        reloadToken = 0L
        requestSerial += 1L
        detailGridFirstVisibleItemIndex = 0
        detailGridFirstVisibleItemScrollOffset = 0
        lastDetailResetLoadKey = null
        pageState = StashGalleryImageGridPageState.initial(galleryId)
            .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
    }

    fun updateDetailGridScroll(firstVisibleItemIndex: Int, firstVisibleItemScrollOffset: Int) {
        detailGridFirstVisibleItemIndex = firstVisibleItemIndex
        detailGridFirstVisibleItemScrollOffset = firstVisibleItemScrollOffset
    }
}
