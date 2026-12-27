package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.defaultStashDiscoveryPageSizeOptions
import gomeng.dev.stashplayer.core.model.isRandomSort
import gomeng.dev.stashplayer.core.model.label
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import gomeng.dev.stashplayer.design.StashAction
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private enum class GalleryPanel { Sort, Layout, Filter, Actions }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GalleryOptionsBar(
    count: String,
    visible: Int,
    columns: Int,
    onColumns: (Int) -> Unit,
    mode: StashGalleryDisplayMode,
    modes: List<StashGalleryDisplayMode>,
    onMode: (StashGalleryDisplayMode) -> Unit,
    pageSize: Int,
    onPageSize: (Int) -> Unit,
    sort: StashGallerySortOption,
    sorts: List<StashGallerySortOption>,
    onSort: (StashGallerySortOption) -> Unit,
    direction: StashSortDirection,
    onDirection: () -> Unit,
    onRandom: () -> Unit,
    onSaved: () -> Unit,
    actions: List<Pair<Int, () -> Unit>>,
    modifier: Modifier = Modifier,
    filters: @Composable (close: () -> Unit) -> Unit,
) {
    var panel by remember { mutableStateOf<GalleryPanel?>(null) }
    val close = { panel = null }
    val ascending = direction == StashSortDirection.Asc
    val sortDescription = stringResource(
        R.string.gallery_renewal_current_sort,
        sort.label,
        stringResource(if (ascending) R.string.gallery_v5_ascending else R.string.gallery_v5_descending),
    )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val small = maxWidth < 330.dp || LocalDensity.current.fontScale > 1.2f
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { panel = GalleryPanel.Sort }
                        .semantics { contentDescription = sortDescription },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                        null, Modifier.size(16.dp),
                    )
                    Text(
                        sort.label, Modifier.weight(1f, fill = false), style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Outlined.KeyboardArrowDown, null, Modifier.size(16.dp))
                }
                if (small) GalleryResultCount(count)
            }
            if (!small) GalleryResultCount(count, Modifier.padding(end = 8.dp))
            IconButton({ panel = GalleryPanel.Filter }) {
                Icon(Icons.Outlined.Tune, stringResource(R.string.gallery_v5_filters), Modifier.size(21.dp))
            }
            IconButton(onSaved) {
                Icon(Icons.Outlined.BookmarkBorder, stringResource(R.string.auto_kr_0344), Modifier.size(21.dp))
            }
            IconButton({ panel = GalleryPanel.Layout }) {
                Icon(
                    if (mode == StashGalleryDisplayMode.List) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                    stringResource(R.string.gallery_v5_layout), Modifier.size(21.dp),
                )
            }
            if (actions.isNotEmpty()) {
                IconButton({ panel = GalleryPanel.Actions }, enabled = visible > 0) {
                    Icon(Icons.Outlined.MoreVert, pluralStringResource(R.plurals.gallery_toolbar_operations_content_description, visible, visible))
                }
            }
        }
    }
    when (panel) {
        GalleryPanel.Sort -> GallerySheet(stringResource(R.string.auto_kr_0071), close) {
            val currentDirection = if (direction == StashSortDirection.Asc) 0 else 1
            GallerySegments(
                listOf(stringResource(R.string.gallery_v5_ascending), stringResource(R.string.gallery_v5_descending)),
                currentDirection,
                { if (it != currentDirection) onDirection() },
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sorts.forEach { option ->
                    StashSecondaryButton(
                        text = option.label,
                        selected = option == sort,
                        onClick = {
                            when {
                                option.isRandomSort() -> onRandom()
                                option != sort -> onSort(option)
                            }
                            close()
                        },
                    )
                }
            }
            StashAction(
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                onClick = {
                    onRandom()
                    close()
                },
            ) { Text(stringResource(R.string.gallery_v5_shuffle)) }
        }
        GalleryPanel.Layout -> GallerySheet(stringResource(R.string.gallery_v5_layout), close, showDone = true) {
            GallerySegments(modes.map { it.label() }, modes.indexOf(mode), { if (mode != modes[it]) onMode(modes[it]) })
            if (mode != StashGalleryDisplayMode.List) {
                Text(stringResource(R.string.gallery_v5_columns), style = MiuixTheme.textStyles.title4)
                StashGridDensity(columns, onColumns)
            }
            Text(stringResource(R.string.gallery_renewal_page_size, pageSize), style = MiuixTheme.textStyles.title4)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                defaultStashDiscoveryPageSizeOptions().forEach { size ->
                    StashSecondaryButton(
                        text = size.toString(),
                        selected = size == pageSize,
                        onClick = { if (size != pageSize) onPageSize(size) },
                    )
                }
            }
        }
        GalleryPanel.Filter -> GallerySheet(stringResource(R.string.gallery_v5_filters), close) {
            filters(close)
        }
        GalleryPanel.Actions -> GalleryAlbumActions(
            title = stringResource(R.string.gallery_renewal_more_albums),
            actions = actions,
            onDismiss = close,
        )
        null -> Unit
    }
}

@Composable
private fun GalleryResultCount(count: String, modifier: Modifier = Modifier) {
    Text(
        count, modifier, style = MiuixTheme.textStyles.footnote1, fontSize = 12.sp,
        color = MiuixTheme.colorScheme.onSurfaceSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun GallerySelectionBar(
    selected: Int,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    onOpen: () -> Unit,
    onRandom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.gallery_renewal_selected_albums, selected)
    var open by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClear) { Icon(Icons.Outlined.Close, stringResource(R.string.auto_kr_0077)) }
        Text(title, Modifier.weight(1f), style = MiuixTheme.textStyles.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        IconButton(onSelectAll) { Icon(Icons.Outlined.SelectAll, stringResource(R.string.auto_kr_0079)) }
        IconButton(onOpen) { Icon(Icons.Outlined.FolderOpen, stringResource(R.string.gallery_selection_open_action)) }
        IconButton({ open = true }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.gallery_renewal_more_albums)) }
    }
    if (open) GalleryAlbumActions(
        title,
        listOf(
            R.string.gallery_selection_open_action to onOpen,
            R.string.gallery_selection_random_action to onRandom,
            R.string.auto_kr_0079 to onSelectAll,
            R.string.auto_kr_0089 to onInvert,
        ),
        onDismiss = { open = false },
    )
}

@Composable
private fun GalleryAlbumActions(title: String, actions: List<Pair<Int, () -> Unit>>, onDismiss: () -> Unit) {
    GallerySheet(title, onDismiss) {
        Card(Modifier.fillMaxWidth()) {
            actions.forEach { (label, action) ->
                BasicComponent(
                    title = stringResource(label),
                    role = Role.Button,
                    onClick = {
                        onDismiss()
                        action()
                    },
                )
            }
        }
    }
}
