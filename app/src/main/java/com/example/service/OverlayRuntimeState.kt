package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SwallowedTouchEvent(
    val zoneId: String,
    val rawX: Int,
    val rawY: Int,
    val timestampMs: Long
)

data class OverlayRuntimeSnapshot(
    val isServiceRunning: Boolean = false,
    val isPausedForCalibration: Boolean = false,
    val activeOverlayCount: Int = 0,
    val swallowedByZone: Map<String, Long> = emptyMap(),
    val lastEvent: SwallowedTouchEvent? = null
) {
    val totalSwallowed: Long
        get() = swallowedByZone.values.sum()
}

/**
 * In-process reactive telemetry bridge between OverlayBlockerService and Compose UI.
 */
object OverlayRuntimeState {
    private val _state = MutableStateFlow(OverlayRuntimeSnapshot())
    val state: StateFlow<OverlayRuntimeSnapshot> = _state.asStateFlow()

    fun setServiceRunning(running: Boolean, activeOverlayCount: Int = 0) {
        _state.update { current ->
            current.copy(
                isServiceRunning = running,
                activeOverlayCount = if (running) activeOverlayCount else 0,
                isPausedForCalibration = if (running) current.isPausedForCalibration else false
            )
        }
    }

    fun setPausedForCalibration(paused: Boolean) {
        _state.update { it.copy(isPausedForCalibration = paused) }
    }

    fun setActiveOverlayCount(count: Int) {
        _state.update { it.copy(activeOverlayCount = count) }
    }

    fun recordSwallowedTouch(zoneId: String, rawX: Float, rawY: Float) {
        val now = System.currentTimeMillis()
        _state.update { current ->
            val nextMap = current.swallowedByZone.toMutableMap()
            nextMap[zoneId] = (nextMap[zoneId] ?: 0L) + 1L
            current.copy(
                swallowedByZone = nextMap,
                lastEvent = SwallowedTouchEvent(
                    zoneId = zoneId,
                    rawX = rawX.toInt(),
                    rawY = rawY.toInt(),
                    timestampMs = now
                )
            )
        }
    }

    fun resetCounts() {
        _state.update { it.copy(swallowedByZone = emptyMap(), lastEvent = null) }
    }
}
