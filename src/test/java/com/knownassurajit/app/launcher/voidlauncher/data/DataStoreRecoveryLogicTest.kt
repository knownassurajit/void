package com.knownassurajit.app.launcher.voidlauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DataStoreRecoveryLogicTest {

    @Test
    fun wipedActivePrefs_restoresAllRecoverableKeysIncludingSecretsAndSets() {
        val active = mapOf(
            "MAX_HOME_APPS" to 4,
            "PREFS_SCHEMA_VERSION" to 2,
        )
        val ds = mapOf<String, Any>(
            "APP_NAME_1" to "Phone",
            "APP_FONT" to "inter",
            "HIDDEN_APPS" to setOf("com.secret|UserHandle{0}"),
            "HIDDEN_APPS_PIN_HASH" to "hash",
            "WIDGET_ALLOCATED_IDS" to setOf("pkg/cls|12"),
            "void_last_apps_sync_ms" to 12345L,
        )
        val restored = DataStoreRecoveryLogic.entriesToRestore(active, ds)
        assertEquals("Phone", restored["APP_NAME_1"])
        assertEquals("inter", restored["APP_FONT"])
        assertEquals(setOf("com.secret|UserHandle{0}"), restored["HIDDEN_APPS"])
        assertEquals("hash", restored["HIDDEN_APPS_PIN_HASH"])
        assertEquals(setOf("pkg/cls|12"), restored["WIDGET_ALLOCATED_IDS"])
        assertFalse(restored.containsKey("void_last_apps_sync_ms"))
    }

    @Test
    fun healthyActivePrefs_restoresOnlyMissingKeysWithoutOverwriting() {
        val active = mapOf<String, Any>(
            "APP_NAME_1" to "NewName",
            "APP_FONT" to "dm_sans",
        )
        val ds = mapOf<String, Any>(
            "APP_NAME_1" to "OldName",
            "APP_FONT" to "inter",
            "HIDDEN_APPS_PIN_HASH" to "hash",
            "WIDGET_ALLOCATED_IDS" to setOf("pkg/cls|12"),
        )
        val restored = DataStoreRecoveryLogic.entriesToRestore(active, ds)
        assertFalse(restored.containsKey("APP_NAME_1"))
        assertFalse(restored.containsKey("APP_FONT"))
        assertTrue(restored.containsKey("HIDDEN_APPS_PIN_HASH"))
        assertTrue(restored.containsKey("WIDGET_ALLOCATED_IDS"))
    }
}
