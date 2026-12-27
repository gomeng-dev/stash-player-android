package gomeng.dev.stashplayer.app.navigation

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavKey
import gomeng.dev.stashplayer.feature.settings.SettingsSection
import gomeng.dev.stashplayer.feature.settings.ServerPage
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AppRoute : NavKey {
    val route: String
}

@Serializable
internal data class Tab(val destination: TopLevelDestination, val visit: Long = 0L) : AppRoute {
    override val route get() = destination.route
}

@Serializable
internal data class Connection(val reset: Boolean) : AppRoute {
    override val route get() = if (reset) SetupResetRoute else SetupRoute
}

@Serializable
internal data class GalleryDetail(val id: String) : AppRoute {
    override val route get() = galleryDetailRouteForGallery(id)
}

@Serializable
internal data class SettingPage(
    val section: SettingsSection,
    val focus: String? = null,
    val serverPage: ServerPage = ServerPage.Profile,
) : AppRoute {
    override val route get() = section.route
}

@Serializable
internal data class PlayingScene(
    val id: String,
    val savedQueueId: String? = null,
    val resumePosition: Long? = null,
) : AppRoute {
    override val route get() = playerRouteForScene(id)

    fun forLibrary(scope: String?): PlayingScene {
        val valid = savedQueueId?.takeIf { scope != null && it.startsWith("queue_${scope}_") }
        return copy(savedQueueId = valid, resumePosition = resumePosition?.takeIf { it == 0L || valid != null })
    }
}

internal fun initialRoute(tab: TopLevelDestination, hasServer: Boolean): AppRoute =
    if (tab == TopLevelDestination.Home && resolveStashStartDestination(hasServer) == SetupRoute) Connection(reset = false) else Tab(tab)

/** AndroidX saves each tab separately. Only the root and the selected tab participate in Back. */
internal class NavigationStacks(
    internal val stacks: Map<TopLevelDestination, MutableList<NavKey>>,
    selected: MutableState<TopLevelDestination>,
) {
    var active by selected
        private set
    private val stack get() = stacks.getValue(active)
    val current get() = stack.last() as AppRoute

    fun connected() {
        stacks.forEach { (tab, entries) ->
            entries.clear()
            entries.add(Tab(tab))
        }
        active = TopLevelDestination.Home
    }

    fun open(tab: TopLevelDestination) {
        val policy = resolveTopLevelNavigationStatePolicy(tab.route)
        if (!policy.saveState) stack.subList(1, stack.size).clear()
        if (tab == active || !policy.restoreState) {
            val target = stacks.getValue(tab)
            target.subList(1, target.size).clear()
            if (!policy.restoreState) {
                // A detail Back restores the current query. A new tab visit starts a new search.
                val root = target.first() as Tab
                target[0] = root.copy(visit = root.visit + 1)
            }
        }
        active = tab
    }

    fun push(route: AppRoute) {
        if (current == route) return
        if (current is PlayingScene) stack.removeAt(stack.lastIndex)
        val previous = stack.indexOf(route)
        if (previous >= 0) {
            stack.subList(previous + 1, stack.size).clear()
        } else {
            stack.add(route)
        }
    }

    fun back(): Boolean {
        when {
            stack.size > 1 -> stack.removeAt(stack.lastIndex)
            active != TopLevelDestination.Home -> active = TopLevelDestination.Home
            else -> return false
        }
        return true
    }
}
