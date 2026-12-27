package io.github.m201200.anime365.shared.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.auth.BrowserLogin
import io.github.m201200.anime365.core.auth.LoginConfirmation
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Session
import io.github.m201200.anime365.shared.errorText
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val checkInterval = 3.seconds

sealed interface BrowserLoginState {
    data object Starting : BrowserLoginState
    data class Waiting(val url: String, val code: String) : BrowserLoginState
    data object SigningIn : BrowserLoginState
    data class Failed(val error: Int) : BrowserLoginState
}

@Composable
fun browserLoginModel(session: Session): BrowserLoginViewModel {
    val model = viewModel { BrowserLoginViewModel(session) }
    LifecycleResumeEffect(model) {
        model.isOnScreen.value = true
        onPauseOrDispose { model.isOnScreen.value = false }
    }
    return model
}

class BrowserLoginViewModel(private val session: Session) : ViewModel() {
    var state by mutableStateOf<BrowserLoginState?>(null)
        private set

    internal val isOnScreen = MutableStateFlow(false)
    private var job: Job? = null

    fun start() {
        job?.cancel()
        state = BrowserLoginState.Starting
        job = viewModelScope.launch {
            state = try {
                if (signIn()) null else BrowserLoginState.Failed(R.string.login_code_expired)
            } catch (failure: ApiException) {
                BrowserLoginState.Failed(errorText(failure))
            }
        }
    }

    fun stop() {
        job?.cancel()
        state = null
    }

    private suspend fun signIn(): Boolean {
        val login = session.browserLogin()
        val request = login.start()
        val deadline = System.currentTimeMillis() + request.remaining.seconds.inWholeMilliseconds
        while (true) {
            state = BrowserLoginState.Waiting(request.url, request.code)
            val hasLeft = withTimeoutOrNull(checkInterval) { isOnScreen.first { !it } } != null
            if (hasLeft) {
                state = BrowserLoginState.SigningIn
                isOnScreen.first { it }
            }
            when (confirmation(login)) {
                LoginConfirmation.CONFIRMED -> {
                    state = BrowserLoginState.SigningIn
                    session.loginWithToken(login.token())
                    return true
                }

                LoginConfirmation.EXPIRED -> return false

                LoginConfirmation.WAITING -> if (System.currentTimeMillis() >= deadline) return false
            }
        }
    }

    private suspend fun confirmation(login: BrowserLogin): LoginConfirmation = try {
        login.confirmation()
    } catch (failure: ApiException) {
        if (failure.kind != ApiErrorKind.NETWORK && failure.kind != ApiErrorKind.SERVER) throw failure
        LoginConfirmation.WAITING
    }
}
