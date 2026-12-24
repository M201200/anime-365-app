package io.github.m201200.anime365.shared.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader
import java.text.Collator
import java.util.Locale
import kotlinx.coroutines.launch

class ListViewModel(services: AppServices) : ViewModel() {
    private val core = services.core
    private var wasShown = false

    var status by mutableStateOf<ListStatus?>(ListStatus.WATCHING)
        private set
    var episodeTotals by mutableStateOf(emptyMap<Int, Int>())
        private set
    val entries = Loader(viewModelScope, services.session::verify) {
        sortedByTitle(core.userList.entries()).also(::loadEpisodeTotals)
    }

    fun onShown() {
        if (wasShown) entries.refresh()
        wasShown = true
    }

    fun select(newStatus: ListStatus?) {
        status = newStatus
    }

    private fun loadEpisodeTotals(entries: List<ListEntry>) {
        val missing = entries.map { it.seriesId } - episodeTotals.keys
        if (missing.isEmpty()) return
        viewModelScope.launch {
            try {
                val found = core.catalog.episodeTotals(missing)
                episodeTotals = episodeTotals + missing.associateWith { found[it] ?: 0 }
            } catch (_: ApiException) {
                return@launch
            }
        }
    }
}

internal fun sortedByTitle(entries: List<ListEntry>): List<ListEntry> =
    entries.sortedWith(compareBy(Collator.getInstance(Locale.forLanguageTag("ru"))) { it.series.title })
