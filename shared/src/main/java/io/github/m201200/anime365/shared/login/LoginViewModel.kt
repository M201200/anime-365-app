package io.github.m201200.anime365.shared.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Session
import io.github.m201200.anime365.shared.errorText
import kotlinx.coroutines.launch

class LoginViewModel(private val session: Session) : ViewModel() {
    var isBusy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    fun login(email: String, password: String) {
        if (isBusy) return
        isBusy = true
        error = null
        viewModelScope.launch {
            try {
                session.login(email.trim(), password)
            } catch (failure: ApiException) {
                error =
                    if (failure.kind == ApiErrorKind.ACCESS_DENIED) R.string.login_failed else errorText(failure)
            }
            isBusy = false
        }
    }

    fun forgetError() {
        error = null
    }
}
