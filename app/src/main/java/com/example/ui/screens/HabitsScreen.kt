package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateKeyUtils
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HabitCheck
import com.example.ui.PulseDashboardData
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SleepWakeCard
import com.example.ui.components.WaterHydrationBannerCard
import com.example.ui.components.habitCategoryColor
import com.example.ui.components.habitCategoryIcon
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import com.example.ui.icons.PulseIcons

@Composable
fun HabitsScreen(
    data: PulseDashboardData,
    selectedDateKey: String,
    todayKey: String = DateKeyUtils.todayKey(),
    onSelectDate: (String) -> Unit,
    computeStreak: (String, List<HabitCheck>) -> Int,
    onUpdateProgress: (Habit, String, Int) -> Unit,
    onAddHabit: (String, HabitCategory, Int, String, String?) -> Unit,
    onUpdateHabit: (String, String, HabitCategory, Int, String, String?) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onLoadStarterHabits: () -> Unit,
    onAdjustTodayWater: (Int) -> Unit,
    onOpenWaterReminderSettings: () -> Unit,
    onOpenSleepReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf<HabitCategory?>(null) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var pendingDeleteHabit by remember { mutableStateOf<Habit?>(null) }

    val weekKeys = remember(todayKey) { DateKeyUtils.lastNDays(7, todayKey) }
    val completedByDay = remember(data.habitChecks) {
        val counts = HashMap<String, Int>()
        for (c in data.habitChecks) {
            if (c.completed) {
                counts[c.dateKey] = (counts[c.dateKey] ?: 0) + 1
            }
        }
        counts
    }
    val dayChecks = remember(data.habitChecks, selectedDateKey) {
        val map = HashMap<String, HabitCheck>()
        for (c in data.habitChecks) {
            if (c.dateKey == selectedDateKey) {
                map[c.habitId] = c
            }
        }
        map
    }
    val streaksByHabit = remember(data.habits, data.habitChecks, todayKey) {
        val completedByHabit = HashMap<String, HashSet<String>>()
        for (c in data.habitChecks) {
            if (c.completed) {
                completedByHabit.getOrPut(c.habitId) { HashSet() }.add(c.dateKey)
            }
        }
        val result = HashMap<String, Int>(data.habits.size)
        for (h in data.habits) {
            val days = completedByHabit[h.id]
            result[h.id] = if (days.isNullOrEmpty()) 0 else DateKeyUtils.computeStreak(days, todayKey)
        }
        result
    }
    val todayWater = remember(data.dailyActivities, todayKey) {
        (data.dailyActivities.firstOrNull { it.dateKey == todayKey }?.waterGlasses ?: 0L).toInt()
    }
    val completedCount = remember(data.habits, dayChecks) {
        var done = 0
        for (h in data.habits) {
            val c = dayChecks[h.id]
            if (c?.completed == true || (c?.progressCount ?: 0L) >= h.targetCount) done++
        }
        done
    }
    val totalCount = data.habits.size
    val score = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val filteredHabits = remember(data.habits, selectedCategory) {
        if (selectedCategory == null) data.habits
        else data.habits.filter { it.category == selectedCategory?.wireValue }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column {
                        Text(
                            text = "Lifestyle Habits",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Small daily wins that elevate sleep, energy & health",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Lifestyle Consistency Score Card + 7-Day Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressRing(
                                    progress = score,
                                    color = VitalityTeal,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                    strokeWidth = 10.dp,
                                    modifier = Modifier.size(86.dp)
                                ) {
                                    Text(
                                        text = "${(score * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Spacer(Modifier.width(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DateKeyUtils.displayDate(selectedDateKey),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$completedCount of $totalCount habits completed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = when {
                                            totalCount == 0 -> "Add your first daily habit to begin."
                                            completedCount == totalCount -> "Perfect day! Every ritual complete."
                                            completedCount > 0 -> "Great momentum — keep stacking wins."
                                            else -> "Start with one quick win right now."
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VitalityTeal
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // 7-day strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                weekKeys.forEach { key ->
                                    val selected = key == selectedDateKey
                                    val doneForDay = completedByDay[key] ?: 0
                                    val hasAll = totalCount > 0 && doneForDay >= totalCount
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectDate(key) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.onBackground
                                        else Color.Transparent
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = DateKeyUtils.dayAbbrev(key),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                color = if (selected) MaterialTheme.colorScheme.background.copy(alpha = 0.75f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = DateKeyUtils.dayNumber(key),
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                color = if (selected) MaterialTheme.colorScheme.background
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            hasAll -> VitalityTeal
                                                            doneForDay > 0 -> SolarAmber
                                                            else -> MaterialTheme.colorScheme.outline
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Water Hydration & Reminder Card
                item {
                    WaterHydrationBannerCard(
                        waterGlasses = todayWater,
                        waterGoalGlasses = data.profile.dailyWaterGoalGlasses.toInt(),
                        reminderEnabled = data.profile.waterReminderEnabled,
                        intervalMinutes = data.profile.waterReminderIntervalMinutes.toInt(),
                        startHour = data.profile.waterReminderStartHour.toInt(),
                        endHour = data.profile.waterReminderEndHour.toInt(),
                        onAddGlass = { onAdjustTodayWater((todayWater + 1).coerceAtMost(50)) },
                        onOpenReminderSettings = onOpenWaterReminderSettings
                    )
                }

                // Sleep & Wake-Up Schedule Card
                item {
                    SleepWakeCard(
                        profile = data.profile,
                        onClick = onOpenSleepReminders
                    )
                }

                // Category filter chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                        items(HabitCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                if (filteredHabits.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Check,
                            title = if (data.habits.isEmpty()) "Start your lifestyle tracker" else "No habits in this category",
                            subtitle = if (data.habits.isEmpty()) {
                                "Load our curated daily essentials or create your own custom routine habits."
                            } else {
                                "Tap the + button to add a habit here."
                            },
                            actionLabel = if (data.habits.isEmpty()) "Load 6 Starter Habits" else null,
                            onActionClick = if (data.habits.isEmpty()) onLoadStarterHabits else null
                        )
                    }
                } else {
                    items(filteredHabits, key = { it.id }) { habit ->
                        val check = dayChecks[habit.id]
                        val progress = (check?.progressCount ?: 0L).toInt()
                        val target = habit.targetCount.toInt().coerceAtLeast(1)
                        val completed = check?.completed == true || progress >= target
                        val streak = streaksByHabit[habit.id] ?: 0
                        val cat = HabitCategory.fromWire(habit.category)
                        val tint = habitCategoryColor(cat)
                        val step = if (target >= 1000) 1000 else 1

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (completed) VitalityTeal.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("habit_card_${habit.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = tint.copy(alpha = 0.14f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = habitCategoryIcon(cat),
                                                contentDescription = null,
                                                tint = tint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                habit.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (streak > 0) {
                                                Spacer(Modifier.width(6.dp))
                                                Icon(
                                                    PulseIcons.Rounded.Whatshot,
                                                    contentDescription = null,
                                                    tint = SolarAmber,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    "${streak}d",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SolarAmber,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (target == 1) {
                                                if (completed) "Done for the day" else cat.label
                                            } else {
                                                "$progress / $target ${habit.unit}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (completed) VitalityTeal else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!habit.note.isNullOrBlank()) {
                                            Text(
                                                text = habit.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingHabit = habit
                                            showHabitDialog = true
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit ${habit.title}",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { pendingDeleteHabit = habit }) {
                                        Icon(
                                            PulseIcons.Rounded.DeleteOutline,
                                            contentDescription = "Delete ${habit.title}",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (progress.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (completed) VitalityTeal else tint,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    if (target == 1) {
                                        Surface(
                                            onClick = { onUpdateProgress(habit, selectedDateKey, if (completed) 0 else 1) },
                                            shape = RoundedCornerShape(50),
                                            color = if (completed) VitalityTeal else MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = if (completed) Color.White else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    if (completed) "Done" else "Mark",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (completed) Color.White else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onUpdateProgress(habit, selectedDateKey, (progress - step).coerceAtLeast(0)) }
                                            ) {
                                                Icon(PulseIcons.Rounded.Remove, contentDescription = "Decrease ${habit.title}")
                                            }
                                            IconButton(
                                                onClick = { onUpdateProgress(habit, selectedDateKey, (progress + step).coerceAtMost(target)) }
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Increase ${habit.title}", tint = tint)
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

        FloatingActionButton(
            onClick = {
                editingHabit = null
                showHabitDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_habit_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add habit")
        }
    }

    if (showHabitDialog) {
        HabitDialog(
            initial = editingHabit,
            onDismiss = { showHabitDialog = false },
            onSave = { title, category, target, unit, note ->
                val targetHabit = editingHabit
                if (targetHabit != null) {
                    onUpdateHabit(targetHabit.id, title, category, target, unit, note)
                } else {
                    onAddHabit(title, category, target, unit, note)
                }
                showHabitDialog = false
            }
        )
    }

    pendingDeleteHabit?.let { habit ->
        AlertDialog(
            onDismissRequest = { pendingDeleteHabit = null },
            title = { Text("Delete habit?") },
            text = { Text("Remove \"${habit.title}\" and its tracking entries from your list?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHabit(habit.id)
                        pendingDeleteHabit = null
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteHabit = null },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HabitDialog(
    initial: Habit?,
    onDismiss: () -> Unit,
    onSave: (String, HabitCategory, Int, String, String?) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember {
        mutableStateOf(initial?.let { HabitCategory.fromWire(it.category) } ?: HabitCategory.HYDRATION)
    }
    var targetText by remember { mutableStateOf(initial?.targetCount?.toString() ?: "1") }
    var unit by remember { mutableStateOf(initial?.unit ?: "done") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Lifestyle Habit" else "Edit Habit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80); error = null },
                    label = { Text("Habit name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("habit_title_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HabitCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = {
                                Text(
                                    option.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit).take(5); error = null },
                        label = { Text("Daily target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it.take(24) },
                        label = { Text("Unit") },
                        placeholder = { Text("glasses") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Motivational cue (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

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
                    val cleanTitle = title.trim()
                    val target = targetText.toIntOrNull() ?: 0
                    when {
                        cleanTitle.isEmpty() -> error = "Please enter a habit name."
                        target !in 1..50000 -> error = "Target must be between 1 and 50,000."
                        else -> onSave(
                            cleanTitle,
                            category,
                            target,
                            unit.trim().ifBlank { "done" },
                            note.trim().ifEmpty { null }
                        )
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("save_habit_button")
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
