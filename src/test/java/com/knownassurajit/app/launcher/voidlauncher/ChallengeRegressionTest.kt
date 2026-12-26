package com.knownassurajit.app.launcher.voidlauncher

import android.content.SharedPreferences
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigBackupCodec
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigImportError
import com.knownassurajit.app.launcher.voidlauncher.data.ConfigImportResult
import com.knownassurajit.app.launcher.voidlauncher.data.NoteCodec
import com.knownassurajit.app.launcher.voidlauncher.data.NoteRepository
import com.knownassurajit.app.launcher.voidlauncher.data.NoteStore
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextActionId
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextMenuCapabilities
import com.knownassurajit.app.launcher.voidlauncher.helper.AppContextMenuHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsHelper
import com.knownassurajit.app.launcher.voidlauncher.helper.HiddenAppsSecurityQuestion
import com.knownassurajit.app.launcher.voidlauncher.helper.WidgetCacheLogic
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.DrawerHideFlowState
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.DrawerHideStep
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.DrawerHideTarget
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.NotificationSummaryCache
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.PrivacySettingsStage
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.SettingsGroupKey
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.WidgetsCacheIntegrationLogic
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.filterPrivacySearchTerms
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.rankSettingsSearch
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.resolvePrivacySettingsStage
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.shouldAutoLockPrivacy
import com.knownassurajit.app.launcher.voidlauncher.ui.screen.shouldShowForgotPinOnPrivacyGate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.security.SecureRandom
import java.util.Random

class ChallengeRegressionTest {

    private class FakeSharedPreferences(initial: Map<String, Any?> = emptyMap()) : SharedPreferences {
        private val data = LinkedHashMap<String, Any?>(initial)

        @Synchronized
        override fun getAll(): MutableMap<String, *> = LinkedHashMap(data)

        @Synchronized
        override fun getString(key: String?, defValue: String?): String? =
            (data[key] as? String) ?: defValue

        @Suppress("UNCHECKED_CAST")
        @Synchronized
        override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
            (data[key] as? Set<String>)?.toMutableSet() ?: defValues

        @Synchronized
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Int) ?: defValue

        @Synchronized
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Long) ?: defValue

        @Synchronized
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Float) ?: defValue

        @Synchronized
        override fun getBoolean(key: String?, defValue: Boolean): Boolean =
            (data[key] as? Boolean) ?: defValue

        @Synchronized
        override fun contains(key: String?): Boolean = data.containsKey(key)

        override fun edit(): SharedPreferences.Editor = EditorImpl()

        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        private inner class EditorImpl : SharedPreferences.Editor {
            private val pending = LinkedHashMap<String, Any?>()
            private val removals = LinkedHashSet<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?) = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putStringSet(key: String?, values: MutableSet<String>?) = apply {
                if (key != null) { removals.remove(key); pending[key] = values?.toSet() }
            }
            override fun putInt(key: String?, value: Int) = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putLong(key: String?, value: Long) = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putFloat(key: String?, value: Float) = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun putBoolean(key: String?, value: Boolean) = apply {
                if (key != null) { removals.remove(key); pending[key] = value }
            }
            override fun remove(key: String?) = apply {
                if (key != null) { pending.remove(key); removals.add(key) }
            }
            override fun clear() = apply { clearAll = true; pending.clear(); removals.clear() }
            override fun commit(): Boolean { applyChanges(); return true }
            override fun apply() { applyChanges() }

            private fun applyChanges() {
                synchronized(this@FakeSharedPreferences) {
                    if (clearAll) data.clear()
                    removals.forEach { data.remove(it) }
                    pending.forEach { (k, v) -> data[k] = v }
                }
            }
        }
    }

    @Before
    fun setUp() {
        NotificationSummaryCache.clear()
    }

    @After
    fun tearDown() {
        NotificationSummaryCache.clear()
    }

    // ── 1. Passcode-bypass & persistence boundary probes ──

    @Test
    fun configBackup_blocksAllInjectedPrivacyKeysAcrossTypesAndAppRenames() {
        val craftedOnlyPrivacy = """
            {
              "format": "void-launcher-config",
              "schemaVersion": 1,
              "preferences": {
                "HIDDEN_APPS": { "type": "string_set", "stringSet": [] },
                "HIDDEN_APPS_PIN_HASH": { "type": "string", "string": "deadbeef" },
                "HIDDEN_APPS_PIN_SALT": { "type": "string", "string": "salt" },
                "HIDDEN_APPS_SQ_HASH_1": { "type": "string", "string": "sq1" },
                "HIDDEN_APPS_SQ_SALT_1": { "type": "string", "string": "sqs1" },
                "HIDDEN_APPS_SQ_HASH_2": { "type": "string", "string": "sq2" },
                "HIDDEN_APPS_SQ_HASH_3": { "type": "string", "string": "sq3" }
              },
              "appRenames": {
                "HIDDEN_APPS": "[]",
                "HIDDEN_APPS_PIN_HASH": "injected",
                "HIDDEN_APPS_SQ_HASH_1": "injected"
              }
            }
        """.trimIndent()
        assertEquals(
            ConfigImportResult.Failure(ConfigImportError.NO_VALID_SETTINGS),
            ConfigBackupCodec.decode(craftedOnlyPrivacy),
        )

        val craftedWrongTypedWithValidSetting = """
            {
              "format": "void-launcher-config",
              "schemaVersion": 1,
              "preferences": {
                "APP_FONT": { "type": "string", "string": "inter" },
                "HIDDEN_APPS": { "type": "string", "string": "wrong-type" },
                "HIDDEN_APPS_PIN_HASH": { "type": "int", "int": 1234 },
                "HIDDEN_APPS_SQ_HASH_1": { "type": "boolean", "bool": true }
              },
              "appRenames": {
                "HIDDEN_APPS": "bypass",
                "": "blank-key"
              }
            }
        """.trimIndent()
        val decoded = ConfigBackupCodec.decode(craftedWrongTypedWithValidSetting) as ConfigImportResult.Success
        assertEquals(mapOf("APP_FONT" to "inter"), decoded.preferences)
        assertTrue(decoded.appRenames.isEmpty())
        assertEquals(5, decoded.skippedCount)
    }

    @Test
    fun securityQuestions_normalizationEmptyAndCrossQuestionRejection() {
        val saltA = HiddenAppsHelper.generateSalt(SecureRandom(byteArrayOf(11, 22, 33)))
        val hashA = HiddenAppsHelper.hashAnswer("  Kyoto   Japan\t\n ", saltA)
        assertEquals("kyoto japan", HiddenAppsHelper.normalizeAnswer("  KYOTO\t\tJapan "))
        assertTrue(HiddenAppsHelper.verifyAnswer("kyoto japan", saltA, hashA))
        assertTrue(HiddenAppsHelper.verifyAnswer("  KYOTO   JAPAN ", saltA, hashA))
        assertFalse(HiddenAppsHelper.verifyAnswer("", saltA, hashA))
        assertFalse(HiddenAppsHelper.verifyAnswer("   \t\n ", saltA, hashA))
        assertFalse(HiddenAppsHelper.hasAtLeastOneAnswer(mapOf(
            HiddenAppsSecurityQuestion.FAVOURITE_DESTINATION to "   ",
            HiddenAppsSecurityQuestion.FIRST_CRUSH to "\n\t",
        )))
    }

    @Test
    fun settingsPrivacySearch_and_hideFlowTransitions() {
        val entries = listOf(
            com.knownassurajit.app.launcher.voidlauncher.ui.screen.SettingsSearchEntry(
                group = SettingsGroupKey.PRIVACY,
                primaries = listOf("Privacy & hidden apps"),
                related = filterPrivacySearchTerms(
                    privacyUnlocked = false,
                    baseTerms = listOf(
                        "Hidden apps",
                        "Manage apps hidden from App Library and Home with your 4-digit PIN",
                    ),
                    unlockedOnlyTerms = listOf(
                        "Change PIN",
                        "Reset PIN & security questions",
                    ),
                ),
            )
        )
        assertFalse(SettingsGroupKey.PRIVACY in rankSettingsSearch("security", entries).orderedGroups)
        assertFalse(SettingsGroupKey.PRIVACY in rankSettingsSearch("update", entries).orderedGroups)
        assertEquals(listOf(SettingsGroupKey.PRIVACY), rankSettingsSearch("hidden", entries).orderedGroups)
        assertEquals(PrivacySettingsStage.LOCKED, resolvePrivacySettingsStage(hasHiddenAppsPin = true, privacyUnlocked = false))
        assertFalse(shouldShowForgotPinOnPrivacyGate(hasSecurityQuestions = false))
        assertTrue(shouldAutoLockPrivacy(privacyUnlocked = true, selectedGroup = null, searchQuery = ""))
        assertTrue(shouldAutoLockPrivacy(privacyUnlocked = true, selectedGroup = SettingsGroupKey.PRIVACY, searchQuery = "security"))

        val target = DrawerHideTarget("Vault", "com.example.vault", "UserHandle{0}")
        val verify = DrawerHideFlowState().start(target, hasPin = true)
        assertEquals(DrawerHideStep.VERIFY_PIN, verify.step)
        assertEquals(DrawerHideStep.NONE, verify.onForgotPin(emptyList(), Random(1L)).step)
    }

    // ── 2. Cache concurrency & boundary probes ──

    @Test
    fun widgetCache_boundariesAndColdStartFastPath() {
        assertEquals(emptyList<String>(), WidgetCacheLogic.orderPinned<String>(emptyList(), listOf("a")) { it })
        val pinned = setOf("a/.W", "orphan/.Missing")
        val ids = WidgetCacheLogic.parseWidgetIdMap(setOf("a/.W|5", "bad|", "|9", "x|nan"))
        assertEquals(mapOf("a/.W" to 5), ids)
        val valid = WidgetCacheLogic.pruneOrphanPinned(pinned, ids)
        assertEquals(setOf("a/.W"), valid)

        // Probe: cold start with only orphan pinned widgets resolves immediately (isLoading = false)
        val orphanSeed = WidgetsCacheIntegrationLogic.computeInitialSeed<String>(
            cachedAll = emptyList(),
            hasLoaded = false,
            pinnedKeys = setOf("orphan/.Missing"),
            allocatedIdEntries = emptySet(),
            widgetOrder = emptyList(),
            keySelector = { it },
            resolveFastPinned = { emptyList() },
        )
        assertTrue(orphanSeed.validPinnedKeys.isEmpty())
        assertTrue(orphanSeed.pinnedWidgets.isEmpty())
        assertFalse(orphanSeed.isLoading)
        assertTrue(orphanSeed.isAllWidgetsLoading)
    }

    @Test
    fun noteRepository_concurrentAddEditDeletePreservesUniqueIdsAndConsistentFlow() = runBlocking {
        val prefs = FakeSharedPreferences()
        val store = NoteStore(prefs, Dispatchers.IO)
        val repo = NoteRepository(store)
        repo.warmUp()

        val added = (1..25).map { idx ->
            async(Dispatchers.Default) {
                repo.addNote("Note $idx")
            }
        }.awaitAll()
        assertEquals(25, added.map { it.id }.toSet().size)

        val edits = (0 until 10).map { i ->
            async(Dispatchers.Default) {
                repo.updateNoteText(added[i].id, "Edited ${i + 1}")
                repo.toggleStarred(added[i].id)
            }
        }
        val deletes = (10 until 15).map { i ->
            async(Dispatchers.Default) {
                repo.deleteNote(added[i].id)
            }
        }
        (edits + deletes).awaitAll()
        repo.awaitPendingWrites()

        val inMemory = repo.notesFlow.value
        val persisted = NoteCodec.parseNotes(prefs.getString(NoteStore.KEY_NOTES, "[]")!!)
        assertEquals(20, inMemory.size)
        assertEquals(inMemory.map { it.id }.toSet(), persisted.map { it.id }.toSet())
        assertTrue((0 until 10).all { i ->
            val n = inMemory.first { it.id == added[i].id }
            n.text == "Edited ${i + 1}" && n.isStarred
        })
    }

    @Test
    fun noteCodec_skipsCorruptedNonPrimitiveAndNullFieldsSafely() {
        val corruptedJson = """
            [
              {"id": 1, "text": "Valid note"},
              {"id": [1, 2], "text": "Corrupted id array"},
              {"id": 2, "text": {"nested": true}},
              {"id": 3, "text": null},
              {"id": 4, "text": "Valid with corrupted optionals", "isCompleted": [], "reminderTime": {}}
            ]
        """.trimIndent()
        val parsed = NoteCodec.parseNotes(corruptedJson)
        assertEquals(listOf(1L, 4L), parsed.map { it.id })
        assertEquals("Valid note", parsed[0].text)
        assertEquals("Valid with corrupted optionals", parsed[1].text)
        assertFalse(parsed[1].isCompleted)
        assertNull(parsed[1].reminderTime)
    }

    @Test
    fun notificationSummaryCache_tracksMultiplePackagesEvictsAndPreventsDelimiterCollision() {
        val fpA = NotificationSummaryCache.fingerprintFromEntries(listOf("0|pkg.a|1|null|0" to 100L))
        val fpB = NotificationSummaryCache.fingerprintFromEntries(listOf("0|pkg.b|2|null|0" to 200L))
        NotificationSummaryCache.put("pkg.a", fpA, "Summary A")
        NotificationSummaryCache.put("pkg.b", fpB, "Summary B")

        assertEquals("Summary A", NotificationSummaryCache.get("pkg.a", fpA))
        assertEquals("Summary B", NotificationSummaryCache.get("pkg.b", fpB))

        val fpAChanged = NotificationSummaryCache.fingerprintFromEntries(listOf("0|pkg.a|1|null|0" to 101L))
        assertNull(NotificationSummaryCache.get("pkg.a", fpAChanged))

        NotificationSummaryCache.evictMissing(setOf("pkg.b"))
        assertFalse(NotificationSummaryCache.containsPackage("pkg.a"))
        assertEquals("Summary B", NotificationSummaryCache.get("pkg.b", fpB))

        val fpSplit = NotificationSummaryCache.fingerprintFromEntries(listOf("a" to 1L, "b" to 2L))
        val fpCombined = NotificationSummaryCache.fingerprintFromEntries(listOf("a@1|b" to 2L))
        val fpNested = NotificationSummaryCache.fingerprintFromEntries(listOf("a@1|1:b" to 2L))
        assertNotEquals(fpSplit, fpCombined)
        assertNotEquals(fpSplit, fpNested)
    }

    @Test
    fun appContextMenuHelper_exhaustiveBoundaryApiAndFlagCombinations() {
        val sdks = listOf(25, 26, 28, 29, 30, 31, 32, 33, 35, 37)
        sdks.forEach { sdk ->
            assertEquals(sdk >= 26, FeatureAvailability.isAppNotificationSettingsAvailable(sdk))
            assertEquals(sdk >= 29, FeatureAvailability.isAppPauseSupported(sdk))
            assertEquals(sdk >= 30, FeatureAvailability.isAppBubbleSettingsSupported(sdk))
            assertEquals(sdk >= 31, FeatureAvailability.isOpenByDefaultSupported(sdk))
            assertEquals(sdk >= 33, FeatureAvailability.isAppLanguageSupported(sdk))
        }

        for (sdk in sdks) {
            for (isPrivate in listOf(false, true)) {
                for (isShortcut in listOf(false, true)) {
                    for (isSelf in listOf(false, true)) {
                        for (isSystem in listOf(false, true)) {
                            for (hasWidgets in listOf(false, true)) {
                                for (resolvable in listOf(false, true)) {
                                    val actions = AppContextMenuHelper.resolveActions(
                                        AppContextMenuCapabilities(
                                            sdkInt = sdk,
                                            isPrivateProfile = isPrivate,
                                            isPinnedShortcut = isShortcut,
                                            isSelfPackage = isSelf,
                                            isSystemApp = isSystem,
                                            isPackageSuspended = false,
                                            canQueryShortcuts = true,
                                            hasAppWidgets = hasWidgets,
                                            canResolveBubbleSettings = resolvable,
                                            canResolveUsageSettings = resolvable,
                                            canResolveOpenByDefault = resolvable,
                                            canResolveLocaleSettings = resolvable,
                                        )
                                    )
                                    assertTrue(AppContextActionId.APP_INFO in actions)
                                    assertEquals(!isPrivate && !isSelf, AppContextActionId.HIDE_APP in actions)
                                    assertEquals(isShortcut, AppContextActionId.REMOVE_SHORTCUT in actions)
                                    assertEquals(
                                        sdk >= 26 && !isPrivate && !isShortcut,
                                        AppContextActionId.NOTIFICATIONS in actions,
                                    )
                                    assertEquals(
                                        sdk >= 29 && !isPrivate && !isShortcut && resolvable,
                                        AppContextActionId.PAUSE_APP in actions,
                                    )
                                    assertEquals(
                                        sdk >= 30 && !isPrivate && !isShortcut && resolvable,
                                        AppContextActionId.BUBBLES in actions,
                                    )
                                    assertEquals(
                                        sdk >= 31 && !isPrivate && !isShortcut && resolvable,
                                        AppContextActionId.OPEN_BY_DEFAULT in actions,
                                    )
                                    assertEquals(
                                        sdk >= 33 && !isPrivate && !isShortcut && resolvable,
                                        AppContextActionId.APP_LANGUAGE in actions,
                                    )
                                    assertEquals(
                                        !isPrivate && !isShortcut && hasWidgets,
                                        AppContextActionId.WIDGETS in actions,
                                    )
                                    assertEquals(
                                        !isPrivate && !isShortcut && !isSystem && !isSelf,
                                        AppContextActionId.UNINSTALL in actions,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
