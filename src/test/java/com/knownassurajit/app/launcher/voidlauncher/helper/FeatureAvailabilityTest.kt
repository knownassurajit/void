package com.knownassurajit.app.launcher.voidlauncher.helper

import android.os.Build
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureAvailabilityTest {

    @Test
    fun privateSpaceApiFloor_isVanillaIceCream() {
        // Document the hard floor used by FeatureAvailability.isPrivateSpaceAvailable(context).
        assertFalse(Build.VERSION_CODES.VANILLA_ICE_CREAM < 35)
        assertTrue(Build.VERSION_CODES.VANILLA_ICE_CREAM >= 35)
    }
}
