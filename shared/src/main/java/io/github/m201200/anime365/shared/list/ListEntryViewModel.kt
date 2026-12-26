package io.github.m201200.anime365.shared.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.errorText
import io.github.m201200.anime365.shared.loading.Loader
import kotlinx.coroutines.launch

class ListEntryViewModel(private val services: AppServices, private val seriesId: Int) : ViewModel() {
    private val core = services.core
    private val session = services.session
    private var wasShown = false

    val entry = Loader(viewModelScope, session::verify) {
        if (session.isSignedIn) core.userList.entry(seriesId) else null
    }
    var editor by mutableStateOf<ListEditorState?>(null)
        private set
    var isAdding by mutableStateOf(false)
        private set
    var addError by mutableStateOf<Int?>(null)
        private set

    init {
        viewModelScope.launch {
            core.progress.listUpdates.collect { if (it.seriesId == seriesId) entry.update(it) }
        }
    }

    fun onShown() {
        if (wasShown) entry.refresh()
        wasShown = true
    }

    fun edit(current: ListEntry, episodeTotal: Int) {
        val reopen = { failed: ListEditorState -> if (editor == null) editor = failed }
        editor = ListEditorState(services, viewModelScope, current, episodeTotal, reopen) { changed ->
            entry.update(changed)
            if (editor?.entry === current) closeEditor()
        }
    }

    fun closeEditor() {
        editor = null
    }

    fun add() {
        if (isAdding) return
        isAdding = true
        addError = null
        viewModelScope.launch {
            try {
                entry.update(core.userList.add(seriesId, ListStatus.PLANNED))
            } catch (error: ApiException) {
                if (error.kind == ApiErrorKind.ACCESS_DENIED) session.verify()
                addError = errorText(error)
            }
            isAdding = false
        }
    }
}
