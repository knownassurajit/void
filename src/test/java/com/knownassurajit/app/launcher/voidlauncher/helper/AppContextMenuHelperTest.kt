package com.knownassurajit.app.launcher.voidlauncher.helper

import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppContextMenuHelperTest {

    private fun baseCaps(
        sdkInt: Int,
        isPrivateProfile: Boolean = false,
        isPinnedShortcut: Boolean = false,
        isSelfPackage: Boolean = false,
        isSystemApp: Boolean = false,
        isPackageSuspended: Boolean = false,
        canQueryShortcuts: Boolean = true,
        hasAppWidgets: Boolean = false,
        canResolveBubbleSettings: Boolean = true,
        canResolveUsageSettings: Boolean = true,
        canResolveOpenByDefault: Boolean = true,
        canResolveLocaleSettings: Boolean = true,
    ) = AppContextMenuCapabilities(
        sdkInt = sdkInt,
        isPrivateProfile = isPrivateProfile,
        isPinnedShortcut = isPinnedShortcut,
        isSelfPackage = isSelfPackage,
        isSystemApp = isSystemApp,
        isPackageSuspended = isPackageSuspended,
        canQueryShortcuts = canQueryShortcuts,
        hasAppWidgets = hasAppWidgets,
        canResolveBubbleSettings = canResolveBubbleSettings,
        canResolveUsageSettings = canResolveUsageSettings,
        canResolveOpenByDefault = canResolveOpenByDefault,
        canResolveLocaleSettings = canResolveLocaleSettings,
    )

    @Test
    fun api26_includesBaseActionsAndExcludesNewerVersionActions() {
        val actions = AppContextMenuHelper.resolveActions(baseCaps(sdkInt = Build.VERSION_CODES.O))

        assertEquals(
            listOf(
                AppContextActionId.HIDE_APP,
                AppContextActionId.APP_INFO,
                AppContextActionId.NOTIFICATIONS,
                AppContextActionId.UNINSTALL,
            ),
            actions,
        )
    }

    @Test
    fun api28_stillExcludesPauseBubblesOpenByDefaultAndLanguage() {
        val actions = AppContextMenuHelper.resolveActions(baseCaps(sdkInt = Build.VERSION_CODES.P))

        assertFalse(AppContextActionId.PAUSE_APP in actions)
        assertFalse(AppContextActionId.BUBBLES in actions)
        assertFalse(AppContextActionId.OPEN_BY_DEFAULT in actions)
        assertFalse(AppContextActionId.APP_LANGUAGE in actions)
    }

    @Test
    fun api29_addsPauseAppOnlyWhenUsageSettingsResolvable() {
        val withUsage = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.Q, canResolveUsageSettings = true)
        )
        val withoutUsage = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.Q, canResolveUsageSettings = false)
        )

        assertTrue(AppContextActionId.PAUSE_APP in withUsage)
        assertFalse(AppContextActionId.BUBBLES in withUsage)
        assertFalse(AppContextActionId.PAUSE_APP in withoutUsage)
    }

    @Test
    fun api30_addsBubblesOnlyWhenBubbleSettingsResolvable() {
        val withBubbles = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.R, canResolveBubbleSettings = true)
        )
        val withoutBubbles = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.R, canResolveBubbleSettings = false)
        )

        assertTrue(AppContextActionId.BUBBLES in withBubbles)
        assertTrue(AppContextActionId.PAUSE_APP in withBubbles)
        assertFalse(AppContextActionId.OPEN_BY_DEFAULT in withBubbles)
        assertFalse(AppContextActionId.BUBBLES in withoutBubbles)
    }

    @Test
    fun api31_addsOpenByDefaultOnlyWhenResolvable() {
        val withOpenByDefault = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.S, canResolveOpenByDefault = true)
        )
        val withoutOpenByDefault = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.S, canResolveOpenByDefault = false)
        )

        assertTrue(AppContextActionId.OPEN_BY_DEFAULT in withOpenByDefault)
        assertFalse(AppContextActionId.APP_LANGUAGE in withOpenByDefault)
        assertFalse(AppContextActionId.OPEN_BY_DEFAULT in withoutOpenByDefault)
    }

    @Test
    fun api33_addsAppLanguageOnlyWhenResolvable() {
        val withLocale = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.TIRAMISU, canResolveLocaleSettings = true)
        )
        val withoutLocale = AppContextMenuHelper.resolveActions(
            baseCaps(sdkInt = Build.VERSION_CODES.TIRAMISU, canResolveLocaleSettings = false)
        )

        assertTrue(AppContextActionId.APP_LANGUAGE in withLocale)
        assertFalse(AppContextActionId.APP_LANGUAGE in withoutLocale)
    }

    @Test
    fun api35_standardAppIncludesAllResolvedActionsInDeterministicOrder() {
        val actions = AppContextMenuHelper.resolveActions(
            baseCaps(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                hasAppWidgets = true,
            )
        )

        assertEquals(
            listOf(
                AppContextActionId.HIDE_APP,
                AppContextActionId.APP_INFO,
                AppContextActionId.NOTIFICATIONS,
                AppContextActionId.BUBBLES,
                AppContextActionId.PAUSE_APP,
                AppContextActionId.OPEN_BY_DEFAULT,
                AppContextActionId.APP_LANGUAGE,
                AppContextActionId.WIDGETS,
                AppContextActionId.UNINSTALL,
            ),
            actions,
        )
    }

    @Test
    fun systemApp_omitsUninstallWhileKeepingHideAndSettings() {
        val actions = AppContextMenuHelper.resolveActions(
            baseCaps(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                isSystemApp = true,
            )
        )

        assertTrue(AppContextActionId.HIDE_APP in actions)
        assertTrue(AppContextActionId.APP_INFO in actions)
        assertTrue(AppContextActionId.NOTIFICATIONS in actions)
        assertFalse(AppContextActionId.UNINSTALL in actions)
    }

    @Test
    fun selfPackage_omitsHideAndUninstall() {
        val actions = AppContextMenuHelper.resolveActions(
            baseCaps(
                sdkInt = Build.VERSION_CODES.TIRAMISU,
                isSelfPackage = true,
            )
        )

        assertFalse(AppContextActionId.HIDE_APP in actions)
        assertFalse(AppContextActionId.UNINSTALL in actions)
        assertTrue(AppContextActionId.APP_INFO in actions)
    }

    @Test
    fun privateProfileApp_onlyExposesProfileValidAppInfo() {
        val actions = AppContextMenuHelper.resolveActions(
            baseCaps(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                isPrivateProfile = true,
                hasAppWidgets = true,
            )
        )

        assertEquals(listOf(AppContextActionId.APP_INFO), actions)
    }

    @Test
    fun pinnedShortcut_onlyExposesHideAppInfoAndRemoveShortcut() {
        val actions = AppContextMenuHelper.resolveActions(
            baseCaps(
                sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM,
                isPinnedShortcut = true,
                hasAppWidgets = true,
            )
        )

        assertEquals(
            listOf(
                AppContextActionId.HIDE_APP,
                AppContextActionId.APP_INFO,
                AppContextActionId.REMOVE_SHORTCUT,
            ),
            actions,
        )
    }
}
