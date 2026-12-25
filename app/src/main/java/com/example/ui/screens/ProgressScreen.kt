package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateKeyUtils
import com.example.data.WorkoutLog
import com.example.ui.PulseDashboardData
import com.example.data.UserProfile
import com.example.ui.DailyTrendPoint
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricBentoCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import com.example.ui.icons.PulseIcons

@Composable
fun ProgressScreen(
    data: PulseDashboardData,
    userEmail: String?,
    workoutStreak: Int,
    trends: List<DailyTrendPoint>,
    onToggleVoiceCoach: (Boolean) -> Unit,
    onSaveGoals: (String, Int, Int, Int, Int, Int, Int, Boolean) -> Unit,
    onDeleteWorkoutLog: (String) -> Unit,
    onOpenRestTimer: () -> Unit,
    onOpenWaterReminderSettings: () -> Unit,
    onOpenSleepReminders: () -> Unit,
    onPinWidget: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showGoalsDialog by remember { mutableStateOf(false) }
    var pendingDeleteLog by remember { mutableStateOf<WorkoutLog?>(null) }

    val totalWorkouts = data.workoutLogs.size
    val totalMinutes = remember(data.workoutLogs) {
        (data.workoutLogs.sumOf { it.durationSeconds } / 60L).toInt()
    }
    val totalBurned = remember(data.workoutLogs) {
        data.workoutLogs.sumOf { it.caloriesBurned }.toInt()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Progress",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Workouts, burn trends & daily coach settings",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showGoalsDialog = true },
                        modifier = Modifier.testTag("edit_goals_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Edit daily goals",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // 2x2 KPI Bento Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBentoCard(
                            label = "Current Streak",
                            value = "$workoutStreak",
                            unit = "days",
                            icon = PulseIcons.Rounded.Whatshot,
                            tint = SolarAmber,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBentoCard(
                            label = "Workouts Done",
                            value = "$totalWorkouts",
                            unit = "sessions",
                            icon = PulseIcons.Rounded.FitnessCenter,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricBentoCard(
                            label = "Active Time",
                            value = "$totalMinutes",
                            unit = "min",
                            icon = PulseIcons.Rounded.Schedule,
                            tint = VitalityTeal,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBentoCard(
                            label = "Workout Burn",
                            value = "$totalBurned",
                            unit = "kcal",
                            icon = PulseIcons.Rounded.LocalFireDepartment,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7-Day Active Minutes & Calories Burned Chart
            item {
                WeeklyBarChartCard(
                    title = "7-Day Calories Burned",
                    subtitle = "Combined home workouts & logged activities",
                    points = trends,
                    valueSelector = { it.caloriesBurned },
                    unit = "kcal",
                    barColor = MaterialTheme.colorScheme.primary
                )
            }

            // 7-Day Steps Chart
            item {
                WeeklyBarChartCard(
                    title = "7-Day Steps",
                    subtitle = "Goal: ${data.profile.dailyStepsGoal} steps/day",
                    points = trends,
                    valueSelector = { it.steps },
                    unit = "steps",
                    barColor = VitalityTeal
                )
            }

            // 7-Day Habit Completion Chart
            item {
                WeeklyBarChartCard(
                    title = "7-Day Habit Consistency",
                    subtitle = "Completed lifestyle rituals per day",
                    points = trends,
                    valueSelector = { it.habitsCompleted },
                    unit = "done",
                    barColor = SolarAmber
                )
            }

            // Coach & Timer Settings Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                PulseIcons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = VitalityTeal,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Voice Coaching", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Spoken cues, countdowns & rest alerts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = data.profile.voiceCoachEnabled,
                                onCheckedChange = onToggleVoiceCoach,
                                modifier = Modifier.testTag("settings_voice_coach_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenRestTimer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("progress_rest_timer_button")
                            ) {
                                Icon(PulseIcons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Rest Timer", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { showGoalsDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Goals", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenWaterReminderSettings,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("progress_water_reminder_button")
                        ) {
                            Icon(PulseIcons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (data.profile.waterReminderEnabled) {
                                    "Water Reminders (Every ${data.profile.waterReminderIntervalMinutes}m)"
                                } else {
                                    "Set Up Water Reminders"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenSleepReminders,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("progress_sleep_reminder_button")
                            ) {
                                Icon(PulseIcons.Rounded.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sleep & Wake", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = onPinWidget,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("progress_pin_widget_button")
                            ) {
                                Icon(PulseIcons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Widget", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Recent Workout History
            item {
                SectionHeader(title = "Workout History (${data.workoutLogs.size})")
            }

            if (data.workoutLogs.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = PulseIcons.Rounded.FitnessCenter,
                        title = "No workouts logged yet",
                        subtitle = "Complete your first guided routine to see it recorded here with calories burned."
                    )
                }
            } else {
                items(data.workoutLogs.take(20), key = { it.id }) { log ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        PulseIcons.Rounded.FitnessCenter,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    log.routineTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${DateKeyUtils.displayDate(log.dateKey)} · ${DateKeyUtils.formatDuration(log.durationSeconds.toInt())} · ${log.caloriesBurned} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { pendingDeleteLog = log }) {
                                Icon(
                                    PulseIcons.Rounded.DeleteOutline,
                                    contentDescription = "Delete workout log",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Account Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                data.profile.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                userEmail ?: "Signed in with Google",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                PulseIcons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Sign out")
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showGoalsDialog) {
        GoalsDialog(
            profile = data.profile,
            onDismiss = { showGoalsDialog = false },
            onSave = { name, kcal, min, weekly, rest, stepsGoal, waterGoal, voice ->
                onSaveGoals(name, kcal, min, weekly, rest, stepsGoal, waterGoal, voice)
                showGoalsDialog = false
            }
        )
    }

    pendingDeleteLog?.let { log ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLog = null },
            title = { Text("Remove workout log?") },
            text = { Text("Delete \"${log.routineTitle}\" (${log.caloriesBurned} kcal) from your workout history?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteWorkoutLog(log.id)
                        pendingDeleteLog = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteLog = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun WeeklyBarChartCard(
    title: String,
    subtitle: String,
    points: List<DailyTrendPoint>,
    valueSelector: (DailyTrendPoint) -> Int,
    unit: String,
    barColor: Color
) {
    val maxVal = (points.maxOfOrNull(valueSelector) ?: 0).coerceAtLeast(1)
    val totalVal = points.sumOf(valueSelector)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "$totalVal $unit",
                    style = MaterialTheme.typography.titleSmall,
                    color = barColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(18.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                if (points.isEmpty()) return@Canvas
                val slotWidth = size.width / points.size
                val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)

                points.forEachIndexed { idx, point ->
                    val v = valueSelector(point)
                    val cx = slotWidth * idx + slotWidth / 2f
                    val left = cx - barWidth / 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = corner
                    )
                    if (v > 0) {
                        val frac = (v.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        val h = size.height * frac
                        drawRoundRect(
                            color = barColor,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barWidth, h),
                            cornerRadius = corner
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                points.forEach { point ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = point.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Int, Int, Boolean) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var kcal by remember { mutableStateOf(profile.dailyCalorieGoal.toString()) }
    var minutes by remember { mutableStateOf(profile.dailyWorkoutMinutesGoal.toString()) }
    var weekly by remember { mutableStateOf(profile.weeklyWorkoutsGoal.toString()) }
    var rest by remember { mutableStateOf(profile.restTimerSeconds.toString()) }
    var stepsGoal by remember { mutableStateOf(profile.dailyStepsGoal.toString()) }
    var waterGoal by remember { mutableStateOf(profile.dailyWaterGoalGlasses.toString()) }
    var voice by remember { mutableStateOf(profile.voiceCoachEnabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily Goals & Coach") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kcal,
                    onValueChange = { kcal = it.filter(Char::isDigit).take(4) },
                    label = { Text("Daily calorie goal (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = minutes,
                    onValueChange = { minutes = it.filter(Char::isDigit).take(3) },
                    label = { Text("Daily active minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weekly,
                    onValueChange = { weekly = it.filter(Char::isDigit).take(2) },
                    label = { Text("Weekly workouts target") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rest,
                    onValueChange = { rest = it.filter(Char::isDigit).take(3) },
                    label = { Text("Default rest timer (seconds)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stepsGoal,
                    onValueChange = { stepsGoal = it.filter(Char::isDigit).take(5) },
                    label = { Text("Daily steps goal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = waterGoal,
                    onValueChange = { waterGoal = it.filter(Char::isDigit).take(2) },
                    label = { Text("Daily water goal (glasses)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Voice coaching cues",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = voice, onCheckedChange = { voice = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim().ifBlank { "Athlete" },
                        (kcal.toIntOrNull() ?: 2000).coerceIn(800, 8000),
                        (minutes.toIntOrNull() ?: 30).coerceIn(5, 300),
                        (weekly.toIntOrNull() ?: 5).coerceIn(1, 14),
                        (rest.toIntOrNull() ?: 45).coerceIn(10, 600),
                        (stepsGoal.toIntOrNull() ?: 8000).coerceIn(1000, 50000),
                        (waterGoal.toIntOrNull() ?: 8).coerceIn(1, 30),
                        voice
                    )
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_goals_button")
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
