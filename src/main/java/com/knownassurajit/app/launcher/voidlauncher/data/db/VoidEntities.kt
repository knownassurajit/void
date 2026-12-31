package com.knownassurajit.app.launcher.voidlauncher.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: Long,
    val text: String,
    val isCompleted: Boolean,
    val isStarred: Boolean,
    val priority: Int,
    val createdAt: Long,
    val reminderTime: Long?,
)

@Entity(
    tableName = "cached_apps",
    indices = [Index(value = ["appPackage", "userString"])],
)
data class CachedAppEntity(
    @PrimaryKey val cacheKey: String,
    val type: String,
    val appLabel: String,
    val appPackage: String,
    val activityClassName: String?,
    val shortcutId: String,
    val userString: String,
    val isNew: Boolean,
    val updatedAtMillis: Long,
)

@Entity(tableName = "cached_widgets")
data class CachedWidgetEntity(
    @PrimaryKey val widgetKey: String,
    val packageName: String,
    val className: String,
    val label: String,
    val appName: String,
    val isPinned: Boolean,
    val appWidgetId: Int?,
    val spanColumns: Int,
    val spanRows: Int,
    val gridColumn: Int?,
    val gridRow: Int?,
    val updatedAtMillis: Long,
)

@Entity(tableName = "notification_summaries")
data class NotificationSummaryEntity(
    @PrimaryKey val packageName: String,
    val fingerprint: String,
    val aiSummary: String,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "screen_time_daily",
    primaryKeys = ["epochDay", "packageName"],
    indices = [Index(value = ["epochDay"])],
)
data class ScreenTimeDailyEntity(
    val epochDay: Long,
    val packageName: String,
    val foregroundMillis: Long,
    val isTotalRow: Boolean,
    val unlockCount: Int,
    val updatedAtMillis: Long,
)

@Entity(
    tableName = "sync_logs",
    indices = [Index(value = ["timestampMillis"])],
)
data class SyncLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long,
    val source: String,
    val status: String,
    val durationMs: Long,
    val itemCount: Int,
    val summary: String,
)
