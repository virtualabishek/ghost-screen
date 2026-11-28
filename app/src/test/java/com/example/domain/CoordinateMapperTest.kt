package com.example.domain

import android.view.Surface
import com.example.data.BlockZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoordinateMapperTest {

    private val redmiZone = BlockZone(
        id = "z1",
        label = "Redmi 9 Hotspot",
        centerX = 150,
        centerY = 327,
        radiusPx = 100,
        enabled = true,
        calibrationWidthPx = 1080,
        calibrationHeightPx = 2340
    )

    @Test
    fun mapsPortraitCoordinatesExactly() {
        val rect = CoordinateMapper.mapZoneToDisplay(
            zone = redmiZone,
            portraitWidthPx = 1080,
            portraitHeightPx = 2340,
            surfaceRotation = Surface.ROTATION_0,
            mapInLandscape = true
        )!!

        assertEquals(150, rect.centerX)
        assertEquals(327, rect.centerY)
        assertEquals(50, rect.xOffset)
        assertEquals(227, rect.yOffset)
        assertEquals(200, rect.sizePx)
    }

    @Test
    fun mapsRotation90CcwToPhysicalGlassPosition() {
        val rect = CoordinateMapper.mapZoneToDisplay(
            zone = redmiZone,
            portraitWidthPx = 1080,
            portraitHeightPx = 2340,
            surfaceRotation = Surface.ROTATION_90,
            mapInLandscape = true
        )!!

        assertEquals(327, rect.centerX)
        assertEquals(1080 - 150, rect.centerY)
        assertEquals(227, rect.xOffset)
        assertEquals(830, rect.yOffset)
    }

    @Test
    fun mapsRotation270CwToPhysicalGlassPosition() {
        val rect = CoordinateMapper.mapZoneToDisplay(
            zone = redmiZone,
            portraitWidthPx = 1080,
            portraitHeightPx = 2340,
            surfaceRotation = Surface.ROTATION_270,
            mapInLandscape = true
        )!!

        assertEquals(2340 - 327, rect.centerX)
        assertEquals(150, rect.centerY)
    }

    @Test
    fun hidesOverlayInLandscapeWhenPortraitOnlyEnabled() {
        val rect = CoordinateMapper.mapZoneToDisplay(
            zone = redmiZone,
            portraitWidthPx = 1080,
            portraitHeightPx = 2340,
            surfaceRotation = Surface.ROTATION_90,
            mapInLandscape = false
        )

        assertNull(rect)
    }
}
