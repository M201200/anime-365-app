package io.github.m201200.anime365.shared.loading

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.PAGE_SIZE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class Pager<T>(
    private val scope: CoroutineScope,
    private val onAccessDenied: suspend () -> Unit,
    private val id: (T) -> Int,
    private val loadPage: suspend (offset: Int) -> List<T>,
) {
    var items by mutableStateOf(emptyList<T>())
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiException?>(null)
        private set
    var isComplete by mutableStateOf(false)
        private set
    val isLoadingItems: Boolean
        get() = isLoading && (items.isEmpty() || !isComplete)
    private var offset = 0
    private var job: Job? = null

    fun restart(delayBefore: suspend () -> Unit = {}) {
        items = emptyList()
        offset = 0
        isComplete = false
        launch {
            delayBefore()
            loadNext()
        }
    }

    fun loadMore() {
        if (!isLoading && !isComplete && error == null) launch { loadNext() }
    }

    fun retry() = launch { loadNext() }

    fun reload() {
        val previousOffset = offset
        launch {
            var fresh = emptyList<T>()
            var next = 0
            do {
                val page = loadPage(next)
                fresh = fresh + page
                next += PAGE_SIZE
            } while (page.size == PAGE_SIZE && next < previousOffset)
            items = fresh.distinctBy(id)
            offset = next
            isComplete = fresh.size < next
        }
    }

    fun replace(itemId: Int, item: T?) {
        items = items.mapNotNull { if (id(it) == itemId) item else it }
    }

    private suspend fun loadNext() {
        val page = loadPage(offset)
        items = (items + page).distinctBy(id)
        offset += PAGE_SIZE
        isComplete = page.size < PAGE_SIZE
    }

    private fun launch(action: suspend () -> Unit) {
        job?.cancel()
        isLoading = true
        error = null
        job = scope.launch {
            try {
                action()
            } catch (failure: ApiException) {
                if (failure.kind == ApiErrorKind.ACCESS_DENIED) onAccessDenied()
                error = failure
            }
            isLoading = false
        }
    }
}
