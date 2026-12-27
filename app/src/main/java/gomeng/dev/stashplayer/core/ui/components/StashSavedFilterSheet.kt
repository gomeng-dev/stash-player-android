package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.LocalSavedVideoFilter
import gomeng.dev.stashplayer.core.model.StashSavedFilterQuickApplyCandidate
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.duplicateStashSavedFilterName
import gomeng.dev.stashplayer.core.model.filterStashSavedFilterNames
import gomeng.dev.stashplayer.core.model.quickSavedVideoFilterName
import gomeng.dev.stashplayer.core.model.recentFilterSummaryLabel
import gomeng.dev.stashplayer.core.model.recentFiltersForQuickAccess
import gomeng.dev.stashplayer.core.model.savedFiltersForQuickApply
import gomeng.dev.stashplayer.core.model.stashSavedFilterSummaryLabel
import gomeng.dev.stashplayer.core.model.toSavedFilterPayload
import gomeng.dev.stashplayer.core.model.uniqueStashSavedFilterName
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
private fun FilterRowTitle(text: String) {
    Text(
        text, Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp),
        fontSize = 14.sp, fontWeight = FontWeight.Medium, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

internal fun LazyListScope.recentFilterRow(
    recentFilters: List<StashVideoFilterState>,
    onApply: (StashVideoFilterState) -> Unit,
) {
    val recent = recentFiltersForQuickAccess(recentFilters)
    if (recent.isEmpty()) return
    item("recent") {
        Column {
            FilterRowTitle(stashString(R.string.auto_kr_0351))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                recent.forEach { filter ->
                    LibraryChip(filter.recentFilterSummaryLabel(), { onApply(filter) })
                }
            }
        }
    }
}

internal fun LazyListScope.savedFilterPanel(
    saved: List<LocalSavedVideoFilter>,
    recent: List<StashVideoFilterState>,
    filter: StashVideoFilterState,
    local: Boolean,
    name: String,
    onName: (String) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    onApplyRecent: (StashVideoFilterState) -> Unit,
    onApplySaved: (LocalSavedVideoFilter) -> Unit,
    onSave: (String, StashVideoFilterState) -> Unit,
    onQuickSave: (String, StashVideoFilterState) -> Unit,
    onDelete: (LocalSavedVideoFilter) -> Unit,
    onDetach: () -> Unit,
) {
    val existing = saved.firstOrNull { it.id == filter.savedFilter?.id }
    val otherNames = saved.filterNot { it.id == existing?.id }.map { it.name }
    val title = uniqueStashSavedFilterName(name, otherNames)
    val payload = filter.toSavedFilterPayload()
    val canSave = !payload.isEmpty
    if (!local) {
        if (saved.isNotEmpty()) {
            val quick = savedFiltersForQuickApply(
                saved.map { StashSavedFilterQuickApplyCandidate(it.id, it.name, it.filterState, it.updatedAt) },
                filter,
            )
            item("quick") {
                Column {
                    FilterRowTitle(stashString(R.string.renewal_library_filter_quick))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        quick.forEach { candidate ->
                            val target = saved.first { it.id == candidate.id }
                            LibraryChip(target.name, { onApplySaved(target) }, active = candidate.isActive)
                        }
                    }
                }
            }
        }
        recentFilterRow(recent, onApplyRecent)
    }

    item("current") {
        Column {
            FilterRowTitle(stashString(R.string.auto_kr_0353))
            VideoFilterCard {
                VideoFilterHint(
                    if (canSave) payload.stashSavedFilterSummaryLabel()
                    else stashString(R.string.renewal_library_filter_first),
                )
                VideoFilterInput(stashString(R.string.renewal_library_filter_name), name, { onName(it.take(45)) })
                val duplicate = duplicateStashSavedFilterName(name, otherNames)
                if (duplicate != null) VideoFilterHint(stashString(R.string.auto_kr_0355, duplicate, title))

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LibraryPill(
                        stashString(if (existing == null) R.string.auto_kr_0065 else R.string.renewal_library_filter_update),
                        { onSave(title, filter) }, Modifier.weight(1f), primary = true,
                        enabled = canSave && (!local || name.isNotBlank()),
                    )
                    if (!local) LibraryPill(
                        stashString(R.string.auto_kr_0357),
                        onClick = {
                            val suffix = SimpleDateFormat("MM-dd HH:mm", Locale.ROOT).format(Date())
                            val suggested = payload.quickSavedVideoFilterName(suffix)
                            onQuickSave(uniqueStashSavedFilterName(suggested, saved.map { it.name }), payload)
                        },
                        modifier = Modifier.weight(1f),
                        enabled = canSave,
                    )
                }
                if (existing != null) VideoFilterLink(stashString(R.string.renewal_library_filter_detach), onDetach)
            }
        }
    }

    val visible = if (local || query.isBlank()) saved else {
        val names = filterStashSavedFilterNames(saved.map { it.name }, query).toSet()
        saved.filter { it.name in names }
    }
    item("saved") {
        Column {
            FilterRowTitle(stashString(R.string.renewal_library_filter_count, saved.size))
            if (!local) VideoFilterInput(stashString(R.string.auto_kr_0358), query, onQuery)
        }
    }
    if (visible.isEmpty()) item("empty") {
        VideoFilterCard {
            VideoFilterHint(stashString(if (saved.isEmpty()) R.string.auto_kr_0328 else R.string.auto_kr_0361))
        }
    }
    items(visible, key = { "saved-" + it.id }) { entry ->
        val active = entry.id == existing?.id
        val colors = MiuixTheme.colorScheme
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surface)
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f).heightIn(min = 64.dp).semantics { selected = active }
                    .clickable(role = Role.Button) { onApplySaved(entry) }.padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    entry.name, color = if (active) colors.primary else colors.onSurface,
                    fontWeight = FontWeight.Medium, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                VideoFilterHint(entry.filterState.stashSavedFilterSummaryLabel())
            }
            LibraryIconButton(Icons.Outlined.DeleteOutline, stashString(R.string.auto_kr_0362, entry.name), { onDelete(entry) })
        }
    }
}
