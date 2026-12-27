package gomeng.dev.stashplayer.core.ui.designsystem

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun StashSurfaceColorRole.toStashSurfaceThemeColor(): Color = when (this) {
    StashSurfaceColorRole.Background -> MiuixTheme.colorScheme.background
    StashSurfaceColorRole.Surface -> MiuixTheme.colorScheme.surface
    StashSurfaceColorRole.SurfaceContainer -> MiuixTheme.colorScheme.surfaceContainer
    StashSurfaceColorRole.SurfaceContainerHigh -> MiuixTheme.colorScheme.surfaceContainerHigh
    StashSurfaceColorRole.SurfaceVariant -> MiuixTheme.colorScheme.surfaceVariant
    StashSurfaceColorRole.OnSurface -> MiuixTheme.colorScheme.onSurface
    StashSurfaceColorRole.OnSurfaceVariant -> MiuixTheme.colorScheme.onSurfaceSecondary
    StashSurfaceColorRole.Outline -> MiuixTheme.colorScheme.outline
    StashSurfaceColorRole.Error -> MiuixTheme.colorScheme.error
    StashSurfaceColorRole.ErrorContainer -> MiuixTheme.colorScheme.errorContainer
    StashSurfaceColorRole.OnError -> MiuixTheme.colorScheme.onError
    StashSurfaceColorRole.OnErrorContainer -> MiuixTheme.colorScheme.onErrorContainer
    StashSurfaceColorRole.PlayerChromeBlack -> Color.Black
    StashSurfaceColorRole.PlayerChromeOnBlack -> Color.White
}
