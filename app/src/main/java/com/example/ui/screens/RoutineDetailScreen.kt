package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.example.data.Exercise
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutRoutine
import com.example.ui.components.ExerciseDemoCanvas
import com.example.ui.components.PulseAsyncImage
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import com.example.ui.icons.PulseIcons

@Composable
fun RoutineDetailScreen(
    routine: WorkoutRoutine,
    voiceCoachEnabled: Boolean,
    onBack: () -> Unit,
    onStartWorkout: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    // Keep at most one preview animating at 60fps to avoid running 8–10 infinite loops at once.
    var activePreviewKey by remember(routine.id) { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = onStartWorkout,
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .height(56.dp)
                            .testTag("start_routine_detail_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Start with Warm-Up (${routine.estimatedMinutes} min)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(270.dp)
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
                                        0.0f to PlayerBg.copy(alpha = 0.45f),
                                        0.5f to PlayerBg.copy(alpha = 0.25f),
                                        1.0f to PlayerBg.copy(alpha = 0.90f)
                                    )
                                )
                        )
                        Surface(
                            color = PlayerBg.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("routine_detail_back_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(20.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${routine.category} · ${routine.difficulty}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = routine.title,
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = routine.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Stats Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DetailStatPill(
                            icon = PulseIcons.Rounded.Schedule,
                            label = "${routine.estimatedMinutes} min",
                            sub = "Total Time",
                            modifier = Modifier.weight(1f)
                        )
                        DetailStatPill(
                            icon = PulseIcons.Rounded.LocalFireDepartment,
                            label = "${routine.estimatedCalories} kcal",
                            sub = "Est. Burn",
                            modifier = Modifier.weight(1f)
                        )
                        DetailStatPill(
                            icon = PulseIcons.Rounded.RecordVoiceOver,
                            label = if (voiceCoachEnabled) "On" else "Muted",
                            sub = "Voice Coach",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "1. Warm-Up (${routine.warmUpExercises.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = SolarAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Start here · ~${(routine.warmUpDurationSeconds + routine.warmUpRestSeconds + 59) / 60} min",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                item {
                    RestCueBanner(
                        label = "Get ready · ${WorkoutCatalog.INITIAL_PREP_REST_SECONDS}s rest before start",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                itemsIndexed(routine.warmUpExercises, key = { index, ex -> "warmup_${index}_${ex.id}" }) { index, exercise ->
                    val rowKey = "warmup_${index}_${exercise.id}"
                    val restAfter = if (index < routine.warmUpExercises.lastIndex) {
                        exercise.restAfterSeconds.coerceAtLeast(WorkoutCatalog.WARM_UP_REST_SECONDS)
                    } else {
                        WorkoutCatalog.BEFORE_PRACTICE_REST_SECONDS
                    }
                    ExercisePreviewRow(
                        index = index + 1,
                        exercise = exercise,
                        isWarmUp = true,
                        restSecondsOverride = restAfter,
                        isPreviewPlaying = activePreviewKey == rowKey,
                        onTogglePreview = {
                            activePreviewKey = if (activePreviewKey == rowKey) null else rowKey
                        },
                        onOpenTutorial = {
                            val encoded = Uri.encode(exercise.videoSearchQuery)
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "2. Main Exercises (${routine.exercises.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Tap preview to animate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                item {
                    RestCueBanner(
                        label = "Before practice · ${WorkoutCatalog.BEFORE_PRACTICE_REST_SECONDS}s transition rest",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                itemsIndexed(routine.exercises, key = { index, ex -> "main_${index}_${ex.id}" }) { index, exercise ->
                    val rowKey = "main_${index}_${exercise.id}"
                    val restAfter = if (index < routine.exercises.lastIndex) {
                        exercise.restAfterSeconds
                    } else {
                        routine.finalRecoverySeconds
                    }
                    ExercisePreviewRow(
                        index = index + 1,
                        exercise = exercise,
                        isWarmUp = false,
                        restSecondsOverride = restAfter,
                        isPreviewPlaying = activePreviewKey == rowKey,
                        onTogglePreview = {
                            activePreviewKey = if (activePreviewKey == rowKey) null else rowKey
                        },
                        onOpenTutorial = {
                            val encoded = Uri.encode(exercise.videoSearchQuery)
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                if (routine.exercises.isNotEmpty()) {
                    item {
                        RestCueBanner(
                            label = "After last exercise · ${routine.finalRecoverySeconds}s recovery rest",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    sub: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RestCueBanner(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = VitalityTeal.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = PulseIcons.Rounded.Schedule,
                contentDescription = null,
                tint = VitalityTeal,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VitalityTeal,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExercisePreviewRow(
    index: Int,
    exercise: Exercise,
    isWarmUp: Boolean = false,
    restSecondsOverride: Int = exercise.restAfterSeconds,
    isPreviewPlaying: Boolean = false,
    onTogglePreview: () -> Unit,
    onOpenTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isWarmUp) SolarAmber else MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isWarmUp) SolarAmber.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTogglePreview)
                    .testTag("preview_toggle_${exercise.id}")
            ) {
                ExerciseDemoCanvas(
                    animationType = exercise.animationType,
                    isPlaying = isPreviewPlaying,
                    accentColor = accent,
                    compact = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(PlayerBg.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPreviewPlaying) PulseIcons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPreviewPlaying) {
                            "Pause preview for ${exercise.name}"
                        } else {
                            "Animate preview for ${exercise.name}"
                        },
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$index. ${exercise.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isWarmUp) {
                        "Warm-up · ${exercise.durationSeconds}s · Rest ${restSecondsOverride}s · ${exercise.repsHint}"
                    } else {
                        "${exercise.durationSeconds}s · Rest ${restSecondsOverride}s · ${exercise.repsHint}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = accent
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = exercise.coachingCue,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
            IconButton(
                onClick = onOpenTutorial,
                modifier = Modifier.testTag("tutorial_button_${exercise.id}")
            ) {
                Icon(
                    imageVector = PulseIcons.Rounded.OpenInNew,
                    contentDescription = "Watch video tutorial for ${exercise.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
