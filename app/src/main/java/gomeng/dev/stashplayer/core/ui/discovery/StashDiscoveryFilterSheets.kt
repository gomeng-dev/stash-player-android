package gomeng.dev.stashplayer.core.ui.discovery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterAction
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryOpenSheet
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryTagOptionsState
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryManualFilter
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryRecentFilter
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoverySavedFilter
import gomeng.dev.stashplayer.core.discovery.applyStashDiscoveryTags
import gomeng.dev.stashplayer.core.discovery.applyTagOptionsFailure
import gomeng.dev.stashplayer.core.discovery.applyTagOptionsSuccess
import gomeng.dev.stashplayer.core.discovery.clearStashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.startTagOptionsRequest
import gomeng.dev.stashplayer.core.discovery.withTagOptionsQuery
import gomeng.dev.stashplayer.core.local.LocalSavedVideoFilter
import gomeng.dev.stashplayer.core.local.appliedFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedTag
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.uniqueStashSavedFilterName
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.StashUnifiedVideoFilterSheet
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.LocalSnackbarHostState
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

fun buildStashDiscoveryTagSheetApplyAction(
    videoFilter: StashVideoFilterState,
    tags: List<StashSelectedTag>,
): StashDiscoveryFilterAction = applyStashDiscoveryTags(videoFilter, tags)

@Composable
fun StashDiscoveryFilterSheets(
    openSheet: StashDiscoveryOpenSheet,
    videoFilter: StashVideoFilterState,
    recentFilters: List<StashVideoFilterState>,
    savedFilters: List<LocalSavedVideoFilter>,
    tagOptionsState: StashDiscoveryTagOptionsState,
    tagSource: Int?,
    onApplyFilterAction: (StashDiscoveryFilterAction, Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSaveCurrentFilter: (String, StashVideoFilterState) -> Unit,
    onQuickSaveCurrentFilter: (String, StashVideoFilterState) -> Unit,
    onDeleteSavedFilter: (LocalSavedVideoFilter) -> Unit,
    onTagQueryChange: (String) -> Unit,
    onRetryTags: () -> Unit,
    initialSection: StashDiscoveryFilterSection? = null,
) {
    if (openSheet == StashDiscoveryOpenSheet.None) return
    val section = initialSection ?: when (openSheet) {
        StashDiscoveryOpenSheet.Tags -> StashDiscoveryFilterSection.Tags
        StashDiscoveryOpenSheet.DateDurationPlayback -> StashDiscoveryFilterSection.DateRange
        StashDiscoveryOpenSheet.RatingMedia -> StashDiscoveryFilterSection.RatingRange
        StashDiscoveryOpenSheet.LocalLibrary -> StashDiscoveryFilterSection.LocalFavorite
        else -> null
    }

    fun apply(action: StashDiscoveryFilterAction) {
        onApplyFilterAction(action, action.shouldPromoteRecent)
        onDismiss()
    }

    StashUnifiedVideoFilterSheet(
        videoFilter = videoFilter,
        initialSection = section,
        initiallySaved = openSheet == StashDiscoveryOpenSheet.SavedFilters,
        savedFilters = savedFilters,
        recentFilters = recentFilters,
        tagOptions = tagOptionsState,
        tagSource = tagSource,
        onTagQueryChange = onTagQueryChange,
        onLoadTags = onRetryTags,
        onApplyRecent = { apply(applyStashDiscoveryRecentFilter(videoFilter, it)) },
        onApplySaved = { apply(applyStashDiscoverySavedFilter(videoFilter, it.appliedFilterState())) },
        onApplyDraft = { draft ->
            val tagsOnly = videoFilter.copy(tags = draft.tags) == draft
            apply(
                if (tagsOnly) buildStashDiscoveryTagSheetApplyAction(videoFilter, draft.tags)
                else applyStashDiscoveryManualFilter(videoFilter, draft),
            )
        },
        onSave = { name, filter ->
            onSaveCurrentFilter(name, filter)
            onDismiss()
        },
        onQuickSave = { name, filter ->
            onQuickSaveCurrentFilter(name, filter)
            onDismiss()
        },
        onDelete = onDeleteSavedFilter,
        onDetach = { onApplyFilterAction(applyStashDiscoveryManualFilter(videoFilter, it), false) },
        onDismiss = onDismiss,
    )
}

/** Screen-owned sheet state survives back-stack visits without retaining a context or a server. */
internal class VideoFilterPanelState {
    var sheet by mutableStateOf<StashDiscoveryOpenSheet>(StashDiscoveryOpenSheet.None)
        private set
    var section by mutableStateOf<StashDiscoveryFilterSection?>(null)
        private set
    var tags by mutableStateOf(StashDiscoveryTagOptionsState())
        private set

    fun open(target: StashDiscoveryFilterSection? = null) {
        section = target
        sheet = StashDiscoveryOpenSheet.UnifiedFilterPanel
    }

    fun showSaved() {
        section = null
        sheet = StashDiscoveryOpenSheet.SavedFilters
    }

    fun dismiss() {
        section = null
        sheet = StashDiscoveryOpenSheet.None
    }

    fun changeTagQuery(next: String) {
        // Invalidate the previous request immediately, including during the debounce window.
        tags = tags.withTagOptionsQuery(next).copy(
            options = emptyList(), requestSerial = tags.requestSerial + 1, isLoading = true, error = null,
        )
    }

    suspend fun loadTags(profile: StashServerProfile, isActive: () -> Boolean) {
        val query = tags.query
        val revision = profile.hashCode()
        val started = tags.startTagOptionsRequest(query, revision)
        tags = started.state
        val result = runCatching { StashGraphQlClient(profile).findTags(query = query) }
        currentCoroutineContext().ensureActive()
        if (!isActive()) return
        tags = result.fold(
            onSuccess = { tags.applyTagOptionsSuccess(started.request, revision, it) },
            onFailure = { tags.applyTagOptionsFailure(started.request, revision, null) },
        )
    }
}

@Composable
internal fun VideoFilterPanel(
    state: VideoFilterPanelState,
    videoFilter: StashVideoFilterState,
    recentFilters: List<StashVideoFilterState>,
    savedFilters: List<LocalSavedVideoFilter>,
    onApply: (StashDiscoveryFilterAction, Boolean) -> Unit,
) {
    val session = LocalStashSession.current
    val repository = session.library
    val currentProfile by rememberUpdatedState(session.active)
    val currentFilter by rememberUpdatedState(videoFilter)
    val applyCurrent by rememberUpdatedState(onApply)
    val snackbar = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()

    fun save(name: String, filter: StashVideoFilterState, quick: Boolean) {
        val ref = if (quick) null else filter.savedFilter
        val others = savedFilters.filterNot { it.id == ref?.id }.map { it.name }
        val unique = uniqueStashSavedFilterName(name, others)
        scope.launch {
            val result = runCatching {
                repository.saveVideoFilter(unique, filter, overwriteExisting = ref != null)
            }
            currentCoroutineContext().ensureActive()
            val saved = result.getOrElse {
                snackbar.showSnackbar(stashString(R.string.renewal_library_filter_save_failed))
                return@launch
            }
            // Do not replace a newer query's draft if Room finishes after another edit.
            if (currentFilter == videoFilter) {
                val linked = filter.copy(savedFilter = saved.appliedFilterState().savedFilter)
                applyCurrent(applyStashDiscoverySavedFilter(currentFilter, linked), false)
            }
            snackbar.showSnackbar(stashString(R.string.renewal_library_filter_saved))
        }
    }

    fun remove(saved: LocalSavedVideoFilter) {
        scope.launch {
            runCatching { repository.deleteSavedVideoFilter(saved.id) }.getOrElse {
                currentCoroutineContext().ensureActive()
                snackbar.showSnackbar(stashString(R.string.renewal_library_filter_delete_failed))
                return@launch
            }
            if (currentFilter.savedFilter?.id == saved.id) {
                applyCurrent(clearStashDiscoveryFilterSection(currentFilter, StashDiscoveryFilterSection.SavedFilter), false)
            }
        }
    }

    StashDiscoveryFilterSheets(
        openSheet = state.sheet,
        videoFilter = videoFilter,
        recentFilters = recentFilters,
        savedFilters = savedFilters,
        tagOptionsState = state.tags,
        tagSource = session.active?.hashCode(),
        onApplyFilterAction = onApply,
        onDismiss = state::dismiss,
        onSaveCurrentFilter = { name, filter -> save(name, filter, quick = false) },
        onQuickSaveCurrentFilter = { name, filter -> save(name, filter, quick = true) },
        onDeleteSavedFilter = ::remove,
        onTagQueryChange = state::changeTagQuery,
        onRetryTags = {
            val active = session.active
            if (active != null) scope.launch { state.loadTags(active) { active == currentProfile } }
        },
        initialSection = state.section,
    )
}
