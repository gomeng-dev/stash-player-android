package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.ModalBottomSheet
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Convert the current app window using the UI scale applied to this composition. */
@Composable
internal fun currentWindowSizeDp(): DpSize {
    val pixels = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { DpSize(pixels.width.toDp(), pixels.height.toDp()) }
}

@Composable
internal fun isShortLandscapeMenu(): Boolean =
    currentWindowSizeDp().let { it.width > it.height && it.height <= 545.dp }

/** Keep the visible V5 pill inside a full-height touch target. */
@Composable
internal fun LibraryChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    count: Int? = null,
    active: Boolean = false,
    accent: Boolean = false,
    enabled: Boolean = true,
    dropdown: Boolean = false,
    dismissible: Boolean = false,
    containerColor: Color = MiuixTheme.colorScheme.surface,
) {
    val colors = MiuixTheme.colorScheme
    val small = currentWindowSizeDp().width < 380.dp
    val foreground = if (active || accent) colors.primary else colors.onSurface
    Row(
        modifier.heightIn(min = 48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .then(if (active) Modifier.semantics { selected = true } else Modifier)
            .alpha(if (enabled) 1f else .42f)
            .padding(vertical = 5.dp)
            .background(if (active) colors.primary.copy(alpha = .12f) else containerColor, CircleShape)
            .padding(horizontal = if (small) 12.dp else 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (small) 5.dp else 7.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(16.dp), tint = foreground)
        Text(
            label, Modifier.widthIn(max = 230.dp), color = foreground, fontWeight = FontWeight.Medium,
            fontSize = if (small) 13.sp else 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        if (count != null) Text(count.toString(), color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        if (dropdown || dismissible) Icon(
            if (dropdown) Icons.Outlined.ExpandMore else Icons.Outlined.Close, null, Modifier.size(16.dp), tint = foreground,
        )
    }
}

@Composable
internal fun LibraryPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = false,
    destructive: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    fontSize: TextUnit = 14.sp,
) {
    val colors = MiuixTheme.colorScheme
    val foreground = when {
        destructive -> colors.error
        primary -> colors.onPrimary
        else -> colors.onSurface
    }
    Row(
        modifier.heightIn(min = 44.dp).clip(CircleShape).alpha(if (enabled) 1f else .45f)
            .background(if (primary) colors.primary else colors.surfaceContainerHigh)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = foreground)
        Text(
            label, color = foreground, fontWeight = FontWeight.SemiBold, fontSize = fontSize,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun LibraryIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = MiuixTheme.colorScheme.onSurface,
    background: Color = Color.Transparent,
    size: Dp = 20.dp,
) {
    IconButton(
        onClick = onClick, enabled = enabled,
        modifier = modifier.size(48.dp).alpha(if (enabled) 1f else .34f),
    ) {
        Box(Modifier.size(44.dp).background(background, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, label, Modifier.size(size), tint = tint)
        }
    }
}

@Composable
internal fun LibraryActionSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    LibraryMenuSheet(title, onDismiss) {
        LibraryActionGroup(content = content)
    }
}

@Composable
internal fun LibraryMenuSheet(
    title: String,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val shortLandscape = isShortLandscapeMenu()
    ModalBottomSheet(
        onDismissRequest = onBack ?: onDismiss,
        containerColor = colors.background,
        sheetMaxWidth = if (shortLandscape) 492.dp else 560.dp,
    ) {
        Column(
            Modifier.fillMaxWidth().semantics { paneTitle = title }
                .padding(horizontal = 18.dp).padding(bottom = 16.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (onBack != null) {
                    LibraryIconButton(
                        Icons.AutoMirrored.Outlined.ArrowBack, stashString(R.string.settings_back_button),
                        onBack, Modifier.align(Alignment.CenterStart),
                    )
                }
                Text(
                    title, modifier = Modifier.padding(horizontal = 48.dp).semantics { heading() },
                    fontSize = 20.sp, textAlign = TextAlign.Center,
                    color = colors.onSurface, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                LibraryIconButton(
                    Icons.Outlined.Close, stashString(R.string.renewal_library_close),
                    onDismiss, Modifier.align(Alignment.CenterEnd),
                )
            }
            key(title) {
                Column(
                    Modifier.fillMaxWidth().weight(1f, fill = false).padding(top = if (shortLandscape) 0.dp else 10.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (shortLandscape) 6.dp else 12.dp),
                    content = content,
                )
            }
        }
    }
}

@Composable
internal fun LibraryActionGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MiuixTheme.colorScheme.surface),
        content = content,
    )
}

@Composable
internal fun LibraryAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    minHeight: Dp = 54.dp,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val foreground = if (checked == true) colors.primary else colors.onSurface
    Row(
        modifier.fillMaxWidth().heightIn(min = minHeight)
            .then(if (checked != null) Modifier.semantics { selected = checked } else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else .45f)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(20.dp), tint = foreground)
        Text(label, Modifier.weight(1f), color = foreground, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        if (trailing != null) trailing()
        else if (checked == true) Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = foreground)
    }
}

@Composable
internal fun LibraryMenuDivider() {
    HorizontalDivider(Modifier.padding(start = 50.dp, end = 16.dp), color = MiuixTheme.colorScheme.dividerLine.copy(alpha = .4f))
}

@Composable
internal fun LibraryMenuRow(
    icon: ImageVector,
    label: String,
    detail: String? = null,
    enabled: Boolean = true,
    checked: Boolean? = null,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    LibraryAction(label, onClick, icon = icon, enabled = enabled, checked = checked, minHeight = 50.dp) {
        if (detail != null) {
            Text(detail, Modifier.widthIn(max = 104.dp), color = colors.onSurfaceSecondary, fontSize = 14.sp)
        }
        if (checked == true) {
            Icon(Icons.Outlined.Check, null, Modifier.size(20.dp), tint = colors.primary)
        } else {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.onSurfaceSecondary)
        }
    }
}
