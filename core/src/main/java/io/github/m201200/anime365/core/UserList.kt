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
    private var knownEntries = emptyList<ListEntry>()
    private var knownEntriesToken: String? = null

    suspend fun watchNext(): List<WatchNextItem> {
        val token = account.token()
        val items = mutableListOf<WatchNextItem>()
        do {
            val page = apiCall { api.watchNext(token, items.size, MAX_PERSONAL_PAGE_SIZE) }
            val loadedIds = items.map { it.episode.id }.toSet()
            val hasNew = page.any { it.episode.id !in loadedIds }
            items += page
        } while (page.size == MAX_PERSONAL_PAGE_SIZE && hasNew)
        return items.distinctBy { it.episode.id }
    }

    suspend fun entries(): List<ListEntry> {
        val token = account.token()
        val known = if (token == knownEntriesToken) knownEntries else emptyList()
        val fresh = mutableListOf<ListEntry>()
        var unchanged = emptyList<ListEntry>()
        do {
            val page = apiCall { api.listEntries(token, fresh.size, MAX_PERSONAL_PAGE_SIZE) }
            val loadedIds = fresh.map { it.seriesId }.toSet()
            val hasMore = page.size == MAX_PERSONAL_PAGE_SIZE && page.any { it.seriesId !in loadedIds }
            fresh += page
            val knownPosition = if (hasMore) known.indexOf(page.last()) else -1
            if (knownPosition >= 0) unchanged = known.drop(knownPosition + 1)
        } while (hasMore && knownPosition < 0)
        knownEntries = (fresh + unchanged).distinctBy { it.seriesId }
        knownEntriesToken = token
        return knownEntries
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
        knownEntries = knownEntries.filterNot { it.seriesId == seriesId }
    }
}
