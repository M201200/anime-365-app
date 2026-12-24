package io.github.m201200.anime365.core

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.m201200.anime365.core.auth.TokenStore
import io.github.m201200.anime365.core.progress.PendingWatch
import io.github.m201200.anime365.core.progress.ProgressDatabase
import io.github.m201200.anime365.core.progress.SavedPosition
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceStorageTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun removeToken() = TokenStore(context).clear()

    @Test
    fun tokenSurvivesRestartAndIsEncrypted() {
        TokenStore(context).write("v2.secret-token")
        assertEquals("v2.secret-token", TokenStore(context).read())
        val stored = File(context.noBackupFilesDir, "token").readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(stored.contains("secret"))
    }

    @Test
    fun databaseStoresPositionsAndQueue() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(context, ProgressDatabase::class.java).build()
        val dao = database.progress()
        dao.save(SavedPosition(1, 10, 400_000, 1_000_000, watched = false, updatedAt = 1))
        dao.save(SavedPosition(1, 10, 500_000, 1_000_000, watched = true, updatedAt = 2))
        assertEquals(SavedPosition(1, 10, 500_000, 1_000_000, watched = true, updatedAt = 2), dao.position(1))
        assertNull(dao.position(2))
        dao.enqueue(PendingWatch(2, createdAt = 20))
        dao.enqueue(PendingWatch(1, createdAt = 10))
        assertEquals(listOf(1, 2), dao.pending().map { it.translationId })
        dao.dequeue(1)
        assertEquals(listOf(2), dao.pending().map { it.translationId })
        dao.clearPending()
        dao.clearPositions()
        assertTrue(dao.pending().isEmpty())
        assertNull(dao.position(1))
        database.close()
    }
}
