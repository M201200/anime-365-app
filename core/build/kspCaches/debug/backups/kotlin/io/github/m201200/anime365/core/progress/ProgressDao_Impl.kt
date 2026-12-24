package io.github.m201200.anime365.core.progress

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ProgressDao_Impl(
  __db: RoomDatabase,
) : ProgressDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSavedPosition: EntityInsertAdapter<SavedPosition>

  private val __insertAdapterOfPendingWatch: EntityInsertAdapter<PendingWatch>
  init {
    this.__db = __db
    this.__insertAdapterOfSavedPosition = object : EntityInsertAdapter<SavedPosition>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `SavedPosition` (`episodeId`,`translationId`,`positionMs`,`durationMs`,`watched`,`updatedAt`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SavedPosition) {
        statement.bindLong(1, entity.episodeId.toLong())
        statement.bindLong(2, entity.translationId.toLong())
        statement.bindLong(3, entity.positionMs)
        statement.bindLong(4, entity.durationMs)
        val _tmp: Int = if (entity.watched) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        statement.bindLong(6, entity.updatedAt)
      }
    }
    this.__insertAdapterOfPendingWatch = object : EntityInsertAdapter<PendingWatch>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `PendingWatch` (`translationId`,`createdAt`) VALUES (?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: PendingWatch) {
        statement.bindLong(1, entity.translationId.toLong())
        statement.bindLong(2, entity.createdAt)
      }
    }
  }

  public override suspend fun save(position: SavedPosition): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfSavedPosition.insert(_connection, position)
  }

  public override suspend fun enqueue(watch: PendingWatch): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfPendingWatch.insert(_connection, watch)
  }

  public override suspend fun position(episodeId: Int): SavedPosition? {
    val _sql: String = "SELECT * FROM SavedPosition WHERE episodeId = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, episodeId.toLong())
        val _columnIndexOfEpisodeId: Int = getColumnIndexOrThrow(_stmt, "episodeId")
        val _columnIndexOfTranslationId: Int = getColumnIndexOrThrow(_stmt, "translationId")
        val _columnIndexOfPositionMs: Int = getColumnIndexOrThrow(_stmt, "positionMs")
        val _columnIndexOfDurationMs: Int = getColumnIndexOrThrow(_stmt, "durationMs")
        val _columnIndexOfWatched: Int = getColumnIndexOrThrow(_stmt, "watched")
        val _columnIndexOfUpdatedAt: Int = getColumnIndexOrThrow(_stmt, "updatedAt")
        val _result: SavedPosition?
        if (_stmt.step()) {
          val _tmpEpisodeId: Int
          _tmpEpisodeId = _stmt.getLong(_columnIndexOfEpisodeId).toInt()
          val _tmpTranslationId: Int
          _tmpTranslationId = _stmt.getLong(_columnIndexOfTranslationId).toInt()
          val _tmpPositionMs: Long
          _tmpPositionMs = _stmt.getLong(_columnIndexOfPositionMs)
          val _tmpDurationMs: Long
          _tmpDurationMs = _stmt.getLong(_columnIndexOfDurationMs)
          val _tmpWatched: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfWatched).toInt()
          _tmpWatched = _tmp != 0
          val _tmpUpdatedAt: Long
          _tmpUpdatedAt = _stmt.getLong(_columnIndexOfUpdatedAt)
          _result = SavedPosition(_tmpEpisodeId,_tmpTranslationId,_tmpPositionMs,_tmpDurationMs,_tmpWatched,_tmpUpdatedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun pending(): List<PendingWatch> {
    val _sql: String = "SELECT * FROM PendingWatch ORDER BY createdAt"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfTranslationId: Int = getColumnIndexOrThrow(_stmt, "translationId")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<PendingWatch> = mutableListOf()
        while (_stmt.step()) {
          val _item: PendingWatch
          val _tmpTranslationId: Int
          _tmpTranslationId = _stmt.getLong(_columnIndexOfTranslationId).toInt()
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = PendingWatch(_tmpTranslationId,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun dequeue(translationId: Int) {
    val _sql: String = "DELETE FROM PendingWatch WHERE translationId = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, translationId.toLong())
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearPositions() {
    val _sql: String = "DELETE FROM SavedPosition"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun clearPending() {
    val _sql: String = "DELETE FROM PendingWatch"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
