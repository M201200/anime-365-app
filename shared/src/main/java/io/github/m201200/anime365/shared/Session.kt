package io.github.m201200.anime365.shared

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.m201200.anime365.core.AnimeCore
import io.github.m201200.anime365.core.api.ApiException

class Session(private val core: AnimeCore) {
    var isSignedIn by mutableStateOf(core.account.hasToken())
        private set

    suspend fun login(email: String, password: String) {
        core.account.login(email, password)
        isSignedIn = true
    }

    suspend fun verify() {
        try {
            if (core.account.user() == null) isSignedIn = false
        } catch (_: ApiException) {
            return
        }
    }

    suspend fun logout() {
        core.logout()
        isSignedIn = false
    }
}
