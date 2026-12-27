package gomeng.dev.stashplayer.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StashAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    colors: ButtonColors = ButtonDefaults.buttonColorsPrimary(),
    insideMargin: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = 48.dp,
        minHeight = 48.dp,
        colors = colors,
        insideMargin = insideMargin,
        content = content,
    )
}

@Composable
fun StashTextAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    colors: ButtonColors = ButtonDefaults.buttonColors(
        color = Color.Transparent,
        disabledColor = Color.Transparent,
        contentColor = MiuixTheme.colorScheme.primary,
        disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface,
    ),
    insideMargin: PaddingValues = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
    content: @Composable RowScope.() -> Unit,
) {
    StashAction(onClick, modifier, enabled, cornerRadius, colors, insideMargin, content)
}

@Composable
fun StashOutlineAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    border: BorderStroke = BorderStroke(1.dp, MiuixTheme.colorScheme.dividerLine),
    colors: ButtonColors = ButtonDefaults.buttonColors(
        color = Color.Transparent,
        disabledColor = Color.Transparent,
        contentColor = MiuixTheme.colorScheme.primary,
        disabledContentColor = MiuixTheme.colorScheme.disabledOnSurface,
    ),
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    StashAction(
        onClick, modifier.border(border, RoundedCornerShape(cornerRadius)), enabled,
        cornerRadius, colors, insideMargin, content,
    )
}
