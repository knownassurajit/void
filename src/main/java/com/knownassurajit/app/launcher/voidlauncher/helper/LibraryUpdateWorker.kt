package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCatalog
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontCoverage
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontLoadState
import com.knownassurajit.app.launcher.voidlauncher.data.font.FontSpec
import kotlinx.coroutines.CancellationException

/**
 * Weekly background worker that keeps the app library cache and any active downloadable font
 * up to date when the device has an active network connection.
 *
 * VOID never declares `android.permission.INTERNET`: WorkManager's `NetworkType.CONNECTED` constraint
 * relies on `ACCESS_NETWORK_STATE`, and downloadable fonts are fetched by the Google Play services
 * font provider when available.
 */
class LibraryUpdateWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = executeUpdate(
        syncApps = { AppCacheManager.syncCache(applicationContext) },
        activeFontId = { Prefs.get(applicationContext).appFont },
        isGmsAvailable = { FeatureAvailability.isGoogleFontsProviderAvailable(applicationContext) },
        loadFont = { spec ->
            FontRepository.get(applicationContext).ensureLoaded(spec, FontCoverage.Full).await()
        }
    )

    internal companion object {
        private const val TAG = "LibraryUpdateWorker"

        suspend fun executeUpdate(
            syncApps: suspend () -> Unit,
            activeFontId: () -> String?,
            isGmsAvailable: () -> Boolean,
            loadFont: suspend (FontSpec) -> FontLoadState,
            logInfo: (String) -> Unit = { Log.i(TAG, it) },
            logWarn: (String) -> Unit = { Log.w(TAG, it) }
        ): Result {
            return try {
                syncApps()
                val spec = FontCatalog.find(activeFontId())
                if (spec != null && spec.needsDownload && isGmsAvailable()) {
                    when (val state = loadFont(spec)) {
                        FontLoadState.Ready -> {
                            logInfo("weekly_library_update_ok font=${spec.id}")
                        }
                        is FontLoadState.Failed -> {
                            logWarn("weekly_library_update_retry font=${spec.id} reason=${state.reason}")
                            return Result.retry()
                        }
                        FontLoadState.Idle,
                        FontLoadState.Loading -> {
                            logWarn("weekly_library_update_retry font=${spec.id} reason=incomplete")
                            return Result.retry()
                        }
                    }
                } else {
                    logInfo("weekly_library_update_ok font=local")
                }
                Result.success()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logWarn("weekly_library_update_failed reason=${e.javaClass.simpleName}")
                Result.retry()
            }
        }
    }
}
