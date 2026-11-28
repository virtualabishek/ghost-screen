package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calibration.CalibrationActivity
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.MainViewModel
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.theme.GhostTouchBlockerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            GhostTouchBlockerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                if (!uiState.isLoaded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.showOnboardingWizard) {
                    val isRevisit = uiState.preferences.onboardingCompleted
                    BackHandler(enabled = isRevisit) {
                        viewModel.closeOnboardingWizard()
                    }

                    OnboardingScreen(
                        permissions = uiState.permissions,
                        preferences = uiState.preferences,
                        isRevisit = isRevisit,
                        onRefreshPermissions = viewModel::refreshPermissions,
                        onConfirmMiuiAutostart = viewModel::confirmMiuiAutostart,
                        onConfirmMiuiPopup = viewModel::confirmMiuiPopup,
                        onConfirmMiuiRecents = viewModel::confirmMiuiRecents,
                        onCompleteAndCalibrate = {
                            viewModel.completeOnboarding()
                            launchCalibration()
                        },
                        onCompleteToDashboard = {
                            viewModel.completeOnboarding()
                        }
                    )
                } else {
                    DashboardScreen(
                        uiState = uiState,
                        onRefreshPermissions = viewModel::refreshPermissions,
                        onToggleBlocker = viewModel::setBlockerEnabled,
                        onLaunchCalibration = ::launchCalibration,
                        onToggleDebugOverlay = viewModel::setDebugOverlayEnabled,
                        onToggleStartOnBoot = viewModel::setStartOnBoot,
                        onToggleMapInLandscape = viewModel::setMapInLandscape,
                        onToggleTestMode = viewModel::setTestModeEnabled,
                        onResetCounts = viewModel::resetSwallowedCounts,
                        onToggleZone = viewModel::toggleZoneEnabled,
                        onSaveZone = viewModel::saveZone,
                        onDeleteZone = viewModel::deleteZone,
                        onAddDefaultHotspot = viewModel::addDefaultHotspot,
                        onOpenOnboardingWizard = viewModel::openOnboardingWizard,
                        onDismissStatusMessage = viewModel::dismissStatusMessage
                    )
                }
            }
        }
    }

    private fun launchCalibration() {
        startActivity(Intent(this, CalibrationActivity::class.java))
    }
}
