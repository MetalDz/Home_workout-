package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.sensor.StepSensorState
import com.example.ui.theme.SkyHydration
import com.example.ui.theme.VitalityTeal
import java.util.Locale
import com.example.ui.icons.PulseIcons

private const val ML_PER_GLASS = 250
private const val DEFAULT_STRIDE_CM = 76
private const val KCAL_PER_STEP_AT_DEFAULT_STRIDE = 0.04

@Composable
fun StepsAndWaterSection(
    stepsCount: Int,
    stepsGoal: Int,
    sensorState: StepSensorState,
    waterGlasses: Int,
    waterGoalGlasses: Int,
    waterReminderEnabled: Boolean,
    waterReminderIntervalMinutes: Int,
    onRequestStepPermission: () -> Unit,
    onOpenManualSteps: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onOpenWaterReminderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeStepsGoal = stepsGoal.coerceAtLeast(1000)
    val stepsProgress = (stepsCount.toFloat() / safeStepsGoal.toFloat()).coerceIn(0f, 1f)
    val strideCm = sensorState.strideCm.coerceIn(50, 110)
    val distanceKm = remember(stepsCount, strideCm) {
        String.format(Locale.US, "%.1f km", stepsCount * (strideCm / 100_000.0))
    }
    val stepKcal = (stepsCount * (KCAL_PER_STEP_AT_DEFAULT_STRIDE * (strideCm / DEFAULT_STRIDE_CM.toDouble()))).toInt()
    val badgeLabel = sensorState.badgeLabel
    val isLiveBadge = sensorState.isListening

    val safeWaterGoal = waterGoalGlasses.coerceAtLeast(1)
    val waterProgress = (waterGlasses.toFloat() / safeWaterGoal.toFloat()).coerceIn(0f, 1f)
    val totalMl = waterGlasses * ML_PER_GLASS

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Steps Tracker Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onOpenManualSteps)
                .testTag("today_steps_card"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = PulseIcons.AutoMirrored.Rounded.DirectionsWalk,
                            contentDescription = "Steps",
                            tint = VitalityTeal,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Steps",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isLiveBadge) {
                            VitalityTeal.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiveBadge) VitalityTeal
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                CircularProgressRing(
                    progress = stepsProgress,
                    color = VitalityTeal,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 9.dp,
                    modifier = Modifier.size(92.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "$stepsCount",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "/$safeStepsGoal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                val metricsText = buildString {
                    append("$distanceKm · $stepKcal kcal")
                    if (sensorState.paceStepsPerMin > 0) {
                        append(" · ${sensorState.paceStepsPerMin} spm")
                    }
                }
                Text(
                    text = metricsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))
                if (sensorState.sensorAvailable && sensorState.requiresActivityPermission && !sensorState.hasPermission) {
                    OutlinedButton(
                        onClick = onRequestStepPermission,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enable_step_sensor_button")
                    ) {
                        Text(
                            text = "Enable Sensor",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenManualSteps,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("log_steps_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Log Steps",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Water Intake & Reminder Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .testTag("today_water_card"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.WaterDrop,
                            contentDescription = "Water",
                            tint = SkyHydration,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Water",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (waterReminderEnabled) {
                            SkyHydration.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenWaterReminderSettings)
                    ) {
                        Text(
                            text = if (waterReminderEnabled) "${waterReminderIntervalMinutes}m" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (waterReminderEnabled) SkyHydration
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                CircularProgressRing(
                    progress = waterProgress,
                    color = SkyHydration,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 9.dp,
                    modifier = Modifier.size(92.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$waterGlasses/$safeWaterGoal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "glasses",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "$totalMl / ${safeWaterGoal * ML_PER_GLASS} ml",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onAdjustWater((waterGlasses - 1).coerceAtLeast(0)) },
                        enabled = waterGlasses > 0,
                        modifier = Modifier.testTag("water_minus_button")
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.Remove,
                            contentDescription = "Remove one glass of water"
                        )
                    }
                    IconButton(
                        onClick = onOpenWaterReminderSettings,
                        modifier = Modifier.testTag("water_reminder_settings_button")
                    ) {
                        Icon(
                            imageVector = if (waterReminderEnabled) {
                                PulseIcons.Rounded.NotificationsActive
                            } else {
                                PulseIcons.Rounded.NotificationsOff
                            },
                            contentDescription = "Water reminder settings",
                            tint = if (waterReminderEnabled) SkyHydration
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onAdjustWater((waterGlasses + 1).coerceAtMost(50)) },
                        modifier = Modifier.testTag("water_plus_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add one glass of water",
                            tint = SkyHydration
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WaterHydrationBannerCard(
    waterGlasses: Int,
    waterGoalGlasses: Int,
    reminderEnabled: Boolean,
    intervalMinutes: Int,
    startHour: Int,
    endHour: Int,
    onAddGlass: () -> Unit,
    onOpenReminderSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeGoal = waterGoalGlasses.coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SkyHydration.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, SkyHydration.copy(alpha = 0.30f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("habits_water_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = PulseIcons.Rounded.WaterDrop,
                contentDescription = null,
                tint = SkyHydration,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Water: $waterGlasses / $safeGoal glasses",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (reminderEnabled) {
                        "Reminders every ${intervalMinutes} min (${formatHour(startHour)}–${formatHour(endHour)})"
                    } else {
                        "Water reminders are off — tap bell to enable"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onOpenReminderSettings,
                modifier = Modifier.testTag("habits_water_bell_button")
            ) {
                Icon(
                    imageVector = if (reminderEnabled) {
                        PulseIcons.Rounded.NotificationsActive
                    } else {
                        PulseIcons.Rounded.NotificationsOff
                    },
                    contentDescription = "Water reminder settings",
                    tint = if (reminderEnabled) SkyHydration else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onAddGlass,
                modifier = Modifier.testTag("habits_water_add_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add one glass of water",
                    tint = SkyHydration
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualStepsDialog(
    currentSteps: Int,
    sensorState: StepSensorState,
    onDismiss: () -> Unit,
    onSave: (targetTotal: Int, strideCm: Int) -> Unit,
    onResetOffset: () -> Unit
) {
    var stepsText by remember { mutableStateOf(currentSteps.toString()) }
    var selectedStrideCm by remember { mutableIntStateOf(sensorState.strideCm) }
    var error by remember { mutableStateOf<String?>(null) }

    val previewSteps = stepsText.toIntOrNull() ?: currentSteps
    val previewKm = String.format(Locale.US, "%.2f km", previewSteps * (selectedStrideCm / 100_000.0))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Steps & Stride Settings") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Source: ${sensorState.source.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = VitalityTeal,
                            fontWeight = FontWeight.Bold
                        )
                        val offsetSign = if (sensorState.manualOffset > 0) "+" else ""
                        Text(
                            text = "Sensor: ${sensorState.sensorTodaySteps} · Manual offset: $offsetSign${sensorState.manualOffset}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Estimated distance: $previewKm",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                OutlinedTextField(
                    value = stepsText,
                    onValueChange = {
                        stepsText = it.filter(Char::isDigit).take(6)
                        error = null
                    },
                    label = { Text("Total steps today") },
                    supportingText = {
                        Text("Adjustments are saved as an offset so live steps keep counting.")
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_steps_input")
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(500, 1000, 2500).forEach { add ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                val base = stepsText.toIntOrNull() ?: currentSteps
                                stepsText = (base + add).coerceAtMost(200000).toString()
                                error = null
                            },
                            label = { Text("+$add") },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Stride length",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            68 to "Short (68 cm)",
                            76 to "Medium (76 cm)",
                            84 to "Tall (84 cm)"
                        ).forEach { (cm, label) ->
                            FilterChip(
                                selected = selectedStrideCm == cm,
                                onClick = { selectedStrideCm = cm },
                                label = { Text(label) },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("stride_chip_$cm")
                            )
                        }
                    }
                }

                if (sensorState.manualOffset != 0) {
                    OutlinedButton(
                        onClick = onResetOffset,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reset_manual_offset_button")
                    ) {
                        Text(
                            "Reset Manual Offset (Use Sensor Only)",
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = stepsText.toIntOrNull()
                    if (value == null || value !in 0..200000) {
                        error = "Enter a number between 0 and 200,000."
                    } else {
                        onSave(value, selectedStrideCm)
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_manual_steps_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaterReminderDialog(
    profile: UserProfile,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        enabled: Boolean,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int,
        dailyWaterGoalGlasses: Int
    ) -> Unit
) {
    var enabled by remember { mutableStateOf(profile.waterReminderEnabled) }
    var intervalMinutes by remember {
        mutableIntStateOf(profile.waterReminderIntervalMinutes.toInt().coerceIn(30, 360))
    }
    var startHour by remember {
        mutableIntStateOf(profile.waterReminderStartHour.toInt().coerceIn(0, 22))
    }
    var endHour by remember {
        mutableIntStateOf(profile.waterReminderEndHour.toInt().coerceIn(1, 23))
    }
    var goalGlasses by remember {
        mutableIntStateOf(profile.dailyWaterGoalGlasses.toInt().coerceIn(1, 30))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Water Reminders") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable reminders", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Receive gentle hydration alerts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            enabled = checked
                            if (checked && !hasNotificationPermission) {
                                onRequestNotificationPermission()
                            }
                        },
                        modifier = Modifier.testTag("water_reminder_enabled_switch")
                    )
                }

                if (enabled && !hasNotificationPermission) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Notification permission is needed to deliver reminders.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            TextButton(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Allow Notifications")
                            }
                        }
                    }
                }

                // Daily goal stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily goal", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "$goalGlasses glasses (${goalGlasses * ML_PER_GLASS} ml)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { goalGlasses = (goalGlasses - 1).coerceAtLeast(1) }) {
                            Icon(PulseIcons.Rounded.Remove, contentDescription = "Decrease water goal")
                        }
                        Text(
                            text = "$goalGlasses",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(onClick = { goalGlasses = (goalGlasses + 1).coerceAtMost(30) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase water goal")
                        }
                    }
                }

                // Interval selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Remind every", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120, 180).forEach { mins ->
                            FilterChip(
                                selected = intervalMinutes == mins,
                                onClick = { intervalMinutes = mins },
                                label = {
                                    Text(if (mins % 60 == 0) "${mins / 60}h" else "${mins}m")
                                },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                // Active window
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Start hour", style = MaterialTheme.typography.labelLarge)
                        Text(
                            formatHour(startHour),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SkyHydration
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { startHour = (startHour - 1).coerceAtLeast(0) }) {
                            Icon(PulseIcons.Rounded.Remove, contentDescription = "Earlier start hour")
                        }
                        IconButton(onClick = { startHour = (startHour + 1).coerceAtMost(endHour - 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Later start hour")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("End hour", style = MaterialTheme.typography.labelLarge)
                        Text(
                            formatHour(endHour),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SkyHydration
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { endHour = (endHour - 1).coerceAtLeast(startHour + 1) }) {
                            Icon(PulseIcons.Rounded.Remove, contentDescription = "Earlier end hour")
                        }
                        IconButton(onClick = { endHour = (endHour + 1).coerceAtMost(23) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Later end hour")
                        }
                    }
                }

                OutlinedButton(
                    onClick = onSendTestNotification,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("send_test_water_notification_button")
                ) {
                    Icon(
                        PulseIcons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Send Test Reminder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeEnd = endHour.coerceIn(1, 23)
                    val safeStart = startHour.coerceIn(0, (safeEnd - 1).coerceAtLeast(0))
                    onSave(enabled, intervalMinutes, safeStart, safeEnd, goalGlasses)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_water_reminder_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) { Text("Cancel") }
        }
    )
}

private fun formatHour(hour24: Int): String {
    val h = hour24.coerceIn(0, 23)
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}
