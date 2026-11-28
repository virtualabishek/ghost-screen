package com.example.ui.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.example.data.AppPreferences
import com.example.ui.theme.LocalStatusColors
import com.example.util.PermissionStatus
import com.example.util.SettingsIntentLauncher

private data class OnboardingStepItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val isCompleted: Boolean,
    val isManualConfirmation: Boolean,
    val primaryActionLabel: String,
    val onPrimaryAction: () -> Unit,
    val onManualConfirm: (() -> Unit)? = null
)

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    preferences: AppPreferences,
    isRevisit: Boolean,
    onRefreshPermissions: () -> Unit,
    onConfirmMiuiAutostart: () -> Unit,
    onConfirmMiuiPopup: () -> Unit,
    onConfirmMiuiRecents: () -> Unit,
    onCompleteAndCalibrate: () -> Unit,
    onCompleteToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val statusColors = LocalStatusColors.current
    var askedNotificationOnce by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        askedNotificationOnce = true
        onRefreshPermissions()
    }

    // Automatically re-check all system permissions whenever the user returns from Settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onRefreshPermissions()
    }

    val steps = buildList {
        add(
            OnboardingStepItem(
                id = "overlay",
                title = stringResource(R.string.onboarding_step_overlay_title),
                description = stringResource(R.string.onboarding_step_overlay_desc),
                icon = Icons.Filled.Layers,
                isCompleted = permissions.overlayGranted,
                isManualConfirmation = false,
                primaryActionLabel = stringResource(R.string.onboarding_action_open_settings),
                onPrimaryAction = {
                    SettingsIntentLauncher.openOverlayPermissionSettings(context)
                }
            )
        )
        add(
            OnboardingStepItem(
                id = "notifications",
                title = stringResource(R.string.onboarding_step_notifications_title),
                description = stringResource(R.string.onboarding_step_notifications_desc),
                icon = Icons.Filled.NotificationsActive,
                isCompleted = permissions.notificationGranted,
                isManualConfirmation = false,
                primaryActionLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationOnce) {
                    stringResource(R.string.onboarding_action_grant_permission)
                } else {
                    stringResource(R.string.onboarding_action_open_settings)
                },
                onPrimaryAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationOnce) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        SettingsIntentLauncher.openNotificationSettings(context)
                    }
                }
            )
        )
        add(
            OnboardingStepItem(
                id = "battery",
                title = stringResource(R.string.onboarding_step_battery_title),
                description = stringResource(R.string.onboarding_step_battery_desc),
                icon = Icons.Filled.BatteryChargingFull,
                isCompleted = permissions.batteryOptimizationIgnored,
                isManualConfirmation = false,
                primaryActionLabel = stringResource(R.string.onboarding_action_open_settings),
                onPrimaryAction = {
                    SettingsIntentLauncher.openBatteryOptimizationSettings(context)
                }
            )
        )

        if (permissions.isMiuiDevice) {
            add(
                OnboardingStepItem(
                    id = "miui_autostart",
                    title = stringResource(R.string.onboarding_step_miui_autostart_title),
                    description = stringResource(R.string.onboarding_step_miui_autostart_desc),
                    icon = Icons.Filled.PlayCircle,
                    isCompleted = preferences.miuiAutostartConfirmed,
                    isManualConfirmation = true,
                    primaryActionLabel = stringResource(R.string.onboarding_action_open_settings),
                    onPrimaryAction = {
                        SettingsIntentLauncher.openMiuiAutostartSettings(context)
                    },
                    onManualConfirm = onConfirmMiuiAutostart
                )
            )
            add(
                OnboardingStepItem(
                    id = "miui_popup",
                    title = stringResource(R.string.onboarding_step_miui_popup_title),
                    description = stringResource(R.string.onboarding_step_miui_popup_desc),
                    icon = Icons.Filled.Tune,
                    isCompleted = preferences.miuiPopupConfirmed,
                    isManualConfirmation = true,
                    primaryActionLabel = stringResource(R.string.onboarding_action_open_settings),
                    onPrimaryAction = {
                        SettingsIntentLauncher.openMiuiOtherPermissionsSettings(context)
                    },
                    onManualConfirm = onConfirmMiuiPopup
                )
            )
            add(
                OnboardingStepItem(
                    id = "miui_recents",
                    title = stringResource(R.string.onboarding_step_miui_recents_title),
                    description = stringResource(R.string.onboarding_step_miui_recents_desc),
                    icon = Icons.Filled.Lock,
                    isCompleted = preferences.miuiRecentsConfirmed,
                    isManualConfirmation = true,
                    primaryActionLabel = stringResource(R.string.onboarding_action_done),
                    onPrimaryAction = onConfirmMiuiRecents,
                    onManualConfirm = null
                )
            )
        }
    }

    val firstIncompleteIndex = steps.indexOfFirst { !it.isCompleted }
    val allStepsDone = firstIncompleteIndex == -1
    val completedCount = steps.count { it.isCompleted }
    val progress = if (steps.isEmpty()) 1f else completedCount.toFloat() / steps.size.toFloat()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = if (isRevisit) onCompleteToDashboard else onCompleteAndCalibrate,
                            enabled = allStepsDone,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("onboarding_continue_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = if (isRevisit) {
                                    stringResource(R.string.onboarding_action_finish)
                                } else {
                                    stringResource(R.string.onboarding_action_continue)
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null
                            )
                        }

                        if (allStepsDone && !isRevisit) {
                            TextButton(
                                onClick = onCompleteToDashboard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_skip_calibration_button")
                            ) {
                                Text(text = stringResource(R.string.onboarding_action_finish))
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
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
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    top = 56.dp,
                    bottom = 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.onboarding_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "$completedCount / ${steps.size} REQUIRED STEPS READY",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (allStepsDone) statusColors.success else MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.onboarding_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (permissions.isMiuiDevice) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusColors.warningContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Xiaomi / MIUI device detected — extra background survival steps are included below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = statusColors.warning,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (allStepsDone) statusColors.success else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }

                itemsIndexed(steps, key = { _, step -> step.id }) { index, step ->
                    val isUnlocked = step.isCompleted || index == firstIncompleteIndex
                    val isCurrent = index == firstIncompleteIndex

                    OnboardingStepCard(
                        stepNumber = index + 1,
                        step = step,
                        isUnlocked = isUnlocked,
                        isCurrent = isCurrent
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(
    stepNumber: Int,
    step: OnboardingStepItem,
    isUnlocked: Boolean,
    isCurrent: Boolean
) {
    val statusColors = LocalStatusColors.current
    val borderColor by animateColorAsState(
        targetValue = when {
            step.isCompleted -> statusColors.success.copy(alpha = 0.45f)
            isCurrent -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "step_border"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isUnlocked) 1f else 0.52f)
            .testTag("onboarding_step_${step.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrent) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                step.isCompleted -> statusColors.successContainer
                                isCurrent -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (step.isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = statusColors.success,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = step.icon,
                            contentDescription = null,
                            tint = if (isCurrent) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "STEP $stepNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                StatusPill(
                    text = when {
                        step.isCompleted && step.isManualConfirmation -> stringResource(R.string.onboarding_status_confirmed)
                        step.isCompleted -> stringResource(R.string.onboarding_status_granted)
                        step.isManualConfirmation -> stringResource(R.string.onboarding_status_pending)
                        else -> stringResource(R.string.onboarding_status_not_granted)
                    },
                    isSuccess = step.isCompleted
                )
            }

            Text(
                text = step.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isUnlocked && !step.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = step.onPrimaryAction,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("onboarding_action_${step.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (step.onManualConfirm == null && step.isManualConfirmation) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.OpenInNew
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(text = step.primaryActionLabel)
                    }

                    if (step.onManualConfirm != null) {
                        OutlinedButton(
                            onClick = step.onManualConfirm,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("onboarding_done_${step.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = statusColors.success
                            ),
                            border = BorderStroke(1.dp, statusColors.success.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = stringResource(R.string.onboarding_action_done))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, isSuccess: Boolean) {
    val statusColors = LocalStatusColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (isSuccess) statusColors.successContainer else statusColors.dangerContainer
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSuccess) statusColors.success else statusColors.danger,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
