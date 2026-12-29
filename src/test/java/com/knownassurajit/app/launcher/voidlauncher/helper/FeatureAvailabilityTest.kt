package com.knownassurajit.app.launcher.voidlauncher.helper

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureAvailabilityTest {

    @Test
    fun privateSpaceProperty_matchesApiFloor() {
        val expected = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
        @Suppress("DEPRECATION")
        assertEquals(expected, FeatureAvailability.isPrivateSpaceAvailable)
    }

    @Test
    fun legacyGates_defaultTrueForOssSingleVariant() {
        @Suppress("DEPRECATION")
        assertTrue(FeatureAvailability.isWidgetsAvailable)
        @Suppress("DEPRECATION")
        assertTrue(FeatureAvailability.isNotificationsAvailable)
        @Suppress("DEPRECATION")
        assertTrue(FeatureAvailability.isNotificationSummaryAvailable)
    }

    @Test
    fun privateSpaceApiFloor_isVanillaIceCream() {
        // Document the hard floor used by helpers.
        assertFalse(Build.VERSION_CODES.VANILLA_ICE_CREAM < 35)
        assertTrue(Build.VERSION_CODES.VANILLA_ICE_CREAM >= 35)
    }

    @Test
    fun notificationSettingsGate_requiresApi26() {
        assertFalse(FeatureAvailability.isAppNotificationSettingsAvailable(Build.VERSION_CODES.N_MR1))
        assertTrue(FeatureAvailability.isAppNotificationSettingsAvailable(Build.VERSION_CODES.O))
        assertTrue(FeatureAvailability.isAppNotificationSettingsAvailable(Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun appPauseGate_requiresApi29() {
        assertFalse(FeatureAvailability.isAppPauseSupported(Build.VERSION_CODES.P))
        assertTrue(FeatureAvailability.isAppPauseSupported(Build.VERSION_CODES.Q))
        assertTrue(FeatureAvailability.isAppPauseSupported(Build.VERSION_CODES.R))
    }

    @Test
    fun bubbleSettingsGate_requiresApi30() {
        assertFalse(FeatureAvailability.isAppBubbleSettingsSupported(Build.VERSION_CODES.Q))
        assertTrue(FeatureAvailability.isAppBubbleSettingsSupported(Build.VERSION_CODES.R))
        assertTrue(FeatureAvailability.isAppBubbleSettingsSupported(Build.VERSION_CODES.S))
    }

    @Test
    fun openByDefaultGate_requiresApi31() {
        assertFalse(FeatureAvailability.isOpenByDefaultSupported(Build.VERSION_CODES.R))
        assertTrue(FeatureAvailability.isOpenByDefaultSupported(Build.VERSION_CODES.S))
        assertTrue(FeatureAvailability.isOpenByDefaultSupported(Build.VERSION_CODES.TIRAMISU))
    }

    @Test
    fun appLanguageGate_requiresApi33() {
        assertFalse(FeatureAvailability.isAppLanguageSupported(Build.VERSION_CODES.S_V2))
        assertTrue(FeatureAvailability.isAppLanguageSupported(Build.VERSION_CODES.TIRAMISU))
        assertTrue(FeatureAvailability.isAppLanguageSupported(Build.VERSION_CODES.VANILLA_ICE_CREAM))
    }
}
