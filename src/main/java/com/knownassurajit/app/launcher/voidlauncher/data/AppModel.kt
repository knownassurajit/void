package com.knownassurajit.app.launcher.voidlauncher.data

import android.os.UserHandle
import androidx.compose.runtime.Immutable
import java.text.CollationKey

@Immutable
sealed class AppModel : Comparable<AppModel> {
    abstract val appLabel: String
    abstract val key: CollationKey?
    abstract val appPackage: String
    abstract val user: UserHandle
    abstract val isNew: Boolean
    abstract val id: String

    @Immutable
    data class App(
        override val appLabel: String,
        override val key: CollationKey?,
        override val appPackage: String,
        val activityClassName: String?,
        override val isNew: Boolean = false,
        override val user: UserHandle,
    ) : AppModel() {
        override val id: String
            get() = "$appPackage|$user|${activityClassName.orEmpty()}|$appLabel"
    }

    @Immutable
    data class PinnedShortcut(
        override val appLabel: String,
        override val key: CollationKey?,
        override val appPackage: String,
        val shortcutId: String,
        override val isNew: Boolean = false,
        override val user: UserHandle,
    ) : AppModel() {
        override val id: String get() = "${appPackage}_${user}_$shortcutId"
    }

    override fun compareTo(other: AppModel): Int =
        when {
            key != null && other.key != null -> key!!.compareTo(other.key)
            else -> appLabel.compareTo(other.appLabel, true)
        }
}
