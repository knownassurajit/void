package com.knownassurajit.app.launcher.voidlauncher.helper

import android.app.Notification
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.lifecycle.MutableLiveData
import com.knownassurajit.app.launcher.voidlauncher.data.NotificationGroup
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class NotificationService : NotificationListenerService() {
    companion object {
        val notificationsLiveData: MutableLiveData<List<NotificationGroup>> = MutableLiveData(emptyList())

        private val _notificationsState = MutableStateFlow<List<NotificationGroup>>(emptyList())
        val notificationsState: StateFlow<List<NotificationGroup>> = _notificationsState.asStateFlow()

        const val TAG = "NotificationService"

        @Volatile
        private var instance: NotificationService? = null

        private val appLabelCache = ConcurrentHashMap<String, String>()

        fun invalidateAppLabelCache(packageName: String? = null) {
            if (packageName.isNullOrBlank()) {
                appLabelCache.clear()
            } else {
                appLabelCache.remove(packageName)
            }
        }

        /** Dismiss a single notification by its key. */
        fun dismissNotification(key: String) {
            try {
                instance?.takeIf { it.isBound }?.cancelNotification(key)
            } catch (e: Exception) {
                Log.e(TAG, "dismiss_failed reason=${e.javaClass.simpleName}")
            }
        }

        /** Dismiss all notifications for a given package. */
        fun dismissNotificationsForPackage(packageName: String) {
            try {
                instance?.takeIf { it.isBound }?.let { service ->
                    service.activeNotifications
                        ?.filter { it.packageName == packageName }
                        ?.forEach { sbn -> service.cancelNotification(sbn.key) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "dismiss_package_failed reason=${e.javaClass.simpleName}")
            }
        }

        /** Dismiss all active notifications. */
        fun dismissAll() {
            try {
                instance?.takeIf { it.isBound }?.cancelAllNotifications()
            } catch (e: Exception) {
                Log.e(TAG, "dismiss_all_failed reason=${e.javaClass.simpleName}")
            }
        }
    }

    @Volatile
    private var isBound: Boolean = false

    private var serviceScope: CoroutineScope? = null
    private var refreshChannel: Channel<Unit>? = null
    private var packageReceiverRegistered: Boolean = false

    private val packageReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                val action = intent?.action ?: return
                if (action == Intent.ACTION_PACKAGE_CHANGED || action == Intent.ACTION_PACKAGE_REMOVED) {
                    invalidateAppLabelCache(intent.data?.schemeSpecificPart)
                }
            }
        }

    override fun onBind(intent: Intent?): IBinder? {
        // Framework already enforces BIND_NOTIFICATION_LISTENER_SERVICE for this service.
        // Do not call Binder.getCallingUid() here — Lint flags it as unsafe on the
        // main-thread onBind path when no binder transaction identity is active.
        return super.onBind(intent)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isBound = true
        instance = this
        startProcessingLoop()
        registerPackageReceiver()
        Log.d(TAG, "Notification listener connected")
        updateNotifications()
    }

    override fun onListenerDisconnected() {
        teardownConnection()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        teardownConnection()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        updateNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        updateNotifications()
    }

    private fun startProcessingLoop() {
        serviceScope?.cancel()
        refreshChannel?.close()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val channel = Channel<Unit>(Channel.CONFLATED)
        serviceScope = scope
        refreshChannel = channel
        scope.launch {
            for (signal in channel) {
                if (!isBound) break
                processNotificationsSnapshot()
            }
        }
    }

    private fun teardownConnection() {
        isBound = false
        if (instance === this) {
            instance = null
        }
        unregisterPackageReceiver()
        refreshChannel?.close()
        refreshChannel = null
        serviceScope?.cancel()
        serviceScope = null
        notificationsLiveData.postValue(emptyList())
        _notificationsState.value = emptyList()
    }

    private fun registerPackageReceiver() {
        if (packageReceiverRegistered) return
        try {
            val filter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_PACKAGE_CHANGED)
                    addAction(Intent.ACTION_PACKAGE_REMOVED)
                    addDataScheme("package")
                }
            ContextCompat.registerReceiver(
                this,
                packageReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            packageReceiverRegistered = true
        } catch (e: Exception) {
            Log.w(TAG, "package_receiver_register_failed reason=${e.javaClass.simpleName}")
        }
    }

    private fun unregisterPackageReceiver() {
        if (!packageReceiverRegistered) return
        try {
            unregisterReceiver(packageReceiver)
        } catch (_: Exception) {
        } finally {
            packageReceiverRegistered = false
        }
    }

    private fun updateNotifications() {
        if (!isBound) return
        refreshChannel?.trySend(Unit)
    }

    private fun processNotificationsSnapshot() {
        if (!isBound) return
        try {
            val active = activeNotifications ?: return
            val groupedMap = mutableMapOf<String, MutableList<StatusBarNotification>>()

            for (sbn in active) {
                if (sbn.isOngoing ||
                    (sbn.notification.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) ||
                    (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0)
                ) {
                    continue
                }
                groupedMap.getOrPut(sbn.packageName) { mutableListOf() }.add(sbn)
            }

            val notificationManager =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    getSystemService(NotificationManager::class.java)
                } else {
                    null
                }

            val resultList =
                groupedMap
                    .map { (pkg, list) ->
                        list.sortByDescending { it.postTime }
                        val latestSbn = list.first()

                        // Keep highestImportance as "most interruptive notification in the group".
                        // On Android O+ this is channel importance (system-truth); when unavailable we
                        // gracefully fall back to legacy notification priority semantics.
                        val highestImportance =
                            list.maxOfOrNull {
                                resolveNotificationImportance(it, notificationManager)
                            } ?: 0

                        val appLabel = resolveAppLabel(pkg)

                        NotificationGroup(
                            groupKey = pkg,
                            packageName = pkg,
                            appLabel = appLabel,
                            latestTimestamp = latestSbn.postTime,
                            childCount = list.size,
                            highestImportance = highestImportance,
                            notifications = list,
                        )
                    }.sortedByDescending { it.latestTimestamp }

            if (!isBound) return
            notificationsLiveData.postValue(resultList)
            _notificationsState.value = resultList
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "notification_update_failed reason=${e.javaClass.simpleName}")
        }
    }

    private fun resolveAppLabel(pkg: String): String {
        appLabelCache[pkg]?.let { return it }
        return try {
            val resolved =
                packageManager
                    .getApplicationLabel(
                        packageManager.getApplicationInfoCompat(pkg, 0),
                    ).toString()
            appLabelCache[pkg] = resolved
            resolved
        } catch (_: Exception) {
            pkg
        }
    }

    private fun resolveNotificationImportance(
        sbn: StatusBarNotification,
        notificationManager: NotificationManager?,
    ): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channelId = sbn.notification.channelId
            if (!channelId.isNullOrBlank()) {
                // NotificationManager is queried first so we reflect the *actual* runtime
                // channel configuration (including user changes), not just the posted payload.
                val channel = notificationManager?.getNotificationChannel(channelId)
                if (channel != null) return channel.importance
            }
        }

        // Older devices (or missing channel metadata) still need a stable score. We map
        // legacy priority levels onto NotificationManager IMPORTANCE constants so
        // NotificationGroup.highestImportance stays on one consistent scale.
        @Suppress("DEPRECATION")
        return legacyPriorityToImportance(sbn.notification.priority)
    }

    @Suppress("DEPRECATION")
    private fun legacyPriorityToImportance(priority: Int): Int =
        when (priority) {
            Notification.PRIORITY_MAX -> NotificationManager.IMPORTANCE_HIGH
            Notification.PRIORITY_HIGH -> NotificationManager.IMPORTANCE_DEFAULT
            Notification.PRIORITY_LOW -> NotificationManager.IMPORTANCE_LOW
            Notification.PRIORITY_MIN -> NotificationManager.IMPORTANCE_MIN
            else -> NotificationManager.IMPORTANCE_DEFAULT
        }
}
