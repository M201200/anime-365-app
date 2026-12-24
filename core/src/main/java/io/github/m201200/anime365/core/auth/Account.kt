package io.github.m201200.anime365.core.auth

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.User
import io.github.m201200.anime365.core.api.apiCall

private const val APP_ID = "app-16b8a00577ad03aa1f0a9f1a"

class Account(private val api: AnimeApi, private val tokens: TokenStore) {
    suspend fun login(email: String, password: String) {
        tokens.write(apiCall { api.login(APP_ID, email, password) }.value)
    }

    suspend fun useToken(pasted: String): User {
        val token = pasted.trim()
        val user = apiCall { api.user(token) }
        if (!user.isSignedIn) throw ApiException(ApiErrorKind.ACCESS_DENIED)
        tokens.write(token)
        return user
    }

    suspend fun user(): User? {
        val token = tokens.read() ?: return null
        val user = apiCall { api.user(token) }
        if (user.isSignedIn) return user
        tokens.clear()
        return null
    }

    fun token(): String = tokens.read() ?: throw ApiException(ApiErrorKind.ACCESS_DENIED)

    fun logout() = tokens.clear()
}
