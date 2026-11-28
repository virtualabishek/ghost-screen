package com.example.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppPreferences
import com.example.data.BlockZone
import com.example.data.SettingsRepository
import com.example.service.OverlayBlockerService
import com.example.service.OverlayRuntimeSnapshot
import com.example.service.OverlayRuntimeState
import com.example.util.PermissionHelper
import com.example.util.PermissionStatus
import com.example.util.ScreenGeometry
import com.example.util.ScreenMetricsHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val isLoaded: Boolean = false,
    val preferences: AppPreferences = AppPreferences(),
    val permissions: PermissionStatus = PermissionStatus(),
    val runtime: OverlayRuntimeSnapshot = OverlayRuntimeSnapshot(),
    val screenGeometry: ScreenGeometry = ScreenGeometry(
        currentWidthPx = BlockZone.DEFAULT_SCREEN_WIDTH_PX,
        currentHeightPx = BlockZone.DEFAULT_SCREEN_HEIGHT_PX,
        portraitWidthPx = BlockZone.DEFAULT_SCREEN_WIDTH_PX,
        portraitHeightPx = BlockZone.DEFAULT_SCREEN_HEIGHT_PX,
        rotation = 0
    ),
    val showOnboardingWizard: Boolean = false,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository.getInstance(application)

    private val permissionsFlow = MutableStateFlow(PermissionHelper.checkStatus(application))
    private val geometryFlow = MutableStateFlow(ScreenMetricsHelper.getScreenGeometry(application))
    private val forceWizardFlow = MutableStateFlow(false)
    private val statusMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        repository.preferencesFlow,
        permissionsFlow,
        OverlayRuntimeState.state,
        geometryFlow,
        combine(forceWizardFlow, statusMessageFlow) { forceWizard, msg -> forceWizard to msg }
    ) { prefs, perms, runtime, geometry, (forceWizard, message) ->
        val needsOnboarding = forceWizard || !prefs.onboardingCompleted
        MainUiState(
            isLoaded = true,
            preferences = prefs,
            permissions = perms,
            runtime = runtime,
            screenGeometry = geometry,
            showOnboardingWizard = needsOnboarding,
            statusMessage = message
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState()
    )

    fun refreshPermissions() {
        val app = getApplication<Application>()
        permissionsFlow.value = PermissionHelper.checkStatus(app)
        geometryFlow.value = ScreenMetricsHelper.getScreenGeometry(app)
    }

    fun openOnboardingWizard() {
        forceWizardFlow.value = true
    }

    fun closeOnboardingWizard() {
        forceWizardFlow.value = false
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repository.setOnboardingCompleted(true)
            forceWizardFlow.value = false
        }
    }

    fun confirmMiuiAutostart() {
        viewModelScope.launch { repository.setMiuiAutostartConfirmed(true) }
    }

    fun confirmMiuiPopup() {
        viewModelScope.launch { repository.setMiuiPopupConfirmed(true) }
    }

    fun confirmMiuiRecents() {
        viewModelScope.launch { repository.setMiuiRecentsConfirmed(true) }
    }

    fun setBlockerEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        val perms = PermissionHelper.checkStatus(app)
        permissionsFlow.value = perms

        if (enabled && !perms.overlayGranted) {
            statusMessageFlow.value = "Grant 'Display over other apps' permission first."
            return
        }

        viewModelScope.launch {
            if (enabled) {
                repository.setBlockerEnabled(true)
                val started = OverlayBlockerService.start(app)
                if (!started) {
                    repository.setBlockerEnabled(false)
                    statusMessageFlow.value = "Unable to start foreground service. Check notifications & battery settings."
                } else {
                    statusMessageFlow.value = null
                }
            } else {
                repository.setBlockerEnabled(false)
                OverlayBlockerService.stop(app)
                statusMessageFlow.value = null
            }
        }
    }

    fun setDebugOverlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDebugOverlayEnabled(enabled)
        }
    }

    fun setStartOnBoot(enabled: Boolean) {
        viewModelScope.launch {
            repository.setStartOnBoot(enabled)
        }
    }

    fun setMapInLandscape(enabled: Boolean) {
        viewModelScope.launch {
            repository.setMapInLandscape(enabled)
        }
    }

    fun setTestModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setTestModeEnabled(enabled)
        }
    }

    fun toggleZoneEnabled(zoneId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleZoneEnabled(zoneId, enabled)
        }
    }

    fun saveZone(zone: BlockZone) {
        viewModelScope.launch {
            repository.upsertZone(zone)
        }
    }

    fun deleteZone(zoneId: String) {
        viewModelScope.launch {
            repository.deleteZone(zoneId)
        }
    }

    fun addDefaultHotspot() {
        val geometry = geometryFlow.value
        val zone = BlockZone.defaultRedmiHotspot(
            screenWidthPx = geometry.portraitWidthPx,
            screenHeightPx = geometry.portraitHeightPx
        )
        viewModelScope.launch {
            repository.upsertZone(zone)
        }
    }

    fun resetSwallowedCounts() {
        OverlayRuntimeState.resetCounts()
    }

    fun dismissStatusMessage() {
        statusMessageFlow.value = null
    }
}
