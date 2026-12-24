package io.github.m201200.anime365.shared.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader
import kotlinx.coroutines.launch

class HomeViewModel(private val services: AppServices) : ViewModel() {
    private val core = services.core
    private val session = services.session
    private var wasShown = false

    val watchNext =
        if (session.isSignedIn) Loader(viewModelScope, session::verify) { core.userList.watchNext() } else null
    val recent = Loader(viewModelScope, session::verify) {
        core.catalog.recentTranslations().distinctBy { it.episodeId }
    }
    val ongoing = Loader(viewModelScope, session::verify) { core.catalog.ongoing() }
    val user by lazy { Loader(viewModelScope, session::verify) { core.account.user() } }

    fun onShown() {
        if (wasShown) watchNext?.refresh()
        wasShown = true
    }

    fun refresh() {
        watchNext?.refresh()
        recent.refresh()
        ongoing.refresh()
    }

    fun logout() {
        viewModelScope.launch { session.logout() }
    }
}
