package com.example.domain

import android.view.Surface
import com.example.data.BlockZone
import kotlin.math.roundToInt

data class OverlayRect(
    val centerX: Int,
    val centerY: Int,
    val xOffset: Int,
    val yOffset: Int,
    val sizePx: Int
)

/**
 * Maps portrait-calibrated zone coordinates onto the current physical display orientation
 * so overlays stay pinned directly over the malfunctioning touch digitizer pixels.
 */
object CoordinateMapper {

    /**
     * Returns null when the device is in a non-portrait orientation and [mapInLandscape] is false.
     */
    fun mapZoneToDisplay(
        zone: BlockZone,
        portraitWidthPx: Int,
        portraitHeightPx: Int,
        surfaceRotation: Int,
        mapInLandscape: Boolean
    ): OverlayRect? {
        if (!mapInLandscape && surfaceRotation != Surface.ROTATION_0) {
            return null
        }

        // Normalize in case the stored zone came from a different screen resolution (e.g. default preset).
        val baseW = zone.calibrationWidthPx.coerceAtLeast(1)
        val baseH = zone.calibrationHeightPx.coerceAtLeast(1)
        val scaledX = if (baseW == portraitWidthPx) {
            zone.centerX.toFloat()
        } else {
            zone.centerX.toFloat() * portraitWidthPx / baseW
        }
        val scaledY = if (baseH == portraitHeightPx) {
            zone.centerY.toFloat()
        } else {
            zone.centerY.toFloat() * portraitHeightPx / baseH
        }

        val (mappedX, mappedY) = when (surfaceRotation) {
            Surface.ROTATION_0 -> scaledX to scaledY
            // Device rotated 90 deg CCW: top edge moves to left side of landscape viewport.
            Surface.ROTATION_90 -> scaledY to (portraitWidthPx - scaledX)
            Surface.ROTATION_180 -> (portraitWidthPx - scaledX) to (portraitHeightPx - scaledY)
            // Device rotated 90 deg CW: top edge moves to right side of landscape viewport.
            Surface.ROTATION_270 -> (portraitHeightPx - scaledY) to scaledX
            else -> scaledX to scaledY
        }

        val cx = mappedX.roundToInt()
        val cy = mappedY.roundToInt()
        val size = zone.radiusPx * 2

        return OverlayRect(
            centerX = cx,
            centerY = cy,
            xOffset = cx - zone.radiusPx,
            yOffset = cy - zone.radiusPx,
            sizePx = size
        )
    }
}
