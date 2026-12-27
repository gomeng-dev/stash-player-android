package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.GalleryImageModel
import gomeng.dev.stashplayer.core.model.GalleryPhotoDetailLabels
import gomeng.dev.stashplayer.core.model.galleryPhotoDetailRows
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import gomeng.dev.stashplayer.design.StashTextAction
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun GalleryPhotoDetailDialog(
    image: GalleryImageModel,
    onDismiss: () -> Unit,
    onOpenLinkedGallery: ((String) -> Unit)? = null,
) {
    val resources = LocalResources.current
    val labels = GalleryPhotoDetailLabels(
        title = stringResource(R.string.gallery_photo_detail_title_label),
        id = stringResource(R.string.gallery_photo_detail_id_label),
        dimensions = stringResource(R.string.gallery_photo_detail_dimensions_label),
        fileSize = stringResource(R.string.gallery_photo_detail_file_size_label),
        fileName = stringResource(R.string.gallery_photo_detail_file_name_label),
        path = stringResource(R.string.gallery_photo_detail_path_label),
        date = stringResource(R.string.gallery_photo_detail_date_label),
        studio = stringResource(R.string.gallery_photo_detail_studio_label),
        rating = stringResource(R.string.gallery_photo_detail_rating_label),
        oCounter = stringResource(R.string.gallery_photo_detail_o_counter_label),
        organized = stringResource(R.string.gallery_photo_detail_organized_label),
        photographer = stringResource(R.string.gallery_photo_detail_photographer_label),
        performers = stringResource(R.string.gallery_photo_detail_performers_label),
        tags = stringResource(R.string.gallery_photo_detail_tags_label),
        linkedGalleries = stringResource(R.string.gallery_photo_detail_linked_galleries_label),
        details = stringResource(R.string.gallery_photo_detail_details_label),
    )
    val rows = image.galleryPhotoDetailRows(
        labels = labels,
        oCounterLabel = { count -> resources.getString(R.string.gallery_image_o_counter_label, count) },
        organizedLabel = stringResource(R.string.gallery_image_organized_label),
        unorganizedLabel = stringResource(R.string.gallery_image_unorganized_label),
    )
    GallerySheet(stringResource(R.string.gallery_v5_picture_details), onDismiss) {
        rows.forEach { row -> GalleryMetadataRow(row.label, row.value) }
        if (onOpenLinkedGallery != null) {
            image.linkedGalleries.filter { it.id.isNotBlank() }.distinctBy { it.id }.forEach { album ->
                StashSecondaryButton(
                    text = album.title.ifBlank { album.id },
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenLinkedGallery(album.id) },
                )
            }
        }
        StashTextAction(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.gallery_photo_viewer_details_dismiss))
        }
    }
}
