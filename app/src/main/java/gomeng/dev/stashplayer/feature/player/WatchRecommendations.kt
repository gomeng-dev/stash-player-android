package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SimilarSceneCardUiModel
import gomeng.dev.stashplayer.core.model.SimilarSceneRecommendation
import gomeng.dev.stashplayer.core.model.SimilarVideosLayoutContext
import gomeng.dev.stashplayer.core.model.SimilarVideosRecommendationSource
import gomeng.dev.stashplayer.core.model.SimilarVideosSectionUiState
import gomeng.dev.stashplayer.core.model.buildSimilarVideosSectionUiState
import gomeng.dev.stashplayer.core.model.formatSimilarSceneDuration
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.SimilarVideosSection
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** The enclosing watch page owns scrolling. A second vertical scroller would steal pull gestures. */
@Composable
internal fun WatchRecommendations(
    currentSceneId: String,
    recommendations: List<SimilarSceneRecommendation>,
    isLoading: Boolean,
    errorMessage: String?,
    onPlayScene: (String) -> Unit,
    onAddToQueue: (String) -> Unit,
    onPlayNext: (String) -> Unit,
    nextSceneId: String?,
    onRetry: () -> Unit,
    recommendationSource: SimilarVideosRecommendationSource,
    queuedSceneIds: Set<String>,
    serverProfile: StashServerProfile?,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxWidth.value.toInt()
        val state = remember(currentSceneId, recommendations, isLoading, errorMessage, width, recommendationSource, queuedSceneIds) {
            buildSimilarVideosSectionUiState(
                currentSceneId, recommendations, isLoading, errorMessage, width, recommendationSource,
                SimilarVideosLayoutContext.WatchPage, queuedSceneIds,
            )
        }
        val durations = remember(recommendations) {
            recommendations.associate { it.sceneId.ifBlank { it.scene.id } to formatSimilarSceneDuration(it.scene.durationSeconds) }
        }
        val columns = if (maxWidth < 268.dp) 1 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stashString(R.string.auto_kr_0028), Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                val source = when (recommendationSource) {
                    SimilarVideosRecommendationSource.HybridBackend -> R.string.playback_source_hybrid
                    SimilarVideosRecommendationSource.GraphQlFallback -> R.string.playback_source_stash
                }
                Text(stashString(source), color = MiuixTheme.colorScheme.onSurfaceSecondary, fontSize = 12.sp)
            }
            if (state is SimilarVideosSectionUiState.Success) {
                state.items.chunked(columns).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { item ->
                            WatchRecommendation(
                                item, durations[item.sceneId], serverProfile, item.sceneId == nextSceneId,
                                onPlayScene, onAddToQueue, onPlayNext, Modifier.weight(1f),
                            )
                        }
                        if (pair.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                SimilarVideosSection(
                    state, onPlayScene, onAddToQueue, onRetry,
                    onPlayNext = onPlayNext, nextSceneId = nextSceneId, serverProfile = serverProfile,
                )
            }
        }
    }
}

@Composable
private fun WatchRecommendation(
    item: SimilarSceneCardUiModel,
    duration: String?,
    serverProfile: StashServerProfile?,
    next: Boolean,
    play: (String) -> Unit,
    add: (String) -> Unit,
    playNext: (String) -> Unit,
    modifier: Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val action = item.queueAction
    val nextText = stashString(if (next) R.string.player_pip_action_next else R.string.player_v5_play_next)
    Column(modifier) {
        Column(Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = item.openContentDescription, enabled = item.playAction.enabled,
        ) { play(item.sceneId) }) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp)).background(colors.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Movie, null, Modifier.size(24.dp), colors.onSurfaceSecondary)
                AsyncImage(
                    model = rememberStashThumbnailModel(item.imageUrl, serverProfile),
                    contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(),
                )
                if (duration != null) Text(
                    duration, Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .background(Color.Black.copy(alpha = .72f), RoundedCornerShape(5.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                    color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (item.metadataBadges.filterNot { it == duration } + item.scoreLabel + item.reasonChips)
                            .filter(String::isNotBlank).joinToString(" · "),
                        color = colors.onSurfaceSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                // Keep queued items from activating the surrounding card on tap.
                IconButton(
                    onClick = { if (action.enabled) add(item.sceneId) },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        if (action.selected) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.PlaylistAdd,
                        action.contentDescription, Modifier.size(21.dp),
                        if (action.selected) colors.primary else colors.onSurfaceSecondary,
                    )
                }
            }
        }
        val enabled = !next && item.playAction.enabled
        val tint = if (enabled) colors.primary else colors.onSurfaceSecondary
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { contentDescription = if (next) nextText else stashString(R.string.playback_next_action_description, item.title) }
                .clickable(enabled = enabled, role = Role.Button) { playNext(item.sceneId) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, null, Modifier.size(17.dp), tint)
            Text(nextText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tint)
        }
    }
}
