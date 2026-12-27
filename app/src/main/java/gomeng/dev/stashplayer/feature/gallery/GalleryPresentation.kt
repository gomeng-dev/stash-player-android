package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import coil.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryLinkedGalleryModel
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.StashGallerySortOption
import gomeng.dev.stashplayer.core.model.StashSortDirection
import gomeng.dev.stashplayer.core.model.defaultStashDiscoveryPageSizeOptions
import gomeng.dev.stashplayer.core.model.isRandomSort
import gomeng.dev.stashplayer.core.model.label
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.network.localStorageScope
import gomeng.dev.stashplayer.core.network.stashSettingsDataStore
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal val slideIntervals = listOf(1, 3, 5, 10)

@Composable
internal fun galleryPreference(
    name: String,
    default: Int,
    allowed: Collection<Int> = listOf(2, 3, 4),
): Pair<Int, (Int) -> Unit> {
    val context = LocalContext.current.applicationContext
    val profile = LocalStashSession.current.saved
    val scope = rememberCoroutineScope()
    val key = remember(profile, name) { intPreferencesKey("gallery_${name}_${profile?.localStorageScope().orEmpty()}") }
    val values = remember(key, default) {
        context.stashSettingsDataStore.data
            .map { prefs -> prefs[key]?.takeIf { it in allowed } ?: default }
            .catch { if (it is IOException) emit(default) else throw it }
            .distinctUntilChanged()
    }
    val persisted by values.collectAsState(initial = default)
    return persisted to { value ->
        if (value in allowed) scope.launch {
            try {
                context.stashSettingsDataStore.edit { it[key] = value }
            } catch (_: IOException) {
                // Keep the previous value if the device cannot persist the change.
            }
        }
    }
}

/** Only draw suggestions from this server and the currently filtered records. */
internal fun gallerySuggestions(
    input: String,
    recent: List<String>,
    galleries: List<GalleryCardModel>,
    images: List<GalleryImageModel>,
): List<Pair<String, Int>> {
    val query = input.trim()
    val keys = linkedMapOf<String, Pair<String, Int>>()
    fun offer(raw: String?, type: Int) {
        val text = raw?.trim().orEmpty()
        if (text.isNotEmpty() && !text.equals(query, ignoreCase = true) && text.contains(query, ignoreCase = true)) {
            keys.putIfAbsent(text.lowercase(), text to type)
        }
    }
    recent.forEach { offer(it, R.string.gallery_v5_recent) }
    galleries.forEach { item ->
        item.tagChips.forEach { offer(it.label, R.string.gallery_v5_tag) }
        offer(item.studio, R.string.gallery_v5_studio)
        item.performerChips.forEach { offer(it.label, R.string.gallery_v5_performer) }
        offer(item.title, R.string.gallery_v5_title)
    }
    images.forEach { item ->
        item.tagChips.forEach { offer(it.label, R.string.gallery_v5_tag) }
        offer(item.studio, R.string.gallery_v5_studio)
        item.performerChips.forEach { offer(it.label, R.string.gallery_v5_performer) }
        offer(item.title, R.string.gallery_v5_title)
    }
    return keys.values.sortedBy { !it.first.startsWith(query, ignoreCase = true) }.take(5)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GallerySheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
internal fun GallerySegments(
    labels: List<String>,
    selected: Int,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = selected == i
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .selectable(active, role = Role.Tab) { onChoose(i) }
                    .heightIn(min = 44.dp).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun GalleryFilmstrip(
    window: GalleryPhotoWindow,
    index: Int,
    profile: StashServerProfile,
    onChoose: (Int) -> Unit,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = index)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val offset = with(LocalDensity.current) { -((maxWidth - 52.dp) / 2).roundToPx() }
        LaunchedEffect(index, offset) { state.scrollToItem(index, offset) }
        LazyRow(
            state = state,
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(window.total, key = { it }) { position ->
                val photo = window[position]
                val model = rememberStashThumbnailModel(photo?.thumbnailUrl ?: photo?.previewUrl ?: photo?.imageUrl, profile)
                val selected = position == index
                Box(
                    Modifier.size(52.dp, 56.dp).clip(RoundedCornerShape(11.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .selectable(selected, role = Role.Button) { onChoose(position) }
                        .padding(3.dp).clip(RoundedCornerShape(9.dp)).background(Color.DarkGray),
                    contentAlignment = Alignment.Center,
                ) {
                    if (photo != null && model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = stringResource(R.string.gallery_v5_thumbnail, position + 1, photo.title),
                            modifier = Modifier.matchParentSize(),
                            alpha = if (selected) 1f else 0.7f,
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        val description = stringResource(R.string.gallery_v5_photo_position, position + 1)
                        Text(
                            (position + 1).toString(),
                            Modifier.semantics { contentDescription = description },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun GalleryInterval(
    seconds: Int,
    onChange: (Int) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.gallery_v5_interval),
            modifier = Modifier.weight(1f),
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
        slideIntervals.forEach { value ->
            val active = value == seconds
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (active) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                    .selectable(active, role = Role.RadioButton) { onChange(value) },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.gallery_v5_seconds, value), style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}

@Composable
internal fun GalleryViewerRetry(
    text: String,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    Row(
        modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xEE1C1C1F)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f, false))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.gallery_v5_retry), color = Color.White) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GalleryAlbumPicker(
    links: List<GalleryLinkedGalleryModel>,
    profile: StashServerProfile,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val client = remember(profile) { StashGraphQlClient(profile) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.gallery_v5_linked), Modifier.padding(20.dp), style = MaterialTheme.typography.titleLarge)
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            items(links, key = { it.id }) { gallery ->
                var cover by remember(gallery.id, profile) { mutableStateOf<String?>(null) }
                LaunchedEffect(profile, gallery.id) {
                    try {
                        cover = client.findGalleryDetail(gallery.id)?.gallery?.bestThumbnailUrl
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        // An inaccessible cover should not prevent navigation by title.
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(gallery.id) }.padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = rememberStashThumbnailModel(cover, profile),
                        contentDescription = null,
                        modifier = Modifier.size(58.dp, 48.dp).clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentScale = ContentScale.Crop,
                    )
                    Text(gallery.title.ifBlank { gallery.id }, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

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
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            count, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        IconButton({ panel = GalleryPanel.Sort }) {
            Icon(Icons.AutoMirrored.Outlined.Sort, stringResource(R.string.auto_kr_0071) + " · " + sort.label)
        }
        IconButton({ panel = GalleryPanel.Filter }) {
            Icon(Icons.Outlined.Tune, stringResource(R.string.gallery_v5_filters))
        }
        IconButton(onSaved) {
            Icon(Icons.Outlined.BookmarkBorder, stringResource(R.string.auto_kr_0344))
        }
        IconButton({ panel = GalleryPanel.Layout }) {
            Icon(Icons.Outlined.GridView, stringResource(R.string.gallery_v5_layout))
        }
        if (actions.isNotEmpty()) {
            Box {
                IconButton({ panel = GalleryPanel.Actions }, enabled = visible > 0) {
                    Icon(Icons.Outlined.MoreVert, stringResource(R.string.gallery_toolbar_operations_content_description, visible))
                }
                DropdownMenu(expanded = panel == GalleryPanel.Actions, onDismissRequest = close) {
                    actions.forEach { (label, action) ->
                        DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = { close(); action() })
                    }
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
                if (sort.isRandomSort()) {
                    StashSecondaryButton(text = stringResource(R.string.gallery_v5_shuffle), onClick = { onRandom(); close() })
                }
            }
        }
        GalleryPanel.Layout -> GallerySheet(stringResource(R.string.gallery_v5_layout), close) {
            GallerySegments(modes.map { it.label() }, modes.indexOf(mode), { if (mode != modes[it]) onMode(modes[it]) })
            if (mode != StashGalleryDisplayMode.List) {
                Text(stringResource(R.string.gallery_v5_columns), style = MaterialTheme.typography.titleSmall)
                StashGridDensity(columns, onColumns)
            }
            Text(stringResource(R.string.gallery_v5_size), style = MaterialTheme.typography.titleSmall)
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
        GalleryPanel.Actions, null -> Unit
    }
}
