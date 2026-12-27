package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryTagOptionsState
import gomeng.dev.stashplayer.core.local.LocalSavedVideoFilter
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.unifiedFilterPanelButtonLabel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.ModalBottomSheet
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val sections = listOf(
    null to R.string.auto_kr_0126,
    StashDiscoveryFilterSection.Tags to R.string.auto_kr_0066,
    StashDiscoveryFilterSection.DateRange to R.string.renewal_library_release_date,
    StashDiscoveryFilterSection.DurationRange to R.string.renewal_library_duration,
    StashDiscoveryFilterSection.OCounter to R.string.renewal_library_o_count,
    StashDiscoveryFilterSection.PlaybackState to R.string.renewal_library_playback_state,
    StashDiscoveryFilterSection.RatingRange to R.string.auto_kr_0234,
    StashDiscoveryFilterSection.MediaFormat to R.string.renewal_library_format,
    StashDiscoveryFilterSection.LocalFavorite to R.string.renewal_library_local,
)

@Composable
fun StashUnifiedFilterButton(
    enabled: Boolean,
    videoFilter: StashVideoFilterState,
    savedFilterCount: Int,
    onClick: () -> Unit,
) {
    LibraryChip(videoFilter.unifiedFilterPanelButtonLabel(savedFilterCount), onClick, enabled = enabled)
}

@Composable
internal fun VideoFilterHint(label: String) {
    Text(label, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
internal fun VideoFilterChip(label: String, onClick: () -> Unit, active: Boolean) {
    LibraryChip(label, onClick, active = active, containerColor = MiuixTheme.colorScheme.surfaceContainerHigh)
}

@Composable
internal fun VideoFilterLink(label: String, onClick: () -> Unit, description: String = label) {
    Text(
        label, Modifier.clip(RoundedCornerShape(12.dp)).semantics { contentDescription = description }
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 6.dp, vertical = 10.dp),
        color = MiuixTheme.colorScheme.primary, fontWeight = FontWeight.Medium, fontSize = 14.sp,
    )
}

@Composable
internal fun VideoFilterCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MiuixTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun FilterSectionTabs(active: StashDiscoveryFilterSection?, onSelect: (StashDiscoveryFilterSection?) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(active) {
        val index = sections.indexOfFirst { it.first == active }
        if (index > 0) state.scrollToItem(index - 1) else state.scrollToItem(0)
    }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(sections) { _, (section, name) ->
            LibraryChip(stashString(name), { onSelect(section) }, active = active == section)
        }
    }
}

@Composable
internal fun StashUnifiedVideoFilterSheet(
    videoFilter: StashVideoFilterState,
    initialSection: StashDiscoveryFilterSection?,
    initiallySaved: Boolean,
    savedFilters: List<LocalSavedVideoFilter>,
    recentFilters: List<StashVideoFilterState>,
    tagOptions: StashDiscoveryTagOptionsState,
    tagSource: Int?,
    onTagQueryChange: (String) -> Unit,
    onLoadTags: () -> Unit,
    onApplyRecent: (StashVideoFilterState) -> Unit,
    onApplySaved: (LocalSavedVideoFilter) -> Unit,
    onApplyDraft: (StashVideoFilterState) -> Unit,
    onSave: (String, StashVideoFilterState) -> Unit,
    onQuickSave: (String, StashVideoFilterState) -> Unit,
    onDelete: (LocalSavedVideoFilter) -> Unit,
    onDetach: (StashVideoFilterState) -> Unit,
    onDismiss: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    var saved by rememberSaveable { mutableStateOf(initiallySaved) }
    var draft by rememberSaveable(stateSaver = VideoFilterDraft.Saver) { mutableStateOf(VideoFilterDraft(videoFilter)) }
    val applied = draft.value()
    val count = applied.copy(savedFilter = null, randomShuffle = false).activeFilterCount
    var name by rememberSaveable(applied.savedFilter?.id) { mutableStateOf(applied.savedFilter?.name.orEmpty()) }
    var query by rememberSaveable { mutableStateOf("") }
    val local = !saved && section == StashDiscoveryFilterSection.LocalFavorite
    val showTags = !saved && (section == null || section == StashDiscoveryFilterSection.Tags)
    val list = rememberLazyListState()
    LaunchedEffect(showTags, tagOptions.query, tagSource) {
        if (showTags && tagSource != null) {
            delay(250)
            onLoadTags()
        }
    }

    val colors = MiuixTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.background) {
        val short = currentWindowSizeDp().height < 500.dp && WindowInsets.ime.getBottom(LocalDensity.current) > 0
        Column(Modifier.fillMaxWidth().heightIn(max = 850.dp)) {
            if (!short) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stashString(if (saved) R.string.renewal_library_save_filters else R.string.renewal_library_video_filters),
                        Modifier.weight(1f).padding(start = 6.dp), color = colors.onSurface,
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    LibraryIconButton(Icons.Outlined.Close, stashString(R.string.renewal_library_close), onDismiss)
                }
                if (!saved) FilterSectionTabs(section) { target ->
                    section = target
                    list.requestScrollToItem(0)
                }
            }

            LazyColumn(
                Modifier.weight(1f, fill = false).fillMaxWidth(), state = list,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!saved) {
                    if (section == null) recentFilterRow(recentFilters, onApplyRecent)
                    sections.forEach { (group, title) ->
                        if (group == null || (section != null && section != group)) return@forEach
                        item(group.name) {
                            VideoFilterCard {
                                val heading = stashString(title)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(heading, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = colors.onSurface)
                                    VideoFilterLink(
                                        stashString(R.string.renewal_library_reset), { draft.reset(group) },
                                        stashString(R.string.renewal_library_reset_group, heading),
                                    )
                                }
                                when (group) {
                                    StashDiscoveryFilterSection.Tags -> TagFields(draft, tagOptions, onTagQueryChange, onLoadTags, tagSource != null)
                                    StashDiscoveryFilterSection.DateRange -> DateFields(draft)
                                    StashDiscoveryFilterSection.DurationRange -> DurationFields(draft)
                                    StashDiscoveryFilterSection.OCounter -> CounterFields(draft)
                                    StashDiscoveryFilterSection.PlaybackState -> PlaybackFields(draft)
                                    StashDiscoveryFilterSection.RatingRange -> RatingFields(draft)
                                    StashDiscoveryFilterSection.MediaFormat -> MediaFormatFields(draft)
                                    StashDiscoveryFilterSection.LocalFavorite -> LocalLibraryFields(draft)
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
                if (local || saved) {
                    savedFilterPanel(
                        savedFilters, recentFilters, applied, local,
                        name, { name = it }, query, { query = it },
                        onApplyRecent, onApplySaved, onSave, onQuickSave,
                        onDelete = { entry ->
                            if (entry.id == applied.savedFilter?.id) draft.reset(StashDiscoveryFilterSection.SavedFilter)
                            onDelete(entry)
                        },
                        onDetach = {
                            draft.reset(StashDiscoveryFilterSection.SavedFilter)
                            onDetach(draft.value())
                        },
                    )
                } else {
                    item("manage") {
                        LibraryAction(
                            label = stashString(R.string.renewal_library_filter_manage),
                            icon = Icons.Outlined.BookmarkBorder,
                            modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(colors.surface),
                            onClick = {
                                saved = true
                                list.requestScrollToItem(0)
                            },
                        ) {
                            if (savedFilters.isNotEmpty()) VideoFilterHint(savedFilters.size.toString())
                        }
                    }
                }
            }
            if (!saved) Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LibraryPill(
                    stashString(R.string.auto_kr_0378),
                    onClick = {
                        draft = VideoFilterDraft(StashVideoFilterState())
                        name = ""
                    },
                    modifier = Modifier.weight(1f),
                )
                LibraryPill(
                    if (count == 0) stashString(R.string.auto_kr_0316) else stashString(R.string.renewal_library_filter_apply, count),
                    { onApplyDraft(applied) }, Modifier.weight(1f), primary = true,
                )
            }
        }
    }
}
