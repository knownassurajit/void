package com.knownassurajit.app.launcher.voidlauncher.data

import android.service.notification.StatusBarNotification
import androidx.compose.runtime.Immutable

@Immutable
data class AppNotificationSummary(
    val packageName: String,
    val appLabel: String,
    val notifications: List<StatusBarNotification>,
    val summary: String? = null,
    val latestTimestamp: Long,
    val isLoading: Boolean = true,
)
