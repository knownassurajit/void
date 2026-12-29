package com.knownassurajit.app.launcher.voidlauncher.helper.usageStats

import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

data class ScreenTimeSnapshot(
    val permissionGranted: Boolean = false,
    val totalMillis: Long = 0L,
    val perPackageMillis: Map<String, Long> = emptyMap(),
    val unlockCount: Int = 0,
    val label: String = "",
    val lastUpdatedMillis: Long = 0L,
    val error: Boolean = false,
) {
    fun usageMillisFor(packageName: String): Long = perPackageMillis[packageName] ?: 0L
}

/**
 * Single cached source of truth for today's screen time across Home and the App Library.
 *
 * Uses raw `UsageEvents` via [ScreenTimeEngine] (with a 24h pre-midnight lookback) instead of
 * `INTERVAL_DAILY` buckets, and excludes the launcher + SystemUI to align with Digital Wellbeing.
 *
 * Private Space profile usage is isolated by Android 15+ and cannot be queried by third-party
 * launchers via public APIs.
 */
object ScreenTimeRepository {
    private const val LOOKBACK_MILLIS = 24L * 60L * 60L * 1000L
    private const val MIN_REFRESH_INTERVAL_MS = 10_000L
    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

    private val _snapshot = MutableStateFlow(ScreenTimeSnapshot())
    val snapshot: StateFlow<ScreenTimeSnapshot> = _snapshot.asStateFlow()

    private val mutex = Mutex()

    suspend fun refresh(context: Context, force: Boolean = false): ScreenTimeSnapshot =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val appContext = context.applicationContext
                val now = System.currentTimeMillis()
                val current = _snapshot.value
                if (!force && current.lastUpdatedMillis > 0L && now - current.lastUpdatedMillis < MIN_REFRESH_INTERVAL_MS) {
                    return@withLock current
                }

                if (!FeatureAvailability.isUsageAccessGranted(appContext)) {
                    val denied = ScreenTimeSnapshot(
                        permissionGranted = false,
                        label = "Screen time: Permission required",
                        lastUpdatedMillis = now,
                    )
                    _snapshot.value = denied
                    return@withLock denied
                }

                val updated = try {
                    val manager = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                    val startOfDay = startOfLocalDay(now)
                    val queryStart = startOfDay - LOOKBACK_MILLIS
                    val usageEvents = manager.queryEvents(queryStart, now)
                    val rawEvents = ArrayList<ScreenTimeEngine.RawUsageEvent>(256)
                    val event = UsageEvents.Event()
                    while (usageEvents.hasNextEvent()) {
                        usageEvents.getNextEvent(event)
                        val mapped = ScreenTimeEngine.mapAndroidEventType(event.eventType) ?: continue
                        rawEvents.add(
                            ScreenTimeEngine.RawUsageEvent(
                                type = mapped,
                                packageName = event.packageName.orEmpty(),
                                className = event.className,
                                timestamp = event.timeStamp,
                            )
                        )
                    }

                    val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val keyguardManager = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                    val activeNow = (powerManager?.isInteractive ?: true) &&
                        !(keyguardManager?.isKeyguardLocked ?: false)

                    val excluded = setOf(appContext.packageName, SYSTEM_UI_PACKAGE)
                    val result = ScreenTimeEngine.compute(
                        events = rawEvents,
                        startOfDay = startOfDay,
                        endTime = now,
                        excludedPackages = excluded,
                        isCurrentlyInteractiveAndUnlocked = activeNow,
                    )
                    val formatted = if (result.totalMillis > 0L) {
                        "Screen time: ${ScreenTimeEngine.formatDuration(result.totalMillis)}"
                    } else {
                        "Screen time: 0m"
                    }
                    ScreenTimeSnapshot(
                        permissionGranted = true,
                        totalMillis = result.totalMillis,
                        perPackageMillis = result.perPackageMillis,
                        unlockCount = result.unlockCount,
                        label = formatted,
                        lastUpdatedMillis = now,
                    )
                } catch (_: Exception) {
                    ScreenTimeSnapshot(
                        permissionGranted = true,
                        label = "Screen time: Data unavailable",
                        lastUpdatedMillis = now,
                        error = true,
                    )
                }

                _snapshot.value = updated
                updated
            }
        }

    internal fun startOfLocalDay(nowMillis: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = nowMillis
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
