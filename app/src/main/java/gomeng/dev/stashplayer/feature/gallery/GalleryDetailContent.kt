package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.model.stashGalleryImageGridColumnCount
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.StashFastScrollRail
import gomeng.dev.stashplayer.core.ui.components.StashGridDensity
import gomeng.dev.stashplayer.core.ui.components.stashGridPinch
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyState
import gomeng.dev.stashplayer.core.ui.designsystem.StashEmptyStateModel
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorState
import gomeng.dev.stashplayer.core.ui.designsystem.StashErrorStateModel
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryDetailContent(
    galleryId: String,
    isFoldLikeLayout: Boolean,
    pageState: StashGalleryImageGridPageState,
    serverProfile: StashServerProfile?,
    initialGridFirstVisibleItemIndex: Int,
    initialGridFirstVisibleItemScrollOffset: Int,
    onGridScrollPositionChange: (Int, Int) -> Unit,
    onNavigateBack: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenPhoto: (Int) -> Unit,
    onOpenScene: (String) -> Unit,
    onOpenGallery: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = if (isFoldLikeLayout) 32.dp else 16.dp
    val bottomContentPadding = 96.dp
    val (columns, setColumns) = galleryPreference("detail", stashGalleryImageGridColumnCount(isFoldLikeLayout).coerceIn(2, 4))
    var layoutOpen by remember(galleryId) { mutableStateOf(false) }
    if (layoutOpen) {
        GallerySheet(stringResource(R.string.gallery_v5_columns), { layoutOpen = false }, showDone = true) {
            StashGridDensity(columns, setColumns)
        }
    }
    val images = pageState.images
    val title = pageState.gallery?.title ?: stringResource(R.string.gallery_detail_title_fallback, galleryId)

    key(galleryId) {
        val galleryDetailGridState = rememberLazyGridState(
            initialFirstVisibleItemIndex = initialGridFirstVisibleItemIndex,
            initialFirstVisibleItemScrollOffset = initialGridFirstVisibleItemScrollOffset,
        )
        LaunchedEffect(galleryDetailGridState) {
            snapshotFlow {
                galleryDetailGridState.firstVisibleItemIndex to galleryDetailGridState.firstVisibleItemScrollOffset
            }
                .distinctUntilChanged()
                .collect { (index, offset) -> onGridScrollPositionChange(index, offset) }
        }

        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp)
                    .padding(horizontal = (horizontalPadding - 8.dp).coerceAtLeast(0.dp)),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.gallery_renewal_select_layout))
                }
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title3,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (images.isNotEmpty() || pageState.totalCount != null) {
                    Text(
                        text = stringResource(
                            R.string.gallery_global_images_result_count_label,
                            images.size,
                            pageState.totalCount ?: images.size,
                        ),
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = { layoutOpen = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.GridView, stringResource(R.string.gallery_renewal_album_layout))
                }
            }

            when {
                serverProfile == null -> StashEmptyState(
                    state = StashEmptyStateModel(
                        title = stringResource(R.string.gallery_requires_server_title),
                        message = stringResource(R.string.gallery_requires_server_message),
                        primaryActionLabel = stringResource(R.string.auto_kr_0270),
                    ),
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    onPrimaryAction = onOpenSettings,
                )

                pageState.isLoading && images.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                pageState.error != null && images.isEmpty() -> StashErrorState(
                    state = StashErrorStateModel(
                        title = stringResource(R.string.gallery_detail_load_failed_title),
                        message = pageState.error,
                        secondaryActionLabel = stringResource(R.string.auto_kr_0270),
                    ),
                    modifier = Modifier.padding(horizontal = horizontalPadding),
                    onRetry = onRetry,
                    onSecondaryAction = onOpenSettings,
                )

                else -> Box(Modifier.fillMaxSize()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        state = galleryDetailGridState,
                        modifier = Modifier.fillMaxSize().stashGridPinch(columns, setColumns, galleryDetailGridState),
                        contentPadding = PaddingValues(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            bottom = bottomContentPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pageState.galleryDetail?.let { detail ->
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                GalleryDetailReadOnlyPanels(
                                    detail = detail,
                                    serverProfile = serverProfile,
                                    page = pageState,
                                    onLoadMore = onLoadMore,
                                    onRetry = onRetry,
                                    onOpenScene = onOpenScene,
                                    onOpenChapter = onOpenPhoto,
                                )
                            }
                        }
                        if (images.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                StashEmptyState(
                                    state = StashEmptyStateModel(
                                        title = stringResource(R.string.gallery_detail_no_results_title),
                                        message = stringResource(R.string.gallery_detail_no_results_message),
                                    ),
                                )
                            }
                        }
                        itemsIndexed(images, key = { _, image -> image.id }) { index, image ->
                            GalleryPhotoCard(
                                image = image,
                                serverProfile = serverProfile,
                                columns = columns,
                                showCaption = true,
                                onOpenLinkedGallery = { id -> if (id != galleryId) onOpenGallery(id) },
                                onClick = { onOpenPhoto(index) },
                            )
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            GalleryImageFooter(
                                pageState = pageState,
                                onRetry = onRetry,
                                onLoadMore = onLoadMore,
                            )
                        }
                    }
                    StashFastScrollRail(
                        state = galleryDetailGridState,
                        itemCount = images.size,
                        label = { index -> images[index].let { listOfNotNull(it.date, it.title).joinToString(" · ") } },
                        firstItemIndex = if (pageState.galleryDetail != null) 1 else 0,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
    }
}
