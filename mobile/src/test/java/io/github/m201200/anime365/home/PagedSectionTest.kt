package io.github.m201200.anime365.home

import org.junit.Assert.assertEquals
import org.junit.Test

class PagedSectionTest {
    @Test
    fun pagesHoldTheChosenNumberOfRowsAndRepeatTheGroupTitle() {
        val pages = gridPages(listOf("a1", "a2", "a3", "b1", "b2", "b3", "b4"), columns = 2, rows = 3) { it.take(1) }

        assertEquals(
            listOf(
                mapOf("a" to listOf(listOf("a1", "a2"), listOf("a3")), "b" to listOf(listOf("b1", "b2"))),
                mapOf("b" to listOf(listOf("b3", "b4"))),
            ),
            pages,
        )
    }

    @Test
    fun pageBarFollowsTheSelectedPage() {
        assertEquals(0..4, visiblePages(page = 0, pageCount = 27))
        assertEquals(0..4, visiblePages(page = 2, pageCount = 27))
        assertEquals(8..12, visiblePages(page = 10, pageCount = 27))
        assertEquals(22..26, visiblePages(page = 26, pageCount = 27))
    }

    @Test
    fun shortPageBarShowsEveryPage() {
        assertEquals(0..2, visiblePages(page = 2, pageCount = 3))
    }
}
