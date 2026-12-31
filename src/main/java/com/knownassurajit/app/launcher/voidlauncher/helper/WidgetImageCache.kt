package com.knownassurajit.app.launcher.voidlauncher.helper

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Log
import androidx.core.graphics.drawable.toBitmap
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.memory.MemoryCache
import coil3.request.Options
import com.knownassurajit.app.launcher.voidlauncher.data.WidgetInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.Path.Companion.toOkioPath
import java.io.File
import java.io.FileOutputStream

/**
 * Stable cache key for widget picker preview images across provider updates and density changes.
 */
data class WidgetPreviewKey(
    val providerKey: String,
    val densityDpi: Int,
    val versionCode: Long = 0L,
) {
    fun asCacheString(): String = "wp|$providerKey|$densityDpi|$versionCode"
}

internal class WidgetPreviewRequest(
    val key: WidgetPreviewKey,
    val provider: AppWidgetProviderInfo,
)

/**
 * Offline-only Coil 3 RAM + disk cache for widget picker previews AND frame-0 WebP snapshots
 * of settled live widgets.
 *
 * Uses NO network engine (`coil-network-*` is intentionally omitted), preserving zero `INTERNET`
 * permission across the entire launcher.
 */
object WidgetImageCache {
    private const val TAG = "WidgetImageCache"
    private const val DISK_CACHE_DIR = "void_image_cache"
    private const val SNAPSHOT_DIR = "widget_snapshots"
    private const val DISK_CACHE_MAX_BYTES = 32L * 1024L * 1024L // 32 MB
    private const val SNAPSHOT_MAX_AGE_MS = 14L * 24L * 60L * 60L * 1000L

    @Volatile
    private var imageLoader: ImageLoader? = null

    fun loader(context: Context): ImageLoader {
        return imageLoader ?: synchronized(this) {
            imageLoader ?: buildImageLoader(context.applicationContext).also {
                imageLoader = it
            }
        }
    }

    private fun buildImageLoader(appContext: Context): ImageLoader {
        val diskDir = File(appContext.cacheDir, DISK_CACHE_DIR)
        return ImageLoader.Builder(appContext)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(appContext, 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(diskDir.toOkioPath())
                    .maxSizeBytes(DISK_CACHE_MAX_BYTES)
                    .build()
            }
            .components {
                add(WidgetPreviewKeyer())
                add(WidgetPreviewFetcherFactory(appContext))
            }
            .build()
    }

    fun previewRequest(context: Context, widget: WidgetInfo): Any {
        val densityDpi = context.resources.displayMetrics.densityDpi
        val versionCode = resolveVersionCode(context, widget.provider.provider.packageName)
        return WidgetPreviewRequest(
            key = WidgetPreviewKey(
                providerKey = widget.key,
                densityDpi = densityDpi,
                versionCode = versionCode,
            ),
            provider = widget.provider,
        )
    }

    fun snapshotFile(context: Context, appWidgetId: Int): File {
        val dir = File(context.applicationContext.cacheDir, SNAPSHOT_DIR)
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "w_$appWidgetId.webp")
    }

    suspend fun saveWidgetSnapshot(context: Context, appWidgetId: Int, bitmap: Bitmap) {
        if (appWidgetId <= 0 || bitmap.isRecycled) return
        withContext(Dispatchers.IO) {
            runCatching {
                val target = snapshotFile(context, appWidgetId)
                val tmp = File(target.parentFile, "${target.name}.tmp")
                val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                FileOutputStream(tmp).use { out ->
                    bitmap.compress(format, 80, out)
                    out.flush()
                }
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            }.onFailure {
                Log.w(TAG, "widget_snapshot_save_failed reason=${it.javaClass.simpleName}")
            }
        }
    }

    suspend fun loadWidgetSnapshot(context: Context, appWidgetId: Int): Bitmap? {
        if (appWidgetId <= 0) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val file = snapshotFile(context, appWidgetId)
                if (!file.exists() || file.length() == 0L) return@withContext null
                BitmapFactory.decodeFile(file.absolutePath)
            }.getOrNull()
        }
    }

    fun deleteWidgetSnapshot(context: Context, appWidgetId: Int) {
        runCatching { snapshotFile(context, appWidgetId).delete() }
    }

    suspend fun pruneExpiredSnapshots(
        context: Context,
        activeWidgetIds: Set<Int>,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.applicationContext.cacheDir, SNAPSHOT_DIR)
                if (!dir.exists()) return@withContext
                dir.listFiles()?.forEach { file ->
                    val id = file.name.removePrefix("w_").removeSuffix(".webp").toIntOrNull()
                    val expired = nowMillis - file.lastModified() > SNAPSHOT_MAX_AGE_MS
                    if (id == null || id !in activeWidgetIds || expired) {
                        file.delete()
                    }
                }
            }
        }
    }

    private fun resolveVersionCode(context: Context, pkg: String): Long = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
    }.getOrDefault(0L)

    private class WidgetPreviewKeyer : Keyer<WidgetPreviewRequest> {
        override fun key(data: WidgetPreviewRequest, options: Options): String =
            data.key.asCacheString()
    }

    private class WidgetPreviewFetcherFactory(
        private val appContext: Context,
    ) : Fetcher.Factory<WidgetPreviewRequest> {
        override fun create(
            data: WidgetPreviewRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = WidgetPreviewFetcher(appContext, data)
    }

    private class WidgetPreviewFetcher(
        private val appContext: Context,
        private val data: WidgetPreviewRequest,
    ) : Fetcher {
        override suspend fun fetch(): FetchResult? {
            val drawable: Drawable = runCatching {
                data.provider.loadPreviewImage(appContext, data.key.densityDpi)
            }.getOrNull() ?: runCatching {
                appContext.packageManager.getApplicationIcon(data.provider.provider.packageName)
            }.getOrNull() ?: return null

            val bitmap = drawable.toBitmap()
            return ImageFetchResult(
                image = bitmap.asImage(),
                isSampled = false,
                dataSource = DataSource.DISK,
            )
        }
    }
}
