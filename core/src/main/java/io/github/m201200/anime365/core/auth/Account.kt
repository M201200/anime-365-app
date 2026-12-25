package io.github.m201200.anime365.core.auth

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.apiCall

internal const val APP_ID = "app-16b8a00577ad03aa1f0a9f1a"

const val UNKNOWN_USER_ID = 0

class Account(private val api: AnimeApi, private val tokens: TokenStore) {
    val userId: Int?
        get() = tokens.read()?.let { it.substringBefore(' ', "").toIntOrNull() ?: UNKNOWN_USER_ID }

    suspend fun login(email: String, password: String) {
        val token = apiCall { api.login(APP_ID, email, password) }.value
        val user = apiCall { api.user(token) }
        tokens.write("${user.id} $token")
    }

    suspend fun loginWithToken(token: String) {
        val user = apiCall { api.user(token) }
        if (!user.isSignedIn) throw ApiException(ApiErrorKind.ACCESS_DENIED)
        tokens.write("${user.id} $token")
    }

    suspend fun identify() {
        if (userId != UNKNOWN_USER_ID) return
        val token = token()
        val user = user() ?: return
        if (hasToken() && token() == token) tokens.write("${user.id} $token")
    }

    suspend fun user(): User? {
        if (!hasToken()) return null
        val user = apiCall { api.user(token()) }
        if (user.isSignedIn) return user
        tokens.clear()
        return null
    }

    fun hasToken(): Boolean = tokens.read() != null

    fun token(): String =
        tokens.read()?.substringAfter(' ') ?: throw ApiException(ApiErrorKind.ACCESS_DENIED)

    fun logout() = tokens.clear()
}
