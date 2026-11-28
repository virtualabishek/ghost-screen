package com.example.ui.calibration

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BlockZone
import com.example.data.TouchSample
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCoordinateStyle
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.SlateObsidian
import kotlin.math.roundToInt

@Composable
fun CalibrationScreen(
    uiState: CalibrationUiState,
    onClose: () -> Unit,
    onRerunDetection: () -> Unit,
    onToggleManualMode: () -> Unit,
    onManualTapPreview: (screenX: Int, screenY: Int) -> Unit,
    onAddDefaultZone: () -> Unit,
    onToggleZone: (zoneId: String, enabled: Boolean) -> Unit,
    onRadiusChange: (zoneId: String, radiusPx: Int) -> Unit,
    onDeleteZone: (zoneId: String) -> Unit,
    onSaveAndApply: () -> Unit
) {
    when (uiState.phase) {
        CalibrationPhase.DETECTING -> {
            DetectingFullscreenOverlay(
                secondsRemaining = uiState.secondsRemaining,
                totalDuration = uiState.totalDurationSeconds,
                samples = uiState.recordedSamples,
                screenWidthPx = uiState.screenWidthPx,
                screenHeightPx = uiState.screenHeightPx
            )
        }
        CalibrationPhase.REVIEW -> {
            CalibrationReviewScreen(
                uiState = uiState,
                onClose = onClose,
                onRerunDetection = onRerunDetection,
                onToggleManualMode = onToggleManualMode,
                onManualTapPreview = onManualTapPreview,
                onAddDefaultZone = onAddDefaultZone,
                onToggleZone = onToggleZone,
                onRadiusChange = onRadiusChange,
                onDeleteZone = onDeleteZone,
                onSaveAndApply = onSaveAndApply
            )
        }
    }
}

@Composable
private fun DetectingFullscreenOverlay(
    secondsRemaining: Int,
    totalDuration: Int,
    samples: List<TouchSample>,
    screenWidthPx: Int,
    screenHeightPx: Int
) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_progress"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SlateObsidian)
            .testTag("calibration_detecting_canvas")
    ) {
        // Full-screen coordinate grid + live raw touch echoes mapped to real physical pixels
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridStep = 72f
            var x = gridStep
            while (x < size.width) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += gridStep
            }
            var y = gridStep
            while (y < size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += gridStep
            }

            // Center radar pulse ring
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = minOf(size.width, size.height) * 0.42f
            drawCircle(
                color = CyanElectric.copy(alpha = (1f - pulseProgress) * 0.35f),
                radius = maxRadius * pulseProgress,
                center = center,
                style = Stroke(width = 3f)
            )

            // Progress arc
            val sweep = 360f * (secondsRemaining.toFloat() / totalDuration.coerceAtLeast(1))
            val arcRadius = 155f
            drawArc(
                color = CyanElectric.copy(alpha = 0.2f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2, arcRadius * 2),
                style = Stroke(width = 10f)
            )
            drawArc(
                color = CyanElectric,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = Size(arcRadius * 2, arcRadius * 2),
                style = Stroke(width = 10f, cap = StrokeCap.Round)
            )

            // Draw recorded raw touches at exact physical positions
            val scaleX = size.width / screenWidthPx.coerceAtLeast(1)
            val scaleY = size.height / screenHeightPx.coerceAtLeast(1)
            val recentSamples = if (samples.size > 300) samples.takeLast(300) else samples
            for (sample in recentSamples) {
                val px = sample.x * scaleX
                val py = sample.y * scaleY
                drawCircle(
                    color = CrimsonAlert.copy(alpha = 0.28f),
                    radius = 22f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = CrimsonAlert,
                    radius = 6f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CyanElectric.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "DIGITIZER SCAN ACTIVE",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanElectric,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.calibration_detecting_headline),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.calibration_detecting_subtitle, secondsRemaining),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${secondsRemaining}s",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${samples.size} EVENTS CAPTURED",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (samples.isNotEmpty()) CrimsonAlert else CyanElectric
                )
            }

            Text(
                text = stringResource(R.string.calibration_cancel_hint),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun CalibrationReviewScreen(
    uiState: CalibrationUiState,
    onClose: () -> Unit,
    onRerunDetection: () -> Unit,
    onToggleManualMode: () -> Unit,
    onManualTapPreview: (screenX: Int, screenY: Int) -> Unit,
    onAddDefaultZone: () -> Unit,
    onToggleZone: (zoneId: String, enabled: Boolean) -> Unit,
    onRadiusChange: (zoneId: String, radiusPx: Int) -> Unit,
    onDeleteZone: (zoneId: String) -> Unit,
    onSaveAndApply: () -> Unit
) {
    val statusColors = LocalStatusColors.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("calibration_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.calibration_review_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${uiState.screenWidthPx}×${uiState.screenHeightPx}px • ${uiState.recordedSamples.size} raw events",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRerunDetection,
                        modifier = Modifier.testTag("calibration_rerun_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.calibration_rerun)
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRerunDetection,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("calibration_rerun_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(text = stringResource(R.string.calibration_rerun))
                    }
                    Button(
                        onClick = onSaveAndApply,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .testTag("calibration_save_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(text = stringResource(R.string.calibration_save_apply))
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive proportional Screen Preview
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            width = if (uiState.isManualPlacementMode) 2.dp else 1.dp,
                            color = if (uiState.isManualPlacementMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Screen Preview",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedButton(
                                    onClick = onToggleManualMode,
                                    modifier = Modifier.testTag("calibration_add_manual_button"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (uiState.isManualPlacementMode) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline
                                        }
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddLocationAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.isManualPlacementMode) {
                                            "Tap Preview..."
                                        } else {
                                            stringResource(R.string.calibration_add_manual)
                                        }
                                    )
                                }
                            }

                            if (uiState.isManualPlacementMode) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = stringResource(R.string.calibration_manual_active_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            ScreenPreviewCanvas(
                                screenWidthPx = uiState.screenWidthPx,
                                screenHeightPx = uiState.screenHeightPx,
                                samples = uiState.recordedSamples,
                                zones = uiState.zones,
                                manualPlacementMode = uiState.isManualPlacementMode,
                                onTapScreenCoordinate = onManualTapPreview
                            )
                        }
                    }
                }

                // Nothing detected notice + Redmi 9 default offer
                if (uiState.nothingDetected && uiState.zones.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = statusColors.warningContainer),
                            border = BorderStroke(1.dp, statusColors.warning.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GpsFixed,
                                        contentDescription = null,
                                        tint = statusColors.warning
                                    )
                                    Text(
                                        text = stringResource(R.string.calibration_none_detected_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.calibration_none_detected_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onAddDefaultZone,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("calibration_add_default_zone_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(text = stringResource(R.string.calibration_add_default_zone))
                                }
                            }
                        }
                    }
                }

                if (uiState.zones.isNotEmpty()) {
                    item {
                        Text(
                            text = "Configured Zones (${uiState.zones.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                items(uiState.zones, key = { it.id }) { zone ->
                    CalibrationZoneCard(
                        zone = zone,
                        onToggle = { enabled -> onToggleZone(zone.id, enabled) },
                        onRadiusChange = { radius -> onRadiusChange(zone.id, radius) },
                        onDelete = { onDeleteZone(zone.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScreenPreviewCanvas(
    screenWidthPx: Int,
    screenHeightPx: Int,
    samples: List<TouchSample>,
    zones: List<BlockZone>,
    manualPlacementMode: Boolean,
    onTapScreenCoordinate: (screenX: Int, screenY: Int) -> Unit
) {
    val aspectRatio = (screenWidthPx.toFloat() / screenHeightPx.coerceAtLeast(1).toFloat())
        .coerceIn(0.35f, 0.75f)
    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)

    Box(
        modifier = Modifier
            .height(340.dp)
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(18.dp))
            .background(SlateObsidian)
            .pointerInput(manualPlacementMode, screenWidthPx, screenHeightPx) {
                detectTapGestures { offset ->
                    if (manualPlacementMode) {
                        val mappedX = (offset.x / size.width * screenWidthPx).roundToInt()
                        val mappedY = (offset.y / size.height * screenHeightPx).roundToInt()
                        onTapScreenCoordinate(mappedX, mappedY)
                    }
                }
            }
            .testTag("calibration_screen_preview")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleX = size.width / screenWidthPx.coerceAtLeast(1)
            val scaleY = size.height / screenHeightPx.coerceAtLeast(1)

            // Subtle reference grid
            val cols = 4
            val rows = 8
            for (c in 1 until cols) {
                val x = size.width * c / cols
                drawLine(
                    color = Color.White.copy(alpha = 0.07f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
            }
            for (r in 1 until rows) {
                val y = size.height * r / rows
                drawLine(
                    color = Color.White.copy(alpha = 0.07f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
            }

            // Raw detected touch scatter
            for (sample in samples) {
                drawCircle(
                    color = Color(0xFFF59E0B).copy(alpha = 0.6f),
                    radius = 2.5f,
                    center = Offset(sample.x * scaleX, sample.y * scaleY)
                )
            }

            // Draw each block zone as its exact 2*radius square overlay footprint
            for (zone in zones) {
                val cx = zone.centerX * scaleX
                val cy = zone.centerY * scaleY
                val halfW = zone.radiusPx * scaleX
                val halfH = zone.radiusPx * scaleY
                val zoneColor = if (zone.enabled) CrimsonAlert else Color.Gray

                drawRect(
                    color = zoneColor.copy(alpha = if (zone.enabled) 0.30f else 0.14f),
                    topLeft = Offset(cx - halfW, cy - halfH),
                    size = Size(halfW * 2f, halfH * 2f)
                )
                drawRect(
                    color = zoneColor.copy(alpha = 0.9f),
                    topLeft = Offset(cx - halfW, cy - halfH),
                    size = Size(halfW * 2f, halfH * 2f),
                    style = Stroke(width = 2f, pathEffect = dashEffect)
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(cx - 8f, cy),
                    end = Offset(cx + 8f, cy),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.85f),
                    start = Offset(cx, cy - 8f),
                    end = Offset(cx, cy + 8f),
                    strokeWidth = 1.5f
                )
            }

            // Outer bezel border
            drawRect(
                color = if (manualPlacementMode) CyanElectric else Color.White.copy(alpha = 0.18f),
                style = Stroke(width = if (manualPlacementMode) 4f else 2f)
            )
        }
    }
}

@Composable
private fun CalibrationZoneCard(
    zone: BlockZone,
    onToggle: (Boolean) -> Unit,
    onRadiusChange: (Int) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calibration_zone_card_${zone.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = zone.label,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "X:${zone.centerX}  Y:${zone.centerY}  •  ${zone.detectedEventCount} events",
                        style = MonoCoordinateStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = zone.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("calibration_zone_toggle_${zone.id}")
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("calibration_zone_delete_${zone.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete zone",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Block Radius",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${zone.radiusPx} px (${zone.radiusPx * 2}×${zone.radiusPx * 2})",
                    style = MonoCoordinateStyle,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Slider(
                value = zone.radiusPx.toFloat(),
                onValueChange = { onRadiusChange(it.roundToInt()) },
                valueRange = BlockZone.MIN_RADIUS_PX.toFloat()..BlockZone.MAX_RADIUS_PX.toFloat(),
                modifier = Modifier.testTag("calibration_zone_slider_${zone.id}")
            )
        }
    }
}
