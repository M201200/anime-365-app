package io.github.m201200.anime365.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigatorTest {
    private val navigator = Navigator(NavBackStack(TabsRoute), mutableStateOf(Tab.HOME))

    @Test
    fun openingShownRouteReturnsToIt() {
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(2))
        navigator.open(SeriesRoute(1))
        assertEquals(listOf(TabsRoute, SeriesRoute(1)), navigator.screens.toList())
    }

    @Test
    fun otherEpisodeReplacesCurrentOne() {
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(2))
        navigator.open(EpisodeRoute(3))
        assertEquals(listOf(TabsRoute, SeriesRoute(1), EpisodeRoute(3)), navigator.screens.toList())
    }

    @Test
    fun onlyOneEpisodeIsOpen() {
        navigator.open(EpisodeRoute(2))
        navigator.open(SeriesRoute(1))
        navigator.open(EpisodeRoute(3))
        assertEquals(listOf(TabsRoute, SeriesRoute(1), EpisodeRoute(3)), navigator.screens.toList())
    }

    @Test
    fun episodeArrowOpensTheAnime() {
        navigator.open(EpisodeRoute(2))
        navigator.openInstead(SeriesRoute(1))
        assertEquals(listOf(TabsRoute, SeriesRoute(1)), navigator.screens.toList())
        navigator.open(EpisodeRoute(2))
        navigator.openInstead(SeriesRoute(1))
        assertEquals(listOf(TabsRoute, SeriesRoute(1)), navigator.screens.toList())
    }

    @Test
    fun backReturnsToTheSameTab() {
        navigator.select(Tab.CATALOG)
        navigator.open(SeriesRoute(1))
        navigator.back()
        assertEquals(listOf(TabsRoute), navigator.screens.toList())
        assertEquals(Tab.CATALOG, navigator.tab)
    }

    @Test
    fun tabsAreNeverClosed() {
        navigator.back()
        assertEquals(listOf(TabsRoute), navigator.screens.toList())
    }
}
