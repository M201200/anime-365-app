package io.github.m201200.anime365.shared.loading

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>

    data class Failed(val error: ApiException) : LoadState<Nothing>

    data class Ready<T>(val value: T) : LoadState<T>
}

fun connectionFailure(vararg states: LoadState<*>?): LoadState.Failed? {
    if (states.any { it is LoadState.Ready }) return null
    return states.filterIsInstance<LoadState.Failed>().firstOrNull { it.error.kind == ApiErrorKind.NETWORK }
}

class Loader<T>(
    private val scope: CoroutineScope,
    private val onAccessDenied: suspend () -> Unit,
    private val load: suspend () -> T,
) {
    var state: LoadState<T> by mutableStateOf(LoadState.Loading)
        private set
    var isRefreshing by mutableStateOf(false)
        private set
    val value: T?
        get() = (state as? LoadState.Ready)?.value
    private var job: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        if (state is LoadState.Failed) state = LoadState.Loading
        refreshQuietly()
    }

    fun refreshQuietly() {
        job?.cancel()
        isRefreshing = true
        job = scope.launch {
            try {
                state = LoadState.Ready(load())
            } catch (error: ApiException) {
                if (error.kind == ApiErrorKind.ACCESS_DENIED) onAccessDenied()
                if (state !is LoadState.Ready) state = LoadState.Failed(error)
            }
            isRefreshing = false
        }
    }

    fun reload() {
        state = LoadState.Loading
        refresh()
    }

    fun update(value: T) {
        job?.cancel()
        isRefreshing = false
        state = LoadState.Ready(value)
    }
}
