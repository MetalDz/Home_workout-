package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.coach.VoiceCoach
import com.example.data.DateKeyUtils
import com.example.data.WorkoutRoutine
import com.example.ui.components.CircularProgressRing
import com.example.ui.components.ExerciseDemoCanvas
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.PlayerCard
import com.example.ui.theme.PlayerCardElevated
import com.example.ui.theme.PlayerOutline
import com.example.ui.theme.PlayerText
import com.example.ui.theme.PlayerTextMuted
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTealLight
import kotlinx.coroutines.delay
import com.example.ui.icons.PulseIcons

private enum class PlayerPhase {
    WARM_UP,
    EXERCISE,
    REST,
    COMPLETE
}

@Composable
fun WorkoutPlayerScreen(
    routine: WorkoutRoutine,
    initialVoiceCoachEnabled: Boolean,
    defaultRestSeconds: Int,
    onVoiceCoachChanged: (Boolean) -> Unit,
    onWorkoutFinished: (durationSeconds: Int, caloriesBurned: Int, exercisesCompleted: Int) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val coach = remember(context) { VoiceCoach(context, initialVoiceCoachEnabled) }

    DisposableEffect(Unit) {
        onDispose { coach.shutdown() }
    }

    val warmUps = remember(routine.id) { routine.warmUpExercises }
    val exercises = routine.exercises
    if (exercises.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PlayerBg)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "No exercises in this routine",
                    style = MaterialTheme.typography.headlineSmall,
                    color = PlayerText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onExit,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    var voiceEnabled by remember { mutableStateOf(initialVoiceCoachEnabled) }
    var warmUpIndex by remember { mutableIntStateOf(0) }
    var exerciseIndex by remember { mutableIntStateOf(0) }
    var phase by remember {
        mutableStateOf(if (warmUps.isNotEmpty()) PlayerPhase.WARM_UP else PlayerPhase.EXERCISE)
    }
    var isPaused by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1f) }
    var showExitDialog by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var loggedCompletion by remember { mutableStateOf(false) }
    var loggedCalories by remember { mutableIntStateOf(routine.estimatedCalories.coerceAtLeast(1)) }

    val safeExerciseIndex = exerciseIndex.coerceIn(0, exercises.lastIndex)
    val currentWarmUp = warmUps.getOrNull(warmUpIndex)
    val nextWarmUp = warmUps.getOrNull(warmUpIndex + 1)
    val currentExercise = exercises[safeExerciseIndex]
    val nextExercise = exercises.getOrNull(safeExerciseIndex + 1)
    val totalSteps = warmUps.size + exercises.size

    val plannedDurationSeconds = remember(routine.id) {
        (warmUps.sumOf { it.durationSeconds } + exercises.sumOf { it.durationSeconds + it.restAfterSeconds })
            .coerceAtLeast(1)
    }

    fun resolveRestSeconds(exerciseRest: Int): Int =
        if (exerciseRest > 0) exerciseRest.coerceIn(5, 300) else defaultRestSeconds.coerceIn(10, 120)

    var remainingSeconds by remember(warmUpIndex, safeExerciseIndex, phase) {
        mutableIntStateOf(
            when (phase) {
                PlayerPhase.WARM_UP -> currentWarmUp?.durationSeconds ?: 25
                PlayerPhase.EXERCISE -> currentExercise.durationSeconds
                PlayerPhase.REST -> resolveRestSeconds(currentExercise.restAfterSeconds)
                PlayerPhase.COMPLETE -> 0
            }
        )
    }
    var phaseTotalSeconds by remember(warmUpIndex, safeExerciseIndex, phase) {
        mutableIntStateOf(
            when (phase) {
                PlayerPhase.WARM_UP -> currentWarmUp?.durationSeconds ?: 25
                PlayerPhase.EXERCISE -> currentExercise.durationSeconds
                PlayerPhase.REST -> resolveRestSeconds(currentExercise.restAfterSeconds)
                PlayerPhase.COMPLETE -> 1
            }
        )
    }

    LaunchedEffect(voiceEnabled) {
        coach.enabled = voiceEnabled
        if (!voiceEnabled) coach.stop()
    }

    // Voice cues on phase/exercise transitions
    LaunchedEffect(warmUpIndex, safeExerciseIndex, phase) {
        when (phase) {
            PlayerPhase.WARM_UP -> {
                val move = currentWarmUp ?: return@LaunchedEffect
                val prefix = if (warmUpIndex == 0) "First, let's warm up before ${routine.title}. " else "Next warm-up: "
                coach.speak("$prefix${move.name}. ${move.coachingCue}")
                coach.pulseHaptic(40L)
            }
            PlayerPhase.EXERCISE -> {
                val prefix = if (safeExerciseIndex == 0) "Warm-up complete! Let's begin the main workout. " else "Go! "
                coach.speak("$prefix${currentExercise.name}. ${currentExercise.coachingCue}")
                coach.pulseHaptic(45L)
            }
            PlayerPhase.REST -> {
                val upNext = nextExercise?.let { "Up next: ${it.name}." } ?: "Final stretch!"
                coach.speak("Great job! Rest now. $upNext")
                coach.pulseHaptic(60L)
            }
            PlayerPhase.COMPLETE -> {
                if (!loggedCompletion) {
                    loggedCompletion = true
                    val safeDuration = elapsedSeconds.coerceAtLeast(1)
                    val baseBurn = routine.estimatedCalories.coerceAtLeast(1)
                    val completionRatio = (safeDuration.toFloat() / plannedDurationSeconds.toFloat()).coerceIn(0f, 1f)
                    val estBurn = if (completionRatio >= 0.8f) {
                        baseBurn
                    } else {
                        (baseBurn * completionRatio).toInt().coerceIn(1, baseBurn)
                    }
                    loggedCalories = estBurn
                    onWorkoutFinished(safeDuration, estBurn, exercises.size)
                    coach.speak("Workout complete! Amazing work. You burned about $estBurn calories.")
                    coach.pulseHaptic(110L)
                }
            }
        }
    }

    // Tick timer loop
    LaunchedEffect(phase, isPaused, warmUpIndex, safeExerciseIndex) {
        while (phase != PlayerPhase.COMPLETE && !isPaused) {
            delay(1000L)
            elapsedSeconds++
            if (remainingSeconds > 1) {
                remainingSeconds--
                if (phase == PlayerPhase.EXERCISE && remainingSeconds == phaseTotalSeconds / 2) {
                    coach.speak("Halfway there. Keep your form crisp.")
                } else if (remainingSeconds in 1..3) {
                    coach.speak("$remainingSeconds")
                    coach.pulseHaptic(25L)
                }
            } else {
                // Transition to next phase
                when (phase) {
                    PlayerPhase.WARM_UP -> {
                        if (nextWarmUp != null) {
                            warmUpIndex++
                        } else {
                            exerciseIndex = 0
                            phase = PlayerPhase.EXERCISE
                        }
                    }
                    PlayerPhase.EXERCISE -> {
                        if (nextExercise != null) {
                            phase = PlayerPhase.REST
                        } else {
                            phase = PlayerPhase.COMPLETE
                        }
                    }
                    PlayerPhase.REST -> {
                        if (nextExercise != null) {
                            exerciseIndex++
                            phase = PlayerPhase.EXERCISE
                        } else {
                            phase = PlayerPhase.COMPLETE
                        }
                    }
                    PlayerPhase.COMPLETE -> Unit
                }
            }
        }
    }

    BackHandler {
        if (phase == PlayerPhase.COMPLETE) onExit() else showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("End workout?") },
            text = { Text("Your progress in this session won't be logged if you leave now.") },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; onExit() }) {
                    Text("Exit", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Keep going")
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        if (phase == PlayerPhase.COMPLETE) {
            WorkoutCompleteView(
                routine = routine,
                elapsedSeconds = elapsedSeconds,
                caloriesBurned = loggedCalories,
                onDone = onExit
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showExitDialog = true },
                        modifier = Modifier.testTag("player_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close workout", tint = PlayerText)
                    }
                    val phaseAccent = when (phase) {
                        PlayerPhase.WARM_UP -> SolarAmber
                        PlayerPhase.REST -> VitalityTealLight
                        else -> PulseCoral
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = when (phase) {
                                PlayerPhase.WARM_UP -> "WARM-UP ${warmUpIndex + 1} OF ${warmUps.size}"
                                PlayerPhase.REST -> "REST & RECOVER"
                                else -> "EXERCISE ${safeExerciseIndex + 1} OF ${exercises.size}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = routine.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PlayerText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = {
                            voiceEnabled = !voiceEnabled
                            onVoiceCoachChanged(voiceEnabled)
                        },
                        modifier = Modifier.testTag("player_voice_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (voiceEnabled) PulseIcons.Rounded.VolumeUp else PulseIcons.Rounded.VolumeOff,
                            contentDescription = if (voiceEnabled) "Mute voice coach" else "Unmute voice coach",
                            tint = if (voiceEnabled) VitalityTealLight else PlayerTextMuted
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val overallStepProgress = when (phase) {
                    PlayerPhase.WARM_UP -> warmUpIndex.toFloat()
                    PlayerPhase.EXERCISE -> warmUps.size + safeExerciseIndex.toFloat()
                    PlayerPhase.REST -> warmUps.size + safeExerciseIndex + 0.5f
                    PlayerPhase.COMPLETE -> totalSteps.toFloat()
                } / totalSteps.coerceAtLeast(1).toFloat()

                val stageAccent = when (phase) {
                    PlayerPhase.WARM_UP -> SolarAmber
                    PlayerPhase.REST -> VitalityTealLight
                    else -> PulseCoral
                }

                LinearProgressIndicator(
                    progress = { overallStepProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = stageAccent,
                    trackColor = PlayerOutline
                )

                Spacer(Modifier.height(16.dp))

                // Video Demonstration Stage
                val demoExercise = when {
                    phase == PlayerPhase.WARM_UP && currentWarmUp != null -> currentWarmUp
                    phase == PlayerPhase.REST && nextExercise != null -> nextExercise
                    else -> currentExercise
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PlayerCard,
                    border = BorderStroke(1.dp, if (phase == PlayerPhase.WARM_UP) SolarAmber.copy(alpha = 0.45f) else PlayerOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ExerciseDemoCanvas(
                            animationType = demoExercise.animationType,
                            isPlaying = !isPaused,
                            speedMultiplier = speedMultiplier,
                            accentColor = stageAccent,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Top overlay pills
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = PlayerBg.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Text(
                                    text = when (phase) {
                                        PlayerPhase.WARM_UP -> "WARM-UP · ${demoExercise.targetMuscles.removePrefix("Warm-Up · ")}"
                                        PlayerPhase.REST -> "UP NEXT PREVIEW"
                                        else -> demoExercise.targetMuscles
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (phase) {
                                        PlayerPhase.WARM_UP -> SolarAmber
                                        PlayerPhase.REST -> VitalityTealLight
                                        else -> PlayerText
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            val speedLabel = when (speedMultiplier) {
                                0.75f -> "0.75x"
                                1f -> "1x"
                                1.25f -> "1.25x"
                                else -> "${speedMultiplier}x"
                            }
                            Surface(
                                onClick = {
                                    speedMultiplier = when (speedMultiplier) {
                                        0.75f -> 1f
                                        1f -> 1.25f
                                        else -> 0.75f
                                    }
                                },
                                color = PlayerBg.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("player_speed_toggle")
                            ) {
                                Text(
                                    text = speedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlayerText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // External tutorial video link pill
                        Surface(
                            onClick = {
                                val encoded = Uri.encode(demoExercise.videoSearchQuery)
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.youtube.com/results?search_query=$encoded")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            color = PlayerBg.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("player_watch_tutorial_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    PulseIcons.Rounded.OpenInNew,
                                    contentDescription = "Watch full tutorial",
                                    tint = PlayerText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Video Tutorial",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PlayerText
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                // Warm-Up, Exercise, or Rest Title
                Text(
                    text = when (phase) {
                        PlayerPhase.WARM_UP -> currentWarmUp?.name ?: "Warm-Up"
                        PlayerPhase.REST -> "Up Next: ${nextExercise?.name ?: "Cool Down"}"
                        else -> currentExercise.name
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = PlayerText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))

                // Voice Coach Cue Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PlayerCard,
                    border = BorderStroke(1.dp, PlayerOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (voiceEnabled) stageAccent else PlayerTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = when (phase) {
                                PlayerPhase.WARM_UP -> currentWarmUp?.coachingCue ?: "Move lightly and loosen your joints."
                                PlayerPhase.REST -> "Breathe deep and shake out your limbs. Tap +15s if you need extra recovery."
                                else -> currentExercise.coachingCue
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = PlayerTextMuted
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                // Circular Countdown Timer Ring
                val ringProgress = if (phaseTotalSeconds > 0) {
                    remainingSeconds.toFloat() / phaseTotalSeconds.toFloat()
                } else 0f
                CircularProgressRing(
                    progress = ringProgress,
                    color = stageAccent,
                    trackColor = PlayerOutline,
                    strokeWidth = 12.dp,
                    modifier = Modifier.size(156.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = DateKeyUtils.formatDuration(remainingSeconds),
                            style = MaterialTheme.typography.displayMedium,
                            color = PlayerText
                        )
                        Text(
                            text = when (phase) {
                                PlayerPhase.WARM_UP -> "WARM-UP"
                                PlayerPhase.REST -> "REST"
                                else -> currentExercise.repsHint.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when (phase) {
                                PlayerPhase.WARM_UP -> SolarAmber
                                PlayerPhase.REST -> VitalityTealLight
                                else -> PlayerTextMuted
                            }
                        )
                    }
                }

                // Skip Warm-Up action during WARM_UP
                if (phase == PlayerPhase.WARM_UP) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            exerciseIndex = 0
                            phase = PlayerPhase.EXERCISE
                            isPaused = false
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("player_skip_warmup_button")
                    ) {
                        Icon(
                            PulseIcons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Skip Warm-Up", color = SolarAmber)
                    }
                }

                // Rest Adjust Buttons during REST
                if (phase == PlayerPhase.REST) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                remainingSeconds = (remainingSeconds - 15).coerceAtLeast(5)
                                phaseTotalSeconds = maxOf(phaseTotalSeconds, remainingSeconds)
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PlayerOutline),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(PulseIcons.Rounded.Remove, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("15s", color = PlayerText)
                        }
                        OutlinedButton(
                            onClick = {
                                remainingSeconds = (remainingSeconds + 15).coerceAtMost(600)
                                phaseTotalSeconds = maxOf(phaseTotalSeconds, remainingSeconds)
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PlayerOutline),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("15s", color = PlayerText)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Main Transport Controls
                val canGoPrev = when (phase) {
                    PlayerPhase.WARM_UP -> warmUpIndex > 0
                    PlayerPhase.EXERCISE, PlayerPhase.REST -> exerciseIndex > 0 || warmUps.isNotEmpty()
                    PlayerPhase.COMPLETE -> false
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            when (phase) {
                                PlayerPhase.WARM_UP -> if (warmUpIndex > 0) warmUpIndex--
                                PlayerPhase.EXERCISE, PlayerPhase.REST -> {
                                    if (exerciseIndex > 0) {
                                        exerciseIndex--
                                        phase = PlayerPhase.EXERCISE
                                    } else if (warmUps.isNotEmpty()) {
                                        warmUpIndex = warmUps.lastIndex
                                        phase = PlayerPhase.WARM_UP
                                    }
                                }
                                PlayerPhase.COMPLETE -> Unit
                            }
                            isPaused = false
                        },
                        enabled = canGoPrev,
                        shape = CircleShape,
                        color = PlayerCardElevated,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("player_prev_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                PulseIcons.Rounded.SkipPrevious,
                                contentDescription = "Previous step",
                                tint = if (canGoPrev) PlayerText else PlayerTextMuted.copy(alpha = 0.4f),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { isPaused = !isPaused },
                        shape = CircleShape,
                        color = stageAccent,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else PulseIcons.Rounded.Pause,
                                contentDescription = if (isPaused) "Resume workout" else "Pause workout",
                                tint = if (phase == PlayerPhase.REST || phase == PlayerPhase.WARM_UP) PlayerBg else Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            when (phase) {
                                PlayerPhase.WARM_UP -> {
                                    if (nextWarmUp != null) {
                                        warmUpIndex++
                                    } else {
                                        exerciseIndex = 0
                                        phase = PlayerPhase.EXERCISE
                                    }
                                }
                                PlayerPhase.EXERCISE -> {
                                    if (nextExercise != null) {
                                        phase = PlayerPhase.REST
                                    } else {
                                        phase = PlayerPhase.COMPLETE
                                    }
                                }
                                PlayerPhase.REST -> {
                                    if (nextExercise != null) {
                                        exerciseIndex++
                                        phase = PlayerPhase.EXERCISE
                                    } else {
                                        phase = PlayerPhase.COMPLETE
                                    }
                                }
                                PlayerPhase.COMPLETE -> Unit
                            }
                            isPaused = false
                        },
                        shape = CircleShape,
                        color = PlayerCardElevated,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("player_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                PulseIcons.Rounded.SkipNext,
                                contentDescription = when (phase) {
                                    PlayerPhase.WARM_UP -> "Next warm-up"
                                    PlayerPhase.REST -> "Skip rest"
                                    else -> "Next exercise"
                                },
                                tint = PlayerText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun WorkoutCompleteView(
    routine: WorkoutRoutine,
    elapsedSeconds: Int,
    caloriesBurned: Int,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 520.dp)
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = VitalityTealLight.copy(alpha = 0.16f),
            modifier = Modifier.size(96.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Workout complete",
                    tint = VitalityTealLight,
                    modifier = Modifier.size(56.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Workout Complete!",
            style = MaterialTheme.typography.displaySmall,
            color = PlayerText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "${routine.title} logged to your progress & calorie tracker.",
            style = MaterialTheme.typography.bodyLarge,
            color = PlayerTextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CompletionStatBox(
                value = DateKeyUtils.formatDuration(elapsedSeconds.coerceAtLeast(1)),
                label = "Time",
                tint = VitalityTealLight,
                modifier = Modifier.weight(1f)
            )
            CompletionStatBox(
                value = "$caloriesBurned",
                label = "kcal Burned",
                tint = PulseCoral,
                modifier = Modifier.weight(1f)
            )
            CompletionStatBox(
                value = "${routine.exercises.size}",
                label = "Exercises",
                tint = SolarAmber,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onDone,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PulseCoral, contentColor = Color.White),
            contentPadding = PaddingValues(vertical = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("workout_complete_done_button")
        ) {
            Icon(PulseIcons.Rounded.LocalFireDepartment, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                "Back to Dashboard",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun CompletionStatBox(
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = PlayerCard,
        border = BorderStroke(1.dp, PlayerOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = tint)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = PlayerTextMuted)
        }
    }
}
