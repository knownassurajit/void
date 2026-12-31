package com.knownassurajit.app.launcher.voidlauncher.helper.usageStats

import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import com.knownassurajit.app.launcher.voidlauncher.data.VoidDataStore
import com.knownassurajit.app.launcher.voidlauncher.data.db.ScreenTimeDailyEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import com.knownassurajit.app.launcher.voidlauncher.helper.ChangeGate
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.SyncLogStatus
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidSyncLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Calendar

@Immutable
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
 * Single offline-first cached source of truth for today's screen time across Home and the App Library.
 *
 * Uses stale-while-revalidate:
 * 1. Seeds instantly from Room (`screen_time_daily`) on warmUp so Home shows data on frame 0.
 * 2. Recomputes via raw `UsageEvents` + [ScreenTimeEngine] (24h pre-midnight lookback).
 * 3. Writes to Room and emits to [snapshot] ONLY when the content fingerprint changes.
 */
object ScreenTimeRepository {
    private const val LOG_SOURCE = "screen_time"
    private const val LOOKBACK_MILLIS = 24L * 60L * 60L * 1000L
    private const val MIN_REFRESH_INTERVAL_MS = 10_000L
    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
    private const val TOTAL_SENTINEL_PKG = "__total__"
    private const val KEEP_DAYS = 14L

    private val _snapshot = MutableStateFlow(ScreenTimeSnapshot())
    val snapshot: StateFlow<ScreenTimeSnapshot> = _snapshot.asStateFlow()

    private val mutex = Mutex()

    suspend fun warmUpFromRoom(context: Context) {
        val appContext = context.applicationContext
        if (!FeatureAvailability.isUsageAccessGranted(appContext)) return
        withContext(Dispatchers.IO) {
            runCatching {
                val epochDay = LocalDate.now().toEpochDay()
                val rows = VoidDatabase.get(appContext).screenTimeDao().getDay(epochDay)
                if (rows.isEmpty()) return@withContext
                val totalRow = rows.firstOrNull { it.isTotalRow } ?: return@withContext
                val perPkg = rows
                    .filterNot { it.isTotalRow }
                    .associate { it.packageName to it.foregroundMillis }
                val label = formatLabel(totalRow.foregroundMillis)
                if (_snapshot.value.lastUpdatedMillis == 0L) {
                    _snapshot.value = ScreenTimeSnapshot(
                        permissionGranted = true,
                        totalMillis = totalRow.foregroundMillis,
                        perPackageMillis = perPkg,
                        unlockCount = totalRow.unlockCount,
                        label = label,
                        lastUpdatedMillis = totalRow.updatedAtMillis,
                    )
                }
            }
        }
    }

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
                    if (current.permissionGranted || current.label != denied.label) {
                        _snapshot.value = denied
                    }
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.SKIPPED,
                        summary = "permission_missing",
                    )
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
                    val epochDay = LocalDate.now().toEpochDay()
                    val fp = ChangeGate.fingerprintOf(
                        buildList {
                            add("d=$epochDay")
                            add("t=${result.totalMillis / 60_000L}")
                            add("u=${result.unlockCount}")
                            result.perPackageMillis.entries
                                .sortedBy { it.key }
                                .forEach { (pkg, ms) -> add("$pkg=${ms / 60_000L}") }
                        }
                    )
                    val changed = VoidSyncLogger.gate.shouldApply(LOG_SOURCE, fp, now)
                    val durationMs = System.currentTimeMillis() - now
                    val snap = ScreenTimeSnapshot(
                        permissionGranted = true,
                        totalMillis = result.totalMillis,
                        perPackageMillis = result.perPackageMillis,
                        unlockCount = result.unlockCount,
                        label = formatLabel(result.totalMillis),
                        lastUpdatedMillis = now,
                    )

                    if (!changed && current.permissionGranted && current.lastUpdatedMillis > 0L) {
                        VoidSyncLogger.record(
                            source = LOG_SOURCE,
                            status = SyncLogStatus.NO_CHANGE,
                            durationMs = durationMs,
                            itemCount = result.perPackageMillis.size,
                        )
                        return@withLock current
                    }

                    val dao = VoidDatabase.get(appContext).screenTimeDao()
                    val rows = buildList(result.perPackageMillis.size + 1) {
                        add(
                            ScreenTimeDailyEntity(
                                epochDay = epochDay,
                                packageName = TOTAL_SENTINEL_PKG,
                                foregroundMillis = result.totalMillis,
                                isTotalRow = true,
                                unlockCount = result.unlockCount,
                                updatedAtMillis = now,
                            )
                        )
                        result.perPackageMillis.forEach { (pkg, ms) ->
                            add(
                                ScreenTimeDailyEntity(
                                    epochDay = epochDay,
                                    packageName = pkg,
                                    foregroundMillis = ms,
                                    isTotalRow = false,
                                    unlockCount = 0,
                                    updatedAtMillis = now,
                                )
                            )
                        }
                    }
                    runCatching {
                        dao.replaceDay(epochDay, rows)
                        dao.pruneOlderThan(epochDay - KEEP_DAYS)
                    }
                    VoidDataStore.setLongAsync(appContext, VoidDataStore.KEY_LAST_SCREEN_TIME_SYNC_MS, now)
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.UPDATED,
                        durationMs = durationMs,
                        itemCount = result.perPackageMillis.size,
                        summary = "total=${ScreenTimeEngine.formatDuration(result.totalMillis)}",
                    )
                    snap
                } catch (e: Exception) {
                    VoidSyncLogger.record(
                        source = LOG_SOURCE,
                        status = SyncLogStatus.ERROR,
                        durationMs = System.currentTimeMillis() - now,
                        summary = e.javaClass.simpleName,
                    )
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

    private fun formatLabel(totalMillis: Long): String =
        if (totalMillis > 0L) "Screen time: ${ScreenTimeEngine.formatDuration(totalMillis)}" else "Screen time: 0m"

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
