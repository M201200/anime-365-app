package io.github.m201200.anime365.shared.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Pager

class ListViewModel(private val services: AppServices) : ViewModel() {
    private val userList = services.core.userList
    private var wasShown = false

    var status by mutableStateOf(ListStatus.WATCHING)
        private set
    var editor by mutableStateOf<ListEditorState?>(null)
        private set
    val entries = Pager(viewModelScope, services.session::verify, ListEntry::seriesId) { offset ->
        userList.entries(status, offset)
    }

    fun onShown() {
        if (wasShown) entries.reload() else entries.restart()
        wasShown = true
    }

    fun select(newStatus: ListStatus) {
        if (newStatus == status) return
        status = newStatus
        entries.restart()
    }

    fun edit(entry: ListEntry) {
        editor = ListEditorState(services, viewModelScope, entry) { changed ->
            entries.replace(entry.seriesId, changed?.takeIf { it.status == status })
            if (editor?.entry === entry) closeEditor()
        }
    }

    fun closeEditor() {
        editor = null
    }
}
