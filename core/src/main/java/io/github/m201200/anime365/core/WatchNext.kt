package io.github.m201200.anime365.core

import io.github.m201200.anime365.core.api.WatchNextItem
import io.github.m201200.anime365.core.auth.Account
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class WatchNext(private val userList: UserList, private val account: Account) {
    private val changes =
        MutableSharedFlow<List<WatchNextItem>?>(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val updates: SharedFlow<List<WatchNextItem>?> = changes.asSharedFlow()

    suspend fun load(): List<WatchNextItem> {
        val token = account.token()
        val loaded = userList.watchNext()
        if (account.hasToken() && account.token() == token) changes.tryEmit(loaded)
        return loaded
    }

    fun clear() {
        changes.tryEmit(null)
    }
}
