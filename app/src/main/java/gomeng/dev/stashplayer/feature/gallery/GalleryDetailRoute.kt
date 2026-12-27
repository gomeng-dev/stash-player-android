package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun GalleryDetailRoute(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    onNavigateBack: () -> Unit,
    onOpenPhoto: (GalleryPhotoSession) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = LocalStashSession.current.active
    val currentProfile by rememberUpdatedState(profile)
    val routeState: GalleryDetailRouteStateViewModel = viewModel()
    DisposableEffect(Unit) {
        onDispose { routeState.clearTransientLoading() }
    }
    LaunchedEffect(galleryId) {
        routeState.ensureGallery(galleryId)
    }
    val scope = rememberCoroutineScope()
    var reloadToken by routeState::reloadToken
    var requestSerial by routeState::requestSerial
    var pageState by routeState::pageState
    val detailGridFirstVisibleItemIndex = routeState.detailGridFirstVisibleItemIndex
    val detailGridFirstVisibleItemScrollOffset = routeState.detailGridFirstVisibleItemScrollOffset

    fun loadPage(page: Int, reset: Boolean = false) {
        val activeProfile = profile ?: return
        if (!reset && pageState.isLoading) return
        val requestId = requestSerial + 1L
        requestSerial = requestId
        val activePageSize = pageState.pageSize
        pageState = if (reset) {
            StashGalleryImageGridPageState.initial(galleryId)
                .copy(
                    pageSize = activePageSize,
                    gallery = pageState.gallery,
                    galleryDetail = pageState.galleryDetail,
                )
                .loading()
        } else {
            pageState.loading()
        }
        val source = routeState.photoSource?.takeUnless { reset } ?: GalleryPhotoSource(activePageSize) { number ->
            StashGraphQlClient(activeProfile).findGalleryImagesPage(
                galleryId = galleryId,
                perPage = activePageSize,
                page = number,
                sort = "title",
                direction = StashSortDirection.Asc,
            )
        }.also { routeState.photoSource = it }
        scope.launch {
            runCatching {
                val detail = if (page == 1) StashGraphQlClient(activeProfile).findGalleryDetail(galleryId) else pageState.galleryDetail
                detail to source.load(page)
            }.onSuccess { (detail, result) ->
                if (requestSerial != requestId || currentProfile != activeProfile || routeState.photoSource !== source) {
                    return@onSuccess
                }
                pageState = pageState.withGalleryDetail(detail).withWindow(result)
            }.onFailure { throwable ->
                if (throwable is CancellationException) throw throwable
                if (requestSerial != requestId || currentProfile != activeProfile || routeState.photoSource !== source) {
                    return@onFailure
                }
                pageState = pageState.failed(
                    redactStashCredentialText(throwable.message ?: stashString(R.string.gallery_detail_load_failed_message)),
                )
            }
        }
    }

    LaunchedEffect(galleryId, profile, reloadToken) {
        if (profile == null) {
            routeState.lastDetailResetLoadKey = null
            routeState.photoSource = null
            pageState = StashGalleryImageGridPageState.initial(galleryId)
                .copy(pageSize = GALLERY_IMAGE_GRID_DEFAULT_PAGE_SIZE)
        } else {
            val resetLoadKey = GalleryDetailRouteResetLoadKey(
                profile = profile,
                galleryId = galleryId,
                pageSize = pageState.pageSize,
                reloadToken = reloadToken,
            )
            if (routeState.lastDetailResetLoadKey != resetLoadKey || pageState.totalCount == null) {
                routeState.lastDetailResetLoadKey = resetLoadKey
                loadPage(page = 1, reset = true)
            }
        }
    }

    val detailWindow = routeState.photoSource?.window
    LaunchedEffect(detailWindow) {
        if (detailWindow != null && !pageState.isLoading && pageState.totalCount != null) {
            pageState = pageState.withWindow(detailWindow)
        }
    }

    GalleryDetailContent(
        galleryId = galleryId,
        isFoldLikeLayout = isFoldLikeLayout,
        pageState = pageState,
        serverProfile = profile,
        initialGridFirstVisibleItemIndex = detailGridFirstVisibleItemIndex,
        initialGridFirstVisibleItemScrollOffset = detailGridFirstVisibleItemScrollOffset,
        modifier = modifier,
        onGridScrollPositionChange = { index, offset -> routeState.updateDetailGridScroll(index, offset) },
        onNavigateBack = onNavigateBack,
        onRetry = {
            if (pageState.images.isEmpty()) {
                reloadToken++
            } else if (!pageState.isLoading) {
                loadPage(pageState.nextPage)
            }
        },
        onLoadMore = {
            if (!pageState.isLoading && pageState.hasMore) {
                loadPage(pageState.nextPage)
            }
        },
        onOpenPhoto = { index ->
            val source = routeState.photoSource
            if (source != null && profile != null && index in 0 until source.window.total) {
                onOpenPhoto(GalleryPhotoSession(source, profile, index, galleryId) {
                    routeState.photoSource === source
                })
            }
        },
        onOpenScene = onOpenScene,
        onOpenGallery = onOpenGallery,
        onOpenSettings = onOpenSettings,
    )
}
