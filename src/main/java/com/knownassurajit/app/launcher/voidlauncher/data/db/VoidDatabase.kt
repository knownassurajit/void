package com.knownassurajit.app.launcher.voidlauncher.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        CachedAppEntity::class,
        CachedWidgetEntity::class,
        NotificationSummaryEntity::class,
        ScreenTimeDailyEntity::class,
        SyncLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class VoidDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun cachedAppDao(): CachedAppDao
    abstract fun cachedWidgetDao(): CachedWidgetDao
    abstract fun notificationSummaryDao(): NotificationSummaryDao
    abstract fun screenTimeDao(): ScreenTimeDao
    abstract fun syncLogDao(): SyncLogDao

    companion object {
        private const val DB_NAME = "void_launcher.db"

        @Volatile
        private var instance: VoidDatabase? = null

        fun get(context: Context): VoidDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VoidDatabase::class.java,
                    DB_NAME,
                ).build().also { instance = it }
            }
    }
}
