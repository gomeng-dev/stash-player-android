package gomeng.dev.stashplayer.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.design.R
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import top.yukonga.miuix.kmp.theme.lightColorScheme

private object StashThemeArgb {
    const val DarkBackground = 0xFF000000
    const val DarkSurface = 0xFF242424
    const val DarkSurfaceVariant = 0xFF28282A
    const val DarkOnSurface = 0xFFF2F2F2
    const val DarkOnSurfaceVariant = 0xFFAAAEB7
    const val DarkOutline = 0xFF3F4048
    const val DarkPrimary = 0xFF7C3AED
    const val DarkOnPrimary = 0xFFFFFFFF
    const val DarkPrimaryContainer = 0xFF312E81
    const val DarkOnPrimaryContainer = 0xFFEDE9FE
    const val DarkSecondary = 0xFF22D3EE
    const val DarkOnSecondary = 0xFF062A33
    const val DarkSecondaryContainer = 0xFF164E63
    const val DarkOnSecondaryContainer = 0xFFCFFAFE
    const val DarkTertiary = 0xFFFBBF24
    const val DarkOnTertiary = 0xFF221A03
    const val DarkError = 0xFFF87171
    const val DarkOnError = 0xFF300304
    const val DarkErrorContainer = 0xFF7F1D1D
    const val DarkOnErrorContainer = 0xFFFEE2E2

    const val LightBackground = 0xFFF6F7F9
    const val LightSurface = 0xFFFFFFFF
    const val LightSurfaceVariant = 0xFFEAECEF
    const val LightOnSurface = 0xFF17191D
    const val LightOnSurfaceVariant = 0xFF616470
    const val LightOutline = 0xFFBFC1CA
    const val LightPrimary = 0xFF6D28D9
    const val LightOnPrimary = 0xFFFFFFFF
    const val LightPrimaryContainer = 0xFFEDE9FE
    const val LightOnPrimaryContainer = 0xFF312E81
    const val LightSecondary = 0xFF0E7490
    const val LightOnSecondary = 0xFFFFFFFF
    const val LightSecondaryContainer = 0xFFCFFAFE
    const val LightOnSecondaryContainer = 0xFF164E63
    const val LightTertiary = 0xFFB45309
    const val LightOnTertiary = 0xFFFFFFFF
    const val LightError = 0xFFDC2626
    const val LightOnError = 0xFFFFFFFF
    const val LightErrorContainer = 0xFFFEE2E2
    const val LightOnErrorContainer = 0xFF7F1D1D
}

private data class StashAccentPalette(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
)

private fun stashAccentPalette(
    accentColor: StashAccentColor,
    darkTheme: Boolean,
): StashAccentPalette = when (accentColor) {
    StashAccentColor.Purple -> if (darkTheme) {
        StashAccentPalette(
            primary = StashThemeArgb.DarkPrimary.toArgbLong(),
            onPrimary = StashThemeArgb.DarkOnPrimary.toArgbLong(),
            primaryContainer = StashThemeArgb.DarkPrimaryContainer.toArgbLong(),
            onPrimaryContainer = StashThemeArgb.DarkOnPrimaryContainer.toArgbLong(),
            secondary = StashThemeArgb.DarkSecondary.toArgbLong(),
            onSecondary = StashThemeArgb.DarkOnSecondary.toArgbLong(),
            secondaryContainer = StashThemeArgb.DarkSecondaryContainer.toArgbLong(),
            onSecondaryContainer = StashThemeArgb.DarkOnSecondaryContainer.toArgbLong(),
        )
    } else {
        StashAccentPalette(
            primary = StashThemeArgb.LightPrimary.toArgbLong(),
            onPrimary = StashThemeArgb.LightOnPrimary.toArgbLong(),
            primaryContainer = StashThemeArgb.LightPrimaryContainer.toArgbLong(),
            onPrimaryContainer = StashThemeArgb.LightOnPrimaryContainer.toArgbLong(),
            secondary = StashThemeArgb.LightSecondary.toArgbLong(),
            onSecondary = StashThemeArgb.LightOnSecondary.toArgbLong(),
            secondaryContainer = StashThemeArgb.LightSecondaryContainer.toArgbLong(),
            onSecondaryContainer = StashThemeArgb.LightOnSecondaryContainer.toArgbLong(),
        )
    }

    StashAccentColor.Blue -> if (darkTheme) {
        StashAccentPalette(
            primary = 0xFF76AAFFu.toLong(),
            onPrimary = 0xFF10205Eu.toLong(),
            primaryContainer = 0xFF1E3A8Au.toLong(),
            onPrimaryContainer = 0xFFE5EFFFu.toLong(),
            secondary = 0xFF38BDF8u.toLong(),
            onSecondary = 0xFF082F49u.toLong(),
            secondaryContainer = 0xFF075985u.toLong(),
            onSecondaryContainer = 0xFFE0F2FEu.toLong(),
        )
    } else {
        StashAccentPalette(
            primary = 0xFF166AEFu.toLong(),
            onPrimary = 0xFFFFFFFFu.toLong(),
            primaryContainer = 0xFFE5EFFFu.toLong(),
            onPrimaryContainer = 0xFF1E3A8Au.toLong(),
            secondary = 0xFF0369A1u.toLong(),
            onSecondary = 0xFFFFFFFFu.toLong(),
            secondaryContainer = 0xFFE0F2FEu.toLong(),
            onSecondaryContainer = 0xFF075985u.toLong(),
        )
    }

    StashAccentColor.Cyan -> if (darkTheme) {
        StashAccentPalette(
            primary = 0xFF22D3EEu.toLong(),
            onPrimary = 0xFF062A33u.toLong(),
            primaryContainer = 0xFF164E63u.toLong(),
            onPrimaryContainer = 0xFFCFFAFEu.toLong(),
            secondary = 0xFF06B6D4u.toLong(),
            onSecondary = 0xFF062A33u.toLong(),
            secondaryContainer = 0xFF155E75u.toLong(),
            onSecondaryContainer = 0xFFCFFAFEu.toLong(),
        )
    } else {
        StashAccentPalette(
            primary = 0xFF0E7490u.toLong(),
            onPrimary = 0xFFFFFFFFu.toLong(),
            primaryContainer = 0xFFCFFAFEu.toLong(),
            onPrimaryContainer = 0xFF164E63u.toLong(),
            secondary = 0xFF0F766Eu.toLong(),
            onSecondary = 0xFFFFFFFFu.toLong(),
            secondaryContainer = 0xFFE0F7FAu.toLong(),
            onSecondaryContainer = 0xFF155E75u.toLong(),
        )
    }

    StashAccentColor.Amber -> if (darkTheme) {
        StashAccentPalette(
            primary = 0xFFD97706u.toLong(),
            onPrimary = 0xFF221A03u.toLong(),
            primaryContainer = 0xFF78350Fu.toLong(),
            onPrimaryContainer = 0xFFFEF3C7u.toLong(),
            secondary = 0xFFF59E0Bu.toLong(),
            onSecondary = 0xFF221A03u.toLong(),
            secondaryContainer = 0xFF92400Eu.toLong(),
            onSecondaryContainer = 0xFFFEF3C7u.toLong(),
        )
    } else {
        StashAccentPalette(
            primary = 0xFFB45309u.toLong(),
            onPrimary = 0xFFFFFFFFu.toLong(),
            primaryContainer = 0xFFFEF3C7u.toLong(),
            onPrimaryContainer = 0xFF78350Fu.toLong(),
            secondary = 0xFFCA8A04u.toLong(),
            onSecondary = 0xFF221A03u.toLong(),
            secondaryContainer = 0xFFFEF9C3u.toLong(),
            onSecondaryContainer = 0xFF713F12u.toLong(),
        )
    }

    StashAccentColor.Rose -> if (darkTheme) {
        StashAccentPalette(
            primary = 0xFFE11D48u.toLong(),
            onPrimary = 0xFFFFFFFFu.toLong(),
            primaryContainer = 0xFF881337u.toLong(),
            onPrimaryContainer = 0xFFFFE4E6u.toLong(),
            secondary = 0xFFFB7185u.toLong(),
            onSecondary = 0xFF3F0713u.toLong(),
            secondaryContainer = 0xFF9F1239u.toLong(),
            onSecondaryContainer = 0xFFFFE4E6u.toLong(),
        )
    } else {
        StashAccentPalette(
            primary = 0xFFBE123Cu.toLong(),
            onPrimary = 0xFFFFFFFFu.toLong(),
            primaryContainer = 0xFFFFE4E6u.toLong(),
            onPrimaryContainer = 0xFF881337u.toLong(),
            secondary = 0xFFE11D48u.toLong(),
            onSecondary = 0xFFFFFFFFu.toLong(),
            secondaryContainer = 0xFFFFE4E6u.toLong(),
            onSecondaryContainer = 0xFF9F1239u.toLong(),
        )
    }
}

data class StashThemeColorSnapshot(
    val modeName: String,
    val backgroundArgb: Long,
    val surfaceArgb: Long,
    val surfaceVariantArgb: Long,
    val onSurfaceArgb: Long,
    val onSurfaceVariantArgb: Long,
    val outlineArgb: Long,
    val primaryArgb: Long,
    val onPrimaryArgb: Long,
    val primaryContainerArgb: Long,
    val onPrimaryContainerArgb: Long,
    val secondaryArgb: Long,
    val onSecondaryArgb: Long,
    val secondaryContainerArgb: Long,
    val onSecondaryContainerArgb: Long,
    val tertiaryArgb: Long,
    val onTertiaryArgb: Long,
    val errorArgb: Long,
    val onErrorArgb: Long,
    val errorContainerArgb: Long,
    val onErrorContainerArgb: Long,
)

fun stashThemeColorSnapshot(
    darkTheme: Boolean,
    accentColor: StashAccentColor = StashAccentColor.default,
): StashThemeColorSnapshot {
    val accentPalette = stashAccentPalette(accentColor, darkTheme)
    return if (darkTheme) {
        StashThemeColorSnapshot(
            modeName = "dark:${accentColor.persistedValue}",
            backgroundArgb = StashThemeArgb.DarkBackground.toArgbLong(),
            surfaceArgb = StashThemeArgb.DarkSurface.toArgbLong(),
            surfaceVariantArgb = StashThemeArgb.DarkSurfaceVariant.toArgbLong(),
            onSurfaceArgb = StashThemeArgb.DarkOnSurface.toArgbLong(),
            onSurfaceVariantArgb = StashThemeArgb.DarkOnSurfaceVariant.toArgbLong(),
            outlineArgb = StashThemeArgb.DarkOutline.toArgbLong(),
            primaryArgb = accentPalette.primary,
            onPrimaryArgb = accentPalette.onPrimary,
            primaryContainerArgb = accentPalette.primaryContainer,
            onPrimaryContainerArgb = accentPalette.onPrimaryContainer,
            secondaryArgb = accentPalette.secondary,
            onSecondaryArgb = accentPalette.onSecondary,
            secondaryContainerArgb = accentPalette.secondaryContainer,
            onSecondaryContainerArgb = accentPalette.onSecondaryContainer,
            tertiaryArgb = StashThemeArgb.DarkTertiary.toArgbLong(),
            onTertiaryArgb = StashThemeArgb.DarkOnTertiary.toArgbLong(),
            errorArgb = StashThemeArgb.DarkError.toArgbLong(),
            onErrorArgb = StashThemeArgb.DarkOnError.toArgbLong(),
            errorContainerArgb = StashThemeArgb.DarkErrorContainer.toArgbLong(),
            onErrorContainerArgb = StashThemeArgb.DarkOnErrorContainer.toArgbLong(),
        )
    } else {
        StashThemeColorSnapshot(
            modeName = "light:${accentColor.persistedValue}",
            backgroundArgb = StashThemeArgb.LightBackground.toArgbLong(),
            surfaceArgb = StashThemeArgb.LightSurface.toArgbLong(),
            surfaceVariantArgb = StashThemeArgb.LightSurfaceVariant.toArgbLong(),
            onSurfaceArgb = StashThemeArgb.LightOnSurface.toArgbLong(),
            onSurfaceVariantArgb = StashThemeArgb.LightOnSurfaceVariant.toArgbLong(),
            outlineArgb = StashThemeArgb.LightOutline.toArgbLong(),
            primaryArgb = accentPalette.primary,
            onPrimaryArgb = accentPalette.onPrimary,
            primaryContainerArgb = accentPalette.primaryContainer,
            onPrimaryContainerArgb = accentPalette.onPrimaryContainer,
            secondaryArgb = accentPalette.secondary,
            onSecondaryArgb = accentPalette.onSecondary,
            secondaryContainerArgb = accentPalette.secondaryContainer,
            onSecondaryContainerArgb = accentPalette.onSecondaryContainer,
            tertiaryArgb = StashThemeArgb.LightTertiary.toArgbLong(),
            onTertiaryArgb = StashThemeArgb.LightOnTertiary.toArgbLong(),
            errorArgb = StashThemeArgb.LightError.toArgbLong(),
            onErrorArgb = StashThemeArgb.LightOnError.toArgbLong(),
            errorContainerArgb = StashThemeArgb.LightErrorContainer.toArgbLong(),
            onErrorContainerArgb = StashThemeArgb.LightOnErrorContainer.toArgbLong(),
        )
    }
}

fun stashThemeContrastRatio(foregroundArgb: Long, backgroundArgb: Long): Double {
    val foregroundLuminance = relativeLuminance(foregroundArgb)
    val backgroundLuminance = relativeLuminance(backgroundArgb)
    val lighter = maxOf(foregroundLuminance, backgroundLuminance)
    val darker = minOf(foregroundLuminance, backgroundLuminance)
    return (lighter + 0.05) / (darker + 0.05)
}

private fun Long.toArgbLong(): Long = this and 0xFFFFFFFFL

private fun relativeLuminance(argb: Long): Double {
    val red = ((argb shr 16) and 0xFF) / 255.0
    val green = ((argb shr 8) and 0xFF) / 255.0
    val blue = (argb and 0xFF) / 255.0
    return 0.2126 * red.toLinearChannel() +
        0.7152 * green.toLinearChannel() +
        0.0722 * blue.toLinearChannel()
}

private fun Double.toLinearChannel(): Double = if (this <= 0.04045) {
    this / 12.92
} else {
    Math.pow((this + 0.055) / 1.055, 2.4)
}

object StashShapes {
    val small = RoundedCornerShape(12.dp)
    val medium = RoundedCornerShape(21.dp)
}

// Android 10+ supports variable fonts. Keep the V5 weight of each style and the device font scale.
private fun variableFamily(resource: Int) = FontFamily(
    (3..9).map { step ->
        val weight = step * 100
        Font(
            resId = resource,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

val StashTextFamily = variableFamily(R.font.pretendard)
val StashNumberFamily = variableFamily(R.font.manrope)

private fun style(size: Int, height: Int, weight: Int = 400) = TextStyle(
    fontFamily = StashTextFamily,
    fontSize = size.sp,
    lineHeight = height.sp,
    fontWeight = FontWeight(weight),
    letterSpacing = (-0.15).sp,
)

// MIUIX uses headline1 for BasicComponent row labels. Keep large page headings separate.
val StashPageTitle = style(32, 40, 700)
val StashSectionTitle = style(28, 36, 700)

private fun stashTextStyles() = defaultTextStyles(
    main = style(16, 22),
    paragraph = style(16, 24),
    body1 = style(14, 20),
    body2 = style(13, 18),
    button = style(15, 21, 600),
    footnote1 = style(12, 16, 500),
    footnote2 = style(11, 15, 500),
    headline1 = style(17, 23, 500),
    headline2 = style(16, 22, 500),
    subtitle = style(14, 20, 600),
    title1 = style(24, 30, 700),
    title2 = style(20, 26, 700),
    title3 = style(17, 23, 600),
    title4 = style(15, 21, 600),
)

@Composable
fun StashPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: StashAccentColor = StashAccentColor.default,
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, accentColor) {
        val snapshot = stashThemeColorSnapshot(darkTheme, accentColor)
        val base = if (darkTheme) darkColorScheme() else lightColorScheme()
        val foreground = Color(snapshot.onSurfaceArgb)
        val card = Color(snapshot.surfaceArgb)
        val secondaryText = Color(snapshot.onSurfaceVariantArgb)
        base.copy(
            primary = Color(snapshot.primaryArgb),
            onPrimary = Color(snapshot.onPrimaryArgb),
            primaryVariant = Color(snapshot.primaryContainerArgb),
            onPrimaryVariant = Color(snapshot.onPrimaryContainerArgb),
            primaryContainer = Color(snapshot.primaryContainerArgb),
            onPrimaryContainer = Color(snapshot.onPrimaryContainerArgb),
            secondary = Color(snapshot.secondaryArgb),
            onSecondary = Color(snapshot.onSecondaryArgb),
            secondaryContainer = Color(snapshot.secondaryContainerArgb),
            onSecondaryContainer = Color(snapshot.onSecondaryContainerArgb),
            background = Color(snapshot.backgroundArgb),
            onBackground = foreground,
            surface = card,
            onSurface = foreground,
            surfaceVariant = Color(snapshot.surfaceVariantArgb),
            onSurfaceSecondary = secondaryText,
            onSurfaceVariantSummary = secondaryText,
            onSurfaceVariantActions = secondaryText,
            surfaceContainer = card,
            onSurfaceContainer = foreground,
            onSurfaceContainerVariant = secondaryText,
            surfaceContainerHigh = Color(snapshot.surfaceVariantArgb),
            onSurfaceContainerHigh = foreground,
            surfaceContainerHighest = if (darkTheme) Color(0xFF303032) else Color(0xFFF1F2F4),
            onSurfaceContainerHighest = foreground,
            error = Color(snapshot.errorArgb),
            onError = Color(snapshot.onErrorArgb),
            errorContainer = Color(snapshot.errorContainerArgb),
            onErrorContainer = Color(snapshot.onErrorContainerArgb),
            outline = Color(snapshot.outlineArgb),
            dividerLine = if (darkTheme) Color(0x18FFFFFF) else Color(0x10141D30),
        )
    }
    MiuixTheme(colors = colors, textStyles = remember { stashTextStyles() }, content = content)
}
