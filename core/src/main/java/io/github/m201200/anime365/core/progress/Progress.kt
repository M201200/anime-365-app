package io.github.m201200.anime365.core.progress

import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.auth.Account
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class Progress(private val dao: ProgressDao, private val api: AnimeApi, private val account: Account) {
    private val saving = Mutex()
    private val sending = Mutex()
    private val updatedEntries = MutableSharedFlow<ListEntry>(extraBufferCapacity = 16)

    val listUpdates: SharedFlow<ListEntry> = updatedEntries.asSharedFlow()

    suspend fun resumePosition(episodeId: Int): Long {
        val saved = dao.position(episodeId) ?: return 0
        return if (isFinished(saved.positionMs, saved.durationMs)) 0 else saved.positionMs
    }

    suspend fun save(episodeId: Int, translationId: Int, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0) return
        val newlyWatched = saving.withLock {
            val now = System.currentTimeMillis()
            val alreadyWatched = dao.position(episodeId)?.watched == true
            val isNew = !alreadyWatched && isFinished(positionMs, durationMs)
            if (isNew) dao.enqueue(PendingWatch(translationId, now))
            dao.save(SavedPosition(episodeId, translationId, positionMs, durationMs, alreadyWatched || isNew, now))
            isNew
        }
        if (newlyWatched) sendPending()
    }

    suspend fun sendPending() = sending.withLock {
        for (watch in dao.pending()) {
            try {
                val token = account.token()
                updatedEntries.tryEmit(apiCall { api.markWatched(watch.translationId, token) }.userRate)
            } catch (error: ApiException) {
                if (error.kind != ApiErrorKind.NOT_FOUND && error.kind != ApiErrorKind.REJECTED) return@withLock
            }
            dao.dequeue(watch.translationId)
        }
    }

    suspend fun clear() {
        dao.clearPositions()
        dao.clearPending()
    }

    private fun isFinished(positionMs: Long, durationMs: Long) = positionMs * 10 >= durationMs * 9
}
