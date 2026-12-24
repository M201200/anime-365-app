package io.github.m201200.anime365.shared.series

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.Episode
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.Series
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.list.ListEditorState
import io.github.m201200.anime365.shared.loading.Loader
import kotlinx.coroutines.launch

class SeriesViewModel(private val services: AppServices, private val id: Int) : ViewModel() {
    private val core = services.core
    private val session = services.session
    private var wasShown = false

    val series = Loader(viewModelScope, session::verify) { core.catalog.series(id) }
    val listEntry = Loader(viewModelScope, session::verify) {
        if (session.isSignedIn) core.userList.entry(id) else null
    }
    var editor by mutableStateOf<ListEditorState?>(null)
        private set
    var isAdding by mutableStateOf(false)
        private set
    var addError by mutableStateOf<Int?>(null)
        private set

    fun onShown() {
        if (wasShown) listEntry.refresh()
        wasShown = true
    }

    fun edit(entry: ListEntry) {
        val findTotal = { series.value?.numberOfEpisodes ?: 0 }
        editor = ListEditorState(services, viewModelScope, entry, findTotal) { changed ->
            listEntry.update(changed)
            if (editor?.entry === entry) closeEditor()
        }
    }

    fun closeEditor() {
        editor = null
    }

    fun addToList() {
        if (isAdding) return
        isAdding = true
        addError = null
        viewModelScope.launch {
            try {
                listEntry.update(core.userList.add(id, ListStatus.PLANNED))
            } catch (error: ApiException) {
                if (error.kind == ApiErrorKind.ACCESS_DENIED) session.verify()
                addError = errorText(error)
            }
            isAdding = false
        }
    }
}

fun nextEpisode(series: Series, entry: ListEntry?): Episode? = series.episodes
    .filter { it.isActive == 1 && it.episodeType == series.type && it.episodeInt > 0 }
    .filterNot { isWatched(it, series, entry) }
    .minByOrNull { it.episodeInt }

fun isWatched(episode: Episode, series: Series, entry: ListEntry?): Boolean =
    entry != null &&
        episode.episodeType == series.type &&
        episode.episodeInt > 0 &&
        episode.episodeInt <= entry.episodes
