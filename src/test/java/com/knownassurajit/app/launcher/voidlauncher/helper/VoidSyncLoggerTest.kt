package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoidSyncLoggerTest {

    @Test
    fun changeGate_acceptsFirstWrite_skipsDuplicate_andAcceptsRealChange() {
        val gate = ChangeGate()
        val fp1 = ChangeGate.fingerprintOf(listOf("com.a", "com.b"))
        val fp2 = ChangeGate.fingerprintOf(listOf("com.a", "com.b"))
        val fp3 = ChangeGate.fingerprintOf(listOf("com.a", "com.c"))

        assertEquals(fp1, fp2)
        assertNotEquals(fp1, fp3)

        assertTrue(gate.shouldApply("apps", fp1, nowMillis = 100L))
        assertFalse(gate.shouldApply("apps", fp2, nowMillis = 200L))
        assertEquals(100L, gate.lastStamp("apps")?.updatedAtMillis)
        assertTrue(gate.shouldApply("apps", fp3, nowMillis = 300L))
        assertEquals(300L, gate.lastStamp("apps")?.updatedAtMillis)
    }

    @Test
    fun changeGate_tracksSourcesIndependently_andClearsCleanly() {
        val gate = ChangeGate()
        assertTrue(gate.shouldApply("apps", "h1", 10L))
        assertTrue(gate.shouldApply("widgets", "h1", 10L))
        gate.clear("apps")
        assertTrue(gate.shouldApply("apps", "h1", 20L))
        assertFalse(gate.shouldApply("widgets", "h1", 20L))
    }

    @Test
    fun sanitize_stripsControlWhitespaceAndCapsLength() {
        val raw = "ok\nline2\tline3\r" + "x".repeat(300)
        val cleaned = VoidSyncLogger.sanitize(raw)
        assertFalse(cleaned.contains('\n'))
        assertFalse(cleaned.contains('\r'))
        assertFalse(cleaned.contains('\t'))
        assertEquals(160, cleaned.length)
    }
}
