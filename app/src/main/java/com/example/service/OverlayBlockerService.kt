package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.SettingsRepository
import com.example.domain.CoordinateMapper
import com.example.util.ScreenMetricsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Foreground service that attaches one WindowManager overlay View per enabled ghost-touch zone.
 * Reacts live to DataStore preference changes and display rotations without restarting.
 */
class OverlayBlockerService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: SettingsRepository
    private var displayManager: DisplayManager? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var collectorJob: Job? = null

    private val activeViews = linkedMapOf<String, BlockerOverlayView>()
    private var latestPreferences: AppPreferences = AppPreferences()
    private var pausedForCalibration: Boolean = false
    private var lastAppliedRotation: Int = -1

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            val geometry = ScreenMetricsHelper.getScreenGeometry(this@OverlayBlockerService)
            if (geometry.rotation != lastAppliedRotation) {
                syncOverlays(latestPreferences)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = SettingsRepository.getInstance(applicationContext)
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

        createNotificationChannel()
        displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    repository.setBlockerEnabled(false)
                    stopBlockerService()
                }
                return START_NOT_STICKY
            }
            ACTION_PAUSE_FOR_CALIBRATION -> {
                pausedForCalibration = true
                OverlayRuntimeState.setPausedForCalibration(true)
                removeAllOverlays()
                return START_STICKY
            }
            ACTION_RESUME_AFTER_CALIBRATION -> {
                pausedForCalibration = false
                OverlayRuntimeState.setPausedForCalibration(false)
                syncOverlays(latestPreferences)
                return START_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission missing; stopping service.")
            serviceScope.launch {
                repository.setBlockerEnabled(false)
                stopBlockerService()
            }
            return START_NOT_STICKY
        }

        // Start foreground immediately to satisfy Android 8+ 5-second startForeground requirement.
        startAsForeground(activeZonesCount = 0, debugMode = false)
        OverlayRuntimeState.setServiceRunning(true, activeViews.size)

        // When restarted by the OS after a process kill (intent == null), verify user still wants it on.
        if (intent == null) {
            serviceScope.launch {
                val prefs = repository.currentPreferences()
                if (!prefs.isBlockerEnabled) {
                    stopBlockerService()
                } else {
                    ensurePreferencesCollectorRunning()
                }
            }
        } else {
            ensurePreferencesCollectorRunning()
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncOverlays(latestPreferences)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        displayManager?.unregisterDisplayListener(displayListener)
        removeAllOverlays()
        OverlayRuntimeState.setServiceRunning(false, 0)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun ensurePreferencesCollectorRunning() {
        if (collectorJob?.isActive == true) return
        collectorJob = serviceScope.launch {
            repository.preferencesFlow.collectLatest { prefs ->
                latestPreferences = prefs
                if (!prefs.isBlockerEnabled || !Settings.canDrawOverlays(this@OverlayBlockerService)) {
                    stopBlockerService()
                    return@collectLatest
                }
                syncOverlays(prefs)
            }
        }
    }

    private fun syncOverlays(prefs: AppPreferences) {
        if (pausedForCalibration) {
            removeAllOverlays()
            return
        }

        if (!Settings.canDrawOverlays(this)) {
            removeAllOverlays()
            return
        }

        val geometry = ScreenMetricsHelper.getScreenGeometry(this)
        lastAppliedRotation = geometry.rotation

        val enabledZones = prefs.zones.filter { it.enabled }
        val desiredIds = mutableSetOf<String>()

        for (zone in enabledZones) {
            val mapped = CoordinateMapper.mapZoneToDisplay(
                zone = zone,
                portraitWidthPx = geometry.portraitWidthPx,
                portraitHeightPx = geometry.portraitHeightPx,
                surfaceRotation = geometry.rotation,
                mapInLandscape = prefs.mapInLandscape
            ) ?: continue

            desiredIds.add(zone.id)
            val label = "${mapped.centerX},${mapped.centerY}"
            val params = buildLayoutParams(
                x = mapped.xOffset,
                y = mapped.yOffset,
                sizePx = mapped.sizePx
            )

            val existing = activeViews[zone.id]
            if (existing != null) {
                existing.updateAppearance(prefs.debugOverlayEnabled, label)
                runCatching {
                    windowManager.updateViewLayout(existing, params)
                }.onFailure { err ->
                    Log.e(TAG, "Failed updating overlay layout for ${zone.id}", err)
                }
            } else {
                val overlayView = BlockerOverlayView(
                    context = this,
                    zoneId = zone.id,
                    debugEnabled = prefs.debugOverlayEnabled,
                    coordLabel = label,
                    onTouchSwallowed = { id, rawX, rawY ->
                        OverlayRuntimeState.recordSwallowedTouch(id, rawX, rawY)
                    }
                )
                runCatching {
                    windowManager.addView(overlayView, params)
                    activeViews[zone.id] = overlayView
                }.onFailure { err ->
                    Log.e(TAG, "Failed adding overlay for ${zone.id}", err)
                }
            }
        }

        val staleIds = activeViews.keys.filter { it !in desiredIds }
        for (staleId in staleIds) {
            activeViews.remove(staleId)?.let { view ->
                runCatching { windowManager.removeViewImmediate(view) }
            }
        }

        OverlayRuntimeState.setActiveOverlayCount(activeViews.size)
        updateNotification(activeViews.size, prefs.debugOverlayEnabled)
    }

    private fun buildLayoutParams(x: Int, y: Int, sizePx: Int): WindowManager.LayoutParams {
        @Suppress("DEPRECATION")
        val flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        return WindowManager.LayoutParams(
            sizePx,
            sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun removeAllOverlays() {
        val viewsToRemove = activeViews.values.toList()
        activeViews.clear()
        for (view in viewsToRemove) {
            runCatching { windowManager.removeViewImmediate(view) }
        }
        OverlayRuntimeState.setActiveOverlayCount(0)
    }

    private fun stopBlockerService() {
        removeAllOverlays()
        OverlayRuntimeState.setServiceRunning(false, 0)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startAsForeground(activeZonesCount: Int, debugMode: Boolean) {
        val notification = buildNotification(activeZonesCount, debugMode)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
    }

    private fun updateNotification(activeZonesCount: Int, debugMode: Boolean) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(activeZonesCount, debugMode))
    }

    private fun buildNotification(activeZonesCount: Int, debugMode: Boolean): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, OverlayBlockerService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            REQ_STOP_SERVICE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val modeLabel = getString(
            if (debugMode) R.string.notification_mode_debug else R.string.notification_mode_transparent
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_shield)
            .setContentTitle(getString(R.string.notification_title_active))
            .setContentText(getString(R.string.notification_body_zones, activeZonesCount, modeLabel))
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(
                0,
                getString(R.string.notification_action_stop),
                stopPendingIntent
            )
            .build()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "OverlayBlockerService"
        private const val CHANNEL_ID = "ghost_touch_shield_channel"
        private const val NOTIFICATION_ID = 4102
        private const val REQ_OPEN_APP = 100
        private const val REQ_STOP_SERVICE = 101

        const val ACTION_START = "com.example.action.START_BLOCKER"
        const val ACTION_STOP = "com.example.action.STOP_BLOCKER"
        const val ACTION_PAUSE_FOR_CALIBRATION = "com.example.action.PAUSE_FOR_CALIBRATION"
        const val ACTION_RESUME_AFTER_CALIBRATION = "com.example.action.RESUME_AFTER_CALIBRATION"

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, OverlayBlockerService::class.java).apply {
                action = ACTION_START
            }
            return runCatching {
                ContextCompat.startForegroundService(context, intent)
                true
            }.onFailure { err ->
                Log.e(TAG, "Unable to start foreground service", err)
            }.getOrDefault(false)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayBlockerService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }

        fun pauseForCalibration(context: Context) {
            if (!OverlayRuntimeState.state.value.isServiceRunning) return
            val intent = Intent(context, OverlayBlockerService::class.java).apply {
                action = ACTION_PAUSE_FOR_CALIBRATION
            }
            runCatching { context.startService(intent) }
        }

        fun resumeAfterCalibration(context: Context) {
            if (!OverlayRuntimeState.state.value.isServiceRunning) return
            val intent = Intent(context, OverlayBlockerService::class.java).apply {
                action = ACTION_RESUME_AFTER_CALIBRATION
            }
            runCatching { context.startService(intent) }
        }
    }
}
