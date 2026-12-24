package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.ListStatus
import io.github.m201200.anime365.core.api.MAX_PERSONAL_PAGE_SIZE
import io.github.m201200.anime365.core.api.NewListEntry
import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.auth.Account
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class UserList(private val api: AnimeApi, private val account: Account) {
    suspend fun watchNext(): List<WatchNextItem> {
        val token = account.token()
        val items = mutableListOf<WatchNextItem>()
        do {
            val page = apiCall { api.watchNext(token, items.size, MAX_PERSONAL_PAGE_SIZE) }
            items += page
        } while (page.size == MAX_PERSONAL_PAGE_SIZE)
        return items
    }

    suspend fun entries(status: ListStatus? = null, offset: Int = 0): List<ListEntry> {
        val token = account.token()
        return apiCall { api.listEntries(token, status?.value, offset) }
    }

    suspend fun entry(seriesId: Int): ListEntry? {
        val token = account.token()
        return try {
            apiCall { api.listEntry(seriesId, token) }
        } catch (error: ApiException) {
            if (error.kind == ApiErrorKind.NOT_FOUND) null else throw error
        }
    }

    suspend fun add(seriesId: Int, status: ListStatus): ListEntry {
        val token = account.token()
        return apiCall { api.addListEntry(NewListEntry(seriesId, status), token) }
    }

    suspend fun change(
        seriesId: Int,
        status: ListStatus? = null,
        episodes: Int? = null,
        score: Int? = null,
        comment: String? = null,
    ): ListEntry {
        val token = account.token()
        val changes = buildJsonObject {
            status?.let { put("status", it.value) }
            episodes?.let { put("episodes", it) }
            score?.let { put("score", it) }
            comment?.let { put("comment", it.ifEmpty { null }) }
        }
        return apiCall { api.changeListEntry(seriesId, changes, token) }
    }

    suspend fun remove(seriesId: Int) {
        val token = account.token()
        apiCall { api.removeListEntry(seriesId, token) }
    }
}
