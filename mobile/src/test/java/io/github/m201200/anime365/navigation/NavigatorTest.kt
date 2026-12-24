package io.github.m201200.anime365.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {
    private val navigator = Navigator(
        Tab.entries.associateWith { NavBackStack(it.root) },
        mutableStateOf(Tab.HOME),
    )

    private fun routes(tab: Tab) = navigator.stacks.getValue(tab).toList()

    @Test
    fun openingShownRouteReturnsToIt() {
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(2))
        navigator.open(SeriesRoute(1))
        assertEquals(listOf(HomeRoute, SeriesRoute(1)), routes(Tab.HOME))
    }

    @Test
    fun otherEpisodeReplacesCurrentOne() {
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(2))
        navigator.openInstead(EpisodeRoute(3))
        assertEquals(listOf(HomeRoute, SeriesRoute(1), EpisodeRoute(3)), routes(Tab.HOME))
    }

    @Test
    fun tabsKeepTheirOwnScreens() {
        navigator.select(Tab.CATALOG)
        navigator.open(SeriesRoute(1))
        navigator.select(Tab.LIST)
        assertEquals(listOf(CatalogRoute, SeriesRoute(1)), routes(Tab.CATALOG))
        assertEquals(listOf(ListRoute), routes(Tab.LIST))
    }

    @Test
    fun selectingCurrentTabReturnsToItsStart() {
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(2))
        navigator.select(Tab.HOME)
        assertEquals(listOf(HomeRoute), routes(Tab.HOME))
    }

    @Test
    fun backFromTabStartGoesHome() {
        navigator.select(Tab.CATALOG)
        navigator.open(SeriesRoute(1))
        navigator.back()
        assertEquals(Tab.CATALOG, navigator.tab)
        navigator.back()
        assertEquals(Tab.HOME, navigator.tab)
        assertEquals(listOf(CatalogRoute), routes(Tab.CATALOG))
    }
}
