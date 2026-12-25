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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CalorieEntryType
import com.example.data.CalorieLog
import com.example.data.DateKeyUtils
import com.example.data.FoodPreset
import com.example.data.HabitAndFoodTemplates
import com.example.data.MealCategory
import com.example.ui.PulseDashboardData
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MacroProgressBar
import com.example.ui.components.PulseAsyncImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.IndigoSleep
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import com.example.ui.icons.PulseIcons

@Composable
fun CaloriesScreen(
    data: PulseDashboardData,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    onAddEntry: (CalorieEntryType, String, MealCategory, Int, Int, Int, Int) -> Unit,
    onUpdateEntry: (String, CalorieEntryType, String, MealCategory, Int, Int, Int, Int, String) -> Unit,
    onDeleteEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEntryDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<CalorieLog?>(null) }
    var pendingDeleteLog by remember { mutableStateOf<CalorieLog?>(null) }
    var prefillType by remember { mutableStateOf(CalorieEntryType.MEAL) }

    val daySummary = remember(data.calorieLogs, data.workoutLogs, selectedDateKey) {
        val logs = ArrayList<CalorieLog>()
        var consumedSum = 0L
        var manualBurnSum = 0L
        var proteinSum = 0L
        var carbsSum = 0L
        var fatSum = 0L
        val mealWire = CalorieEntryType.MEAL.wireValue
        val burnWire = CalorieEntryType.BURN.wireValue
        for (log in data.calorieLogs) {
            if (log.dateKey == selectedDateKey) {
                logs.add(log)
                if (log.entryType == mealWire) {
                    consumedSum += log.calories
                    proteinSum += log.proteinGrams
                    carbsSum += log.carbsGrams
                    fatSum += log.fatGrams
                } else if (log.entryType == burnWire) {
                    manualBurnSum += log.calories
                }
            }
        }
        var workoutBurnSum = 0L
        for (workout in data.workoutLogs) {
            if (workout.dateKey == selectedDateKey) {
                workoutBurnSum += workout.caloriesBurned
            }
        }
        CalorieDaySummary(
            dayLogs = logs,
            dayWorkoutBurn = workoutBurnSum.toInt(),
            consumed = consumedSum.toInt(),
            burned = (workoutBurnSum + manualBurnSum).toInt(),
            protein = proteinSum.toInt(),
            carbs = carbsSum.toInt(),
            fat = fatSum.toInt()
        )
    }
    val dayLogs = daySummary.dayLogs
    val dayWorkoutBurn = daySummary.dayWorkoutBurn
    val consumed = daySummary.consumed
    val burned = daySummary.burned
    val protein = daySummary.protein
    val carbs = daySummary.carbs
    val fat = daySummary.fat

    val goal = data.profile.dailyCalorieGoal.toInt().coerceAtLeast(800)
    val remaining = goal - consumed + burned
    val progress = if (goal > 0) consumed.toFloat() / (goal + burned).coerceAtLeast(1).toFloat() else 0f

    val proteinTarget = (goal * 0.30 / 4.0).toInt().coerceAtLeast(50)
    val carbsTarget = (goal * 0.40 / 4.0).toInt().coerceAtLeast(80)
    val fatTarget = (goal * 0.30 / 9.0).toInt().coerceAtLeast(35)

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header & Date Selector
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Calories",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onSelectDate(DateKeyUtils.shiftDateKey(selectedDateKey, -1)) }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                                }
                                Text(
                                    text = DateKeyUtils.displayDate(selectedDateKey),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                IconButton(onClick = { onSelectDate(DateKeyUtils.shiftDateKey(selectedDateKey, 1)) }) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                                }
                            }
                        }
                    }
                }

                // Nutrition Hero Balance Card
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                            ) {
                                PulseAsyncImage(
                                    resId = R.drawable.img_card_nutrition,
                                    contentDescription = "Healthy nutrition meal bowl",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(PlayerBg.copy(alpha = 0.82f), PlayerBg.copy(alpha = 0.25f))
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(horizontal = 18.dp)
                                ) {
                                    Text(
                                        text = "Daily Fuel Balance",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Goal $goal kcal · Includes workout burn",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    CircularProgressRing(
                                        progress = progress,
                                        color = if (remaining < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeWidth = 12.dp,
                                        modifier = Modifier.size(124.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = if (remaining >= 0) "$remaining" else "+${-remaining}",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (remaining >= 0) "kcal left" else "over goal",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(20.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        BalanceRow("Eaten", "$consumed kcal", MaterialTheme.colorScheme.primary)
                                        BalanceRow("Burned", "-$burned kcal", VitalityTeal)
                                        BalanceRow("Net", "${consumed - burned} kcal", MaterialTheme.colorScheme.onSurface)
                                    }
                                }

                                Spacer(Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    MacroProgressBar("Protein", protein, proteinTarget, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    MacroProgressBar("Carbs", carbs, carbsTarget, SolarAmber, Modifier.weight(1f))
                                    MacroProgressBar("Fat", fat, fatTarget, IndigoSleep, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Quick-Add Healthy Foods
                item {
                    SectionHeader(title = "Quick Add Meal")
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(HabitAndFoodTemplates.quickFoods) { preset ->
                            QuickFoodChip(preset = preset) {
                                onAddEntry(
                                    CalorieEntryType.MEAL,
                                    preset.title,
                                    preset.category,
                                    preset.calories,
                                    preset.proteinGrams,
                                    preset.carbsGrams,
                                    preset.fatGrams
                                )
                            }
                        }
                    }
                }

                // Quick-Add Activity Burn
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(HabitAndFoodTemplates.quickBurnActivities) { preset ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onAddEntry(
                                            CalorieEntryType.BURN,
                                            preset.title,
                                            MealCategory.ACTIVITY,
                                            preset.calories,
                                            0, 0, 0
                                        )
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        PulseIcons.AutoMirrored.Rounded.DirectionsRun,
                                        contentDescription = null,
                                        tint = VitalityTeal,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "${preset.title} · -${preset.calories} kcal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // Log Entries
                item {
                    SectionHeader(
                        title = "Meals & Activity (${dayLogs.size + if (dayWorkoutBurn > 0) 1 else 0})",
                        actionLabel = "+ Custom",
                        onActionClick = {
                            editingLog = null
                            prefillType = CalorieEntryType.MEAL
                            showEntryDialog = true
                        }
                    )
                }

                if (dayWorkoutBurn > 0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    PulseIcons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = VitalityTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Completed Home Workouts",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "Auto-synced from your workout player",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "-$dayWorkoutBurn kcal",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VitalityTeal,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (dayLogs.isEmpty() && dayWorkoutBurn == 0) {
                    item {
                        EmptyStateCard(
                            icon = PulseIcons.Rounded.Restaurant,
                            title = "No meals logged yet",
                            subtitle = "Tap a quick preset above or add a custom meal to track your daily calorie goal.",
                            actionLabel = "Log First Meal",
                            onActionClick = {
                                editingLog = null
                                prefillType = CalorieEntryType.MEAL
                                showEntryDialog = true
                            }
                        )
                    }
                } else {
                    items(dayLogs, key = { it.id }) { log ->
                        val isBurn = log.entryType == CalorieEntryType.BURN.wireValue
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calorie_log_item_${log.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isBurn) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isBurn) PulseIcons.AutoMirrored.Rounded.DirectionsRun else PulseIcons.Rounded.Restaurant,
                                            contentDescription = null,
                                            tint = if (isBurn) VitalityTeal else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        log.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = if (isBurn) {
                                        "Activity Burn"
                                    } else {
                                        val cat = MealCategory.fromWire(log.mealCategory).label
                                        "$cat · P ${log.proteinGrams}g · C ${log.carbsGrams}g · F ${log.fatGrams}g"
                                    }
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isBurn) "-${log.calories}" else "${log.calories}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isBurn) VitalityTeal else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                IconButton(
                                    onClick = {
                                        editingLog = log
                                        prefillType = CalorieEntryType.fromWire(log.entryType)
                                        showEntryDialog = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Edit ${log.title}",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { pendingDeleteLog = log }) {
                                    Icon(
                                        PulseIcons.Rounded.DeleteOutline,
                                        contentDescription = "Delete ${log.title}",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingLog = null
                prefillType = CalorieEntryType.MEAL
                showEntryDialog = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_calorie_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Log meal or activity")
        }
    }

    if (showEntryDialog) {
        CalorieEntryDialog(
            initial = editingLog,
            defaultType = prefillType,
            onDismiss = { showEntryDialog = false },
            onSave = { type, title, category, calories, proteinG, carbsG, fatG ->
                val target = editingLog
                if (target != null) {
                    onUpdateEntry(target.id, type, title, category, calories, proteinG, carbsG, fatG, target.dateKey)
                } else {
                    onAddEntry(type, title, category, calories, proteinG, carbsG, fatG)
                }
                showEntryDialog = false
            }
        )
    }

    pendingDeleteLog?.let { log ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLog = null },
            title = { Text("Delete entry?") },
            text = { Text("Remove \"${log.title}\" (${log.calories} kcal) from this day?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(log.id)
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
private fun BalanceRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun QuickFoodChip(preset: FoodPreset, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                text = preset.title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${preset.calories} kcal · P ${preset.proteinGrams}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalorieEntryDialog(
    initial: CalorieLog?,
    defaultType: CalorieEntryType,
    onDismiss: () -> Unit,
    onSave: (CalorieEntryType, String, MealCategory, Int, Int, Int, Int) -> Unit
) {
    var entryType by remember {
        mutableStateOf(initial?.let { CalorieEntryType.fromWire(it.entryType) } ?: defaultType)
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var mealCategory by remember {
        mutableStateOf(
            initial?.let { MealCategory.fromWire(it.mealCategory) }
                ?.takeIf { it != MealCategory.ACTIVITY }
                ?: MealCategory.LUNCH
        )
    }
    var caloriesText by remember { mutableStateOf(initial?.calories?.toString() ?: "") }
    var proteinText by remember { mutableStateOf(initial?.proteinGrams?.toString() ?: "0") }
    var carbsText by remember { mutableStateOf(initial?.carbsGrams?.toString() ?: "0") }
    var fatText by remember { mutableStateOf(initial?.fatGrams?.toString() ?: "0") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Log Calories" else "Edit Entry") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = entryType == CalorieEntryType.MEAL,
                        onClick = { entryType = CalorieEntryType.MEAL },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("Meal", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    SegmentedButton(
                        selected = entryType == CalorieEntryType.BURN,
                        onClick = { entryType = CalorieEntryType.BURN },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("Burn", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100); error = null },
                    label = { Text(if (entryType == CalorieEntryType.MEAL) "Meal name" else "Activity name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie_title_input")
                )

                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it.filter(Char::isDigit).take(5); error = null },
                    label = { Text("Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie_value_input")
                )

                if (entryType == CalorieEntryType.MEAL) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MealCategory.mealOptions.forEach { option ->
                            FilterChip(
                                selected = mealCategory == option,
                                onClick = { mealCategory = option },
                                label = { Text(option.label) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Protein", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Carbs", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Fat", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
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
                    val cleanTitle = title.trim()
                    val kcal = caloriesText.toIntOrNull() ?: 0
                    when {
                        cleanTitle.isEmpty() -> error = "Please enter a name."
                        kcal !in 1..10000 -> error = "Enter calories between 1 and 10,000."
                        else -> onSave(
                            entryType,
                            cleanTitle,
                            if (entryType == CalorieEntryType.BURN) MealCategory.ACTIVITY else mealCategory,
                            kcal,
                            (proteinText.toIntOrNull() ?: 0).coerceIn(0, 500),
                            (carbsText.toIntOrNull() ?: 0).coerceIn(0, 1000),
                            (fatText.toIntOrNull() ?: 0).coerceIn(0, 500)
                        )
                    }
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_calorie_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) { Text("Cancel") }
        }
    )
}

private data class CalorieDaySummary(
    val dayLogs: List<CalorieLog>,
    val dayWorkoutBurn: Int,
    val consumed: Int,
    val burned: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)
