package com.example.ui.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.R
import com.example.data.BlockZone
import com.example.ui.theme.LocalStatusColors
import com.example.ui.theme.MonoCoordinateStyle
import com.example.ui.theme.MonoMetricLarge
import com.example.util.SettingsIntentLauncher

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onRefreshPermissions: () -> Unit,
    onToggleBlocker: (Boolean) -> Unit,
    onLaunchCalibration: () -> Unit,
    onToggleDebugOverlay: (Boolean) -> Unit,
    onToggleStartOnBoot: (Boolean) -> Unit,
    onToggleMapInLandscape: (Boolean) -> Unit,
    onToggleTestMode: (Boolean) -> Unit,
    onResetCounts: () -> Unit,
    onToggleZone: (String, Boolean) -> Unit,
    onSaveZone: (BlockZone) -> Unit,
    onDeleteZone: (String) -> Unit,
    onAddDefaultHotspot: () -> Unit,
    onOpenOnboardingWizard: () -> Unit,
    onDismissStatusMessage: () -> Unit
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var editingZone by remember { mutableStateOf<BlockZone?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        onRefreshPermissions()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onDismissStatusMessage()
        }
    }

    val isShieldActive = uiState.runtime.isServiceRunning || uiState.preferences.isBlockerEnabled
    val enabledZoneCount = uiState.preferences.zones.count { it.enabled }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            (if (isShieldActive) statusColors.success else MaterialTheme.colorScheme.primary)
                                .copy(alpha = 0.09f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background
                        )
                    )
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${uiState.screenGeometry.portraitWidthPx}×${uiState.screenGeometry.portraitHeightPx}px DISPLAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onOpenOnboardingWizard,
                            modifier = Modifier.testTag("dashboard_setup_wizard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.dashboard_reopen_wizard))
                        }
                    }
                }

                // Hero Shield Master Control Card
                item {
                    ShieldMasterCard(
                        isActive = isShieldActive,
                        isServiceRunning = uiState.runtime.isServiceRunning,
                        activeOverlayCount = uiState.runtime.activeOverlayCount,
                        enabledZoneCount = enabledZoneCount,
                        debugOverlayEnabled = uiState.preferences.debugOverlayEnabled,
                        overlayPermissionGranted = uiState.permissions.overlayGranted,
                        onToggleBlocker = onToggleBlocker,
                        onLaunchCalibration = onLaunchCalibration
                    )
                }

                // Test Mode & Live Swallowed Touch Counters
                item {
                    TestModeTelemetryCard(
                        testModeEnabled = uiState.preferences.testModeEnabled,
                        zones = uiState.preferences.zones,
                        swallowedByZone = uiState.runtime.swallowedByZone,
                        totalSwallowed = uiState.runtime.totalSwallowed,
                        lastRawX = uiState.runtime.lastEvent?.rawX,
                        lastRawY = uiState.runtime.lastEvent?.rawY,
                        onToggleTestMode = onToggleTestMode,
                        onResetCounts = onResetCounts
                    )
                }

                // Live Overlay & Boot Controls
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "Overlay Behavior",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))

                            SettingSwitchRow(
                                icon = Icons.Filled.BugReport,
                                title = stringResource(R.string.dashboard_debug_mode_title),
                                subtitle = stringResource(R.string.dashboard_debug_mode_desc),
                                checked = uiState.preferences.debugOverlayEnabled,
                                onCheckedChange = onToggleDebugOverlay,
                                tag = "dashboard_debug_overlay_switch"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            SettingSwitchRow(
                                icon = Icons.Filled.PowerSettingsNew,
                                title = stringResource(R.string.dashboard_boot_title),
                                subtitle = stringResource(R.string.dashboard_boot_desc),
                                checked = uiState.preferences.startOnBoot,
                                onCheckedChange = onToggleStartOnBoot,
                                tag = "dashboard_start_on_boot_switch"
                            )

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            SettingSwitchRow(
                                icon = Icons.Filled.ScreenRotation,
                                title = stringResource(R.string.dashboard_landscape_title),
                                subtitle = stringResource(R.string.dashboard_landscape_desc),
                                checked = uiState.preferences.mapInLandscape,
                                onCheckedChange = onToggleMapInLandscape,
                                tag = "dashboard_landscape_switch"
                            )
                        }
                    }
                }

                // Permissions & System Health Card
                item {
                    PermissionsHealthCard(
                        uiState = uiState,
                        onFixOverlay = { SettingsIntentLauncher.openOverlayPermissionSettings(context) },
                        onFixNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                SettingsIntentLauncher.openNotificationSettings(context)
                            }
                        },
                        onFixBattery = { SettingsIntentLauncher.openBatteryOptimizationSettings(context) },
                        onFixMiuiAutostart = { SettingsIntentLauncher.openMiuiAutostartSettings(context) },
                        onFixMiuiPopup = { SettingsIntentLauncher.openMiuiOtherPermissionsSettings(context) }
                    )
                }

                // Blocked Zones Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.dashboard_zones_header),
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${uiState.preferences.zones.size} total • $enabledZoneCount active",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onLaunchCalibration,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dashboard_add_zone_calibrate_button")
                        ) {
                            Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Calibrate")
                        }
                    }
                }

                if (uiState.preferences.zones.isEmpty()) {
                    item {
                        EmptyZonesCard(
                            onLaunchCalibration = onLaunchCalibration,
                            onAddDefaultHotspot = onAddDefaultHotspot
                        )
                    }
                } else {
                    items(uiState.preferences.zones, key = { it.id }) { zone ->
                        val swallowed = uiState.runtime.swallowedByZone[zone.id] ?: 0L
                        ZoneListItemCard(
                            zone = zone,
                            swallowedCount = swallowed,
                            onToggle = { enabled -> onToggleZone(zone.id, enabled) },
                            onEdit = { editingZone = zone },
                            onDelete = { onDeleteZone(zone.id) }
                        )
                    }
                }

                // Honest System Limitations Notice
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Known Android Platform Limitations",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Android prevents app overlays from covering the system status bar, notification shade, or system permission dialogs. Ghost touches are still emitted by the display hardware, but these overlays intercept and swallow them before they reach apps underneath.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingZone?.let { zoneToEdit ->
        EditZoneDialog(
            zone = zoneToEdit,
            screenWidthPx = uiState.screenGeometry.portraitWidthPx,
            screenHeightPx = uiState.screenGeometry.portraitHeightPx,
            onDismiss = { editingZone = null },
            onSave = { updated ->
                onSaveZone(updated)
                editingZone = null
            }
        )
    }
}

@Composable
private fun ShieldMasterCard(
    isActive: Boolean,
    isServiceRunning: Boolean,
    activeOverlayCount: Int,
    enabledZoneCount: Int,
    debugOverlayEnabled: Boolean,
    overlayPermissionGranted: Boolean,
    onToggleBlocker: (Boolean) -> Unit,
    onLaunchCalibration: () -> Unit
) {
    val statusColors = LocalStatusColors.current
    val accentColor by animateColorAsState(
        targetValue = if (isActive) statusColors.success else MaterialTheme.colorScheme.outline,
        label = "shield_accent"
    )

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, accentColor.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) statusColors.successContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Blocker Shield Status",
                            tint = if (isActive) statusColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Column {
                        Text(
                            text = if (isActive) {
                                stringResource(R.string.dashboard_shield_active)
                            } else {
                                stringResource(R.string.dashboard_shield_inactive)
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when {
                                !overlayPermissionGranted -> "Overlay permission required"
                                isServiceRunning -> "$activeOverlayCount overlay(s) live • ${if (debugOverlayEnabled) "Debug Red" else "Invisible"}"
                                enabledZoneCount == 0 -> "No enabled zones yet"
                                else -> "$enabledZoneCount zone(s) ready to activate"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isActive) statusColors.success else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = isActive,
                    onCheckedChange = onToggleBlocker,
                    modifier = Modifier.testTag("dashboard_master_switch")
                )
            }

            Button(
                onClick = onLaunchCalibration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("dashboard_calibrate_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.dashboard_calibrate_cta),
                    style = MaterialTheme.typography.titleSmall
                )
            }
        }
    }
}

@Composable
private fun TestModeTelemetryCard(
    testModeEnabled: Boolean,
    zones: List<BlockZone>,
    swallowedByZone: Map<String, Long>,
    totalSwallowed: Long,
    lastRawX: Int?,
    lastRawY: Int?,
    onToggleTestMode: (Boolean) -> Unit,
    onResetCounts: () -> Unit
) {
    val statusColors = LocalStatusColors.current

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (testModeEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingSwitchRow(
                icon = Icons.Filled.TouchApp,
                title = stringResource(R.string.dashboard_test_mode_title),
                subtitle = stringResource(R.string.dashboard_test_mode_desc),
                checked = testModeEnabled,
                onCheckedChange = onToggleTestMode,
                tag = "dashboard_test_mode_switch"
            )

            AnimatedVisibility(visible = testModeEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL SWALLOWED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$totalSwallowed",
                                style = MonoMetricLarge,
                                color = if (totalSwallowed > 0L) statusColors.danger else MaterialTheme.colorScheme.primary
                            )
                            if (lastRawX != null && lastRawY != null) {
                                Text(
                                    text = "Last hit: X=$lastRawX, Y=$lastRawY",
                                    style = MonoCoordinateStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onResetCounts,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("dashboard_reset_counts_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.dashboard_reset_counts))
                        }
                    }

                    if (zones.isEmpty()) {
                        Text(
                            text = "Add or calibrate a zone, then turn the shield ON to watch live swallowed touches per overlay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            zones.forEach { zone ->
                                val count = swallowedByZone[zone.id] ?: 0L
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = zone.label,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "X:${zone.centerX}  Y:${zone.centerY}  R:${zone.radiusPx}px",
                                                style = MonoCoordinateStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (count > 0L) statusColors.dangerContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "$count blocked",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (count > 0L) statusColors.danger
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionsHealthCard(
    uiState: MainUiState,
    onFixOverlay: () -> Unit,
    onFixNotifications: () -> Unit,
    onFixBattery: () -> Unit,
    onFixMiuiAutostart: () -> Unit,
    onFixMiuiPopup: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.dashboard_permissions_header),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            PermissionStatusRow(
                label = "Display over other apps",
                granted = uiState.permissions.overlayGranted,
                onFix = onFixOverlay,
                tag = "fix_overlay_permission"
            )
            PermissionStatusRow(
                label = "Notifications (Foreground Service)",
                granted = uiState.permissions.notificationGranted,
                onFix = onFixNotifications,
                tag = "fix_notification_permission"
            )
            PermissionStatusRow(
                label = "Ignore battery optimizations",
                granted = uiState.permissions.batteryOptimizationIgnored,
                onFix = onFixBattery,
                tag = "fix_battery_permission"
            )

            if (uiState.permissions.isMiuiDevice) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PermissionStatusRow(
                    label = "MIUI Autostart",
                    granted = uiState.preferences.miuiAutostartConfirmed,
                    onFix = onFixMiuiAutostart,
                    fixLabel = "Open",
                    tag = "fix_miui_autostart"
                )
                PermissionStatusRow(
                    label = "MIUI Background Pop-ups",
                    granted = uiState.preferences.miuiPopupConfirmed,
                    onFix = onFixMiuiPopup,
                    fixLabel = "Open",
                    tag = "fix_miui_popup"
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusRow(
    label: String,
    granted: Boolean,
    onFix: () -> Unit,
    fixLabel: String = "Fix",
    tag: String
) {
    val statusColors = LocalStatusColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = if (granted) "Granted" else "Action needed",
                tint = if (granted) statusColors.success else statusColors.warning,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (granted) {
            Text(
                text = "OK",
                style = MaterialTheme.typography.labelMedium,
                color = statusColors.success,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        } else {
            TextButton(
                onClick = onFix,
                modifier = Modifier.testTag(tag)
            ) {
                Text(fixLabel)
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun ZoneListItemCard(
    zone: BlockZone,
    swallowedCount: Long,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = LocalStatusColors.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_zone_card_${zone.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (zone.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = zone.label,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (swallowedCount > 0L) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColors.dangerContainer
                        ) {
                            Text(
                                text = "$swallowedCount hit",
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColors.danger,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "X:${zone.centerX}  Y:${zone.centerY}  R:${zone.radiusPx}px (${zone.radiusPx * 2}×${zone.radiusPx * 2})",
                    style = MonoCoordinateStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = zone.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.testTag("dashboard_zone_toggle_${zone.id}")
            )
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("dashboard_zone_edit_${zone.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit zone",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("dashboard_zone_delete_${zone.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete zone",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun EmptyZonesCard(
    onLaunchCalibration: () -> Unit,
    onAddDefaultHotspot: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = "No Block Zones Configured",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Run the 15-second hands-off calibration to locate faulty ghost-touch clusters automatically, or add the default Redmi 9 hotspot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAddDefaultHotspot,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_empty_add_default_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Default (150,327)")
                }
                Button(
                    onClick = onLaunchCalibration,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("dashboard_empty_calibrate_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Auto-Detect")
                }
            }
        }
    }
}
