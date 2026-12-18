package com.knownassurajit.app.launcher.voidlauncher.ui.components

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

/**
 * Verifies the Private Space pill island keeps a uniform 48 dp concentric capsule geometry while
 * exposing full 48 dp accessible touch/semantics targets in both locked and unlocked states.
 */
@RunWith(AndroidJUnit4::class)
class PrivateSpaceControlsInstrumentedTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun lockedCapsule_stays48dpAndExposesFullTouchTarget() {
        rule.setContent {
            VoidAppTheme(dynamicColor = false) {
                PrivateSpaceControls(
                    isLocked = true,
                    hasSettings = true,
                    onToggle = {},
                    onOpenSettings = {},
                    modifier = Modifier.testTag("capsule"),
                )
            }
        }

        val capsuleBounds = rule.onNodeWithTag("capsule").getBoundsInRoot()
        val unlockLabel = context.getString(R.string.unlock_private_space)
        val lockBounds = rule.onNodeWithContentDescription(unlockLabel).getBoundsInRoot()
        val settingsLabel = context.getString(R.string.private_space_settings)

        assertTrue(
            "expected capsule height near ${VoidDimens.minTouchTarget}, got ${capsuleBounds.height}",
            abs(capsuleBounds.height.value - VoidDimens.minTouchTarget.value) <= TOLERANCE_DP,
        )
        assertTrue(
            "expected lock hit target >= 48 dp, got ${lockBounds.width} x ${lockBounds.height}",
            lockBounds.height.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP &&
                lockBounds.width.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP,
        )
        rule.onNodeWithContentDescription(settingsLabel).assertDoesNotExist()
    }

    @Test
    fun unlockedCapsule_revealsSettingsButtonWithoutBreaking48dpHeightOrTargets() {
        var locked by mutableStateOf(false)
        rule.setContent {
            VoidAppTheme(dynamicColor = false) {
                PrivateSpaceControls(
                    isLocked = locked,
                    hasSettings = true,
                    onToggle = { locked = !locked },
                    onOpenSettings = {},
                    modifier = Modifier.testTag("capsule"),
                )
            }
        }

        val lockLabel = context.getString(R.string.lock_private_space)
        val settingsLabel = context.getString(R.string.private_space_settings)
        val capsuleBounds = rule.onNodeWithTag("capsule").getBoundsInRoot()
        val lockBounds = rule.onNodeWithContentDescription(lockLabel).getBoundsInRoot()
        val settingsBounds = rule.onNodeWithContentDescription(settingsLabel).getBoundsInRoot()

        assertTrue(
            "expected unlocked capsule height near 48 dp, got ${capsuleBounds.height}",
            abs(capsuleBounds.height.value - VoidDimens.minTouchTarget.value) <= TOLERANCE_DP,
        )
        assertTrue(
            "expected lock target >= 48 dp, got ${lockBounds.width} x ${lockBounds.height}",
            lockBounds.height.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP &&
                lockBounds.width.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP,
        )
        assertTrue(
            "expected settings target >= 48 dp, got ${settingsBounds.width} x ${settingsBounds.height}",
            settingsBounds.height.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP &&
                settingsBounds.width.value >= VoidDimens.minTouchTarget.value - TOLERANCE_DP,
        )

        rule.onNodeWithContentDescription(lockLabel).performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription(settingsLabel).assertDoesNotExist()
    }

    companion object {
        private const val TOLERANCE_DP = 1f
    }
}
