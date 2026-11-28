package com.example.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BlockZone
import com.example.ui.theme.MonoCoordinateStyle
import kotlin.math.roundToInt

@Composable
fun EditZoneDialog(
    zone: BlockZone,
    screenWidthPx: Int,
    screenHeightPx: Int,
    onDismiss: () -> Unit,
    onSave: (BlockZone) -> Unit
) {
    var label by remember(zone.id) { mutableStateOf(zone.label) }
    var xText by remember(zone.id) { mutableStateOf(zone.centerX.toString()) }
    var yText by remember(zone.id) { mutableStateOf(zone.centerY.toString()) }
    var radiusPx by remember(zone.id) { mutableIntStateOf(zone.radiusPx) }

    val parsedX = xText.toIntOrNull()
    val parsedY = yText.toIntOrNull()
    val isValid = parsedX != null && parsedY != null && label.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Block Zone",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Zone Label") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_zone_label_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = xText,
                        onValueChange = { input -> xText = input.filter { it.isDigit() } },
                        label = { Text("Center X (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_zone_x_input")
                    )
                    OutlinedTextField(
                        value = yText,
                        onValueChange = { input -> yText = input.filter { it.isDigit() } },
                        label = { Text("Center Y (px)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_zone_y_input")
                    )
                }

                Text(
                    text = "Screen portrait bounds: 0..$screenWidthPx × 0..$screenHeightPx px",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Block Radius",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "$radiusPx px (${radiusPx * 2}×${radiusPx * 2})",
                            style = MonoCoordinateStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = radiusPx.toFloat(),
                        onValueChange = { radiusPx = it.roundToInt() },
                        valueRange = BlockZone.MIN_RADIUS_PX.toFloat()..BlockZone.MAX_RADIUS_PX.toFloat(),
                        modifier = Modifier.testTag("edit_zone_radius_slider")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeX = (parsedX ?: zone.centerX).coerceIn(0, screenWidthPx)
                    val safeY = (parsedY ?: zone.centerY).coerceIn(0, screenHeightPx)
                    onSave(
                        zone.copy(
                            label = label.trim(),
                            centerX = safeX,
                            centerY = safeY,
                            radiusPx = radiusPx.coerceIn(
                                BlockZone.MIN_RADIUS_PX,
                                BlockZone.MAX_RADIUS_PX
                            ),
                            calibrationWidthPx = screenWidthPx,
                            calibrationHeightPx = screenHeightPx
                        )
                    )
                },
                enabled = isValid,
                modifier = Modifier.testTag("edit_zone_save_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("edit_zone_cancel_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
