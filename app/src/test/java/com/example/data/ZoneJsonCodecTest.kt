package com.example.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ZoneJsonCodecTest {

    @Test
    fun jsonCodecRoundTripsZonesPreservingEnabledState() {
        val original = listOf(
            BlockZone(
                id = "zone-1",
                label = "Top Left Ghost",
                centerX = 150,
                centerY = 327,
                radiusPx = 100,
                enabled = true,
                detectedEventCount = 24,
                calibrationWidthPx = 1080,
                calibrationHeightPx = 2340
            ),
            BlockZone(
                id = "zone-2",
                label = "Bottom Edge",
                centerX = 540,
                centerY = 2100,
                radiusPx = 120,
                enabled = false,
                detectedEventCount = 7,
                calibrationWidthPx = 1080,
                calibrationHeightPx = 2340
            )
        )

        val encoded = ZoneJsonCodec.encode(original)
        val decoded = ZoneJsonCodec.decode(encoded)
        assertEquals(original, decoded)
    }
}
