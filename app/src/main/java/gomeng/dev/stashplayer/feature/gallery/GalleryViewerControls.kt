package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryLinkedGalleryModel
import gomeng.dev.stashplayer.core.model.label
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.CancellationException
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryFilmstrip(
    window: GalleryPhotoWindow,
    index: Int,
    profile: StashServerProfile,
    onChoose: (Int) -> Unit,
) {
    val range = window.loadedRangeAt(index) ?: return
    if (window.total < 2) return
    val previous = range.first > 0
    val next = range.last + 1 < window.total
    val selectedItem = index - range.first + if (previous) 1 else 0
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedItem)
    val density = LocalDensity.current
    val compact = LocalWindowInfo.current.containerSize.height < with(density) { 520.dp.roundToPx() }
    val width = if (compact) 48.dp else 54.dp
    val height = if (compact) 48.dp else 58.dp
    val title = stringResource(R.string.gallery_renewal_filmstrip)
    val selectedStatus = stringResource(R.string.gallery_renewal_current_photo)
    BoxWithConstraints(Modifier.widthIn(max = if (compact) 435.dp else 710.dp).fillMaxWidth()) {
        val offset = with(density) { -((maxWidth - width) / 2).roundToPx() }
        LaunchedEffect(selectedItem, offset, range.first) {
            state.scrollToItem(selectedItem, offset)
        }
        LazyRow(
            state = state,
            contentPadding = PaddingValues(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.fillMaxWidth().selectableGroup().semantics { contentDescription = title },
        ) {
            if (previous) item {
                GalleryFilmstripArrow(
                    previous = true,
                    modifier = Modifier.size(width, height),
                    onClick = { onChoose(range.first - 1) },
                )
            }
            items(count = range.last - range.first + 1, key = { window[range.first + it]?.id ?: it }) { offsetInRange ->
                val position = range.first + offsetInRange
                val photo = window[position] ?: return@items
                val model = rememberStashThumbnailModel(photo.thumbnailUrl ?: photo.previewUrl ?: photo.imageUrl, profile)
                val selected = position == index
                val label = if (model == null) {
                    stringResource(R.string.gallery_v5_photo_position, position + 1)
                } else {
                    stringResource(R.string.gallery_v5_thumbnail, position + 1, photo.title)
                }
                Box(
                    Modifier.size(width, height).clip(RoundedCornerShape(11.dp))
                        .background(if (selected) Color.White else Color.Transparent)
                        .selectable(selected, role = Role.Button) { onChoose(position) }
                        .semantics {
                            contentDescription = label
                            if (selected) stateDescription = selectedStatus
                        }
                        .padding(3.dp).clip(RoundedCornerShape(9.dp)).background(Color.DarkGray),
                    contentAlignment = Alignment.Center,
                ) {
                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            alpha = if (selected) 1f else 0.7f,
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Text((position + 1).toString(), style = MiuixTheme.textStyles.footnote2, color = Color.White)
                    }
                }
            }
            if (next) item {
                GalleryFilmstripArrow(
                    previous = false,
                    modifier = Modifier.size(width, height),
                    onClick = { onChoose(range.last + 1) },
                )
            }
        }
    }
}

@Composable
private fun GalleryFilmstripArrow(previous: Boolean, modifier: Modifier, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = modifier.padding(3.dp),
        backgroundColor = Color.White.copy(alpha = 0.12f),
        cornerRadius = 9.dp,
    ) {
        Icon(
            imageVector = if (previous) Icons.AutoMirrored.Outlined.KeyboardArrowLeft else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = stringResource(
                if (previous) R.string.gallery_renewal_previous_page else R.string.gallery_renewal_next_page,
            ),
            tint = Color.White,
        )
    }
}

@Composable
internal fun GalleryInterval(
    seconds: Int,
    onChange: (Int) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.gallery_v5_interval),
            color = Color.White,
            style = MiuixTheme.textStyles.footnote1,
        )
        FlowRow {
            slideIntervals.forEach { value ->
                val active = value == seconds
                Box(
                    modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (active) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                        .selectable(active, role = Role.RadioButton) { onChange(value) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.gallery_v5_seconds, value), style = MiuixTheme.textStyles.footnote1, color = Color.White)
                }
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
        modifier.semantics { liveRegion = LiveRegionMode.Polite }.clip(RoundedCornerShape(22.dp)).background(Color(0xEE1C1C1F)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Color.White, style = MiuixTheme.textStyles.body1, modifier = Modifier.weight(1f, false))
        StashTextAction(onClick = onRetry) { Text(stringResource(R.string.gallery_v5_retry), color = Color.White) }
    }
}

@Composable
internal fun GalleryAlbumPicker(
    links: List<GalleryLinkedGalleryModel>,
    profile: StashServerProfile,
    onOpen: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val client = remember(profile) { StashGraphQlClient(profile) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(stringResource(R.string.gallery_v5_linked), Modifier.padding(20.dp), style = MiuixTheme.textStyles.title2)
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
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                        contentScale = ContentScale.Crop,
                    )
                    Text(gallery.title.ifBlank { gallery.id }, style = MiuixTheme.textStyles.main)
                }
            }
        }
    }
}
