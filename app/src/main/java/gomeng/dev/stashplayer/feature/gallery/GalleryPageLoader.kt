package gomeng.dev.stashplayer.feature.gallery

import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryBrowseMode
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.redactStashCredentialText
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

internal fun StashGalleryGridPageState.albumRequest(profile: StashServerProfile, reload: Long) = GalleryRouteResetLoadKey(
    profile, StashGalleryBrowseMode.Galleries, query, sortOption, sortDirection,
    galleryFilter.serializeForStorage(), randomSeed, pageSize, reload,
)

internal fun StashGalleryGlobalImageGridPageState.photoRequest(profile: StashServerProfile, reload: Long) =
    GalleryRouteResetLoadKey(
        profile, StashGalleryBrowseMode.Images, query, sortOption, sortDirection,
        imageFilter.identityKey, randomSeed, pageSize, reload,
    )

/** Each tab keeps its result and scroll position. Only the visible request can publish a new page. */
internal class GalleryPageLoader(
    private val state: GalleryRouteStateViewModel,
    private val scope: CoroutineScope,
    private val profile: StashServerProfile?,
) {
    private val client = profile?.let { StashGraphQlClient(it) }
    private var pending: Job? = null

    fun cancel() {
        pending?.cancel()
        pending = null
    }

    fun loadAlbums(page: Int, reset: Boolean = false) {
        val active = profile ?: return
        val server = client ?: return
        val before = state.pageState
        if (!reset && before.isLoading) return
        val request = before.albumRequest(active, state.reloadToken)
        val serial = ++state.requestSerial
        cancel()
        state.pageState = if (reset) {
            before.copy(galleries = emptyList(), nextPage = 1, hasMore = true, totalCount = null).loading()
        } else {
            before.loading()
        }
        fun stillCurrent() = serial == state.requestSerial && state.browseMode == request.browseMode &&
            request == state.pageState.albumRequest(active, state.reloadToken)
        pending = scope.launch {
            try {
                val result = server.findGalleryCardsPage(
                    perPage = request.pageSize,
                    page = page,
                    query = request.query.ifBlank { null },
                    sort = before.serverSort,
                    direction = before.sortDirection,
                    galleryFilter = before.galleryFilter,
                )
                ensureActive()
                if (!stillCurrent()) return@launch
                state.pageState = if (page == 1) {
                    state.pageState.withFirstPage(result.galleries, result.totalCount, request.pageSize)
                } else {
                    state.pageState.withNextPage(result.galleries, result.totalCount, request.pageSize)
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                ensureActive()
                if (stillCurrent()) state.pageState = state.pageState.failed(
                    redactStashCredentialText(error.message ?: stashString(R.string.gallery_load_failed_message)),
                )
            }
        }
    }

    fun loadPhotos(page: Int, reset: Boolean = false) {
        val active = profile ?: return
        val server = client ?: return
        val before = state.imagePageState
        if (!reset && before.isLoading) return
        val request = before.photoRequest(active, state.imageReloadToken)
        val serial = ++state.imageRequestSerial
        cancel()
        state.imagePageState = if (reset) {
            before.copy(images = emptyList(), nextPage = 1, hasMore = true, totalCount = null).loading()
        } else {
            before.loading()
        }
        val source = state.photoSource?.takeUnless { reset } ?: GalleryPhotoSource(request.pageSize) { number ->
            server.findImagesPage(
                perPage = request.pageSize,
                page = number,
                query = request.query.ifBlank { null },
                sort = before.serverSort,
                direction = before.serverDirection,
                imageFilter = before.imageFilter,
            )
        }.also { state.photoSource = it }

        fun stillCurrent() = serial == state.imageRequestSerial && state.browseMode == request.browseMode &&
            source === state.photoSource && request == state.imagePageState.photoRequest(active, state.imageReloadToken)

        pending = scope.launch {
            try {
                val result = source.load(page)
                ensureActive()
                if (stillCurrent()) state.imagePageState = state.imagePageState.withWindow(result)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                ensureActive()
                if (stillCurrent()) state.imagePageState = state.imagePageState.failed(
                    redactStashCredentialText(error.message ?: stashString(R.string.gallery_global_images_load_failed_message)),
                )
            }
        }
    }
}
