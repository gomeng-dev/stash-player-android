package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalEditedScenes
import gomeng.dev.stashplayer.core.model.StashGalleryDetailModel
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.formatGalleryFileSize
import gomeng.dev.stashplayer.core.model.galleryPreviewSnippet
import gomeng.dev.stashplayer.core.model.galleryRatingLabel
import gomeng.dev.stashplayer.core.model.targetImageIndex
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.design.ModalBottomSheet
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryDetailReadOnlyPanels(
    detail: StashGalleryDetailModel,
    page: StashGalleryImageGridPageState,
    serverProfile: StashServerProfile,
    onOpenScene: (String) -> Unit,
    onOpenChapter: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    val gallery = detail.gallery
    val imageCount = page.totalCount ?: page.images.size
    val fileCount = (detail.fileCount ?: detail.files.size) + imageCount
    var infoOpen by remember(gallery.id) { mutableStateOf(false) }
    var filesOpen by remember(gallery.id) { mutableStateOf(false) }
    val editedScenes = LocalEditedScenes.current
    val separator = stringResource(R.string.gallery_metadata_separator)
    val summary = listOf(
        listOfNotNull(gallery.date, gallery.galleryRatingLabel()?.let { "★ $it" }).joinToString(separator),
        gallery.tagChips.joinToString(separator) { it.label },
        gallery.performerChips.joinToString(separator) { it.label },
    ).filter { it.isNotBlank() }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(Modifier.fillMaxWidth(), cornerRadius = 22.dp, insideMargin = PaddingValues(0.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { infoOpen = true }.padding(15.dp),
                horizontalArrangement = Arrangement.spacedBy(15.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = rememberStashThumbnailModel(gallery.bestThumbnailUrl, serverProfile),
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth(0.38f).aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp)).background(MiuixTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        gallery.studio ?: gallery.title, style = MiuixTheme.textStyles.title4,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    summary.forEach { line ->
                        Text(
                            line, style = MiuixTheme.textStyles.footnote1, fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            AlbumAction(
                title = stringResource(R.string.gallery_renewal_album_details),
                summary = gallery.galleryPreviewSnippet(),
                icon = { Icon(Icons.Outlined.Info, null, tint = MiuixTheme.colorScheme.primary) },
                onClick = { infoOpen = true },
            )
            if (fileCount > 0) {
                AlbumAction(
                    title = stringResource(R.string.gallery_renewal_files),
                    count = fileCount,
                    icon = { Icon(Icons.Outlined.Folder, null, tint = MiuixTheme.colorScheme.primary) },
                    onClick = { filesOpen = true },
                )
            }
            detail.linkedScenes.forEach { scene ->
                AlbumAction(
                    title = editedScenes[scene.id]?.title ?: scene.title,
                    summary = stringResource(R.string.gallery_renewal_linked_video),
                    icon = { Icon(Icons.Outlined.PlayCircle, null, tint = MiuixTheme.colorScheme.primary) },
                    onClick = { onOpenScene(scene.id) },
                )
            }
        }
        if (detail.chapters.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                detail.chapters.forEach { chapter ->
                    val target = chapter.targetImageIndex(imageCount)
                    StashSecondaryButton(
                        text = chapter.title,
                        contentDescription = stringResource(
                            R.string.gallery_detail_chapter_row, chapter.title, (target ?: chapter.imageIndex) + 1,
                        ),
                        enabled = target != null,
                        onClick = { target?.let(onOpenChapter) },
                    )
                }
            }
        }
    }
    if (infoOpen) GallerySheet(gallery.title, { infoOpen = false }) {
        GalleryAlbumMetadata(detail, fileCount)
    }
    if (filesOpen) {
        ModalBottomSheet(onDismissRequest = { filesOpen = false }) {
            Text(
                stringResource(R.string.gallery_detail_files_title),
                Modifier.padding(20.dp),
                style = MiuixTheme.textStyles.title2,
            )
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(detail.files) { file ->
                    GalleryMetadataRow(file.fileName, formatGalleryFileSize(file.sizeBytes))
                }
                items(page.images, key = { it.id }) { image ->
                    GalleryMetadataRow(image.fileName ?: image.title, formatGalleryFileSize(image.sizeBytes))
                }
                if (page.hasMore || page.error != null || page.isLoading) {
                    item { GalleryImageFooter(page, onRetry, onLoadMore) }
                }
            }
        }
    }
}

@Composable
private fun AlbumAction(
    title: String,
    summary: String? = null,
    count: Int? = null,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
    BasicComponent(
        title = title,
        summary = summary,
        insideMargin = PaddingValues(horizontal = 15.dp, vertical = 12.dp),
        startAction = icon,
        endActions = {
            if (count != null) Text(count.toString(), color = MiuixTheme.colorScheme.onSurfaceSecondary)
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight, null,
                Modifier.size(21.dp), tint = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        },
        onClick = onClick,
        role = Role.Button,
    )
}

@Composable
private fun GalleryAlbumMetadata(detail: StashGalleryDetailModel, fileCount: Int) {
    val gallery = detail.gallery
    val separator = stringResource(R.string.gallery_metadata_separator)
    val metadata = buildList {
        add(R.string.gallery_photo_detail_title_label to gallery.title)
        add(R.string.gallery_photo_detail_studio_label to gallery.studio)
        add(R.string.gallery_photo_detail_performers_label to gallery.performerChips.joinToString(separator) { it.label })
        add(R.string.gallery_photo_detail_tags_label to gallery.tagChips.joinToString(separator) { it.label })
        add(R.string.gallery_detail_linked_scenes_title to detail.linkedScenes.joinToString(separator) { it.title })
        add(R.string.gallery_photo_detail_photographer_label to detail.photographer)
        add(R.string.gallery_photo_detail_date_label to gallery.date)
        add(R.string.gallery_photo_detail_rating_label to gallery.galleryRatingLabel())
        add(R.string.gallery_renewal_files to fileCount.toString())
        add(R.string.gallery_photo_detail_path_label to detail.path)
        add(R.string.gallery_photo_detail_details_label to gallery.details)
    }
    metadata.forEach { (label, value) ->
        if (!value.isNullOrBlank()) GalleryMetadataRow(stringResource(label), value)
    }
    gallery.organized?.let { organized ->
        GalleryMetadataRow(
            stringResource(R.string.gallery_photo_detail_organized_label),
            stringResource(if (organized) R.string.gallery_image_organized_label else R.string.gallery_image_unorganized_label),
        )
    }
    detail.code?.let { Text(stringResource(R.string.gallery_code_label, it), style = MiuixTheme.textStyles.body1) }
}

@Composable
internal fun GalleryMetadataRow(label: String, value: String?) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            fontWeight = FontWeight.SemiBold,
        )
        if (!value.isNullOrBlank()) Text(text = value, style = MiuixTheme.textStyles.body1)
    }
}
