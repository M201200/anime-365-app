package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.PAGE_SIZE
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.loading.Loader
import io.github.m201200.anime365.shared.loading.Pager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoadingTest {
    private var failure: ApiErrorKind? = null
    private var deniedCount = 0

    private fun failIfAsked() {
        failure?.let { throw ApiException(it) }
    }

    @Test
    fun loaderShowsErrorThenRecovers() = runTest {
        failure = ApiErrorKind.NETWORK
        val loader = Loader(this, { deniedCount++ }) { failIfAsked().let { 1 } }
        runCurrent()
        assertEquals(ApiErrorKind.NETWORK, (loader.state as LoadState.Failed).error.kind)
        failure = null
        loader.refresh()
        assertEquals(LoadState.Loading, loader.state)
        runCurrent()
        assertEquals(1, loader.value)
        assertEquals(0, deniedCount)
    }

    @Test
    fun loaderKeepsOldValueWhenRefreshFails() = runTest {
        val loader = Loader(this, { deniedCount++ }) { failIfAsked().let { 1 } }
        runCurrent()
        failure = ApiErrorKind.ACCESS_DENIED
        loader.refresh()
        runCurrent()
        assertEquals(1, loader.value)
        assertFalse(loader.isRefreshing)
        assertEquals(1, deniedCount)
    }

    @Test
    fun loaderUpdateWinsOverRunningRefresh() = runTest {
        val loader = Loader(this, {}) {
            delay(100)
            1
        }
        loader.update(2)
        advanceTimeBy(200)
        assertEquals(2, loader.value)
    }

    @Test
    fun pagerLoadsUntilShortPageAndSkipsDuplicates() = runTest {
        val offsets = mutableListOf<Int>()
        val pager = Pager(this, {}, { item: Int -> item }) { offset ->
            offsets += offset
            if (offset == 0) (1..PAGE_SIZE).toList() else listOf(PAGE_SIZE, PAGE_SIZE + 1)
        }
        pager.restart()
        runCurrent()
        pager.loadMore()
        runCurrent()
        pager.loadMore()
        runCurrent()
        assertEquals(listOf(0, PAGE_SIZE), offsets)
        assertEquals((1..PAGE_SIZE + 1).toList(), pager.items)
    }

    @Test
    fun pagerStopsAfterErrorUntilRetry() = runTest {
        failure = ApiErrorKind.SERVER
        val pager = Pager(this, {}, { item: Int -> item }) { failIfAsked().let { listOf(1) } }
        pager.restart()
        runCurrent()
        assertEquals(ApiErrorKind.SERVER, pager.error?.kind)
        failure = null
        pager.loadMore()
        runCurrent()
        assertTrue(pager.items.isEmpty())
        pager.retry()
        runCurrent()
        assertNull(pager.error)
        assertEquals(listOf(1), pager.items)
    }

    @Test
    fun pagerRestartDropsPreviousRequest() = runTest {
        var answer = listOf(1)
        val pager = Pager(this, {}, { item: Int -> item }) {
            val current = answer
            delay(100)
            current
        }
        pager.restart()
        runCurrent()
        answer = listOf(2)
        pager.restart()
        advanceTimeBy(300)
        assertEquals(listOf(2), pager.items)
        assertFalse(pager.isLoading)
    }

    @Test
    fun pagerReloadKeepsItemsVisibleAndCoversLoadedPages() = runTest {
        var shift = 0
        val pager = Pager(this, {}, { item: Int -> item }) { offset ->
            delay(10)
            (offset + shift until offset + shift + PAGE_SIZE).toList()
        }
        pager.restart()
        advanceTimeBy(20)
        pager.loadMore()
        advanceTimeBy(20)
        shift = 1000
        pager.reload()
        runCurrent()
        assertEquals(0, pager.items.first())
        advanceTimeBy(50)
        assertEquals(1000, pager.items.first())
        assertEquals(PAGE_SIZE * 2, pager.items.size)
    }

    @Test
    fun pagerReplacesAndRemovesItems() = runTest {
        val pager = Pager(this, {}, { item: Pair<Int, String> -> item.first }) { listOf(1 to "a", 2 to "b") }
        pager.restart()
        runCurrent()
        pager.replace(1, 1 to "c")
        pager.replace(2, null)
        assertEquals(listOf(1 to "c"), pager.items)
    }
}
