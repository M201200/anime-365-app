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
data object ProfileRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

@Serializable
data object WatchNextRoute : NavKey

@Serializable
data object OngoingRoute : NavKey

@Serializable
data object RecentRoute : NavKey

@Serializable
data object DownloadsRoute : NavKey

@Serializable
data class DownloadAllRoute(val seriesId: Int) : NavKey

@Serializable
data class SeriesRoute(val id: Int) : NavKey

@Serializable
data class GenreRoute(val id: Int, val title: String = "") : NavKey

@Serializable
data class SeasonRoute(val title: String) : NavKey

@Serializable
data class EpisodeRoute(val id: Int) : NavKey

enum class Tab : NavKey {
    HOME,
    CATALOG,
    LIST,
}

@Composable
fun rememberNavigator(): Navigator {
    val screens = rememberNavBackStack(TabsRoute)
    val tab = rememberSaveable { mutableStateOf(Tab.HOME) }
    return remember { Navigator(screens, tab) }
}

class Navigator(val screens: NavBackStack<NavKey>, selectedTab: MutableState<Tab>) {
    var tab by selectedTab
        private set

    fun select(newTab: Tab) {
        tab = newTab
    }

    fun open(route: NavKey) {
        if (route is EpisodeRoute) screens.removeAll { it is EpisodeRoute }
        val index = screens.indexOf(route)
        if (index < 0) screens.add(route) else returnTo(index)
    }

    fun openInstead(route: NavKey) {
        back()
        open(route)
    }

    fun back() {
        if (screens.size > 1) returnTo(screens.lastIndex - 1)
    }

    private fun returnTo(index: Int) {
        while (screens.lastIndex > index) screens.removeAt(screens.lastIndex)
    }
}
