package gomeng.dev.stashplayer.app.navigation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.design.R as DesignR
import gomeng.dev.stashplayer.feature.settings.SettingsDestinations
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.NavigationBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class TopLevelDestination(val route: String, @DrawableRes val icon: Int) {
    Home("home", DesignR.drawable.nav_home),
    Explore("browse", DesignR.drawable.nav_explore),
    Shorts("shorts", DesignR.drawable.nav_shorts),
    Gallery("gallery", DesignR.drawable.nav_gallery),
    Queue("queue", DesignR.drawable.nav_queue),
    Settings("settings", DesignR.drawable.nav_settings);

    fun isSelected(current: String?): Boolean = when (this) {
        Settings -> SettingsDestinations.isSettingsRoute(current)
        Gallery -> current == route || current?.startsWith("gallery/") == true
        else -> current == route
    }
}

@Composable
private fun StashNavigationColorRole.color(): Color = when (this) {
    StashNavigationColorRole.Surface -> MiuixTheme.colorScheme.surface
    StashNavigationColorRole.Primary -> MiuixTheme.colorScheme.primary
    StashNavigationColorRole.OnSurfaceVariant -> MiuixTheme.colorScheme.onSurfaceSecondary
}

@Composable
internal fun MainNavigation(
    route: String?,
    rail: Boolean,
    hasUpdate: Boolean,
    onOpen: (TopLevelDestination) -> Unit,
) {
    val chrome = stashNavigationChromeVisualPolicy()
    val shorts = route == TopLevelDestination.Shorts.route
    val container = if (shorts) Color(0xFF0C0D11) else chrome.containerRole.color().copy(alpha = chrome.containerAlpha)
    val updateDot: @Composable () -> Unit = { Badge() }
    if (rail) {
        NavigationRail(color = container) {
            TopLevelDestination.entries.forEach { destination ->
                NavigationRailItem(
                    selected = destination.isSelected(route),
                    onClick = { onOpen(destination) },
                    icon = ImageVector.vectorResource(destination.icon),
                    label = stringResource(topLevelDestinationLabelResource(destination.route)),
                    badge = updateDot.takeIf { destination == TopLevelDestination.Settings && hasUpdate },
                )
            }
        }
    } else {
        NavigationBar(
            color = container,
            defaultWindowInsetsPadding = chrome.bottomBarUsesSystemNavigationInsets,
        ) {
            // MIUIX's stock item applies 40% opacity to the unselected icon and text.
            // Supply the V5 foreground directly so small labels keep their contrast.
            val selectedColor = if (shorts) Color(0xFF7795FF)
                else chrome.selectedIconRole.color().copy(alpha = chrome.selectedContentAlpha)
            val inactiveColor = if (shorts) Color(0xFFA5A7B0)
                else chrome.unselectedIconRole.color().copy(alpha = chrome.unselectedContentAlpha)
            // Keep the six tab labels inside their own cells. At 200% text, even the
            // smallest step can otherwise exceed the space for a single English word.
            val labelFloor = with(LocalDensity.current) { minOf(9f, 12.dp.toSp().value).sp }
            Spacer(Modifier.width(6.dp))
            for (destination in TopLevelDestination.entries) {
                val selected = destination.isSelected(route)
                val tint = if (selected) selectedColor else inactiveColor
                Column(
                    Modifier.weight(1f)
                        .heightIn(min = maxOf(64, chrome.minItemTouchTargetDp).dp)
                        .selectable(selected = selected, role = Role.Tab, onClick = { onOpen(destination) })
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        val icon = if (selected && destination == TopLevelDestination.Home) {
                            DesignR.drawable.nav_home_selected
                        } else destination.icon
                        Icon(ImageVector.vectorResource(icon), null, Modifier.size(24.dp), tint = tint)
                        if (destination == TopLevelDestination.Settings && hasUpdate) {
                            Badge(Modifier.align(Alignment.TopEnd).size(9.dp))
                        }
                    }
                    Text(
                        stringResource(topLevelDestinationLabelResource(destination.route)),
                        color = tint,
                        style = MiuixTheme.textStyles.footnote1.copy(
                            fontSize = 12.sp,
                            lineHeight = (14f / 12f).em,
                            fontWeight = FontWeight(if (selected) 640 else 520),
                        ),
                        autoSize = TextAutoSize.StepBased(minFontSize = labelFloor, maxFontSize = 12.sp, stepSize = .25.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
        }
    }
}
