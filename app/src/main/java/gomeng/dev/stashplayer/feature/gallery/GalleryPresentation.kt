package gomeng.dev.stashplayer.feature.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.design.StashIcons
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashAction
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GallerySheet(
    title: String,
    onDismiss: () -> Unit,
    showDone: Boolean = false,
    actionLabel: String? = null,
    onAction: () -> Unit = onDismiss,
    centerTitle: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MiuixTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
            .heightIn(max = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.86f)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
            .semantics { paneTitle = title },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title, Modifier.weight(1f).padding(start = if (centerTitle) 48.dp else 0.dp).semantics { heading() },
                style = MiuixTheme.textStyles.title2,
                textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                Icon(StashIcons.X, stringResource(R.string.gallery_photo_viewer_close_action))
            }
        }
        Column(
            Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        if (showDone || actionLabel != null) {
            StashAction(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                cornerRadius = if (actionLabel != null) 28.dp else 16.dp,
            ) {
                Text(actionLabel ?: stringResource(R.string.gallery_renewal_done))
            }
        }
    }
}

@Composable
internal fun GallerySegments(
    labels: List<String>,
    selected: Int,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(16.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh).padding(4.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = selected == i
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (active) MiuixTheme.colorScheme.surface else Color.Transparent)
                    .selectable(active, role = Role.Tab) { onChoose(i) }
                    .heightIn(min = 44.dp).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = MiuixTheme.textStyles.subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
