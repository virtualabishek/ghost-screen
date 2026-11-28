package com.example.util

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import kotlin.math.max
import kotlin.math.min

data class ScreenGeometry(
    val currentWidthPx: Int,
    val currentHeightPx: Int,
    val portraitWidthPx: Int,
    val portraitHeightPx: Int,
    val rotation: Int
)

object ScreenMetricsHelper {

    fun getScreenGeometry(context: Context): ScreenGeometry {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val width: Int
        val height: Int
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            width = bounds.width()
            height = bounds.height()
        } else {
            @Suppress("DEPRECATION")
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay.getRealMetrics(metrics)
            width = metrics.widthPixels
            height = metrics.heightPixels
        }

        val rotation = getDisplayRotation(context, windowManager)
        val portraitWidth = min(width, height).coerceAtLeast(1)
        val portraitHeight = max(width, height).coerceAtLeast(1)

        return ScreenGeometry(
            currentWidthPx = width.coerceAtLeast(1),
            currentHeightPx = height.coerceAtLeast(1),
            portraitWidthPx = portraitWidth,
            portraitHeightPx = portraitHeight,
            rotation = rotation
        )
    }

    private fun getDisplayRotation(context: Context, windowManager: WindowManager): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Application/Service contexts may not have an associated display, so query DisplayManager first.
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val defaultDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            if (defaultDisplay != null) {
                return defaultDisplay.rotation
            }
            runCatching { context.display?.rotation }.getOrNull()?.let { return it }
        }
        @Suppress("DEPRECATION")
        return runCatching { windowManager.defaultDisplay.rotation }.getOrDefault(Surface.ROTATION_0)
    }
}
