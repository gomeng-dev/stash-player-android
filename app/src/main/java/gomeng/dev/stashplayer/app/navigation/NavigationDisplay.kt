package gomeng.dev.stashplayer.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

@Composable
internal fun rememberNavigationStacks(hasServer: Boolean): NavigationStacks {
    val selected = rememberSaveable { mutableStateOf(TopLevelDestination.Home) }
    val stacks = buildMap<TopLevelDestination, MutableList<NavKey>> {
        for (tab in TopLevelDestination.entries) {
            val entries = key(tab) { rememberNavBackStack(initialRoute(tab, hasServer)) }
            put(tab, entries)
        }
    }
    return remember { NavigationStacks(stacks, selected) }
}

@Composable
internal fun NavigationDisplay(
    navigator: NavigationStacks,
    modifier: Modifier,
    content: @Composable (AppRoute) -> Unit,
) {
    // Keep a tab's saved state and ViewModels alive while its content is off screen.
    val render by rememberUpdatedState(content)
    val shown = buildList {
        for ((tab, stack) in navigator.stacks) {
            val entries = key(tab) {
                rememberDecoratedNavEntries(
                    backStack = stack,
                    entryDecorators = listOf(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                    ),
                ) { route ->
                    NavEntry(route) { render(it as AppRoute) }
                }
            }
            if (tab == TopLevelDestination.Home || tab == navigator.active) addAll(entries)
        }
    }
    NavDisplay(entries = shown, modifier = modifier, onBack = { navigator.back() })
}
