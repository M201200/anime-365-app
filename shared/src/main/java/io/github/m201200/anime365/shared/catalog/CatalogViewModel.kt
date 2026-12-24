package io.github.m201200.anime365.shared.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Pager
import kotlinx.coroutines.delay

private const val TYPING_PAUSE_MS = 400L
private const val SEARCH_STEP = 200
private const val CATALOG_VIEW = "catalog"

class CatalogViewModel(services: AppServices) : ViewModel() {
    private val catalog = services.core.catalog
    private val settings = services.settings

    var query by mutableStateOf("")
        private set
    var genreIds by mutableStateOf(emptySet<Int>())
        private set
    var isShownAsCards by mutableStateOf(settings.isShownAsCards(CATALOG_VIEW, default = true))
        private set
    val pages = Pager(viewModelScope, services.session::verify, Series::id) { offset ->
        if (query.isBlank() && genreIds.isNotEmpty()) {
            catalog.byGenres(genreIds.toList(), offset)
        } else {
            catalog.search(query, offset)
        }
    }
    val series: List<Series>
        get() = if (isFilteredLocally) pages.items.withGenres(genreIds) else pages.items
    val isPaused: Boolean
        get() = isFilteredLocally && !pages.isComplete && pages.items.size >= searchLimit
    private val isFilteredLocally
        get() = query.isNotBlank() && genreIds.isNotEmpty()
    private var searchLimit by mutableIntStateOf(SEARCH_STEP)

    init {
        pages.restart()
    }

    fun type(text: String) {
        val isChanged = text.trim() != query.trim()
        query = text
        if (isChanged) restart { delay(TYPING_PAUSE_MS) }
    }

    fun selectGenres(ids: Set<Int>) {
        if (ids == genreIds) return
        genreIds = ids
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

fun List<Series>.withGenres(ids: Set<Int>): List<Series> =
    filter { series -> series.genres.map { it.id }.containsAll(ids) }
