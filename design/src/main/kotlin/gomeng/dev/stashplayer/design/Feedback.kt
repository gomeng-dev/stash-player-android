package gomeng.dev.stashplayer.design

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet

// The screen hosting navigation owns this state so a result can follow the user across tabs.
val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }

// A MIUIX window installs its own Android locals. Carry over the app's language and
// scaling, leaving the new window in control of focus, input methods and insets.
@Composable
internal fun windowContentLocals(): Array<ProvidedValue<*>> = arrayOf(
    LocalContext provides LocalContext.current,
    LocalConfiguration provides LocalConfiguration.current,
    LocalDensity provides LocalDensity.current,
)

@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MiuixTheme.colorScheme.surfaceContainer,
    contentColor: Color = MiuixTheme.colorScheme.onSurface,
    allowDismiss: Boolean = true,
    sheetMaxWidth: Dp = 560.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val locals = windowContentLocals()
    WindowBottomSheet(
        show = true,
        backgroundColor = containerColor,
        sheetMaxWidth = sheetMaxWidth,
        allowDismiss = allowDismiss,
        onDismissRequest = onDismissRequest,
        cornerRadius = 28.dp,
        insideMargin = DpSize(0.dp, 0.dp),
        outsideMargin = DpSize(0.dp, 0.dp),
    ) {
        // The sheet has its own window, so it does not inherit the activity's navigation icon color.
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        if (window != null) SideEffect {
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars =
                containerColor.luminance() > 0.5f
        }
        CompositionLocalProvider(*locals, LocalContentColor provides contentColor) {
            Column(modifier.navigationBarsPadding().imePadding(), content = content)
        }
    }
}
