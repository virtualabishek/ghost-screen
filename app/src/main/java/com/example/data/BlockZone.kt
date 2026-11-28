package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class TouchSample(
    val x: Float,
    val y: Float,
    val timestampMs: Long
)

/**
 * Represents a rectangular touch-blocking zone centered at (centerX, centerY)
 * in portrait physical screen pixels, extending radiusPx in every direction.
 */
data class BlockZone(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val centerX: Int,
    val centerY: Int,
    val radiusPx: Int,
    val enabled: Boolean = true,
    val detectedEventCount: Int = 0,
    val calibrationWidthPx: Int = DEFAULT_SCREEN_WIDTH_PX,
    val calibrationHeightPx: Int = DEFAULT_SCREEN_HEIGHT_PX
) {
    companion object {
        const val DEFAULT_SCREEN_WIDTH_PX = 1080
        const val DEFAULT_SCREEN_HEIGHT_PX = 2340
        const val MIN_RADIUS_PX = 40
        const val MAX_RADIUS_PX = 350

        fun defaultRedmiHotspot(
            screenWidthPx: Int = DEFAULT_SCREEN_WIDTH_PX,
            screenHeightPx: Int = DEFAULT_SCREEN_HEIGHT_PX
        ): BlockZone = BlockZone(
            label = "Default Hotspot",
            centerX = 150,
            centerY = 327,
            radiusPx = 100,
            enabled = true,
            detectedEventCount = 0,
            calibrationWidthPx = screenWidthPx,
            calibrationHeightPx = screenHeightPx
        )
    }
}

data class AppPreferences(
    val zones: List<BlockZone> = emptyList(),
    val isBlockerEnabled: Boolean = false,
    val debugOverlayEnabled: Boolean = false,
    val startOnBoot: Boolean = false,
    val mapInLandscape: Boolean = true,
    val testModeEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val miuiAutostartConfirmed: Boolean = false,
    val miuiPopupConfirmed: Boolean = false,
    val miuiRecentsConfirmed: Boolean = false
)

object ZoneJsonCodec {
    fun encode(zones: List<BlockZone>): String {
        val array = JSONArray()
        for (zone in zones) {
            val obj = JSONObject().apply {
                put("id", zone.id)
                put("label", zone.label)
                put("centerX", zone.centerX)
                put("centerY", zone.centerY)
                put("radiusPx", zone.radiusPx)
                put("enabled", zone.enabled)
                put("detectedEventCount", zone.detectedEventCount)
                put("calibrationWidthPx", zone.calibrationWidthPx)
                put("calibrationHeightPx", zone.calibrationHeightPx)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(json: String?): List<BlockZone> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        BlockZone(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            label = obj.optString("label", "Zone ${i + 1}"),
                            centerX = obj.optInt("centerX", 150),
                            centerY = obj.optInt("centerY", 327),
                            radiusPx = obj.optInt("radiusPx", 100)
                                .coerceIn(BlockZone.MIN_RADIUS_PX, BlockZone.MAX_RADIUS_PX),
                            enabled = obj.optBoolean("enabled", true),
                            detectedEventCount = obj.optInt("detectedEventCount", 0),
                            calibrationWidthPx = obj.optInt(
                                "calibrationWidthPx",
                                BlockZone.DEFAULT_SCREEN_WIDTH_PX
                            ),
                            calibrationHeightPx = obj.optInt(
                                "calibrationHeightPx",
                                BlockZone.DEFAULT_SCREEN_HEIGHT_PX
                            )
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
