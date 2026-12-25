package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutRoutine
import com.example.ui.components.CoachQuickButton
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExerciseLibraryRow
import com.example.ui.components.PulseAsyncImage
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import com.example.ui.icons.PulseIcons

private enum class WorkoutsViewMode {
    ROUTINES,
    EXERCISES
}

@Composable
fun WorkoutsScreen(
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    onOpenRestTimer: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenAiBuilder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var viewMode by remember { mutableStateOf(WorkoutsViewMode.ROUTINES) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedDifficulty by remember { mutableStateOf("All Levels") }
    var searchQuery by remember { mutableStateOf("") }
    var activePreviewExerciseId by remember { mutableStateOf<String?>(null) }
    var expandedExerciseId by remember { mutableStateOf<String?>(null) }

    val filteredRoutines = remember(selectedCategory, selectedDifficulty) {
        WorkoutCatalog.routines.filter { routine ->
            val categoryMatch = selectedCategory == "All" || routine.category == selectedCategory
            val difficultyMatch = selectedDifficulty == "All Levels" || routine.difficulty == selectedDifficulty
            categoryMatch && difficultyMatch
        }
    }

    val groupedRoutines = remember(filteredRoutines) {
        WorkoutCatalog.categoryGroups.mapNotNull { group ->
            val groupItems = filteredRoutines.filter { it.category in group.categories }
            if (groupItems.isEmpty()) null else group.title to groupItems
        }
    }

    val filteredExercises = remember(selectedCategory, selectedDifficulty, searchQuery) {
        val q = searchQuery.trim().lowercase()
        WorkoutCatalog.organizedExercises.filter { entry ->
            val categoryMatch = selectedCategory == "All" || entry.category == selectedCategory
            val difficultyMatch = selectedDifficulty == "All Levels" || entry.difficulty == selectedDifficulty
            val queryMatch = q.isEmpty() ||
                entry.exercise.name.lowercase().contains(q) ||
                entry.exercise.targetMuscles.lowercase().contains(q) ||
                entry.category.lowercase().contains(q) ||
                entry.group.lowercase().contains(q)
            categoryMatch && difficultyMatch && queryMatch
        }
    }

    val groupedExercises = remember(filteredExercises) {
        filteredExercises.groupBy { it.category }
    }

    val isGroupedRoutinesMode = selectedCategory == "All" && selectedDifficulty == "All Levels"

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Home Workouts",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${WorkoutCatalog.routines.size} routines · ${WorkoutCatalog.allExercises.size} exercises",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CoachQuickButton(
                            onClick = onOpenCoach,
                            compact = true
                        )
                        Surface(
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenRestTimer)
                                .testTag("workouts_rest_timer_button"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    PulseIcons.Rounded.Timer,
                                    contentDescription = "Open rest timer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Timer",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Routines vs Organized Exercises Switcher
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = viewMode == WorkoutsViewMode.ROUTINES,
                        onClick = {
                            viewMode = WorkoutsViewMode.ROUTINES
                            activePreviewExerciseId = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("workouts_mode_routines")
                    ) {
                        Text(
                            text = "Routines (${WorkoutCatalog.routines.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SegmentedButton(
                        selected = viewMode == WorkoutsViewMode.EXERCISES,
                        onClick = { viewMode = WorkoutsViewMode.EXERCISES },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("workouts_mode_exercises")
                    ) {
                        Text(
                            text = "Exercises (${WorkoutCatalog.allExercises.size})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // AI Custom Workout Builder Entry Card
            item {
                Surface(
                    onClick = onOpenAiBuilder,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_ai_workout_builder_card")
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
                                    contentDescription = null,
                                    tint = VitalityTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Build Custom AI Workout",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Tendons, Vacuum Belly, Focus, Kung Fu & more",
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
                                text = "Build",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Search bar inside Organized Exercises browser
            if (viewMode == WorkoutsViewMode.EXERCISES) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search exercises, muscles, or tendons...") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exercise_search_input")
                    )
                }
            }

            // Focus Area / Category Filter Row
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WorkoutCatalog.categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.onBackground,
                                selectedLabelColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("category_chip_${category.lowercase().replace(" ", "_").replace("&", "and")}")
                        )
                    }
                }
            }

            // Difficulty Filter Row + Matching Count
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(WorkoutCatalog.difficulties) { level ->
                            val levelAccent = difficultyColor(level, MaterialTheme.colorScheme.primary)
                            FilterChip(
                                selected = selectedDifficulty == level,
                                onClick = { selectedDifficulty = level },
                                label = {
                                    Text(
                                        text = level,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = levelAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = levelAccent
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedDifficulty == level,
                                    selectedBorderColor = levelAccent.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("difficulty_chip_${level.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${if (viewMode == WorkoutsViewMode.ROUTINES) filteredRoutines.size else filteredExercises.size} found",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (viewMode == WorkoutsViewMode.ROUTINES) {
                if (filteredRoutines.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = PulseIcons.Rounded.FitnessCenter,
                            title = "No exact match for that filter",
                            subtitle = "Try resetting to All Levels or let Pulse Coach build a custom ${selectedDifficulty.lowercase()} routine for ${selectedCategory.lowercase()}.",
                            actionLabel = "Build with AI Coach",
                            onActionClick = onOpenAiBuilder
                        )
                    }
                } else if (isGroupedRoutinesMode) {
                    groupedRoutines.forEach { (groupTitle, routinesInGroup) ->
                        item(key = "routine_group_$groupTitle") {
                            CatalogSectionHeader(
                                title = groupTitle,
                                countLabel = "${routinesInGroup.size} routines"
                            )
                        }
                        items(routinesInGroup, key = { it.id }) { routine ->
                            WorkoutLibraryCard(
                                routine = routine,
                                onClick = { onOpenRoutine(routine) },
                                onQuickStart = { onStartRoutine(routine) }
                            )
                        }
                    }
                } else {
                    items(filteredRoutines, key = { it.id }) { routine ->
                        WorkoutLibraryCard(
                            routine = routine,
                            onClick = { onOpenRoutine(routine) },
                            onQuickStart = { onStartRoutine(routine) }
                        )
                    }
                }
            } else {
                if (filteredExercises.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = PulseIcons.Rounded.FitnessCenter,
                            title = "No matching exercises",
                            subtitle = "Try another keyword (like \"tendon\", \"vacuum\", or \"ankle\") or reset your filters.",
                            actionLabel = "Reset Filters",
                            onActionClick = {
                                selectedCategory = "All"
                                selectedDifficulty = "All Levels"
                                searchQuery = ""
                            }
                        )
                    }
                } else {
                    groupedExercises.forEach { (categoryName, entriesInCategory) ->
                        item(key = "exercise_group_$categoryName") {
                            CatalogSectionHeader(
                                title = categoryName,
                                countLabel = "${entriesInCategory.size} moves · ${WorkoutCatalog.categoryGroupFor(categoryName)}"
                            )
                        }
                        items(entriesInCategory, key = { "ex_${it.exercise.id}" }) { entry ->
                            val exId = entry.exercise.id
                            ExerciseLibraryRow(
                                entry = entry,
                                badgeColor = difficultyColor(entry.difficulty, MaterialTheme.colorScheme.primary),
                                isPreviewPlaying = activePreviewExerciseId == exId,
                                isExpanded = expandedExerciseId == exId,
                                onTogglePreview = {
                                    activePreviewExerciseId = if (activePreviewExerciseId == exId) null else exId
                                },
                                onToggleExpand = {
                                    expandedExerciseId = if (expandedExerciseId == exId) null else exId
                                },
                                onStartDrill = {
                                    onStartRoutine(WorkoutCatalog.singleExerciseRoutine(entry))
                                },
                                onOpenTutorial = {
                                    val encoded = Uri.encode(entry.exercise.videoSearchQuery)
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                                    )
                                    runCatching { context.startActivity(intent) }
                                }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun CatalogSectionHeader(
    title: String,
    countLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun difficultyColor(difficulty: String, primary: Color): Color = when (difficulty) {
    "Beginner" -> VitalityTeal
    "Medium" -> SolarAmber
    "Advanced" -> primary
    else -> primary
}

@Composable
private fun WorkoutLibraryCard(
    routine: WorkoutRoutine,
    onClick: () -> Unit,
    onQuickStart: () -> Unit
) {
    val badgeColor = difficultyColor(routine.difficulty, MaterialTheme.colorScheme.primary)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("workout_card_${routine.id}"),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
            ) {
                PulseAsyncImage(
                    resId = routine.imageRes,
                    contentDescription = routine.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to PlayerBg.copy(alpha = 0.1f),
                                1.0f to PlayerBg.copy(alpha = 0.72f)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            color = badgeColor,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = routine.difficulty,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            color = PlayerBg.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = routine.accentTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = PlayerBg.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                PulseIcons.Rounded.Videocam,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                PulseIcons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Guided",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
                Text(
                    text = routine.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                PulseIcons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${routine.estimatedMinutes} min",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                PulseIcons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "${routine.estimatedCalories} kcal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            "${routine.exercises.size} moves",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Surface(
                    onClick = onQuickStart,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quick_start_${routine.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Start ${routine.title}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}
