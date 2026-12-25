package io.github.m201200.anime365.shared.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.CatalogFilters
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Pager
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val typingPause = 1.seconds
private const val SEARCH_STEP = 200
private const val CATALOG_VIEW = "catalog"

class CatalogViewModel(services: AppServices, initialFilters: CatalogFilters) : ViewModel() {
    private val core = services.core
    private val settings = services.settings
    private var listStatuses = emptyMap<Int, ListStatus?>()

    var query by mutableStateOf("")
        private set
    var filters by mutableStateOf(initialFilters)
        private set
    var isShownAsCards by mutableStateOf(settings.isShownAsCards(CATALOG_VIEW, default = true))
        private set
    val pages = Pager(viewModelScope, services.session::verify, Series::id) { offset ->
        if (query.isBlank()) {
            core.catalog.filtered(filters, offset)
        } else {
            if (offset == 0 && filters.statuses.isNotEmpty()) {
                listStatuses = core.userList.entries().associate { it.seriesId to it.status }
            }
            core.catalog.search(query, offset)
        }
    }
    val series: List<Series>
        get() = if (isFilteredLocally) {
            pages.items.filter { filters.matches(it, listStatuses[it.id]) }
        } else {
            pages.items
        }
    val isPaused: Boolean
        get() = isFilteredLocally && !pages.isComplete && pages.items.size >= searchLimit
    private val isFilteredLocally
        get() = query.isNotBlank() && filters != CatalogFilters()
    private var searchLimit by mutableIntStateOf(SEARCH_STEP)

    init {
        pages.restart()
    }

    fun type(text: String) {
        val isChanged = text.trim() != query.trim()
        query = text
        if (isChanged) restart { delay(typingPause) }
    }

    fun filter(newFilters: CatalogFilters) {
        if (newFilters == filters) return
        filters = newFilters
        restart()
    }

    fun toggleView() {
        isShownAsCards = !isShownAsCards
        settings.setShownAsCards(CATALOG_VIEW, isShownAsCards)
    }

    fun loadMore() {
        if (!isPaused) pages.loadMore()
    }

    fun searchFurther() {
        searchLimit = pages.items.size + SEARCH_STEP
        pages.loadMore()
    }

    private fun restart(delayBefore: suspend () -> Unit = {}) {
        searchLimit = SEARCH_STEP
        pages.restart(delayBefore)
    }
}
