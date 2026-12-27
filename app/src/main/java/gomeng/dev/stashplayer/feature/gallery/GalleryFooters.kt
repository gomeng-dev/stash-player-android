package gomeng.dev.stashplayer.feature.gallery

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashGalleryGlobalImageGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryGridPageState
import gomeng.dev.stashplayer.core.model.StashGalleryImageGridPageState
import gomeng.dev.stashplayer.core.ui.designsystem.StashSecondaryButton
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GalleryImageFooter(
    pageState: StashGalleryImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) = GalleryLoadFooter(
    pageState.isLoading, pageState.error != null, pageState.hasMore,
    R.string.gallery_detail_load_more_action, R.string.gallery_detail_end_of_results_label,
    onRetry, onLoadMore,
)

@Composable
internal fun GalleryGlobalImageFooter(
    pageState: StashGalleryGlobalImageGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) = GalleryLoadFooter(
    pageState.isLoading, pageState.error != null, pageState.hasMore,
    R.string.gallery_global_images_load_more_action, R.string.gallery_global_images_end_of_results_label,
    onRetry, onLoadMore,
)

@Composable
internal fun GalleryFooter(
    pageState: StashGalleryGridPageState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) = GalleryLoadFooter(
    pageState.isLoading, pageState.error != null, pageState.hasMore,
    R.string.gallery_load_more_action, R.string.gallery_end_of_results_label,
    onRetry, onLoadMore,
)

@Composable
private fun GalleryLoadFooter(
    loading: Boolean,
    failed: Boolean,
    hasMore: Boolean,
    @StringRes loadMore: Int,
    @StringRes end: Int,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        when {
            loading -> CircularProgressIndicator()
            failed -> StashSecondaryButton(text = stringResource(R.string.gallery_v5_retry), onClick = onRetry)
            hasMore -> StashSecondaryButton(text = stringResource(loadMore), onClick = onLoadMore)
            else -> Text(
                text = stringResource(end),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
}
