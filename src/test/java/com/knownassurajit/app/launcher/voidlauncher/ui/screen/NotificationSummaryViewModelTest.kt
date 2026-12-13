package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import com.knownassurajit.app.launcher.voidlauncher.data.AppNotificationSummary
import com.knownassurajit.app.launcher.voidlauncher.data.NotificationGroup
import com.knownassurajit.app.launcher.voidlauncher.helper.LocalNotificationSummarizer
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationSummaryViewModelTest {
    private val mainDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun group(
        pkg: String,
        label: String = pkg,
        timestamp: Long = 1_000L,
        childCount: Int = 1,
    ): NotificationGroup =
        NotificationGroup(
            groupKey = pkg,
            packageName = pkg,
            appLabel = label,
            latestTimestamp = timestamp,
            childCount = childCount,
            highestImportance = 3,
            notifications = emptyList(),
        )

    private fun createViewModel(
        flow: MutableStateFlow<List<NotificationGroup>>,
        scope: TestScope,
        dismissed: MutableList<String> = mutableListOf(),
        keysByGroup: (NotificationGroup) -> Set<String> = { setOf("${it.packageName}:${it.latestTimestamp}") },
        textsByGroup: (NotificationGroup) -> List<String> = { listOf("${it.appLabel}: hello") },
    ): NotificationSummaryViewModel =
        NotificationSummaryViewModel(
            application = Application(),
            notificationsFlow = flow,
            summarizer = LocalNotificationSummarizer(),
            dismissPackageAction = { dismissed += it },
            computeDispatcher = StandardTestDispatcher(scope.testScheduler),
            debounceMs = NotificationSummaryViewModel.SUMMARY_DEBOUNCE_MS,
            groupTextExtractor = textsByGroup,
            groupKeyExtractor = keysByGroup,
            summarizeAction = { texts ->
                texts
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString("\n") { "• $it" }
            },
        )

    @Test
    fun rapidEmissions_areDebouncedBy250msAndEmittedAsSingleCompletedBatch() =
        runTest(mainDispatcher) {
            val flow = MutableStateFlow<List<NotificationGroup>>(emptyList())
            val extractionCalls = AtomicInteger(0)
            val vm =
                createViewModel(
                    flow = flow,
                    scope = this,
                    textsByGroup = { group ->
                        extractionCalls.incrementAndGet()
                        listOf("${group.appLabel}: ping")
                    },
                )
            val emissions = mutableListOf<ImmutableList<AppNotificationSummary>>()
            val collectJob = launch { vm.summaries.collect { emissions += it } }
            runCurrent()

            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 100L))
            advanceTimeBy(100L)
            runCurrent()

            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 100L), group("com.pkg.b", "App B", timestamp = 200L))
            advanceTimeBy(100L)
            runCurrent()

            flow.value =
                listOf(
                    group("com.pkg.a", "App A", timestamp = 100L),
                    group("com.pkg.b", "App B", timestamp = 200L),
                    group("com.pkg.c", "App C", timestamp = 300L),
                )
            // Not yet 250ms since the last emission -> extraction has not started.
            advanceTimeBy(200L)
            runCurrent()
            assertEquals(0, extractionCalls.get())

            // Past 250ms debounce -> one loading batch and one completed batch for all 3 packages.
            advanceUntilIdle()
            assertEquals(3, extractionCalls.get())

            val nonEmpty = emissions.filter { it.isNotEmpty() }
            assertEquals(2, nonEmpty.size)
            assertTrue(nonEmpty[0].all { it.isLoading })
            assertEquals(3, nonEmpty[0].size)
            assertTrue(nonEmpty[1].none { it.isLoading })
            assertEquals(listOf("com.pkg.c", "com.pkg.b", "com.pkg.a"), nonEmpty[1].map { it.packageName })

            collectJob.cancel()
        }

    @Test
    fun extractionAndSummarization_runOnComputeDispatcher() =
        runTest(mainDispatcher) {
            val workerExecutor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "summary-worker-thread")
                }
            val workerDispatcher = workerExecutor.asCoroutineDispatcher()
            try {
                val flow = MutableStateFlow(listOf(group("com.pkg.a", "App A", timestamp = 1_000L)))
                var observedThreadName: String? = null
                val vm =
                    NotificationSummaryViewModel(
                        application = Application(),
                        notificationsFlow = flow,
                        summarizer = LocalNotificationSummarizer(),
                        dismissPackageAction = {},
                        computeDispatcher = workerDispatcher,
                        debounceMs = 0L,
                        groupTextExtractor = {
                            observedThreadName = Thread.currentThread().name
                            listOf("Messages: Ready")
                        },
                        groupKeyExtractor = { setOf("k1") },
                    )

                advanceTimeBy(50L)
                runCurrent()
                // Wait briefly for the real worker thread to complete.
                var attempts = 0
                while (vm.summaries.value.isEmpty() || vm.summaries.value.any { it.isLoading }) {
                    Thread.sleep(10L)
                    runCurrent()
                    attempts++
                    if (attempts > 100) break
                }

                assertTrue(
                    "Expected worker thread, got $observedThreadName",
                    observedThreadName?.startsWith("summary-worker-thread") == true,
                )
                val summary = vm.summaries.value.single()
                assertFalse(summary.isLoading)
            } finally {
                workerDispatcher.close()
                workerExecutor.shutdownNow()
            }
        }

    @Test
    fun dismissApp_whileBatchInFlight_neverResurrectsDismissedPackage() =
        runTest(mainDispatcher) {
            val flow =
                MutableStateFlow(
                    listOf(
                        group("com.pkg.a", "App A", timestamp = 1_000L),
                        group("com.pkg.b", "App B", timestamp = 900L),
                    ),
                )
            val dismissed = mutableListOf<String>()
            val gate = CompletableDeferred<Unit>()
            val workerExecutor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "summary-gate-thread")
                }
            val workerDispatcher = workerExecutor.asCoroutineDispatcher()
            try {
                val vm =
                    NotificationSummaryViewModel(
                        application = Application(),
                        notificationsFlow = flow,
                        summarizer = LocalNotificationSummarizer(),
                        dismissPackageAction = { dismissed += it },
                        computeDispatcher = workerDispatcher,
                        debounceMs = 0L,
                        groupTextExtractor = { group ->
                            if (group.packageName == "com.pkg.a") {
                                kotlinx.coroutines.runBlocking { gate.await() }
                            }
                            listOf("${group.appLabel}: message")
                        },
                        groupKeyExtractor = { setOf(it.packageName) },
                    )

                // Let loading batch emit while background extraction blocks on gate.
                advanceTimeBy(10L)
                runCurrent()
                assertEquals(2, vm.summaries.value.size)

                // User dismisses App A while summarization is in flight.
                vm.dismissApp("com.pkg.a")
                runCurrent()
                assertEquals(listOf("com.pkg.a"), dismissed)
                assertEquals(listOf("com.pkg.b"), vm.summaries.value.map { it.packageName })

                // Release in-flight summarization -> App A must NOT come back.
                gate.complete(Unit)
                var attempts = 0
                while (vm.summaries.value.any { it.isLoading }) {
                    Thread.sleep(10L)
                    runCurrent()
                    attempts++
                    if (attempts > 100) break
                }

                assertEquals(listOf("com.pkg.b"), vm.summaries.value.map { it.packageName })
                val remaining = vm.summaries.value.single()
                assertFalse(remaining.isLoading)
            } finally {
                gate.complete(Unit)
                workerDispatcher.close()
                workerExecutor.shutdownNow()
            }
        }

    @Test
    fun dismissApp_whenUpstreamDropsPackageDuringDebounceWhileBatchInFlight_neverResurrectsDismissedPackage() =
        runTest(mainDispatcher) {
            val flow =
                MutableStateFlow(
                    listOf(
                        group("com.pkg.a", "App A", timestamp = 1_000L),
                        group("com.pkg.b", "App B", timestamp = 900L),
                    ),
                )
            val gate = CompletableDeferred<Unit>()
            val workerExecutor =
                Executors.newSingleThreadExecutor { runnable ->
                    Thread(runnable, "summary-debounce-gate-thread")
                }
            val workerDispatcher = workerExecutor.asCoroutineDispatcher()
            try {
                val vm =
                    NotificationSummaryViewModel(
                        application = Application(),
                        notificationsFlow = flow,
                        summarizer = LocalNotificationSummarizer(),
                        dismissPackageAction = { pkg ->
                            // Simulate NotificationService removing the dismissed package immediately.
                            flow.value = flow.value.filterNot { it.packageName == pkg }
                        },
                        computeDispatcher = workerDispatcher,
                        debounceMs = NotificationSummaryViewModel.SUMMARY_DEBOUNCE_MS,
                        groupTextExtractor = { group ->
                            if (group.packageName == "com.pkg.a") {
                                kotlinx.coroutines.runBlocking { gate.await() }
                            }
                            listOf("${group.appLabel}: message")
                        },
                        groupKeyExtractor = { setOf(it.packageName) },
                    )

                // Advance past initial 250ms debounce so loadingBatch emits and worker blocks on gate.
                advanceTimeBy(NotificationSummaryViewModel.SUMMARY_DEBOUNCE_MS + 10L)
                runCurrent()
                assertEquals(2, vm.summaries.value.size)

                // Dismiss App A; flow immediately drops App A, triggering .onEach while debounce is still pending.
                vm.dismissApp("com.pkg.a")
                runCurrent()
                assertEquals(listOf("com.pkg.b"), vm.summaries.value.map { it.packageName })

                // Release in-flight worker BEFORE the 250ms debounce for the updated flow fires.
                gate.complete(Unit)
                var attempts = 0
                while (vm.summaries.value.any { it.isLoading }) {
                    Thread.sleep(10L)
                    runCurrent()
                    attempts++
                    if (attempts > 100) break
                }

                // In-flight batch must not resurrect App A even though .onEach already expired dismissedSnapshots.
                assertEquals(listOf("com.pkg.b"), vm.summaries.value.map { it.packageName })
                val remaining = vm.summaries.value.single()
                assertFalse(remaining.isLoading)

                // Even after the second debounce settles, App A stays dismissed.
                advanceUntilIdle()
                assertEquals(listOf("com.pkg.b"), vm.summaries.value.map { it.packageName })
            } finally {
                gate.complete(Unit)
                workerDispatcher.close()
                workerExecutor.shutdownNow()
            }
        }

    @Test
    fun dismissApp_expiresWhenNotificationsStateDropsPackage_soFutureNotificationsAppear() =
        runTest(mainDispatcher) {
            val flow = MutableStateFlow(listOf(group("com.pkg.a", "App A", timestamp = 1_000L)))
            val vm = createViewModel(flow, this)
            advanceUntilIdle()
            assertEquals(listOf("com.pkg.a"), vm.summaries.value.map { it.packageName })

            vm.dismissApp("com.pkg.a")
            runCurrent()
            assertTrue(vm.summaries.value.isEmpty())

            // NotificationService drops the package once canceled.
            flow.value = emptyList()
            advanceUntilIdle()
            assertTrue(vm.summaries.value.isEmpty())

            // New notification arrives later from the same package -> must NOT be hidden.
            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 1_000L))
            advanceUntilIdle()
            assertEquals(listOf("com.pkg.a"), vm.summaries.value.map { it.packageName })
            val summary = vm.summaries.value.single()
            assertFalse(summary.isLoading)
        }

    @Test
    fun dismissApp_staysSuppressedForStaleSnapshot_andExpiresOnNewerTimestamp() =
        runTest(mainDispatcher) {
            val flow = MutableStateFlow(listOf(group("com.pkg.a", "App A", timestamp = 1_000L)))
            val vm =
                createViewModel(
                    flow = flow,
                    scope = this,
                    keysByGroup = { setOf("stable_key") },
                )
            advanceUntilIdle()
            assertEquals(1, vm.summaries.value.size)

            vm.dismissApp("com.pkg.a")
            runCurrent()
            assertTrue(vm.summaries.value.isEmpty())

            // Stale snapshot with exact same timestamp and key stays suppressed.
            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 1_000L))
            advanceUntilIdle()
            assertTrue(vm.summaries.value.isEmpty())

            // Updated notification on same key with newer timestamp expires suppression.
            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 2_000L))
            advanceUntilIdle()
            assertEquals(listOf("com.pkg.a"), vm.summaries.value.map { it.packageName })
            val updated = vm.summaries.value.single()
            assertEquals(2_000L, updated.latestTimestamp)
        }

    @Test
    fun dismissApp_expiresOnUndismissedKeyAtSameTimestamp() =
        runTest(mainDispatcher) {
            var currentKeys = setOf("key_1")
            val flow = MutableStateFlow(listOf(group("com.pkg.a", "App A", timestamp = 1_000L)))
            val vm =
                createViewModel(
                    flow = flow,
                    scope = this,
                    keysByGroup = { currentKeys },
                )
            advanceUntilIdle()
            assertEquals(1, vm.summaries.value.size)

            vm.dismissApp("com.pkg.a")
            runCurrent()
            assertTrue(vm.summaries.value.isEmpty())

            // A second notification arrives in the same millisecond with an un-dismissed key.
            currentKeys = setOf("key_1", "key_2")
            flow.value = listOf(group("com.pkg.a", "App A", timestamp = 1_000L, childCount = 2))
            advanceUntilIdle()
            assertEquals(listOf("com.pkg.a"), vm.summaries.value.map { it.packageName })
            val summary = vm.summaries.value.single()
            assertFalse(summary.isLoading)
        }
}
