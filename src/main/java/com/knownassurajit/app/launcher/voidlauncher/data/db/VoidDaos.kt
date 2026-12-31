package com.knownassurajit.app.launcher.voidlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY isCompleted ASC, isStarred DESC, priority DESC, createdAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes ORDER BY isCompleted ASC, isStarred DESC, priority DESC, createdAt DESC")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<NoteEntity>)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}

@Dao
interface CachedAppDao {
    @Query("SELECT * FROM cached_apps ORDER BY appLabel COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CachedAppEntity>>

    @Query("SELECT * FROM cached_apps ORDER BY appLabel COLLATE NOCASE ASC")
    suspend fun getAll(): List<CachedAppEntity>

    @Query("SELECT COUNT(*) FROM cached_apps")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(apps: List<CachedAppEntity>)

    @Query("DELETE FROM cached_apps")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(apps: List<CachedAppEntity>) {
        clearAll()
        if (apps.isNotEmpty()) insertAll(apps)
    }

    @Query("DELETE FROM cached_apps WHERE appPackage = :packageName AND (:userString = '' OR userString = :userString)")
    suspend fun deletePackage(packageName: String, userString: String)

    @Query("DELETE FROM cached_apps WHERE type = 'PinnedShortcut' AND appPackage = :packageName AND shortcutId = :shortcutId AND (:userString = '' OR userString = :userString)")
    suspend fun deleteShortcut(packageName: String, shortcutId: String, userString: String)
}

@Dao
interface CachedWidgetDao {
    @Query("SELECT * FROM cached_widgets ORDER BY appName COLLATE NOCASE ASC, label COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CachedWidgetEntity>>

    @Query("SELECT * FROM cached_widgets WHERE isPinned = 1")
    fun observePinned(): Flow<List<CachedWidgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(widgets: List<CachedWidgetEntity>)

    @Query("DELETE FROM cached_widgets")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(widgets: List<CachedWidgetEntity>) {
        clearAll()
        if (widgets.isNotEmpty()) insertAll(widgets)
    }
}

@Dao
interface NotificationSummaryDao {
    @Query("SELECT * FROM notification_summaries")
    fun observeAll(): Flow<List<NotificationSummaryEntity>>

    @Query("SELECT * FROM notification_summaries WHERE packageName = :packageName AND fingerprint = :fingerprint LIMIT 1")
    suspend fun getMatching(packageName: String, fingerprint: String): NotificationSummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: NotificationSummaryEntity)

    @Query("DELETE FROM notification_summaries WHERE packageName = :packageName")
    suspend fun delete(packageName: String)

    @Query("DELETE FROM notification_summaries WHERE packageName NOT IN (:activePackages)")
    suspend fun evictMissing(activePackages: Set<String>)

    @Query("DELETE FROM notification_summaries")
    suspend fun clearAll()
}

@Dao
interface ScreenTimeDao {
    @Query("SELECT * FROM screen_time_daily WHERE epochDay = :epochDay")
    fun observeDay(epochDay: Long): Flow<List<ScreenTimeDailyEntity>>

    @Query("SELECT * FROM screen_time_daily WHERE epochDay = :epochDay")
    suspend fun getDay(epochDay: Long): List<ScreenTimeDailyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<ScreenTimeDailyEntity>)

    @Query("DELETE FROM screen_time_daily WHERE epochDay = :epochDay")
    suspend fun deleteDay(epochDay: Long)

    @Query("DELETE FROM screen_time_daily WHERE epochDay < :minEpochDay")
    suspend fun pruneOlderThan(minEpochDay: Long)

    @Transaction
    suspend fun replaceDay(epochDay: Long, rows: List<ScreenTimeDailyEntity>) {
        deleteDay(epochDay)
        if (rows.isNotEmpty()) insertAll(rows)
    }
}

@Dao
interface SyncLogDao {
    @Query("SELECT * FROM sync_logs ORDER BY timestampMillis DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SyncLogEntity>>

    @Insert
    suspend fun insert(entry: SyncLogEntity)

    @Query("DELETE FROM sync_logs WHERE timestampMillis < :minTimestampMillis")
    suspend fun deleteOlderThan(minTimestampMillis: Long)

    @Query(
        "DELETE FROM sync_logs WHERE id NOT IN (" +
            "SELECT id FROM sync_logs ORDER BY timestampMillis DESC, id DESC LIMIT :keepCount" +
            ")"
    )
    suspend fun trimToNewest(keepCount: Int)

    @Transaction
    suspend fun prune(keepCount: Int, minTimestampMillis: Long) {
        deleteOlderThan(minTimestampMillis)
        trimToNewest(keepCount)
    }

    @Query("DELETE FROM sync_logs")
    suspend fun clearAll()
}
