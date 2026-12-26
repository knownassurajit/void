package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.os.Build
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextActionId
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextMenuCapabilities
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.ui.components.BackSwipeRecognizer
import com.knownassurajit.app.launcher.voidlauncher.ui.components.BackSwipeStep
import com.knownassurajit.app.launcher.voidlauncher.ui.components.dismissDirection
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.PanelEdge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.Collator
import java.util.Locale
import java.util.Random

class AppDrawerMenuTest {

    private data class FakeDrawerApp(
        val label: String,
        val pkg: String,
        val user: String = "UserHandle{0}",
        val isAddEntry: Boolean = false,
    )

    private fun caps(
        sdkInt: Int,
        isPrivateProfile: Boolean = false,
        isPinnedShortcut: Boolean = false,
        isSelfPackage: Boolean = false,
        isSystemApp: Boolean = false,
        isPackageSuspended: Boolean = false,
        canQueryShortcuts: Boolean = true,
        hasAppWidgets: Boolean = true,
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
    fun drawerSections_excludeHiddenAppsAcrossGroupedSearchAndPrivateLists() {
        val hiddenKeys = setOf(HiddenAppsHelper.hideKey("com.example.secret", "UserHandle{0}"))
        val allApps = listOf(
            FakeDrawerApp("Calendar", "com.example.printer"),
            FakeDrawerApp("Proton", "com.example.proton"),
            FakeDrawerApp("Proxy Secret", "com.example.secret"),
            FakeDrawerApp("Zebra", "com.example.zebra"),
        )

        val grouped = groupAppsAlphabetically(
            apps = allApps,
            labelOf = { it.label },
            isHiddenOrAddEntry = {
                it.isAddEntry || HiddenAppsHelper.isHidden(it.pkg, it.user, hiddenKeys)
            },
        )
        assertEquals(listOf("C", "P", "Z"), grouped.keys.toList())
        assertFalse(grouped.values.flatten().any { it.pkg == "com.example.secret" })

        val searchSections = buildRankedDrawerSections(
            apps = allApps,
            query = "pr",
            hasPrivateSpace = true,
            privateSpaceLabel = "Private Space",
            collator = Collator.getInstance(Locale.US),
            labelOf = { it.label },
            packageOf = { it.pkg },
            isHiddenOrAddEntry = {
                it.isAddEntry || HiddenAppsHelper.isHidden(it.pkg, it.user, hiddenKeys)
            },
        )
        assertEquals(listOf("com.example.proton"), searchSections.appsBeforePrivateSpace.map { it.pkg })
        assertTrue(searchSections.showPrivateSpaceRow)
        assertEquals(listOf("com.example.printer"), searchSections.appsAfterPrivateSpace.map { it.pkg })
        assertFalse(
            (searchSections.appsBeforePrivateSpace + searchSections.appsAfterPrivateSpace)
                .any { it.pkg == "com.example.secret" }
        )

        val privateApps = listOf(
            FakeDrawerApp("Private Space Settings", "com.android.settings", user = "UserHandle{10}", isAddEntry = true),
            FakeDrawerApp("Vault", "com.example.vault", user = "UserHandle{10}", isAddEntry = false),
        )
        val visiblePrivate = filterVisiblePrivateApps(
            privateApps = privateApps,
            query = "",
            collator = Collator.getInstance(Locale.US),
            labelOf = { it.label },
            packageOf = { it.pkg },
            isAddEntry = { it.isAddEntry },
        )
        assertEquals(listOf("com.example.vault"), visiblePrivate.map { it.pkg })
    }

    @Test
    fun hideFlow_forgotPinResetsViaSingleRandomQuestionAndTransitionsToCreatePinKeepingHiddenApps() {
        val target = DrawerHideTarget(
            appLabel = "Notes",
            appPackage = "com.example.notes",
            userString = "UserHandle{0}",
        )
        val configuredQuestions = listOf(
            HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION,
            HiddenAppsSecurityQuestion.FIRST_CRUSH,
        )
        val existingHiddenApps = mutableSetOf(
            HiddenAppsHelper.hideKey("com.example.alreadyhidden", "UserHandle{0}")
        )

        val started = DrawerHideFlowState().start(target = target, hasPin = true)
        assertEquals(DrawerHideStep.VERIFY_PIN, started.step)
        assertEquals(target, started.pendingTarget)

        val resetPrompt = started.onForgotPin(configuredQuestions, Random(123L))
        assertEquals(DrawerHideStep.FORGOT_PIN_RESET_QUESTION, resetPrompt.step)
        assertNotNull(resetPrompt.resetQuestion)
        assertTrue(resetPrompt.resetQuestion in configuredQuestions)
        assertEquals(target, resetPrompt.pendingTarget)

        // Resetting credentials leaves already-hidden apps untouched and transitions to CREATE_PIN.
        val afterVerified = resetPrompt.onResetQuestionVerified()
        assertEquals(DrawerHideStep.CREATE_PIN, afterVerified.step)
        assertNull(afterVerified.resetQuestion)
        assertEquals(target, afterVerified.pendingTarget)
        assertTrue(
            HiddenAppsHelper.isHidden(
                "com.example.alreadyhidden",
                "UserHandle{0}",
                existingHiddenApps,
            )
        )

        val afterCreatePin = afterVerified.onCreatePinSuccess("4321")
        assertEquals(DrawerHideStep.SETUP_SECURITY_QUESTIONS, afterCreatePin.step)
        assertEquals("4321", afterCreatePin.pendingNewPin)
        assertEquals(target, afterCreatePin.pendingTarget)
    }

    @Test
    fun hideFlow_cancellationFromAnyDialogAlwaysClearsPendingApp() {
        val target = DrawerHideTarget("Mail", "com.example.mail", "UserHandle{0}")
        val verifyStep = DrawerHideFlowState().start(target, hasPin = true)
        val resetStep = verifyStep.onForgotPin(
            listOf(HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION),
            Random(1L),
        )
        val createStep = DrawerHideFlowState().start(target, hasPin = false)
        val setupQuestionsStep = createStep.onCreatePinSuccess("1234")

        listOf(verifyStep, resetStep, createStep, setupQuestionsStep).forEach { state ->
            val cancelled = state.cancel()
            assertNull(cancelled.pendingTarget)
            assertNull(cancelled.pendingNewPin)
            assertNull(cancelled.resetQuestion)
            assertEquals(DrawerHideStep.NONE, cancelled.step)
        }

        // Legacy PIN-only state without configured security questions fails closed on forgot-PIN.
        val legacyFailClosed = verifyStep.onForgotPin(emptyList())
        assertNull(legacyFailClosed.pendingTarget)
        assertEquals(DrawerHideStep.NONE, legacyFailClosed.step)
    }

    @Test
    fun versionGatedActions_respectSdkLevelsWidgetsCallbackAndProfileTypes() {
        val api26 = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.O),
            hasOnOpenWidgets = true,
        )
        assertEquals(
            listOf(
                AppContextActionId.HIDE_APP,
                AppContextActionId.APP_INFO,
                AppContextActionId.NOTIFICATIONS,
                AppContextActionId.WIDGETS,
                AppContextActionId.UNINSTALL,
            ),
            api26,
        )

        val api29WithoutWidgetsCallback = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.Q),
            hasOnOpenWidgets = false,
        )
        assertTrue(AppContextActionId.PAUSE_APP in api29WithoutWidgetsCallback)
        assertFalse(AppContextActionId.WIDGETS in api29WithoutWidgetsCallback)
        assertFalse(AppContextActionId.BUBBLES in api29WithoutWidgetsCallback)

        val api35Full = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM),
            hasOnOpenWidgets = true,
        )
        assertTrue(AppContextActionId.BUBBLES in api35Full)
        assertTrue(AppContextActionId.PAUSE_APP in api35Full)
        assertTrue(AppContextActionId.OPEN_BY_DEFAULT in api35Full)
        assertTrue(AppContextActionId.APP_LANGUAGE in api35Full)
        assertTrue(AppContextActionId.WIDGETS in api35Full)

        val privateSpaceActions = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM, isPrivateProfile = true),
            hasOnOpenWidgets = true,
        )
        assertEquals(listOf(AppContextActionId.APP_INFO), privateSpaceActions)

        val shortcutActions = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.VANILLA_ICE_CREAM, isPinnedShortcut = true),
            hasOnOpenWidgets = true,
        )
        assertEquals(
            listOf(
                AppContextActionId.HIDE_APP,
                AppContextActionId.APP_INFO,
                AppContextActionId.REMOVE_SHORTCUT,
            ),
            shortcutActions,
        )

        val selfActions = resolveDrawerMenuActions(
            capabilities = caps(sdkInt = Build.VERSION_CODES.TIRAMISU, isSelfPackage = true),
            hasOnOpenWidgets = true,
        )
        assertFalse(AppContextActionId.HIDE_APP in selfActions)
        assertFalse(AppContextActionId.UNINSTALL in selfActions)
    }

    @Test
    fun stationaryLongPress_doesNotTriggerDrawerBackSwipeOrPullClose() {
        val recognizer = BackSwipeRecognizer(
            direction = dismissDirection(PanelEdge.Bottom),
            slopPx = 24f,
            density = 3f,
        )

        val step = recognizer.onMove(movementX = 2f, movementY = 3f, consumed = false)
        assertEquals(BackSwipeStep.Undecided, step)
        assertFalse(recognizer.shouldClose(velocityX = 0f, velocityY = 0f))
        assertFalse(
            DrawerScrollConnection.shouldClose(
                pulledPx = 0f,
                releaseVelocityY = 0f,
                closePullPx = 300f,
                closeVelocityPx = 3000f,
            )
        )
    }
}
