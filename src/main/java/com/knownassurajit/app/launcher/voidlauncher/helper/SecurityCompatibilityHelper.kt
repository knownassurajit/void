package com.knownassurajit.app.launcher.voidlauncher.helper

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

@Immutable
data class SecurityCompatibilityInput(
    val isDebuggable: Boolean,
    val isDebugSigned: Boolean,
    val accessibilityEnabled: Boolean,
    val notificationListenerEnabled: Boolean,
    val isDefaultLauncher: Boolean,
    val usageAccessGranted: Boolean,
    val ignoringBatteryOptimizations: Boolean,
)

enum class CompatibilityWarningId {
    DEBUG_BUILD,
    ACCESSIBILITY_ACTIVE,
    NOTIFICATION_LISTENER_ACTIVE,
    BATTERY_OPTIMIZED,
    NOT_DEFAULT_LAUNCHER,
}

@Immutable
data class SecurityCompatibilityReport(
    val input: SecurityCompatibilityInput,
    val warnings: List<CompatibilityWarningId>,
) {
    val hasBankingRisk: Boolean
        get() = input.isDebuggable || input.isDebugSigned || input.accessibilityEnabled
}

/**
 * Pure-Kotlin security compatibility evaluator + Android probe.
 *
 * Android apps cannot whitelist themselves inside third-party banking/UPI RASP checks.
 * Instead, this surfaces the exact signals that trigger those warnings (debuggable builds,
 * generic Android Debug signature, enabled Accessibility Service, or Notification Listener)
 * alongside Android's legitimate battery-optimization settings shortcut.
 */
object SecurityCompatibilityHelper {

    fun evaluate(input: SecurityCompatibilityInput): SecurityCompatibilityReport {
        val warnings = buildList {
            if (input.isDebuggable || input.isDebugSigned) {
                add(CompatibilityWarningId.DEBUG_BUILD)
            }
            if (input.accessibilityEnabled) {
                add(CompatibilityWarningId.ACCESSIBILITY_ACTIVE)
            }
            if (input.notificationListenerEnabled) {
                add(CompatibilityWarningId.NOTIFICATION_LISTENER_ACTIVE)
            }
            if (!input.ignoringBatteryOptimizations) {
                add(CompatibilityWarningId.BATTERY_OPTIMIZED)
            }
            if (!input.isDefaultLauncher) {
                add(CompatibilityWarningId.NOT_DEFAULT_LAUNCHER)
            }
        }
        return SecurityCompatibilityReport(input = input, warnings = warnings)
    }

    fun inspect(context: Context): SecurityCompatibilityReport {
        val appContext = context.applicationContext
        val isDebuggable = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val isDebugSigned = isSignedWithDebugKey(appContext)
        val accessibility = ScreenLockHelper.isAccessibilityLockEnabled(appContext)
        val notificationListener = FeatureAvailability.isNotificationListenerEnabled(appContext)
        val defaultLauncher = appContext.isDefaultLauncher()
        val usageAccess = FeatureAvailability.isUsageAccessGranted(appContext)
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false

        return evaluate(
            SecurityCompatibilityInput(
                isDebuggable = isDebuggable,
                isDebugSigned = isDebugSigned,
                accessibilityEnabled = accessibility,
                notificationListenerEnabled = notificationListener,
                isDefaultLauncher = defaultLauncher,
                usageAccessGranted = usageAccess,
                ignoringBatteryOptimizations = ignoringBattery,
            )
        )
    }

    private fun isSignedWithDebugKey(context: Context): Boolean = runCatching {
        val pm = context.packageManager
        val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signers = info.signingInfo?.apkContentsSigners ?: return@runCatching false
            signers.firstOrNull()?.toByteArray() ?: return@runCatching false
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray() ?: return@runCatching false
        }
        val cert = CertificateFactory.getInstance("X.509")
            .generateCertificate(ByteArrayInputStream(certBytes)) as? X509Certificate
            ?: return@runCatching false
        cert.subjectX500Principal.name.contains("CN=Android Debug", ignoreCase = true)
    }.getOrDefault(false)
}
