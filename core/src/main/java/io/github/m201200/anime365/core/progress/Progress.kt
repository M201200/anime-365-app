package io.github.m201200.anime365.core.progress

import android.database.SQLException
import io.github.m201200.anime365.core.api.AnimeApi
import io.github.m201200.anime365.core.api.ApiErrorKind
import io.github.m201200.anime365.core.api.ApiException
import io.github.m201200.anime365.core.api.ListEntry
import io.github.m201200.anime365.core.api.apiCall
import io.github.m201200.anime365.core.auth.Account
import io.github.m201200.anime365.core.auth.UNKNOWN_USER_ID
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
        val userId = account.userId ?: return 0
        val saved = orElse(null) { dao.position(userId, episodeId) } ?: return 0
        return if (isFinished(saved.positionMs, saved.durationMs)) 0 else saved.positionMs
    }

    suspend fun save(episodeId: Int, translationId: Int, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0) return
        val userId = account.userId ?: return
        val newlyWatched = saving.withLock {
            orElse(false) {
                val now = System.currentTimeMillis()
                val alreadyWatched = dao.position(userId, episodeId)?.watched == true
                val isNew = !alreadyWatched && isFinished(positionMs, durationMs)
                if (isNew) dao.enqueue(PendingWatch(userId, translationId, now))
                val isWatched = alreadyWatched || isNew
                dao.save(SavedPosition(userId, episodeId, translationId, positionMs, durationMs, isWatched, now))
                isNew
            }
        }
        if (newlyWatched) sendPending()
    }

    suspend fun sendPending() = sending.withLock {
        val userId = account.userId ?: return@withLock
        val token = account.token()
        for (watch in orElse(emptyList()) { dao.pending(userId) }) {
            try {
                updatedEntries.tryEmit(apiCall { api.markWatched(watch.translationId, token) }.userRate)
            } catch (error: ApiException) {
                when (error.kind) {
                    ApiErrorKind.NOT_FOUND, ApiErrorKind.REJECTED -> Unit
                    ApiErrorKind.UNEXPECTED -> continue
                    else -> return@withLock
                }
            }
            orElse(Unit) { dao.dequeue(userId, watch.translationId) }
        }
    }

    suspend fun claimUnowned() {
        val userId = account.userId ?: return
        if (userId == UNKNOWN_USER_ID) return
        orElse(Unit) {
            dao.claimPositions(userId)
            dao.claimPending(userId)
        }
    }

    private suspend fun <T> orElse(fallback: T, action: suspend () -> T): T = try {
        action()
    } catch (_: SQLException) {
        fallback
    }
}

fun isFinished(positionMs: Long, durationMs: Long): Boolean = positionMs * 10 >= durationMs * 9
