package io.github.m201200.anime365.shared

import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.PAGE_SIZE
import io.github.m201200.anime365.shared.loading.LoadState
import io.github.m201200.anime365.shared.loading.Loader
import io.github.m201200.anime365.shared.loading.Pager
import io.github.m201200.anime365.shared.loading.connectionFailure
import kotlin.time.Duration.Companion.milliseconds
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
    fun connectionFailsOnlyWhenNothingIsLoaded() {
        val offline = LoadState.Failed(ApiException(ApiErrorKind.NETWORK))
        val broken = LoadState.Failed(ApiException(ApiErrorKind.SERVER))
        assertEquals(offline, connectionFailure(null, LoadState.Loading, offline))
        assertEquals(offline, connectionFailure(broken, offline))
        assertNull(connectionFailure(LoadState.Ready(1), offline))
        assertNull(connectionFailure(LoadState.Loading, broken))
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
    fun loaderKeepsFailureWhileRefreshingQuietly() = runTest {
        failure = ApiErrorKind.NETWORK
        val loader = Loader(this, {}) { failIfAsked().let { 1 } }
        runCurrent()
        failure = null
        loader.refreshQuietly()
        assertTrue(loader.state is LoadState.Failed)
        runCurrent()
        assertEquals(1, loader.value)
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
            delay(100.milliseconds)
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
    fun pagerStopsAtAPageWithNothingNew() = runTest {
        val offsets = mutableListOf<Int>()
        val pager = Pager(this, {}, { item: Int -> item }) { offset ->
            offsets += offset
            if (offset == 0) (1..PAGE_SIZE).toList() else (2..PAGE_SIZE + 1).toList()
        }
        pager.restart()
        repeat(5) {
            runCurrent()
            pager.loadMore()
        }
        assertEquals(listOf(0, PAGE_SIZE, PAGE_SIZE * 2), offsets)
        assertEquals((1..PAGE_SIZE + 1).toList(), pager.items)
        assertTrue(pager.isComplete)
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
            delay(100.milliseconds)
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
}
