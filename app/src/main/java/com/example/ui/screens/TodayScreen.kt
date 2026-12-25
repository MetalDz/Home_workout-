package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CalorieEntryType
import com.example.data.DateKeyUtils
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HabitCheck
import com.example.ui.PulseDashboardData
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutRoutine
import com.example.sensor.StepSensorState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PulseAsyncImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.SleepWakeCard
import com.example.ui.components.StepsAndWaterSection
import com.example.ui.components.habitCategoryColor
import com.example.ui.components.habitCategoryIcon
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import java.util.Calendar
import com.example.ui.icons.PulseIcons

@Composable
fun TodayScreen(
    data: PulseDashboardData,
    todayKey: String = DateKeyUtils.todayKey(),
    workoutStreak: Int,
    sensorState: StepSensorState,
    onRequestStepPermission: () -> Unit,
    onOpenManualSteps: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onOpenWaterReminderSettings: () -> Unit,
    onOpenSleepReminders: () -> Unit,
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    onOpenRestTimer: () -> Unit,
    onNavigateWorkouts: () -> Unit,
    onNavigateCalories: () -> Unit,
    onNavigateHabits: () -> Unit,
    onHabitQuickStep: (Habit, Int) -> Unit,
    onLoadStarterHabits: () -> Unit,
    onOpenCoach: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember(todayKey) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val firstName = remember(data.profile.displayName) {
        data.profile.displayName.trim().substringBefore(" ").ifBlank { "Athlete" }
    }
    val featuredRoutine = WorkoutCatalog.routines.first()
    val secondaryRoutines = remember { WorkoutCatalog.routines.drop(1) }

    val todaySummary = remember(
        data.calorieLogs,
        data.workoutLogs,
        data.habitChecks,
        data.dailyActivities,
        todayKey
    ) {
        var consumed = 0L
        var burnedManual = 0L
        val mealWire = CalorieEntryType.MEAL.wireValue
        val burnWire = CalorieEntryType.BURN.wireValue
        for (log in data.calorieLogs) {
            if (log.dateKey == todayKey) {
                if (log.entryType == mealWire) consumed += log.calories
                else if (log.entryType == burnWire) burnedManual += log.calories
            }
        }
        var burnedWorkouts = 0L
        var durationSec = 0L
        for (log in data.workoutLogs) {
            if (log.dateKey == todayKey) {
                burnedWorkouts += log.caloriesBurned
                durationSec += log.durationSeconds
            }
        }
        var habitsDone = 0
        val habitMap = HashMap<String, HabitCheck>()
        for (check in data.habitChecks) {
            if (check.dateKey == todayKey) {
                habitMap[check.habitId] = check
                if (check.completed) habitsDone++
            }
        }
        val activity = data.dailyActivities.firstOrNull { it.dateKey == todayKey }
        TodaySummary(
            consumedToday = consumed.toInt(),
            burnedToday = (burnedWorkouts + burnedManual).toInt(),
            todayMinutes = (durationSec / 60L).toInt(),
            habitsDone = habitsDone,
            habitMap = habitMap,
            activitySteps = (activity?.stepsCount ?: 0L).toInt(),
            waterGlasses = (activity?.waterGlasses ?: 0L).toInt()
        )
    }
    val burnedToday = todaySummary.burnedToday
    val goalCal = data.profile.dailyCalorieGoal.toInt().coerceAtLeast(800)
    val remainingCal = (goalCal - todaySummary.consumedToday + burnedToday).coerceAtLeast(0)
    val todayMinutes = todaySummary.todayMinutes
    val habitsDone = todaySummary.habitsDone
    val habitMap = todaySummary.habitMap
    val todaySteps = maxOf(todaySummary.activitySteps, sensorState.totalTodaySteps)
    val todayWaterGlasses = todaySummary.waterGlasses

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Greeting & Streak Pill
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = DateKeyUtils.displayDate(todayKey).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$greeting, $firstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = PulseIcons.Rounded.Whatshot,
                                contentDescription = "Workout streak",
                                tint = SolarAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "$workoutStreak d",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Quick Stats Strip: Calories Left, Active Min, Rest Timer
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onNavigateCalories)
                            .testTag("today_calories_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    PulseIcons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Calories Left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "$remainingCal",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "$burnedToday burned",
                                style = MaterialTheme.typography.labelSmall,
                                color = VitalityTeal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onNavigateWorkouts)
                            .testTag("today_active_minutes_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    PulseIcons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = VitalityTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Active Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "$todayMinutes min",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "Goal ${data.profile.dailyWorkoutMinutesGoal} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(0.86f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onOpenRestTimer)
                            .testTag("today_rest_timer_button"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Icon(
                                PulseIcons.Rounded.Timer,
                                contentDescription = "Open rest timer",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${data.profile.restTimerSeconds}s",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1
                            )
                            Text(
                                text = "Rest Timer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Lightweight AI Coach Check-In Card
            item {
                Surface(
                    onClick = onOpenCoach,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("today_coach_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = VitalityTeal.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = PulseIcons.Rounded.AutoAwesome,
                                    contentDescription = "Pulse Coach",
                                    tint = VitalityTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pulse Coach",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Check in on your day or ask for a workout",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VitalityTeal
                        ) {
                            Text(
                                text = "Ask",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Steps Counter & Water Intake / Reminder Cards
            item {
                StepsAndWaterSection(
                    stepsCount = todaySteps,
                    stepsGoal = data.profile.dailyStepsGoal.toInt(),
                    sensorState = sensorState,
                    waterGlasses = todayWaterGlasses,
                    waterGoalGlasses = data.profile.dailyWaterGoalGlasses.toInt(),
                    waterReminderEnabled = data.profile.waterReminderEnabled,
                    waterReminderIntervalMinutes = data.profile.waterReminderIntervalMinutes.toInt(),
                    onRequestStepPermission = onRequestStepPermission,
                    onOpenManualSteps = onOpenManualSteps,
                    onAdjustWater = onAdjustWater,
                    onOpenWaterReminderSettings = onOpenWaterReminderSettings
                )
            }

            // Sleep & Wake-Up Schedule Card
            item {
                SleepWakeCard(
                    profile = data.profile,
                    onClick = onOpenSleepReminders
                )
            }

            // Hero Daily Routine Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(252.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .clickable { onOpenRoutine(featuredRoutine) }
                        .testTag("today_featured_routine_card"),
                    shape = RoundedCornerShape(26.dp),
                    color = PlayerBg
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        PulseAsyncImage(
                            resId = featuredRoutine.imageRes,
                            contentDescription = featuredRoutine.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.38f to PlayerBg.copy(alpha = 0.38f),
                                        1.0f to PlayerBg.copy(alpha = 0.92f)
                                    )
                                )
                        )

                        // Top badges
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "TODAY'S ROUTINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                color = PlayerBg.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        PulseIcons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        PulseIcons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Demo + Voice",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Bottom info & CTA
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = featuredRoutine.title,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${featuredRoutine.estimatedMinutes} min · ${featuredRoutine.estimatedCalories} kcal · ${featuredRoutine.exercises.size} moves",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = { onStartRoutine(featuredRoutine) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("start_featured_workout_button")
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Start",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Daily Habits Quick Checklist
            item {
                SectionHeader(
                    title = "Daily Habits ($habitsDone/${data.habits.size})",
                    actionLabel = "View all",
                    onActionClick = onNavigateHabits
                )
            }

            if (data.habits.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Check,
                        title = "Build healthier daily rituals",
                        subtitle = "Track hydration, sleep, movement, and mindfulness alongside your workouts.",
                        actionLabel = "Add Starter Habits",
                        onActionClick = onLoadStarterHabits
                    )
                }
            } else {
                items(data.habits.take(4), key = { it.id }) { habit ->
                    val check = habitMap[habit.id]
                    val current = (check?.progressCount ?: 0L).toInt()
                    val target = habit.targetCount.toInt().coerceAtLeast(1)
                    val completed = check?.completed == true || current >= target
                    val cat = HabitCategory.fromWire(habit.category)
                    val tint = habitCategoryColor(cat)

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                val next = if (target == 1) {
                                    if (completed) 0 else 1
                                } else {
                                    val step = if (target >= 1000) 1000 else 1
                                    (current + step).coerceAtMost(target)
                                }
                                onHabitQuickStep(habit, next)
                            }
                            .testTag("today_habit_item_${habit.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (completed) VitalityTeal.copy(alpha = 0.4f)
                            else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tint.copy(alpha = 0.14f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = habitCategoryIcon(cat),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (target == 1) {
                                        if (completed) "Completed today" else "Tap to mark done"
                                    } else {
                                        "$current / $target ${habit.unit}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (completed) VitalityTeal
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (completed) VitalityTeal
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Rounded.Check else Icons.Rounded.Add,
                                    contentDescription = if (completed) "Completed" else "Add progress",
                                    tint = if (completed) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // More Daily Routines Carousel
            item {
                SectionHeader(
                    title = "Quick Routines",
                    actionLabel = "All workouts",
                    onActionClick = onNavigateWorkouts
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(secondaryRoutines, key = { it.id }) { routine ->
                        Surface(
                            modifier = Modifier
                                .width(220.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenRoutine(routine) }
                                .testTag("routine_carousel_${routine.id}"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp)
                                ) {
                                    PulseAsyncImage(
                                        resId = routine.imageRes,
                                        contentDescription = routine.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Surface(
                                        color = PlayerBg.copy(alpha = 0.72f),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = routine.accentTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${routine.estimatedMinutes} min · ${routine.estimatedCalories} kcal · ${routine.difficulty}",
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
    }
}

private data class TodaySummary(
    val consumedToday: Int,
    val burnedToday: Int,
    val todayMinutes: Int,
    val habitsDone: Int,
    val habitMap: Map<String, HabitCheck>,
    val activitySteps: Int,
    val waterGlasses: Int
)
