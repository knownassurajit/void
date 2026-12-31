package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.util.Log
import com.knownassurajit.app.launcher.voidlauncher.BuildConfig
import com.knownassurajit.app.launcher.voidlauncher.data.db.SyncLogEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SyncLogStatus {
    UPDATED,
    NO_CHANGE,
    SKIPPED,
    ERROR,
}

/**
 * Pure-Kotlin timestamp + content-fingerprint gate ensuring caches, Room tables, and UI
 * StateFlows only update when the underlying dataset actually changed.
 */
class ChangeGate {
    data class Stamp(
        val fingerprint: String,
        val updatedAtMillis: Long,
    )

    private val stamps = HashMap<String, Stamp>()

    @Synchronized
    fun shouldApply(source: String, fingerprint: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val current = stamps[source]
        if (current != null && current.fingerprint == fingerprint) {
            return false
        }
        stamps[source] = Stamp(fingerprint = fingerprint, updatedAtMillis = nowMillis)
        return true
    }

    @Synchronized
    fun lastStamp(source: String): Stamp? = stamps[source]

    @Synchronized
    fun clear(source: String? = null) {
        if (source == null) stamps.clear() else stamps.remove(source)
    }

    companion object {
        fun fingerprintOf(parts: Iterable<String>): String {
            val digest = MessageDigest.getInstance("SHA-256")
            for (part in parts) {
                digest.update(part.toByteArray(Charsets.UTF_8))
                digest.update(0)
            }
            val bytes = digest.digest()
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                val hex = (b.toInt() and 0xFF).toString(16)
                if (hex.length == 1) sb.append('0')
                sb.append(hex)
            }
            return sb.toString()
        }
    }
}

/**
 * Privacy-safe timestamped sync & change-gate logger backed by Room (`sync_logs`).
 *
 * Ring-buffer retention: newest [MAX_LOG_ROWS] entries, max [MAX_LOG_AGE_MS] (7 days).
 * Never log notification text, hidden app labels, PIN hashes, or security-question answers.
 */
object VoidSyncLogger {
    private const val TAG = "VoidSyncLogger"
    const val MAX_LOG_ROWS = 500
    const val MAX_LOG_AGE_MS = 7L * 24L * 60L * 60L * 1000L

    val gate = ChangeGate()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun record(
        source: String,
        status: SyncLogStatus,
        durationMs: Long = 0L,
        itemCount: Int = 0,
        summary: String = "",
        timestampMillis: Long = System.currentTimeMillis(),
    ) {
        val safeSummary = sanitize(summary)
        if (BuildConfig.DEBUG) {
            Log.d(TAG, "[$source] $status count=$itemCount dur=${durationMs}ms $safeSummary".trim())
        }
        val ctx = appContext ?: return
        scope.launch {
            runCatching {
                VoidDatabase.get(ctx).syncLogDao().insert(
                    SyncLogEntity(
                        timestampMillis = timestampMillis,
                        source = source.take(48),
                        status = status.name,
                        durationMs = durationMs.coerceAtLeast(0L),
                        itemCount = itemCount.coerceAtLeast(0),
                        summary = safeSummary,
                    )
                )
            }
        }
    }

    fun observeRecent(context: Context, limit: Int = 200): Flow<List<SyncLogEntity>> =
        runCatching { VoidDatabase.get(context.applicationContext).syncLogDao().observeRecent(limit) }
            .getOrDefault(emptyFlow())

    suspend fun prune(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        runCatching {
            VoidDatabase.get(context.applicationContext).syncLogDao().prune(
                keepCount = MAX_LOG_ROWS,
                minTimestampMillis = nowMillis - MAX_LOG_AGE_MS,
            )
        }
    }

    suspend fun clear(context: Context) {
        runCatching {
            VoidDatabase.get(context.applicationContext).syncLogDao().clearAll()
        }
        gate.clear()
    }

    fun exportSanitizedJson(entries: List<SyncLogEntity>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("timestamp", fmt.format(Date(entry.timestampMillis)))
                    put("source", entry.source)
                    put("status", entry.status)
                    put("durationMs", entry.durationMs)
                    put("itemCount", entry.itemCount)
                    put("summary", sanitize(entry.summary))
                }
            )
        }
        return JSONObject().apply {
            put("app", "VOID Launcher")
            put("version", BuildConfig.VERSION_NAME)
            put("debuggable", BuildConfig.DEBUG)
            put("count", entries.size)
            put("entries", array)
        }.toString(2)
    }

    internal fun sanitize(input: String): String =
        input.replace(Regex("[\\r\\n\\t]+"), " ").trim().take(160)
}
