package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryTagOptionsState
import gomeng.dev.stashplayer.core.model.orderStashTagOptionsForDraft
import gomeng.dev.stashplayer.core.model.toggleStashSelectedTag
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashSwitch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun LocalLibraryFields(draft: VideoFilterDraft) {
    val favorite = draft.filter.localFavoriteOnly
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .toggleable(value = favorite, role = Role.Switch) { draft.filter = draft.filter.copy(localFavoriteOnly = it) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.FavoriteBorder, null, Modifier.size(20.dp), tint = colors.onSurface)
        Text(stashString(R.string.auto_kr_0322), Modifier.weight(1f), fontSize = 16.sp, color = colors.onSurface)
        StashSwitch(checked = favorite, onCheckedChange = null)
    }
}

@Composable
internal fun TagFields(
    draft: VideoFilterDraft,
    state: StashDiscoveryTagOptionsState,
    onQuery: (String) -> Unit,
    onRetry: () -> Unit,
    online: Boolean,
) {
    VideoFilterInput(stashString(R.string.auto_kr_0370), state.query, onQuery)
    val tags = draft.filter.tags
    val loading = state.isLoading && online
    val failed = state.error != null || !online
    val options = remember(tags, state.options, loading, failed) {
        orderStashTagOptionsForDraft(tags, if (loading || failed) emptyList() else state.options.take(50))
    }
    val selected = remember(tags) { tags.mapTo(mutableSetOf()) { it.id } }
    when {
        failed -> LibraryPill(stashString(R.string.renewal_library_more_retry), onRetry, enabled = online)
        loading -> VideoFilterHint(stashString(R.string.renewal_library_tag_loading))
        options.isEmpty() -> VideoFilterHint(stashString(R.string.auto_kr_0373))
    }
    if (options.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { tag ->
                VideoFilterChip(
                    tag.name,
                    onClick = { draft.filter = draft.filter.copy(tags = toggleStashSelectedTag(draft.filter.tags, tag)) },
                    active = tag.id in selected,
                )
            }
        }
    }
}
