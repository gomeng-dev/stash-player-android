package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.local.PLAYLIST_NAME_LIMIT
import gomeng.dev.stashplayer.core.local.SAVED_PLAYBACK_QUEUE_LIMIT
import gomeng.dev.stashplayer.core.local.SavedQueueSnapshot
import gomeng.dev.stashplayer.core.local.resumeItem
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.designsystem.StashRadii
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun PlaylistSaveSheet(
    snapshot: SavedQueueSnapshot,
    server: StashServerProfile?,
    atCapacity: Boolean,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    onSave: suspend (String) -> Boolean,
    onSaved: () -> Unit,
) {
    val current = snapshot.queue.resumeItem() ?: return
    val positionMs = if (snapshot.queue.currentSceneId == current.sceneId) snapshot.positionMs else 0L
    val colors = MiuixTheme.colorScheme
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var full by remember(atCapacity) { mutableStateOf(atCapacity) }

    fun save() {
        if (busy || full) return
        busy = true
        failed = false
        val label = name.trim().ifBlank { current.title }
        scope.launch {
            val saved = try {
                onSave(label)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                return@launch
            } finally {
                busy = false
            }
            if (saved) onSaved() else full = true
        }
    }

    LibraryMenuSheet(
        title = stashString(R.string.playlist_save_title),
        onDismiss = { if (!busy) onDismiss() },
        onBack = onBack?.let { back -> { if (!busy) back() } },
        allowDismiss = !busy,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerPlaylistThumbnail(current.thumbnailUrl, server, current.title)
            Column(Modifier.weight(1f)) {
                Text(
                    current.title, color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stashString(R.string.renewal_library_from, snapshot.queue.items.size, formatPlayerPosition(positionMs)),
                    color = colors.onSurfaceVariantSummary, fontSize = 13.sp,
                )
            }
        }
        VideoFilterInput(
            label = stashString(R.string.playlist_save_name),
            value = name,
            placeholder = current.title,
            onChange = { if (!busy) name = it.take(PLAYLIST_NAME_LIMIT).trimEnd { ch -> ch.isHighSurrogate() } },
        )
        Text(
            when {
                full -> stashString(R.string.saved_queues_limit_reached, SAVED_PLAYBACK_QUEUE_LIMIT)
                failed -> stashString(R.string.playlist_save_failed)
                else -> stashString(R.string.playlist_save_resume)
            },
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }.padding(vertical = 8.dp),
            color = if (full || failed) colors.error else colors.onSurfaceVariantSummary,
            fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        LibraryPill(
            label = stashString(if (busy) R.string.playlist_saving else R.string.playlist_save_copy),
            onClick = ::save, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            primary = true, enabled = !busy && !full, fontSize = 16.sp,
        )
    }
}

@Composable
internal fun PlayerPlaylistThumbnail(
    thumbnailUrl: String?,
    serverProfile: StashServerProfile?,
    title: String,
) {
    val thumbnailModel = rememberStashThumbnailModel(thumbnailUrl, serverProfile)
    Box(
        modifier = Modifier
            .size(width = 80.dp, height = 51.dp)
            .clip(RoundedCornerShape(StashRadii.Thumbnail))
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = .08f)),
        contentAlignment = Alignment.Center,
    ) {
        if (thumbnailModel != null) {
            AsyncImage(
                model = thumbnailModel,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Text(
                text = stashString(R.string.auto_kr_0468),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
}
