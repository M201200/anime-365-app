package io.github.m201200.anime365.shared.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.shared.AppServices
import io.github.m201200.anime365.shared.loading.Loader

class ProfileViewModel(services: AppServices) : ViewModel() {
    private val account = services.core.account
    private val session = services.session
    private var wasShown = false

    val user = Loader(viewModelScope, session::verify) {
        account.user() ?: throw ApiException(ApiErrorKind.ACCESS_DENIED)
    }

    fun onShown() {
        if (wasShown) user.refresh()
        wasShown = true
    }

    fun logout() = session.logout()
}
