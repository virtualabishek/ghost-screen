package com.example.ui.calibration

import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.OverlayBlockerService
import com.example.ui.theme.GhostTouchBlockerTheme

/**
 * Full-screen activity that captures raw MotionEvents (rawX, rawY) during a 15-second
 * hands-off scan to locate ghost-touch clusters before handing off to zone review.
 */
class CalibrationActivity : ComponentActivity() {

    private val viewModel: CalibrationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureCutoutExtension()

        setContent {
            GhostTouchBlockerTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(uiState.phase) {
                    setImmersiveSystemBars(hidden = uiState.phase == CalibrationPhase.DETECTING)
                }

                CalibrationScreen(
                    uiState = uiState,
                    onClose = { finish() },
                    onRerunDetection = viewModel::startDetection,
                    onToggleManualMode = viewModel::toggleManualPlacementMode,
                    onManualTapPreview = viewModel::addManualZoneAt,
                    onAddDefaultZone = viewModel::addDefaultHotspotZone,
                    onToggleZone = viewModel::toggleZoneEnabled,
                    onRadiusChange = viewModel::updateZoneRadius,
                    onDeleteZone = viewModel::deleteZone,
                    onSaveAndApply = { viewModel.saveAndApply { finish() } }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Temporarily pause existing overlays so they do not swallow the ghost touches we are scanning for.
        OverlayBlockerService.pauseForCalibration(this)
    }

    override fun onStop() {
        super.onStop()
        OverlayBlockerService.resumeAfterCalibration(this)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (viewModel.uiState.value.phase == CalibrationPhase.DETECTING) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN,
                MotionEvent.ACTION_POINTER_DOWN,
                MotionEvent.ACTION_MOVE -> {
                    // Record primary raw screen pixel position matching Pointer Location coordinates.
                    viewModel.recordTouch(ev.rawX, ev.rawY, ev.eventTime)
                    // Capture batched historical touch samples from high-frequency ghost bursts too.
                    if (ev.actionMasked == MotionEvent.ACTION_MOVE && ev.historySize > 0) {
                        val offsetX = ev.rawX - ev.x
                        val offsetY = ev.rawY - ev.y
                        for (h in 0 until ev.historySize) {
                            viewModel.recordTouch(
                                rawX = ev.getHistoricalX(h) + offsetX,
                                rawY = ev.getHistoricalY(h) + offsetY,
                                timestampMs = ev.getHistoricalEventTime(h)
                            )
                        }
                    }
                }
            }
            // Swallow touches during the 15-second scan so ghost touches cannot trigger UI actions.
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun configureCutoutExtension() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun setImmersiveSystemBars(hidden: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
