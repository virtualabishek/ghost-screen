package com.example.util

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Launches exact Android and MIUI system settings screens, always wrapped in try/catch
 * with a guaranteed fallback to ACTION_APPLICATION_DETAILS_SETTINGS.
 */
object SettingsIntentLauncher {

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        launchWithAppDetailsFallback(context, intent)
    }

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        launchWithAppDetailsFallback(context, intent)
    }

    @SuppressLint("BatteryLife")
    fun openBatteryOptimizationSettings(context: Context) {
        val directRequest = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        )
        if (tryStartActivity(context, directRequest)) return

        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        if (tryStartActivity(context, listIntent)) return

        openAppDetailsSettings(context)
    }

    fun openMiuiAutostartSettings(context: Context) {
        val candidates = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            Intent("miui.intent.action.OP_AUTO_START").apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            }
        )
        for (candidate in candidates) {
            if (tryStartActivity(context, candidate)) return
        }
        openAppDetailsSettings(context)
    }

    fun openMiuiOtherPermissionsSettings(context: Context) {
        val intent = Intent().apply {
            component = ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.permissions.PermissionsEditorActivity"
            )
            // Different MIUI builds look for either pkg_name or extra_pkgname.
            putExtra("pkg_name", context.packageName)
            putExtra("extra_pkgname", context.packageName)
        }
        if (tryStartActivity(context, intent)) return

        val actionFallback = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            putExtra("pkg_name", context.packageName)
            putExtra("extra_pkgname", context.packageName)
        }
        launchWithAppDetailsFallback(context, actionFallback)
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
        tryStartActivity(context, intent)
    }

    private fun launchWithAppDetailsFallback(context: Context, primaryIntent: Intent) {
        if (!tryStartActivity(context, primaryIntent)) {
            openAppDetailsSettings(context)
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
