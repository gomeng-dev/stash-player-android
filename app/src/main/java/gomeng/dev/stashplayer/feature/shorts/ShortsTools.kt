package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.feature.settings.SettingsSwitchCard
import gomeng.dev.stashplayer.feature.settings.ShortsHistoryReset
import gomeng.dev.stashplayer.feature.settings.ShortsMaxDurationSliderCard
import top.yukonga.miuix.kmp.basic.Card

internal enum class ShortsSheet(val title: Int) {
    Next(R.string.shorts_up_next),
    Settings(R.string.shorts_settings),
    History(R.string.shorts_history),
}

@Composable
internal fun ShortsToolbar(modifier: Modifier, onOpen: (ShortsSheet) -> Unit) {
    Row(modifier.padding(12.dp).background(Color.Black.copy(alpha = 0.42f), CircleShape)) {
        IconButton(onClick = { onOpen(ShortsSheet.Next) }) {
            Icon(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.shorts_up_next), tint = Color.White)
        }
        IconButton(onClick = { onOpen(ShortsSheet.Settings) }) {
            Icon(Icons.Outlined.Settings, stringResource(R.string.shorts_settings), tint = Color.White)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShortsTools(
    sheet: ShortsSheet,
    feed: ShortsFeedState,
    prepared: Set<String>,
    history: List<ShortsInteractionRecord>,
    tags: Map<String, Boolean>,
    background: Boolean,
    maxDuration: Int,
    onBackgroundChange: (Boolean) -> Unit,
    onDurationChange: (Int) -> Unit,
    onShow: (ShortsSheet?) -> Unit,
    onPlay: (Int) -> Unit,
    onShuffle: () -> Unit,
    onLoadMore: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = { onShow(null) },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(sheet.title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            if (sheet == ShortsSheet.Next) {
                TextButton(onClick = { onShow(null); onShuffle() }) { Text(stringResource(R.string.shorts_shuffle)) }
            } else if (sheet == ShortsSheet.History) {
                TextButton(onClick = { onShow(ShortsSheet.Settings) }) { Text(stringResource(R.string.settings_back_button)) }
            }
        }
        key(sheet) {
            val start = if (sheet == ShortsSheet.Next) feed.activeIndex else 0
            val titles = remember(feed.items) { feed.items.associate { it.scene.id to it.scene.title } }
            LazyColumn(
                state = rememberLazyListState(start),
                modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (sheet) {
                    ShortsSheet.Settings -> {
                        item { ShortsMaxDurationSliderCard(maxDuration, onDurationChange) }
                        item {
                            SettingsSwitchCard(
                                R.string.settings_background_playback_title,
                                R.string.settings_background_playback_description, background, onBackgroundChange,
                            )
                        }
                        item {
                            TextButton(onClick = { onShow(ShortsSheet.History) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.shorts_history))
                            }
                        }
                        item { ShortsHistoryReset() }
                    }
                    ShortsSheet.Next -> {
                        itemsIndexed(feed.items, key = { _, item -> item.scene.id }) { index, item ->
                            val status = when {
                                index == feed.activeIndex -> stringResource(R.string.shorts_playing)
                                item.scene.id in prepared -> stringResource(R.string.shorts_prepared)
                                index in (feed.activeIndex + 1)..(feed.activeIndex + 2) ->
                                    stringResource(R.string.shorts_preparing)
                                else -> null
                            }
                            val summary = listOfNotNull(
                                item.scene.durationText, status,
                                stringResource(R.string.shorts_score, item.recommendationScore),
                            ).joinToString(" · ")
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().clickable { onShow(null); onPlay(index) }.padding(14.dp)) {
                                    Text(item.scene.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        if (feed.hasMore) item {
                            TextButton(
                                onClick = onLoadMore,
                                enabled = feed.status != ShortsFeedStatus.Loading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(if (feed.status == ShortsFeedStatus.Error) R.string.shorts_retry_action else R.string.shorts_more))
                            }
                        }
                    }
                    ShortsSheet.History -> {
                        if (history.isEmpty()) item { Text(stringResource(R.string.shorts_history_empty)) }
                        items(history, key = { it.sceneId }) { record ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(titles[record.sceneId] ?: stringResource(R.string.shorts_history_scene, record.sceneId))
                                    Text(
                                        stringResource(
                                            R.string.shorts_history_stats, record.completedCount,
                                            record.skipCount, record.totalWatchMs / 1000L,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    when (record.explicitFeedback) {
                                        ShortsExplicitFeedback.Liked -> Text(stringResource(R.string.shorts_like_content_description))
                                        ShortsExplicitFeedback.NotInterested -> Text(stringResource(R.string.shorts_not_interested_content_description))
                                        else -> Unit
                                    }
                                    tags[record.sceneId]?.let { saved ->
                                        Text(stringResource(if (saved) R.string.shorts_tag_saved else R.string.shorts_tag_failed))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
