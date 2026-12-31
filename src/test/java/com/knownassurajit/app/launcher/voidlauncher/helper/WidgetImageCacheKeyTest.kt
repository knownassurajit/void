package com.knownassurajit.app.launcher.voidlauncher.helper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WidgetImageCacheKeyTest {

    @Test
    fun keyIncludesProviderDensityAndVersion() {
        val base = WidgetPreviewKey("pkg/cls", densityDpi = 420, versionCode = 10L).asCacheString()
        val same = WidgetPreviewKey("pkg/cls", densityDpi = 420, versionCode = 10L).asCacheString()
        val diffDensity = WidgetPreviewKey("pkg/cls", densityDpi = 480, versionCode = 10L).asCacheString()
        val diffVersion = WidgetPreviewKey("pkg/cls", densityDpi = 420, versionCode = 11L).asCacheString()
        val diffProvider = WidgetPreviewKey("pkg2/cls", densityDpi = 420, versionCode = 10L).asCacheString()

        assertEquals(base, same)
        assertNotEquals(base, diffDensity)
        assertNotEquals(base, diffVersion)
        assertNotEquals(base, diffProvider)
    }
}
