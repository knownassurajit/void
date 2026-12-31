package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Pure-Kotlin retention & filename helpers for automated SAF config backups.
 */
object ScheduledBackupLogic {
    const val FILE_PREFIX = "void-backup-"
    const val FILE_SUFFIX = ".json"
    const val DEFAULT_RETENTION = 5

    data class BackupEntry(
        val documentId: String,
        val displayName: String,
        val lastModifiedMillis: Long,
    )

    fun buildFileName(nowMillis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.US)
        return "$FILE_PREFIX${fmt.format(Date(nowMillis))}$FILE_SUFFIX"
    }

    fun isManagedBackup(displayName: String): Boolean =
        displayName.startsWith(FILE_PREFIX) && displayName.endsWith(FILE_SUFFIX)

    fun filesToDelete(entries: List<BackupEntry>, keepCount: Int): List<BackupEntry> {
        val limit = keepCount.coerceAtLeast(1)
        val managed = entries
            .filter { isManagedBackup(it.displayName) }
            .sortedWith(
                compareByDescending<BackupEntry> { it.lastModifiedMillis }
                    .thenByDescending { it.displayName }
            )
        return if (managed.size <= limit) emptyList() else managed.drop(limit)
    }
}

/**
 * Writes timestamped launcher config backups (`void-backup-*.json`) into a user-selected SAF
 * folder (`ACTION_OPEN_DOCUMENT_TREE` with persisted URI permission) and keeps only the newest
 * `backupRetentionCount` files (default 5). Hidden Apps PIN and security-question hashes are
 * always excluded by [Prefs.exportConfigJson].
 */
class ScheduledBackupWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val startedMs = System.currentTimeMillis()
        val ctx = applicationContext
        VoidSyncLogger.init(ctx)
        val prefs = Prefs.get(ctx)
        val uriString = prefs.backupTreeUri
        if (uriString.isBlank()) {
            VoidSyncLogger.record(
                source = LOG_SOURCE,
                status = SyncLogStatus.SKIPPED,
                summary = "no_folder_configured",
            )
            return Result.success()
        }

        return try {
            val treeUri = uriString.toUri()
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val payload = prefs.exportConfigJson(BuildConfig.VERSION_NAME)
            val fileName = ScheduledBackupLogic.buildFileName(startedMs)

            val createdUri = DocumentsContract.createDocument(
                ctx.contentResolver,
                parentDocUri,
                "application/json",
                fileName,
            ) ?: error("createDocument returned null")

            ctx.contentResolver.openOutputStream(createdUri)?.use { stream ->
                stream.write(payload.json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: error("openOutputStream returned null")

            val pruned = pruneOldBackups(ctx, treeUri, treeDocId, prefs.backupRetentionCount)
            prefs.lastAutoBackupMillis = startedMs
            VoidSyncLogger.record(
                source = LOG_SOURCE,
                status = SyncLogStatus.UPDATED,
                durationMs = System.currentTimeMillis() - startedMs,
                itemCount = payload.settingsCount,
                summary = "exported pruned=$pruned",
            )
            Result.success()
        } catch (e: Exception) {
            VoidSyncLogger.record(
                source = LOG_SOURCE,
                status = SyncLogStatus.ERROR,
                durationMs = System.currentTimeMillis() - startedMs,
                summary = e.javaClass.simpleName,
            )
            Result.failure()
        }
    }

    private fun pruneOldBackups(
        context: Context,
        treeUri: Uri,
        treeDocId: String,
        keepCount: Int,
    ): Int {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        val entries = mutableListOf<ScheduledBackupLogic.BackupEntry>()
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val lastMod = if (cursor.isNull(2)) 0L else cursor.getLong(2)
                entries.add(ScheduledBackupLogic.BackupEntry(docId, name, lastMod))
            }
        }
        var deleted = 0
        ScheduledBackupLogic.filesToDelete(entries, keepCount).forEach { entry ->
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, entry.documentId)
            if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, docUri) }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }

    companion object {
        private const val LOG_SOURCE = "scheduled_backup"
        const val UNIQUE_PERIODIC_WORK = "void_scheduled_backup"
        const val UNIQUE_MANUAL_WORK = "void_manual_backup"

        fun applySchedule(context: Context, mode: String) {
            val wm = WorkManager.getInstance(context.applicationContext)
            val days = when (mode) {
                "DAILY" -> 1L
                "WEEKLY" -> 7L
                else -> {
                    wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
                    return
                }
            }
            val request = PeriodicWorkRequestBuilder<ScheduledBackupWorker>(days, TimeUnit.DAYS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ScheduledBackupWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                UNIQUE_MANUAL_WORK,
                androidx.work.ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
