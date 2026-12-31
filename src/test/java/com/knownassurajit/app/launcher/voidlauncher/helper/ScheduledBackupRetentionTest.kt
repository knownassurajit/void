package com.knownassurajit.app.launcher.voidlauncher.helper

import com.knownassurajit.app.launcher.voidlauncher.helper.ScheduledBackupLogic.BackupEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduledBackupRetentionTest {

    @Test
    fun filesToDelete_keepsNewestManagedBackupsAndIgnoresOtherFiles() {
        val entries = listOf(
            BackupEntry("d1", "void-backup-2026-12-01_000000.json", 1L),
            BackupEntry("d2", "void-backup-2026-12-02_000000.json", 2L),
            BackupEntry("d3", "void-backup-2026-12-03_000000.json", 3L),
            BackupEntry("d4", "void-backup-2026-12-04_000000.json", 4L),
            BackupEntry("d5", "void-backup-2026-12-05_000000.json", 5L),
            BackupEntry("d6", "void-backup-2026-12-06_000000.json", 6L),
            BackupEntry("d7", "void-backup-2026-12-07_000000.json", 7L),
            BackupEntry("other", "personal-notes.json", 0L),
        )
        val toDelete = ScheduledBackupLogic.filesToDelete(entries, keepCount = 5)
        assertEquals(listOf("d2", "d1"), toDelete.map { it.documentId })
    }

    @Test
    fun filesToDelete_neverDeletesWhenBelowOrAtLimit() {
        val entries = listOf(
            BackupEntry("d1", "void-backup-2026-12-01_000000.json", 1L),
            BackupEntry("d2", "void-backup-2026-12-02_000000.json", 2L),
        )
        assertTrue(ScheduledBackupLogic.filesToDelete(entries, keepCount = 5).isEmpty())
    }

    @Test
    fun buildFileName_matchesManagedPattern() {
        val name = ScheduledBackupLogic.buildFileName(1_798_727_092_000L)
        assertTrue(ScheduledBackupLogic.isManagedBackup(name))
        assertFalse(ScheduledBackupLogic.isManagedBackup("other.json"))
    }
}
