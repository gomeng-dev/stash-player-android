package gomeng.dev.stashplayer.feature.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.SceneProgress
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.library.progressTime
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun QueueSceneRow(
    title: String,
    thumbnail: String?,
    server: StashServerProfile?,
    subtitle: String,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    detail: String? = null,
    current: Boolean = false,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val screen = currentWindowSizeDp().width
    val width = if (screen >= 600.dp) 112.dp else (screen * .155f).coerceIn(56.dp, 82.dp)
    val stackActions = screen < 360.dp || (screen < 540.dp && LocalDensity.current.fontScale > 1.25f)
    val top = if (index == 0) 20.dp else 0.dp
    val bottom = if (index == count - 1) 20.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    val tint = if (current) colors.primary else colors.onSurfaceVariantSummary
    Column(
        modifier.fillMaxWidth().clip(shape).background(colors.surface)
            .then(if (current) Modifier.background(colors.primary.copy(alpha = .10f)) else Modifier),
    ) {
        if (index != 0) {
            Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(colors.dividerLine))
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = if (stackActions) 68.dp else 86.dp).clickable(role = Role.Button, onClick = onOpen)
                    .padding(vertical = 11.dp, horizontal = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier.width(width).aspectRatio(1.5f).clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainerHigh),
                ) {
                    AsyncImage(
                        model = rememberStashThumbnailModel(thumbnail, server), contentDescription = null,
                        modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                    )
                    SceneProgress(progress, Modifier.align(Alignment.BottomCenter))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        title, color = if (current) colors.primary else colors.onSurface,
                        fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Text(subtitle, color = tint, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (detail != null) Text(detail, color = tint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!stackActions) actions()
        }
        if (stackActions) {
            Row(Modifier.align(Alignment.End).padding(end = 6.dp, bottom = 4.dp), content = actions)
        }
    }
}

@Composable
internal fun QueueButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    LibraryIconButton(
        icon, label, onClick, Modifier.semantics { if (!enabled) disabled() },
        enabled = enabled, tint = tint, size = 19.dp,
    )
}

@Composable
internal fun AddToQueueButton(scene: SceneCardModel, queued: Boolean, onClick: () -> Unit) {
    QueueButton(
        if (queued) Icons.AutoMirrored.Outlined.PlaylistAddCheck else Icons.AutoMirrored.Outlined.PlaylistAdd,
        stashString(if (queued) R.string.auto_kr_0041 else R.string.auto_kr_0038, scene.title),
        onClick, enabled = !queued,
    )
}

@Composable
internal fun QueueEmptyRow(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier.fillMaxWidth().heightIn(min = 68.dp).clip(RoundedCornerShape(20.dp)).background(colors.surface)
            .clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 15.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stashString(R.string.renewal_library_empty), Modifier.weight(1f), color = colors.onSurface, fontSize = 14.sp)
        Text(stashString(R.string.renewal_library_explore), color = colors.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(16.dp), colors.primary)
    }
}

@Composable
internal fun QueueButtons(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val padding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            LibraryPill(
                stashString(R.string.auto_kr_0497), onPlay,
                icon = ImageVector.vectorResource(R.drawable.renewal_library_play), primary = true,
                contentPadding = padding, fontSize = 15.sp,
            )
            LibraryPill(
                stashString(R.string.player_v5_shuffle), onShuffle, icon = Icons.Outlined.Shuffle,
                contentPadding = padding, fontSize = 15.sp,
            )
        }
        LibraryIconButton(
            Icons.Outlined.DeleteOutline, stashString(R.string.auto_kr_0501), onClear,
            background = colors.surfaceContainerHigh,
        )
    }
}

internal fun SceneCardModel.historyLabel(completed: Boolean): String {
    val watched = when {
        completed -> stashString(R.string.renewal_library_watched)
        else -> progressTime()?.let { stashString(R.string.renewal_library_history_time, it) }
    }
    return listOfNotNull(watched, durationText.takeIf(String::isNotBlank)).joinToString(" · ")
}

internal fun SceneCardModel.libraryLabel(): String = listOfNotNull(
    durationText.takeIf(String::isNotBlank),
    metadataBadges.firstOrNull { it.id == "resolution" }?.label ?: studio.takeIf(String::isNotBlank),
).joinToString(" · ")
