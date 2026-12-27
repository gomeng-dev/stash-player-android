package gomeng.dev.stashplayer.feature.shorts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.app.LocalStashSession
import gomeng.dev.stashplayer.core.model.ShortsExplicitFeedback
import gomeng.dev.stashplayer.core.model.ShortsFeedItem
import gomeng.dev.stashplayer.core.model.ShortsFeedState
import gomeng.dev.stashplayer.core.model.ShortsFeedStatus
import gomeng.dev.stashplayer.core.model.ShortsInteractionRecord
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.feature.settings.SettingsSwitchCard
import gomeng.dev.stashplayer.feature.settings.ShortsHistoryReset
import gomeng.dev.stashplayer.feature.settings.ShortsMaxDurationSliderCard
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class ShortsSheet(val title: Int) {
    Next(R.string.shorts_up_next),
    Settings(R.string.shorts_settings),
    History(R.string.shorts_history),
    Guide(R.string.playback_shorts_guide),
}

@Composable
internal fun ShortsToolbar(
    modifier: Modifier,
    loadingMore: Boolean,
    onOpen: (ShortsSheet) -> Unit,
    muted: Boolean? = null,
    onMute: () -> Unit = {},
    onExit: () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(start = 21.dp, end = 17.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(R.string.navigation_shorts_label), Modifier.weight(1f),
            color = Color.White, fontSize = 28.sp, fontWeight = FontWeight(750), letterSpacing = (-1.3).sp,
        )
        if (loadingMore) InfiniteProgressIndicator(Modifier.size(18.dp), color = Color.White)
        val ring = Modifier.size(48.dp).border(1.dp, Color(0x20FFFFFF), CircleShape)
        if (muted != null) {
            IconButton(onExit, ring, backgroundColor = Color(0x61191A23), cornerRadius = 24.dp) {
                Icon(Icons.Outlined.Close, stringResource(R.string.playback_device_close), Modifier.size(22.dp), Color.White)
            }
            IconButton(onMute, ring, backgroundColor = Color(0x61191A23), cornerRadius = 24.dp) {
                Icon(
                    if (muted) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                    stringResource(if (muted) R.string.playback_device_sound else R.string.playback_device_mute),
                    Modifier.size(22.dp), Color.White,
                )
            }
        }
        IconButton({ onOpen(ShortsSheet.Next) }, ring, backgroundColor = Color(0x61191A23), cornerRadius = 24.dp) {
            Icon(Icons.AutoMirrored.Outlined.QueueMusic, stringResource(R.string.shorts_up_next), Modifier.size(22.dp), Color.White)
        }
        IconButton({ onOpen(ShortsSheet.Settings) }, ring, backgroundColor = Color(0x61191A23), cornerRadius = 24.dp) {
            Icon(Icons.Outlined.Tune, stringResource(R.string.shorts_settings), Modifier.size(22.dp), Color.White)
        }
    }
}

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
    onOpenDevice: (() -> Unit)? = null,
    onResetDeviceHistory: (suspend () -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = { onShow(if (sheet == ShortsSheet.History || sheet == ShortsSheet.Guide) ShortsSheet.Settings else null) },
        containerColor = MiuixTheme.colorScheme.background,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(sheet.title), Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (sheet == ShortsSheet.History || sheet == ShortsSheet.Guide) {
                TextButton(stringResource(R.string.settings_back_button), onClick = { onShow(ShortsSheet.Settings) })
            }
        }
        if (sheet == ShortsSheet.Next) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(
                        R.string.playback_shorts_position,
                        if (feed.items.isEmpty()) 0 else feed.activeIndex + 1, feed.items.size,
                    ),
                    Modifier.weight(1f), fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
                TextButton(
                    stringResource(R.string.shorts_shuffle),
                    onClick = {
                        onShow(null)
                        onShuffle()
                    },
                )
            }
        }
        key(sheet) {
            val start = if (sheet == ShortsSheet.Next) feed.activeIndex.coerceAtLeast(0) else 0
            val titles = remember(feed.items) { feed.items.associate { it.scene.id to it.scene.title } }
            LazyColumn(
                state = rememberLazyListState(start),
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 540.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (sheet) {
                    ShortsSheet.Settings -> {
                        if (onOpenDevice != null) {
                            item {
                                TextButton(
                                    stringResource(R.string.playback_device_open),
                                    onClick = {
                                        onShow(null)
                                        onOpenDevice()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        item { ShortsMaxDurationSliderCard(maxDuration, onDurationChange) }
                        item {
                            SettingsSwitchCard(
                                R.string.settings_background_playback_title,
                                R.string.settings_background_playback_description, background, onBackgroundChange,
                            )
                        }
                        item {
                            TextButton(stringResource(R.string.playback_shorts_guide),
                                onClick = { onShow(ShortsSheet.Guide) }, modifier = Modifier.fillMaxWidth())
                        }
                        item {
                            TextButton(stringResource(R.string.shorts_history),
                                onClick = { onShow(ShortsSheet.History) }, modifier = Modifier.fillMaxWidth())
                        }
                        item { ShortsHistoryReset(onResetDeviceHistory) }
                    }
                    ShortsSheet.Guide -> item { ShortsGestureGuide() }
                    ShortsSheet.Next -> {
                        itemsIndexed(feed.items, key = { _, item -> item.scene.id }) { index, item ->
                            val status = when {
                                index == feed.activeIndex -> stringResource(R.string.playback_current)
                                item.scene.id in prepared -> stringResource(R.string.shorts_prepared)
                                index in (feed.activeIndex + 1)..(feed.activeIndex + 2) -> stringResource(R.string.shorts_preparing)
                                else -> null
                            }
                            ShortsSequenceItem(item, index == feed.activeIndex, status) {
                                onShow(null)
                                onPlay(index)
                            }
                        }
                        if (feed.hasMore) item {
                            TextButton(
                                text = stringResource(if (feed.status == ShortsFeedStatus.Error) R.string.shorts_retry_action else R.string.shorts_more),
                                onClick = onLoadMore,
                                enabled = feed.status != ShortsFeedStatus.Loading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    ShortsSheet.History -> {
                        item {
                            Text(
                                stringResource(R.string.playback_shorts_summary,
                                    history.count { it.explicitFeedback == ShortsExplicitFeedback.Liked },
                                    history.sumOf { it.completedCount }, history.sumOf { it.skipCount }),
                                fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                        item { ShortsHistoryReset(onResetDeviceHistory) }
                        if (history.isEmpty()) item { Text(stringResource(R.string.shorts_history_empty)) }
                        items(history, key = { it.sceneId }) { record ->
                            Card(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(titles[record.sceneId] ?: stringResource(R.string.shorts_history_scene, record.sceneId))
                                    val seconds = (record.totalWatchMs / 1_000L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
                                    Text(
                                        pluralStringResource(
                                            R.plurals.shorts_history_stats, seconds,
                                            record.completedCount, record.skipCount, seconds,
                                        ),
                                        fontSize = 13.sp,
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
        if (sheet == ShortsSheet.Next) {
            TextButton(
                text = stringResource(R.string.playback_shorts_continue),
                onClick = { onShow(null) }, modifier = Modifier.fillMaxWidth().padding(16.dp),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

@Composable
private fun ShortsSequenceItem(item: ShortsFeedItem, current: Boolean, status: String?, onPlay: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val scene = item.scene
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(if (current) colors.primary.copy(alpha = .12f) else colors.surfaceContainer)
            .semantics { selected = current }.clickable(role = Role.Button, onClick = onPlay).padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = rememberStashThumbnailModel(scene.thumbnailUrl, LocalStashSession.current.active),
            contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(50.dp, 60.dp).clip(RoundedCornerShape(9.dp)).background(colors.background),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(scene.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(scene.studio, scene.durationText, stringResource(R.string.shorts_score, item.recommendationScore))
                    .filter(String::isNotBlank).joinToString(" · "),
                fontSize = 12.sp, color = colors.onSurfaceSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            current -> Text(stringResource(R.string.playback_current), color = colors.primary, fontSize = 13.sp)
            item.explicitFeedback == ShortsExplicitFeedback.Liked ->
                Icon(Icons.Filled.Favorite, stringResource(R.string.shorts_like_content_description), Modifier.size(19.dp), Color(0xFFFF4E75))
            item.explicitFeedback == ShortsExplicitFeedback.NotInterested ->
                Icon(Icons.Outlined.ThumbDown, stringResource(R.string.shorts_not_interested_content_description), Modifier.size(19.dp))
            status != null -> Text(status, fontSize = 13.sp, color = colors.onSurfaceSecondary)
        }
    }
}

@Composable
private fun ShortsGestureGuide() {
    Card(Modifier.fillMaxWidth()) {
        listOf(
            R.string.playback_shorts_up to R.string.playback_shorts_next,
            R.string.playback_shorts_down to R.string.playback_shorts_previous,
            R.string.playback_shorts_tap to R.string.playback_shorts_toggle,
            R.string.playback_shorts_double to R.string.playback_shorts_react,
            R.string.playback_shorts_hold to R.string.playback_shorts_speed,
            R.string.playback_shorts_drag to R.string.playback_shorts_seek,
        ).forEach { (gesture, outcome) ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp)) {
                Text(stringResource(gesture), Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(stringResource(outcome), color = MiuixTheme.colorScheme.onSurfaceSecondary)
            }
        }
    }
}
