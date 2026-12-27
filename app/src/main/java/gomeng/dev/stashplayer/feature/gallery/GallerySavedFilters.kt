package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.local.appliedFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.ui.components.StashGallerySavedFilterSheet
import gomeng.dev.stashplayer.core.ui.components.StashImageSavedFilterSheet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun StashGalleryGridPageState.savedConditions() = galleryFilter.copy(savedQuery = query)

internal fun StashGalleryGlobalImageGridPageState.savedConditions() = imageFilter.copy(savedQuery = query)

// A stored query belongs to the search box. Never send it as a title or other entity filter.
internal fun StashGalleryGridPageState.applyConditions(snapshot: StashGalleryFilterState): StashGalleryGridPageState {
    val filter = snapshot.copy(savedQuery = "")
    val updated = if (filter == galleryFilter) this else withGalleryFilter(filter)
    return if (snapshot.savedQuery == query) updated else updated.withQuery(snapshot.savedQuery)
}

internal fun StashGalleryGlobalImageGridPageState.applyConditions(snapshot: StashImageFilterState): StashGalleryGlobalImageGridPageState {
    val filter = snapshot.copy(savedQuery = "")
    val updated = if (filter == imageFilter) this else withImageFilter(filter)
    return if (snapshot.savedQuery == query) updated else updated.withQuery(snapshot.savedQuery)
}

@Composable
internal fun GallerySavedFilters(
    state: GalleryRouteStateViewModel,
    onApplyGallery: (StashGalleryFilterState) -> Unit,
    onApplyPhotos: (StashImageFilterState) -> Unit,
) {
    val repository = LocalStashSession.current.library
    val scope = rememberCoroutineScope()
    var feedback by remember(state.showSavedFilterSheet, state.showSavedImageFilterSheet) { mutableStateOf<Int?>(null) }
    var writing by remember(repository) { mutableStateOf(false) }

    fun persist(deleting: Boolean = false, write: suspend () -> Unit) {
        if (writing) return
        writing = true
        scope.launch {
            try {
                write()
                feedback = if (deleting) R.string.gallery_renewal_deleted else R.string.gallery_renewal_saved
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                feedback = if (deleting) R.string.auto_kr_0411 else R.string.gallery_renewal_save_failed
            } finally {
                writing = false
            }
        }
    }

    if (state.showSavedFilterSheet) {
        val saved by repository.savedGalleryFilters.collectAsStateWithLifecycle(initialValue = emptyList())
        val recent by repository.recentGalleryFilters.collectAsStateWithLifecycle(initialValue = emptyList())
        fun save(name: String, filter: StashGalleryFilterState) = persist {
            repository.saveGalleryFilter(name, filter, overwriteExisting = false)
            state.savedGalleryFilterName = ""
        }
        StashGallerySavedFilterSheet(
            savedFilters = saved,
            recentFilters = recent,
            currentFilter = state.pageState.savedConditions(),
            savedFilterName = state.savedGalleryFilterName,
            onSavedFilterNameChange = { state.savedGalleryFilterName = it },
            onApplyRecentFilter = onApplyGallery,
            onApplySavedFilter = { onApplyGallery(it.appliedFilterState()) },
            onSaveCurrentFilter = ::save,
            onQuickSaveCurrentFilter = ::save,
            onDeleteSavedFilter = { row -> persist(deleting = true) { repository.deleteSavedGalleryFilter(row.id) } },
            onDismiss = { state.showSavedFilterSheet = false },
            feedback = feedback?.let { stringResource(it) },
        )
    }
    if (state.showSavedImageFilterSheet) {
        val saved by repository.savedImageFilters.collectAsStateWithLifecycle(initialValue = emptyList())
        val recent by repository.recentImageFilters.collectAsStateWithLifecycle(initialValue = emptyList())
        fun save(name: String, filter: StashImageFilterState) = persist {
            repository.saveImageFilter(name, filter, overwriteExisting = false)
            state.savedImageFilterName = ""
        }
        StashImageSavedFilterSheet(
            savedFilters = saved,
            recentFilters = recent,
            currentFilter = state.imagePageState.savedConditions(),
            savedFilterName = state.savedImageFilterName,
            onSavedFilterNameChange = { state.savedImageFilterName = it },
            onApplyRecentFilter = onApplyPhotos,
            onApplySavedFilter = { onApplyPhotos(it.appliedFilterState()) },
            onSaveCurrentFilter = ::save,
            onQuickSaveCurrentFilter = ::save,
            onDeleteSavedFilter = { row -> persist(deleting = true) { repository.deleteSavedImageFilter(row.id) } },
            onDismiss = { state.showSavedImageFilterSheet = false },
            feedback = feedback?.let { stringResource(it) },
        )
    }
}
