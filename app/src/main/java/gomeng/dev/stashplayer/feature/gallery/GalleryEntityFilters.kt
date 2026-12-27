package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryFilterState
import gomeng.dev.stashplayer.core.model.StashImageFilterState
import gomeng.dev.stashplayer.core.model.StashSelectedEntity
import gomeng.dev.stashplayer.core.model.normalizedGalleryEntities

internal enum class GalleryEntityFilterKind : GalleryFilterField {
    Tags,
    Studios,
    Performers,
    Scenes,
    ParentFolders,
}

internal enum class ImageEntityFilterKind : GalleryFilterField {
    Tags,
    PerformerTags,
    Studios,
    Performers,
    Galleries,
}

internal fun ImageEntityFilterKind.selectedFrom(filter: StashImageFilterState): List<StashSelectedEntity> = when (this) {
    ImageEntityFilterKind.Tags -> filter.tags
    ImageEntityFilterKind.PerformerTags -> filter.performerTags
    ImageEntityFilterKind.Studios -> filter.studios
    ImageEntityFilterKind.Performers -> filter.performers
    ImageEntityFilterKind.Galleries -> filter.galleries
}

internal fun ImageEntityFilterKind.withSelected(
    filter: StashImageFilterState,
    selected: List<StashSelectedEntity>,
): StashImageFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        ImageEntityFilterKind.Tags -> filter.copy(tags = normalized)
        ImageEntityFilterKind.PerformerTags -> filter.copy(performerTags = normalized)
        ImageEntityFilterKind.Studios -> filter.copy(studios = normalized)
        ImageEntityFilterKind.Performers -> filter.copy(performers = normalized)
        ImageEntityFilterKind.Galleries -> filter.copy(galleries = normalized)
    }
}

internal fun GalleryEntityFilterKind.selectedFrom(filter: StashGalleryFilterState): List<StashSelectedEntity> = when (this) {
    GalleryEntityFilterKind.Tags -> filter.tags
    GalleryEntityFilterKind.Studios -> filter.studios
    GalleryEntityFilterKind.Performers -> filter.performers
    GalleryEntityFilterKind.Scenes -> filter.scenes
    GalleryEntityFilterKind.ParentFolders -> filter.parentFolders
}

internal fun GalleryEntityFilterKind.withSelected(
    filter: StashGalleryFilterState,
    selected: List<StashSelectedEntity>,
): StashGalleryFilterState {
    val normalized = selected.normalizedGalleryEntities()
    return when (this) {
        GalleryEntityFilterKind.Tags -> filter.copy(tags = normalized)
        GalleryEntityFilterKind.Studios -> filter.copy(studios = normalized)
        GalleryEntityFilterKind.Performers -> filter.copy(performers = normalized)
        GalleryEntityFilterKind.Scenes -> filter.copy(scenes = normalized)
        GalleryEntityFilterKind.ParentFolders -> filter.copy(parentFolders = normalized)
    }
}

internal fun List<StashSelectedEntity>.toggleGalleryEntity(entity: StashSelectedEntity): List<StashSelectedEntity> {
    val normalizedEntity = listOf(entity).normalizedGalleryEntities().firstOrNull() ?: return this.normalizedGalleryEntities()
    return if (any { it.id == normalizedEntity.id }) {
        filterNot { it.id == normalizedEntity.id }
    } else {
        (this + normalizedEntity).normalizedGalleryEntities()
    }
}

@Composable
internal fun ImageEntityFilterKind.title(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_title)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_title)
}

@Composable
internal fun ImageEntityFilterKind.searchLabel(): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_sheet_performer_tags_search)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_sheet_galleries_search)
}

@Composable
internal fun ImageEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    ImageEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    ImageEntityFilterKind.PerformerTags -> stringResource(R.string.gallery_filter_button_performer_tags, count)
    ImageEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    ImageEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    ImageEntityFilterKind.Galleries -> stringResource(R.string.gallery_filter_button_galleries, count)
}

@Composable
internal fun GalleryEntityFilterKind.title(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_title)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_title)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_title)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_title)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_title)
}

@Composable
internal fun GalleryEntityFilterKind.searchLabel(): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_sheet_tags_search)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_sheet_studios_search)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_sheet_performers_search)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_sheet_scenes_search)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_sheet_parent_folders_search)
}

@Composable
internal fun GalleryEntityFilterKind.buttonLabel(count: Int): String = when (this) {
    GalleryEntityFilterKind.Tags -> stringResource(R.string.gallery_filter_button_tags, count)
    GalleryEntityFilterKind.Studios -> stringResource(R.string.gallery_filter_button_studios, count)
    GalleryEntityFilterKind.Performers -> stringResource(R.string.gallery_filter_button_performers, count)
    GalleryEntityFilterKind.Scenes -> stringResource(R.string.gallery_filter_button_scenes, count)
    GalleryEntityFilterKind.ParentFolders -> stringResource(R.string.gallery_filter_button_parent_folders, count)
}
