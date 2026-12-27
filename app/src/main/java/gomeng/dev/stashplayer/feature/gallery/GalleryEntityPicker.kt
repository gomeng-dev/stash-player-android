package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.StashEntityFilterSheet
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal sealed interface GalleryFilterField

internal data class GalleryFilterDraft(
    val field: GalleryFilterField,
    val selected: List<StashSelectedEntity>,
    val query: String = "",
)

private const val ENTITY_PAGE_SIZE = 40

private suspend fun StashGraphQlClient.lookup(
    field: GalleryFilterField,
    query: String,
): List<StashSelectedEntity> = when (field) {
    GalleryEntityFilterKind.Tags, ImageEntityFilterKind.Tags, ImageEntityFilterKind.PerformerTags ->
        findTags(perPage = ENTITY_PAGE_SIZE, query = query).map { StashSelectedEntity(it.id, it.name) }
    GalleryEntityFilterKind.Studios, ImageEntityFilterKind.Studios -> findStudios(perPage = ENTITY_PAGE_SIZE, query = query)
    GalleryEntityFilterKind.Performers, ImageEntityFilterKind.Performers -> findPerformers(perPage = ENTITY_PAGE_SIZE, query = query)
    GalleryEntityFilterKind.Scenes -> findSceneEntities(perPage = ENTITY_PAGE_SIZE, query = query)
    ImageEntityFilterKind.Galleries ->
        findGalleryCardsPage(perPage = ENTITY_PAGE_SIZE, query = query, sort = "title", direction = StashSortDirection.Asc)
            .galleries.map { StashSelectedEntity(it.id, it.title) }
    GalleryEntityFilterKind.ParentFolders -> emptyList()
}

@Composable
internal fun GalleryEntityPicker(
    state: GalleryRouteStateViewModel,
    profile: StashServerProfile?,
    onGalleryFilter: (StashGalleryFilterState) -> Unit,
    onImageFilter: (StashImageFilterState) -> Unit,
) {
    val draft = state.filterDraft ?: return
    val field = draft.field
    val typed = field == GalleryEntityFilterKind.ParentFolders
    val client = remember(profile) { profile?.let { StashGraphQlClient(it) } }
    var retry by remember { mutableIntStateOf(0) }
    var failed by remember(client, field, draft.query, retry) { mutableStateOf(false) }
    var loading by remember(client, field, draft.query, retry) { mutableStateOf(client != null && !typed) }
    var options by remember(client, field, draft.query) { mutableStateOf(emptyList<StashSelectedEntity>()) }
    fun update(change: GalleryFilterDraft.() -> GalleryFilterDraft) {
        val current = state.filterDraft ?: return
        if (field == current.field) state.filterDraft = current.change()
    }

    // The draft belongs to the screen. Only the remote suggestions belong to a query.
    LaunchedEffect(client, field, draft.query, retry) {
        if (client == null || typed) return@LaunchedEffect
        try {
            val result = client.lookup(field, draft.query)
            ensureActive()
            options = result
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }
    val title = when (field) {
        is GalleryEntityFilterKind -> field.title()
        is ImageEntityFilterKind -> field.title()
    }
    val searchLabel = when (field) {
        is GalleryEntityFilterKind -> field.searchLabel()
        is ImageEntityFilterKind -> field.searchLabel()
    }
    StashEntityFilterSheet(
        title = title,
        searchLabel = searchLabel,
        selectedEntities = draft.selected,
        availableEntities = if (typed) emptyList() else (draft.selected + options).normalizedGalleryEntities(),
        searchQuery = draft.query,
        isLoading = loading,
        onSearchQueryChange = { input -> update { copy(query = input) } },
        onToggleEntity = { entity -> update { copy(selected = selected.toggleGalleryEntity(entity)) } },
        onReset = { update { copy(selected = emptyList()) } },
        onApply = {
            when (field) {
                is GalleryEntityFilterKind -> onGalleryFilter(field.withSelected(state.pageState.galleryFilter, draft.selected))
                is ImageEntityFilterKind -> onImageFilter(field.withSelected(state.imagePageState.imageFilter, draft.selected))
            }
            state.filterDraft = null
        },
        onDismiss = { state.filterDraft = null },
        allowTypedOption = typed,
        searchFeedback = if (!failed) null else {
            {
                LookupFailure(
                    onDismiss = { failed = false },
                    onRetry = {
                        if (failed && state.filterDraft?.query == draft.query) {
                            failed = false
                            retry++
                        }
                    },
                )
            }
        },
    )
}

/** Keep the error in the sheet so a corrected query can replace the failed request immediately. */
@Composable
private fun LookupFailure(onDismiss: () -> Unit, onRetry: () -> Unit) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.gallery_v5_filter_error),
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            color = MiuixTheme.colorScheme.error,
            style = MiuixTheme.textStyles.body2,
        )
        StashTextAction(onClick = onDismiss) { Text(stringResource(R.string.gallery_photo_viewer_close_action)) }
        StashTextAction(onClick = {
            focus.clearFocus()
            keyboard?.hide()
            onRetry()
        }) { Text(stringResource(R.string.gallery_v5_retry)) }
    }
}
