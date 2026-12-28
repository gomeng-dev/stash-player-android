package gomeng.dev.stashplayer.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.StashMark
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import kotlin.math.roundToLong
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun libraryGutter(wide: Boolean): Dp = when {
    wide -> 22.dp
    currentWindowSizeDp().width < 370.dp -> 14.dp
    else -> 18.dp
}

@Composable
internal fun LibraryHeader(
    inset: Dp,
    onOpenSettings: () -> Unit,
    onOpenSearch: (() -> Unit)?,
    title: String? = null,
    scrolled: Boolean = false,
    searchLabel: String = stashString(R.string.auto_kr_0003),
    searchOpen: Boolean = false,
    beforeSearch: (@Composable () -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val window = currentWindowSizeDp()
    val compact = window.width < 370.dp || window.height < 550.dp
    val home = title == null
    Row(
        Modifier.fillMaxWidth().heightIn(min = if (home || compact) 60.dp else 72.dp)
            .padding(start = inset, end = inset - 2.dp, top = if (home && !compact) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (title == null) {
            StashMark()
            Text(
                stashString(R.string.renewal_library_brand), Modifier.padding(start = 4.dp),
                color = colors.onSurface, fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.1).sp, fontSize = 26.sp,
            )
            Spacer(Modifier.weight(1f))
        } else {
            Text(
                title, Modifier.weight(1f), color = colors.onSurface, fontWeight = FontWeight.Bold,
                fontSize = if (scrolled) 25.sp else 30.sp, letterSpacing = (-1).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        beforeSearch?.invoke()
        if (onOpenSearch != null) {
            LibraryIconButton(
                if (searchOpen) Icons.AutoMirrored.Outlined.ArrowBack else MiuixIcons.Basic.Search,
                if (searchOpen) stashString(R.string.settings_back_button) else searchLabel,
                onOpenSearch, background = colors.surfaceContainerHigh, size = 24.dp,
            )
        }
        LibraryIconButton(
            ImageVector.vectorResource(R.drawable.renewal_library_settings), stashString(R.string.navigation_settings_label), onOpenSettings,
            background = colors.surfaceContainerHigh, size = 23.dp,
        )
    }
}

@Composable
internal fun LibraryHeading(
    title: String,
    count: String?,
    modifier: Modifier = Modifier,
    action: String? = null,
    actionIcon: ImageVector? = null,
    trailingIcon: Boolean = false,
    actionEnabled: Boolean = true,
    onAction: () -> Unit = {},
) {
    val compact = currentWindowSizeDp().width < 370.dp
    val colors = MiuixTheme.colorScheme
    val muted = colors.onSurfaceVariantSummary
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                title, Modifier.alignByBaseline().weight(1f, fill = false), color = colors.onSurface,
                fontSize = if (compact) 18.sp else 20.sp, fontWeight = FontWeight.Bold,
                letterSpacing = (-.5).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (count != null) Text(
                count, Modifier.alignByBaseline(), color = muted, fontSize = 14.sp, fontWeight = FontWeight.Medium,
            )
        }
        if (action != null) {
            val tint = if (actionEnabled) muted else colors.disabledOnSurface
            Row(
                Modifier.heightIn(min = 48.dp).clickable(enabled = actionEnabled, role = Role.Button, onClick = onAction),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                if (!trailingIcon && actionIcon != null) Icon(actionIcon, null, Modifier.size(16.dp), tint = tint)
                Text(action, color = tint, fontSize = if (compact) 12.sp else 13.sp, fontWeight = FontWeight.Medium)
                if (trailingIcon && actionIcon != null) Icon(actionIcon, null, Modifier.size(17.dp), tint = tint)
            }
        }
    }
}

internal fun SceneCardModel.progressTime(): String? {
    if (progress <= 0f || !progress.isFinite()) return null
    val parts = durationText.split(':')
    if (parts.size !in 2..3) return null
    val seconds = parts.fold(0L) { acc, part ->
        val value = part.toLongOrNull()?.takeIf { it >= 0 } ?: return null
        if (value > 999_999L) return null
        acc * 60 + value
    }
    return if (seconds == 0L) null else formatPlayerPosition((seconds * progress.coerceAtMost(1f).toDouble()).roundToLong() * 1000)
}
