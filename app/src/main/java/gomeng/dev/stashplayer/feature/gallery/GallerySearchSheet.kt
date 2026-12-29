package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.design.StashIcons
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.normalizeStashDiscoveryQuery
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.discovery.StashDiscoverySearchInput
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal data class GalleryPreviewRow(val id: String, val title: String, val thumbnailUrl: String?)

internal fun galleryPreviewRows(
    photos: Boolean,
    albums: StashGalleryGridPageState,
    images: StashGalleryGlobalImageGridPageState,
): List<GalleryPreviewRow> = if (photos) {
    images.images.take(4).map { GalleryPreviewRow(it.id, it.title, it.thumbnailUrl ?: it.previewUrl ?: it.imageUrl) }
} else {
    albums.galleries.take(4).map { GalleryPreviewRow(it.id, it.title, it.bestThumbnailUrl) }
}

@Composable
internal fun GallerySearchSheet(
    photos: Boolean,
    profile: StashServerProfile,
    albums: StashGalleryGridPageState,
    images: StashGalleryGlobalImageGridPageState,
    recentQueries: List<String>,
    onSearch: (String) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val query = if (photos) images.query else albums.query
    var input by rememberSaveable { mutableStateOf(query) }
    val editor = remember { TextFieldState(initialText = input) }
    val composing = editor.composition != null
    val normalized = normalizeStashDiscoveryQuery(input)
    val pending = normalized != query
    // Keep the existing grid's request cancellation, filters, ordering and photo session.
    // Only a committed edit starts the debounce, and closing the sheet cancels it.
    LaunchedEffect(normalized, composing, pending) {
        if (!composing && pending) {
            delay(500L)
            onSearch(normalized)
        }
    }
    val (favorites, toggleFavorite) = galleryFavoriteQueries(profile, photos)
    val recent = remember(recentQueries, favorites) { (favorites + recentQueries).filter { it.isNotBlank() } }
    val suggestions = remember(input, recent, photos, albums.galleries, images.images) {
        gallerySuggestions(
            input, recent,
            if (photos) emptyList() else albums.galleries,
            if (photos) images.images else emptyList(),
        )
    }
    val rows = galleryPreviewRows(photos, albums, images)
    val total = if (photos) images.totalCount else albums.totalCount
    val error = if (photos) images.error else albums.error
    val colors = MiuixTheme.colorScheme

    fun apply(text: String) {
        onSearch(text)
        onDismiss()
    }

    GallerySheet(
        title = stringResource(if (photos) R.string.gallery_photo_search_title else R.string.gallery_album_search_title),
        onDismiss = onDismiss,
        actionLabel = stringResource(R.string.gallery_search_apply),
        // The last Korean syllable can still be composing when the button is tapped.
        onAction = { apply(editor.text.toString()) },
        centerTitle = true,
    ) {
        StashDiscoverySearchInput(
            value = input,
            enabled = true,
            hint = stringResource(R.string.gallery_search_hint),
            requestFocus = true,
            onValueChange = { input = it },
            onSubmit = ::apply,
            editor = editor,
            onClear = { input = ""; onSearch("") },
        )
        if (suggestions.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                suggestions.forEach { (text, type) ->
                    val favorite = text in favorites
                    Row(
                        Modifier.clip(CircleShape).background(colors.surfaceContainerHigh),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            Modifier.heightIn(min = 40.dp).clickable(role = Role.Button) {
                                input = text
                                onSearch(text)
                            }.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(text, Modifier.widthIn(max = 190.dp), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (type != R.string.gallery_v5_recent) Icon(StashIcons.ArrowUpLeft, null, Modifier.size(14.dp))
                        }
                        if (type == R.string.gallery_v5_recent) {
                            IconButton(onClick = { toggleFavorite(text) }, modifier = Modifier.size(44.dp)) {
                                Icon(
                                    if (favorite) StashIcons.StarFilled else StashIcons.Star,
                                    stringResource(if (favorite) R.string.search_history_unfavorite else R.string.search_history_favorite, text),
                                    Modifier.size(18.dp), tint = if (favorite) colors.primary else colors.onSurfaceSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
        when {
            pending || composing || (total == null && error == null) ->
                Text(stringResource(R.string.gallery_search_working), color = colors.onSurfaceSecondary)
            error != null && rows.isEmpty() -> StashTextAction(onClick = onRetry) {
                Text(stringResource(R.string.gallery_v5_retry))
            }
            else -> {
                Text(
                    stringResource(R.string.gallery_search_count, total ?: rows.size),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = colors.onSurfaceSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                )
                if (rows.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainer)) {
                        rows.forEachIndexed { index, row ->
                            Row(
                                Modifier.fillMaxWidth().clickable(role = Role.Button) {
                                    onDismiss()
                                    if (photos) onOpenPhoto(index) else onOpenAlbum(row.id)
                                }.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = rememberStashThumbnailModel(row.thumbnailUrl, profile),
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp, 40.dp).clip(RoundedCornerShape(9.dp))
                                        .background(colors.surfaceVariant),
                                    contentScale = ContentScale.Crop,
                                )
                                Text(row.title, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
