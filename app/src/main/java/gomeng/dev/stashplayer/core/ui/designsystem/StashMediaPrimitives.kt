package gomeng.dev.stashplayer.core.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.foundation.border
import androidx.compose.ui.semantics.selected
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import gomeng.dev.stashplayer.design.StashTextAction
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun StashGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = stashMediaPrimitivePolicy().cardCornerRadiusDp.dp,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        cornerRadius = cornerRadius,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surface),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            top.yukonga.miuix.kmp.theme.LocalContentColor provides MiuixTheme.colorScheme.onSurface,
        ) {
            Box(modifier = Modifier.padding(contentPadding)) { content() }
        }
    }
}

@Composable
fun StashGradientScrim(
    modifier: Modifier = Modifier,
    topColor: Color = Color.Transparent,
    bottomColor: Color = Color.Black.copy(alpha = StashAlpha.ScrimBottom),
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(topColor, bottomColor),
            ),
        ),
    )
}

@Composable
fun StashIconActionButton(
    semantics: StashIconActionSemantics,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = semantics.selected,
    containerAlpha: Float = StashAlpha.IconAction,
    selectedContainerAlpha: Float = StashAlpha.IconActionSelected,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
    icon: @Composable () -> Unit,
) {
    val containerColor = if (selected) {
        MiuixTheme.colorScheme.secondaryContainer.copy(alpha = selectedContainerAlpha)
    } else {
        MiuixTheme.colorScheme.surface.copy(alpha = containerAlpha)
    }
    StashTextAction(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(
                minWidth = stashMediaPrimitivePolicy().iconActionMinTouchTargetDp.dp,
                minHeight = stashMediaPrimitivePolicy().iconActionMinTouchTargetDp.dp,
            )
            .background(containerColor, RoundedCornerShape(StashRadii.Pill))
            .semantics { contentDescription = semantics.contentDescription },
        insideMargin = contentPadding,
    ) {
        icon()
    }
}

@Composable
fun StashMetadataBadge(
    badge: StashMetadataBadgeModel,
    modifier: Modifier = Modifier,
) {
    if (!badge.isVisible) return
    val visibility = stashCompactChipVisibilityPolicy(StashCompactChipKind.MetadataBadge)
    Surface(
        modifier = modifier.semantics { contentDescription = badge.accessibilityLabel },
        shape = RoundedCornerShape(StashRadii.Pill),
        color = visibility.containerRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.containerAlpha),
        contentColor = visibility.contentRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.contentAlpha),
        border = BorderStroke(1.dp, visibility.borderRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.borderAlpha)),
    ) {
        Text(
            text = badge.displayLabel,
            modifier = Modifier.wrapContentSize().padding(horizontal = StashSpacing.ChipGap, vertical = 3.dp),
            style = MiuixTheme.textStyles.footnote2,
            maxLines = stashMediaPrimitivePolicy().metadataBadgeMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StashTagChip(
    tag: StashTagChipModel,
    modifier: Modifier = Modifier,
) {
    if (!tag.isVisible) return
    val visibility = stashCompactChipVisibilityPolicy(StashCompactChipKind.Tag)
    Surface(
        modifier = modifier.semantics { contentDescription = tag.accessibilityLabel },
        shape = RoundedCornerShape(StashRadii.Pill),
        color = visibility.containerRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.containerAlpha),
        contentColor = visibility.contentRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.contentAlpha),
        border = BorderStroke(1.dp, visibility.borderRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.borderAlpha)),
    ) {
        Text(
            text = tag.displayLabel,
            modifier = Modifier.wrapContentSize().padding(horizontal = StashSpacing.ChipGap, vertical = 3.dp),
            style = MiuixTheme.textStyles.footnote2,
            maxLines = stashMediaPrimitivePolicy().tagChipMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun StashVisibilityFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val tone = when {
        !enabled -> StashFilterChipTone.Disabled
        selected -> StashFilterChipTone.Selected
        else -> StashFilterChipTone.Unselected
    }
    val visibility = stashFilterChipVisibilityPolicy(tone)
    val containerColor = visibility.containerRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.containerAlpha)
    val contentColor = visibility.contentRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.contentAlpha)
    val borderColor = visibility.borderRole.toMediaPrimitiveThemeColor().copy(alpha = visibility.borderAlpha)

    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(StashRadii.Pill),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) { label() }
    }
}

@Composable
fun StashMediaCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    cornerRadius: Dp = stashMediaPrimitivePolicy().cardCornerRadiusDp.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    Card(
        modifier = if (selected) modifier.border(2.dp, scheme.primary, RoundedCornerShape(cornerRadius)) else modifier,
        cornerRadius = cornerRadius,
        colors = CardDefaults.defaultColors(color = if (selected) scheme.primaryContainer else scheme.surface),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            top.yukonga.miuix.kmp.theme.LocalContentColor provides if (selected) scheme.onPrimaryContainer else scheme.onSurface,
        ) {
            Box(content = content)
        }
    }
}

fun Modifier.stashThumbnailClip(): Modifier = clip(
    RoundedCornerShape(
        topStart = stashMediaPrimitivePolicy().thumbnailCornerRadiusDp.dp,
        topEnd = stashMediaPrimitivePolicy().thumbnailCornerRadiusDp.dp,
    ),
)

@Composable
private fun StashActionPillColorRole.toMediaPrimitiveThemeColor(): Color = when (this) {
    StashActionPillColorRole.SurfaceContainer -> MiuixTheme.colorScheme.surfaceContainer
    StashActionPillColorRole.SurfaceVariant -> MiuixTheme.colorScheme.surfaceVariant
    StashActionPillColorRole.OnSurface -> MiuixTheme.colorScheme.onSurface
    StashActionPillColorRole.OnSurfaceVariant -> MiuixTheme.colorScheme.onSurfaceSecondary
    StashActionPillColorRole.Primary -> MiuixTheme.colorScheme.primary
    StashActionPillColorRole.PrimaryContainer -> MiuixTheme.colorScheme.primaryContainer
    StashActionPillColorRole.OnPrimaryContainer -> MiuixTheme.colorScheme.onPrimaryContainer
    StashActionPillColorRole.Error -> MiuixTheme.colorScheme.error
    StashActionPillColorRole.ErrorContainer -> MiuixTheme.colorScheme.errorContainer
    StashActionPillColorRole.Outline -> MiuixTheme.colorScheme.outline
}
