package io.github.m201200.anime365.shared

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.AnimeCore
import io.github.m201200.anime365.core.api.ApiException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class Session(private val core: AnimeCore, private val settings: Settings, private val scope: CoroutineScope) {
    var isSignedIn by mutableStateOf(core.account.hasToken())
        private set

    suspend fun restore() {
        try {
            core.account.identify()
        } catch (_: ApiException) {
            return
        }
        if (!core.account.hasToken()) end()
        claimUnowned()
        core.progress.sendPending()
    }

    fun browserLogin() = core.browserLogin()

    suspend fun login(email: String, password: String) {
        core.account.login(email, password)
        start()
    }

    suspend fun loginWithToken(token: String) {
        core.account.loginWithToken(token)
        start()
    }

    suspend fun verify() {
        try {
            if (core.account.user() == null) end()
        } catch (_: ApiException) {
            return
        }
    }

    fun logout() {
        core.account.logout()
        end()
    }

    private suspend fun start() {
        claimUnowned()
        isSignedIn = true
        scope.launch { core.progress.sendPending() }
    }

    private fun end() {
        core.watchNext.clear()
        isSignedIn = false
    }

    private suspend fun claimUnowned() {
        core.progress.claimUnowned()
        settings.claimUnowned()
    }
}
