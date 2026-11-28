package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import com.example.data.SettingsRepository
import com.example.service.OverlayBlockerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restores the touch-blocking foreground service after device boot or app update
 * when "Start on boot" is enabled.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SettingsRepository.getInstance(appContext)
                val prefs = repo.currentPreferences()
                if (prefs.startOnBoot && Settings.canDrawOverlays(appContext)) {
                    repo.setBlockerEnabled(true)
                    val started = OverlayBlockerService.start(appContext)
                    if (!started) {
                        Log.w(TAG, "Foreground service start blocked by OS after $action")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }
}
