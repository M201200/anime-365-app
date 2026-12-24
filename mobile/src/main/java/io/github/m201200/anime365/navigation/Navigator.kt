package io.github.m201200.anime365.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import kotlinx.serialization.Serializable

@Serializable
data object TabsRoute : NavKey

@Serializable
data object HomeRoute : NavKey

@Serializable
data object CatalogRoute : NavKey

@Serializable
data object ListRoute : NavKey

@Serializable
data object ProfileRoute : NavKey

@Serializable
data class SeriesRoute(val id: Int) : NavKey

@Serializable
data class EpisodeRoute(val id: Int) : NavKey

enum class Tab(val root: NavKey) {
    HOME(HomeRoute),
    CATALOG(CatalogRoute),
    LIST(ListRoute),
}

@Composable
fun rememberNavigator(): Navigator {
    val stacks = Tab.entries.associateWith { rememberNavBackStack(it.root) }
    val tab = rememberSaveable { mutableStateOf(Tab.HOME) }
    return remember { Navigator(stacks, tab) }
}

class Navigator(val stacks: Map<Tab, NavBackStack<NavKey>>, selectedTab: MutableState<Tab>) {
    var tab by selectedTab
        private set
    private val stack
        get() = stacks.getValue(tab)

    fun select(newTab: Tab) {
        if (newTab == tab) returnTo(0)
        tab = newTab
    }

    fun open(route: NavKey) {
        val index = stack.indexOf(route)
        if (index < 0) stack.add(route) else returnTo(index)
    }

    fun openInstead(route: NavKey) {
        back()
        open(route)
    }

    fun back() {
        if (stack.size > 1) returnTo(stack.lastIndex - 1) else tab = Tab.HOME
    }

    private fun returnTo(index: Int) {
        while (stack.lastIndex > index) stack.removeAt(stack.lastIndex)
    }
}
