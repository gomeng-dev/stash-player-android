package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.design.StashIcons
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryCardModel
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.StashGalleryDisplayMode
import gomeng.dev.stashplayer.core.model.galleryImageMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryImagePerformerLabels
import gomeng.dev.stashplayer.core.model.galleryMetadataLabels
import gomeng.dev.stashplayer.core.model.galleryPreviewSnippet
import gomeng.dev.stashplayer.core.model.galleryRatingLabel
import gomeng.dev.stashplayer.core.model.galleryRelationshipChipLabels
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryPhotoCard(
    image: GalleryImageModel,
    serverProfile: StashServerProfile,
    showCaption: Boolean,
    columns: Int,
    onOpenLinkedGallery: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDetails by remember(image.id) { mutableStateOf(false) }
    val detailsLabel = stringResource(R.string.gallery_v5_picture_details)
    val thumbnail = rememberStashThumbnailModel(image.thumbnailUrl ?: image.previewUrl ?: image.imageUrl, serverProfile)
    Column(modifier.fillMaxWidth()) {
        AsyncImage(
            model = thumbnail,
            contentDescription = stringResource(R.string.gallery_photo_open_content_description, image.title),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                .clip(RoundedCornerShape(if (showCaption) 14.dp else 6.dp))
                .background(MiuixTheme.colorScheme.surfaceVariant)
                .combinedClickable(
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = { showDetails = true },
                    onLongClickLabel = detailsLabel,
                ),
            contentScale = ContentScale.Crop,
        )
        if (showCaption) {
            val resources = LocalResources.current
            val metadata = image.copy(studio = null, date = null, fileName = null, organized = null)
                .galleryImageMetadataLabels(
                    oCounterLabel = { resources.getString(R.string.gallery_image_o_counter_label, it) },
                    organizedLabel = stringResource(R.string.gallery_image_organized_label),
                )
            val links = remember(image.linkedGalleries) {
                image.linkedGalleries.filter { it.id.isNotBlank() }.distinctBy { it.id }
            }
            Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(top = 8.dp)) {
                Text(
                    text = image.title,
                    style = MiuixTheme.textStyles.footnote1,
                    fontSize = when (columns) {
                        2 -> 14.sp
                        3 -> 13.sp
                        else -> 12.sp
                    },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.isNotEmpty()) {
                    GalleryCaption(metadata.joinToString(galleryMetadataSeparator()), compact = true)
                }
            }
            if (links.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    links.forEach { album ->
                        val title = album.title.ifBlank { album.id }
                        val label = stringResource(R.string.gallery_renewal_linked_album, title)
                        Row(
                            modifier = Modifier.widthIn(max = 148.dp).heightIn(min = 40.dp)
                                .clickable(role = Role.Button) { onOpenLinkedGallery(album.id) }
                                .semantics { contentDescription = label }
                                .padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(StashIcons.Folder, null, Modifier.size(14.dp), tint = MiuixTheme.colorScheme.primary)
                            Text(
                                title, style = MiuixTheme.textStyles.footnote2,
                                fontSize = 12.sp, color = MiuixTheme.colorScheme.primary,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            GalleryPhotoDisclosure(image, detailsLabel)
        }
    }
    if (showDetails) {
        GalleryPhotoDetailDialog(
            image = image,
            onDismiss = { showDetails = false },
            onOpenLinkedGallery = { id ->
                showDetails = false
                onOpenLinkedGallery(id)
            },
        )
    }
}

@Composable
private fun GalleryPhotoDisclosure(image: GalleryImageModel, label: String) {
    var expanded by remember(image.id) { mutableStateOf(false) }
    val description = stringResource(if (expanded) R.string.gallery_info_expanded else R.string.gallery_info_collapsed)
    val muted = MiuixTheme.colorScheme.onSurfaceSecondary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button) { expanded = !expanded }
            .semantics { stateDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(
            if (expanded) StashIcons.ChevronDown else StashIcons.ChevronRight,
            null, Modifier.size(14.dp), tint = muted,
        )
        Text(label, style = MiuixTheme.textStyles.footnote2, fontSize = 12.sp, color = muted)
    }
    if (expanded) {
        val organized = image.organized?.let {
            stringResource(if (it) R.string.gallery_image_organized_label else R.string.gallery_image_unorganized_label)
        }
        val lines = listOf(
            listOfNotNull(image.studio, image.date).filter(String::isNotBlank).joinToString(" · "),
            listOfNotNull(image.fileName, organized).filter(String::isNotBlank).joinToString(" · "),
            image.galleryImagePerformerLabels(Int.MAX_VALUE).joinToString(", "),
        ).filter(String::isNotBlank)
        Text(
            lines.joinToString("\n").ifEmpty { image.title },
            style = MiuixTheme.textStyles.footnote2, fontSize = 12.sp, color = muted,
        )
    }
}

@Composable
internal fun GalleryCard(
    gallery: GalleryCardModel,
    serverProfile: StashServerProfile,
    columns: Int,
    displayMode: StashGalleryDisplayMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wall = displayMode == StashGalleryDisplayMode.Wall
    val compact = wall || columns >= 4
    val action = modifier.fillMaxWidth().semantics { selected = isSelected }.combinedClickable(
        role = Role.Button,
        onClick = onClick,
        onLongClickLabel = stringResource(R.string.gallery_renewal_select_album),
        onLongClick = onLongClick,
    )
    if (displayMode == StashGalleryDisplayMode.List) {
        Card(modifier = action, cornerRadius = 21.dp, insideMargin = PaddingValues(11.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GalleryCover(
                    gallery, serverProfile, isSelected, compact = false, radius = 14.dp,
                    modifier = Modifier.fillMaxWidth(0.35f).aspectRatio(0.85f),
                )
                GalleryListDescription(gallery, Modifier.weight(1f))
            }
        }
    } else {
        Column(action) {
            GalleryCover(
                gallery, serverProfile, isSelected, compact, if (wall) 12.dp else 19.dp,
                Modifier.fillMaxWidth().aspectRatio(if (wall) 1f else 1.24f),
            )
            Column(Modifier.padding(horizontal = if (compact) 1.dp else 4.dp).padding(top = if (compact) 6.dp else 9.dp)) {
                GalleryAlbumTitle(gallery.title, compact)
                if (!wall) {
                    val summary = listOfNotNull(gallery.studio, gallery.galleryRatingLabel()?.let { "★ $it" })
                    if (summary.isNotEmpty()) {
                        GalleryCaption(summary.joinToString(galleryMetadataSeparator()), compact)
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryCover(
    gallery: GalleryCardModel,
    profile: StashServerProfile,
    selected: Boolean,
    compact: Boolean,
    radius: Dp,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(radius)
    val primary = MiuixTheme.colorScheme.primary
    Box(
        modifier.clip(shape).background(MiuixTheme.colorScheme.surfaceVariant)
            .then(if (selected) Modifier.border(3.dp, primary, shape) else Modifier),
    ) {
        AsyncImage(
            model = rememberStashThumbnailModel(gallery.bestThumbnailUrl, profile),
            contentDescription = stringResource(R.string.gallery_card_thumbnail_content_description, gallery.title),
            modifier = Modifier.matchParentSize(),
            alpha = if (selected) 0.72f else 1f,
            contentScale = ContentScale.Crop,
        )
        gallery.imageCount?.let { count ->
            val label = pluralStringResource(R.plurals.gallery_image_count_label, count, count)
            Row(
                Modifier.align(Alignment.BottomEnd).padding(if (compact) 5.dp else 9.dp)
                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(vertical = 4.dp, horizontal = if (compact) 6.dp else 9.dp)
                    .clearAndSetSemantics { contentDescription = label },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 5.dp),
            ) {
                Icon(StashIcons.Images, null, Modifier.size(if (compact) 11.dp else 13.dp), tint = Color.White)
                Text(
                    count.toString(), style = MiuixTheme.textStyles.footnote2,
                    color = Color.White, fontWeight = FontWeight.SemiBold,
                    fontSize = if (compact) 10.sp else 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) {
            Icon(
                StashIcons.Check, stringResource(R.string.auto_kr_0298),
                modifier = Modifier.align(Alignment.TopStart).padding(if (compact) 6.dp else 10.dp)
                    .size(27.dp).background(primary, CircleShape).padding(4.dp),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun GalleryAlbumTitle(title: String, compact: Boolean) {
    Text(
        text = title,
        style = MiuixTheme.textStyles.subtitle,
        fontSize = if (compact) 12.sp else 15.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GalleryCaption(label: String, compact: Boolean = false, maxLines: Int = 1) {
    Text(
        text = label,
        modifier = Modifier.padding(top = 3.dp),
        style = MiuixTheme.textStyles.footnote2,
        fontSize = if (compact) 11.sp else 12.sp,
        color = MiuixTheme.colorScheme.onSurfaceSecondary,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun GalleryListDescription(gallery: GalleryCardModel, modifier: Modifier) {
    val resources = LocalResources.current
    val separator = galleryMetadataSeparator()
    val metadata = gallery.galleryMetadataLabels(
        imageCountLabel = { resources.getQuantityString(R.plurals.gallery_image_count_label, it, it) },
        ratingLabel = { resources.getString(R.string.gallery_rating_label, it) },
        organizedLabel = stringResource(R.string.stash_sort_organized_label),
        tagCountLabel = { resources.getQuantityString(R.plurals.gallery_tag_count_label, it, it) },
        performerCountLabel = { resources.getQuantityString(R.plurals.gallery_performer_count_label, it, it) },
        sceneCountLabel = { resources.getQuantityString(R.plurals.gallery_scene_count_label, it, it) },
    )
    Column(modifier) {
        GalleryAlbumTitle(gallery.title, compact = false)
        if (metadata.isNotEmpty()) GalleryCaption(metadata.joinToString(separator), maxLines = 3)
        val relationships = gallery.galleryRelationshipChipLabels(maxPerGroup = 2)
        if (relationships.isNotEmpty()) GalleryCaption(relationships.joinToString(separator), maxLines = 2)
        gallery.galleryPreviewSnippet()?.let { GalleryCaption(it, maxLines = 2) }
    }
}


@Composable
private fun galleryMetadataSeparator(): String =
    " " + stringResource(R.string.gallery_metadata_separator).trim() + " "
