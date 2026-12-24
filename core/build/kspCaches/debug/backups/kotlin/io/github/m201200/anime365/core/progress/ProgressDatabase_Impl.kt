package io.github.m201200.anime365.core.progress

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class ProgressDatabase_Impl : ProgressDatabase() {
  private val _progressDao: Lazy<ProgressDao> = lazy {
    ProgressDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(1, "34ac0d4df6205c49bac370e0da9be4ad", "fc951b1e2a6696eace0a0343d40a0db0") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `SavedPosition` (`episodeId` INTEGER NOT NULL, `translationId` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `watched` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`episodeId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `PendingWatch` (`translationId` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`translationId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '34ac0d4df6205c49bac370e0da9be4ad')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `SavedPosition`")
        connection.execSQL("DROP TABLE IF EXISTS `PendingWatch`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsSavedPosition: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSavedPosition.put("episodeId", TableInfo.Column("episodeId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedPosition.put("translationId", TableInfo.Column("translationId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedPosition.put("positionMs", TableInfo.Column("positionMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedPosition.put("durationMs", TableInfo.Column("durationMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedPosition.put("watched", TableInfo.Column("watched", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSavedPosition.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSavedPosition: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSavedPosition: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSavedPosition: TableInfo = TableInfo("SavedPosition", _columnsSavedPosition, _foreignKeysSavedPosition, _indicesSavedPosition)
        val _existingSavedPosition: TableInfo = read(connection, "SavedPosition")
        if (!_infoSavedPosition.equals(_existingSavedPosition)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |SavedPosition(io.github.m201200.anime365.core.progress.SavedPosition).
              | Expected:
              |""".trimMargin() + _infoSavedPosition + """
              |
              | Found:
              |""".trimMargin() + _existingSavedPosition)
        }
        val _columnsPendingWatch: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsPendingWatch.put("translationId", TableInfo.Column("translationId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsPendingWatch.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysPendingWatch: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesPendingWatch: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoPendingWatch: TableInfo = TableInfo("PendingWatch", _columnsPendingWatch, _foreignKeysPendingWatch, _indicesPendingWatch)
        val _existingPendingWatch: TableInfo = read(connection, "PendingWatch")
        if (!_infoPendingWatch.equals(_existingPendingWatch)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |PendingWatch(io.github.m201200.anime365.core.progress.PendingWatch).
              | Expected:
              |""".trimMargin() + _infoPendingWatch + """
              |
              | Found:
              |""".trimMargin() + _existingPendingWatch)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "SavedPosition", "PendingWatch")
  }

  public override fun clearAllTables() {
    super.performClear(false, "SavedPosition", "PendingWatch")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(ProgressDao::class, ProgressDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun progress(): ProgressDao = _progressDao.value
}
