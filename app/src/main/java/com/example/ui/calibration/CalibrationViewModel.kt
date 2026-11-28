package com.example.ui.calibration

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlockZone
import com.example.data.SettingsRepository
import com.example.data.TouchSample
import com.example.domain.TouchClusterer
import com.example.service.OverlayBlockerService
import com.example.util.PermissionHelper
import com.example.util.ScreenMetricsHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalibrationPhase {
    DETECTING,
    REVIEW
}

data class CalibrationUiState(
    val phase: CalibrationPhase = CalibrationPhase.DETECTING,
    val secondsRemaining: Int = CALIBRATION_DURATION_SECONDS,
    val totalDurationSeconds: Int = CALIBRATION_DURATION_SECONDS,
    val recordedSamples: List<TouchSample> = emptyList(),
    val zones: List<BlockZone> = emptyList(),
    val isManualPlacementMode: Boolean = false,
    val nothingDetected: Boolean = false,
    val screenWidthPx: Int = BlockZone.DEFAULT_SCREEN_WIDTH_PX,
    val screenHeightPx: Int = BlockZone.DEFAULT_SCREEN_HEIGHT_PX
) {
    companion object {
        const val CALIBRATION_DURATION_SECONDS = 15
    }
}

class CalibrationViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository.getInstance(application)
    private val _uiState = MutableStateFlow(CalibrationUiState())
    val uiState: StateFlow<CalibrationUiState> = _uiState.asStateFlow()

    private val sampleBuffer = mutableListOf<TouchSample>()
    private var countdownJob: Job? = null

    init {
        val geometry = ScreenMetricsHelper.getScreenGeometry(application)
        _uiState.update {
            it.copy(
                screenWidthPx = geometry.portraitWidthPx,
                screenHeightPx = geometry.portraitHeightPx
            )
        }
        startDetection()
    }

    fun startDetection() {
        countdownJob?.cancel()
        sampleBuffer.clear()
        _uiState.update {
            it.copy(
                phase = CalibrationPhase.DETECTING,
                secondsRemaining = CalibrationUiState.CALIBRATION_DURATION_SECONDS,
                recordedSamples = emptyList(),
                zones = emptyList(),
                isManualPlacementMode = false,
                nothingDetected = false
            )
        }

        countdownJob = viewModelScope.launch {
            for (remaining in CalibrationUiState.CALIBRATION_DURATION_SECONDS downTo 1) {
                _uiState.update { it.copy(secondsRemaining = remaining) }
                delay(1_000L)
            }
            finishDetection()
        }
    }

    fun recordTouch(rawX: Float, rawY: Float, timestampMs: Long) {
        if (_uiState.value.phase != CalibrationPhase.DETECTING) return
        val sample = TouchSample(x = rawX, y = rawY, timestampMs = timestampMs)
        sampleBuffer.add(sample)
        // Throttle list copy slightly when floods arrive while still keeping visual feedback snappy.
        if (sampleBuffer.size <= 50 || sampleBuffer.size % 3 == 0) {
            val snapshot = sampleBuffer.toList()
            _uiState.update { it.copy(recordedSamples = snapshot) }
        }
    }

    private fun finishDetection() {
        val samples = sampleBuffer.toList()
        val state = _uiState.value
        val clusters = TouchClusterer.cluster(
            samples = samples,
            epsPx = TouchClusterer.DEFAULT_EPS_PX,
            minPoints = TouchClusterer.DEFAULT_MIN_POINTS
        )
        val detectedZones = TouchClusterer.clustersToBlockZones(
            clusters = clusters,
            screenWidthPx = state.screenWidthPx,
            screenHeightPx = state.screenHeightPx
        )

        _uiState.update {
            it.copy(
                phase = CalibrationPhase.REVIEW,
                secondsRemaining = 0,
                recordedSamples = samples,
                zones = detectedZones,
                nothingDetected = detectedZones.isEmpty(),
                isManualPlacementMode = false
            )
        }
    }

    fun toggleManualPlacementMode() {
        _uiState.update { it.copy(isManualPlacementMode = !it.isManualPlacementMode) }
    }

    fun addManualZoneAt(screenX: Int, screenY: Int) {
        _uiState.update { state ->
            val clampedX = screenX.coerceIn(0, state.screenWidthPx)
            val clampedY = screenY.coerceIn(0, state.screenHeightPx)
            val nextNumber = state.zones.size + 1
            val newZone = BlockZone(
                label = "Manual Zone #$nextNumber",
                centerX = clampedX,
                centerY = clampedY,
                radiusPx = 100,
                enabled = true,
                detectedEventCount = 0,
                calibrationWidthPx = state.screenWidthPx,
                calibrationHeightPx = state.screenHeightPx
            )
            state.copy(
                zones = state.zones + newZone,
                isManualPlacementMode = false
            )
        }
    }

    fun addDefaultHotspotZone() {
        _uiState.update { state ->
            val defaultZone = BlockZone.defaultRedmiHotspot(
                screenWidthPx = state.screenWidthPx,
                screenHeightPx = state.screenHeightPx
            )
            state.copy(zones = state.zones + defaultZone)
        }
    }

    fun toggleZoneEnabled(zoneId: String, enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                zones = state.zones.map { z ->
                    if (z.id == zoneId) z.copy(enabled = enabled) else z
                }
            )
        }
    }

    fun updateZoneRadius(zoneId: String, radiusPx: Int) {
        val clamped = radiusPx.coerceIn(BlockZone.MIN_RADIUS_PX, BlockZone.MAX_RADIUS_PX)
        _uiState.update { state ->
            state.copy(
                zones = state.zones.map { z ->
                    if (z.id == zoneId) z.copy(radiusPx = clamped) else z
                }
            )
        }
    }

    fun deleteZone(zoneId: String) {
        _uiState.update { state ->
            state.copy(zones = state.zones.filterNot { it.id == zoneId })
        }
    }

    fun saveAndApply(onSaved: () -> Unit) {
        val zonesToSave = _uiState.value.zones
        viewModelScope.launch {
            repository.saveZones(zonesToSave)
            val app = getApplication<Application>()
            if (zonesToSave.any { it.enabled } && PermissionHelper.checkStatus(app).overlayGranted) {
                repository.setBlockerEnabled(true)
                OverlayBlockerService.start(app)
            }
            onSaved()
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }
}
