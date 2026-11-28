package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val notificationGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
    val isMiuiDevice: Boolean = false
) {
    val allCorePermissionsGranted: Boolean
        get() = overlayGranted && notificationGranted && batteryOptimizationIgnored
}

object PermissionHelper {

    fun checkStatus(context: Context): PermissionStatus {
        return PermissionStatus(
            overlayGranted = Settings.canDrawOverlays(context),
            notificationGranted = isNotificationPermissionGranted(context),
            batteryOptimizationIgnored = isIgnoringBatteryOptimizations(context),
            isMiuiDevice = isXiaomiOrMiuiDevice()
        )
    }

    fun isNotificationPermissionGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isXiaomiOrMiuiDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        if (manufacturer.contains("xiaomi") ||
            manufacturer.contains("redmi") ||
            manufacturer.contains("poco") ||
            brand.contains("xiaomi") ||
            brand.contains("redmi") ||
            brand.contains("poco")
        ) {
            return true
        }
        return !getSystemProperty("ro.miui.ui.version.name").isNullOrBlank()
    }

    private fun getSystemProperty(key: String): String? {
        return runCatching {
            val sysProps = Class.forName("android.os.SystemProperties")
            val getMethod = sysProps.getMethod("get", String::class.java)
            getMethod.invoke(null, key) as? String
        }.getOrNull()
    }
}
