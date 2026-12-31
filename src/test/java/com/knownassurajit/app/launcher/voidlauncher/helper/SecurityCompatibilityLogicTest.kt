package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityCompatibilityLogicTest {

    @Test
    fun cleanReleaseBuildHasNoWarningsOrBankingRisk() {
        val report = SecurityCompatibilityHelper.evaluate(
            SecurityCompatibilityInput(
                isDebuggable = false,
                isDebugSigned = false,
                accessibilityEnabled = false,
                notificationListenerEnabled = false,
                isDefaultLauncher = true,
                usageAccessGranted = true,
                ignoringBatteryOptimizations = true,
            )
        )
        assertFalse(report.hasBankingRisk)
        assertTrue(report.warnings.isEmpty())
    }

    @Test
    fun flagsDebugAndAccessibilityAsBankingRisk() {
        val report = SecurityCompatibilityHelper.evaluate(
            SecurityCompatibilityInput(
                isDebuggable = true,
                isDebugSigned = true,
                accessibilityEnabled = true,
                notificationListenerEnabled = true,
                isDefaultLauncher = false,
                usageAccessGranted = true,
                ignoringBatteryOptimizations = false,
            )
        )
        assertTrue(report.hasBankingRisk)
        assertEquals(
            listOf(
                CompatibilityWarningId.DEBUG_BUILD,
                CompatibilityWarningId.ACCESSIBILITY_ACTIVE,
                CompatibilityWarningId.NOTIFICATION_LISTENER_ACTIVE,
                CompatibilityWarningId.BATTERY_OPTIMIZED,
                CompatibilityWarningId.NOT_DEFAULT_LAUNCHER,
            ),
            report.warnings,
        )
    }
}
