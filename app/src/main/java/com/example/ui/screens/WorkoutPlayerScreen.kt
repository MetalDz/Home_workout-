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
import androidx.compose.foundation.layout.heightIn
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
import com.example.data.DemoAnimationType
import com.example.data.WorkoutCatalog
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
    GET_READY,
    WARM_UP,
    WARM_UP_REST,
    EXERCISE,
    REST,
    COMPLETE
}

private fun PlayerPhase.isRestLike(): Boolean =
    this == PlayerPhase.GET_READY || this == PlayerPhase.WARM_UP_REST || this == PlayerPhase.REST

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
    var phase by remember { mutableStateOf(PlayerPhase.GET_READY) }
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
    val firstMove = warmUps.firstOrNull() ?: exercises.first()
    val isBeforeMainPractice = phase == PlayerPhase.WARM_UP_REST && nextWarmUp == null
    val isFinalRecovery = phase == PlayerPhase.REST && nextExercise == null
    val totalSteps = warmUps.size + exercises.size

    fun resolveRestSeconds(exerciseRest: Int): Int =
        if (exerciseRest > 0) exerciseRest.coerceIn(5, 300) else defaultRestSeconds.coerceIn(10, 120)

    fun resolveWarmUpRestSeconds(index: Int): Int =
        if (index < warmUps.lastIndex) {
            warmUps[index].restAfterSeconds.coerceAtLeast(WorkoutCatalog.WARM_UP_REST_SECONDS)
        } else {
            WorkoutCatalog.BEFORE_PRACTICE_REST_SECONDS
        }

    fun resolveFinalRecoverySeconds(exerciseRest: Int): Int =
        resolveRestSeconds(exerciseRest).coerceIn(10, WorkoutCatalog.MAX_FINAL_RECOVERY_SECONDS)

    val plannedDurationSeconds = remember(routine.id, defaultRestSeconds) {
        var total = WorkoutCatalog.INITIAL_PREP_REST_SECONDS
        for (i in warmUps.indices) {
            total += warmUps[i].durationSeconds + resolveWarmUpRestSeconds(i)
        }
        for (i in exercises.indices) {
            val ex = exercises[i]
            total += ex.durationSeconds
            total += if (i < exercises.lastIndex) {
                resolveRestSeconds(ex.restAfterSeconds)
            } else {
                resolveFinalRecoverySeconds(ex.restAfterSeconds)
            }
        }
        total.coerceAtLeast(1)
    }

    fun phaseDuration(): Int = when (phase) {
        PlayerPhase.GET_READY -> WorkoutCatalog.INITIAL_PREP_REST_SECONDS
        PlayerPhase.WARM_UP -> currentWarmUp?.durationSeconds ?: 25
        PlayerPhase.WARM_UP_REST -> resolveWarmUpRestSeconds(warmUpIndex)
        PlayerPhase.EXERCISE -> currentExercise.durationSeconds
        PlayerPhase.REST -> if (nextExercise != null) {
            resolveRestSeconds(currentExercise.restAfterSeconds)
        } else {
            resolveFinalRecoverySeconds(currentExercise.restAfterSeconds)
        }
        PlayerPhase.COMPLETE -> 1
    }

    var remainingSeconds by remember(warmUpIndex, safeExerciseIndex, phase) {
        mutableIntStateOf(if (phase == PlayerPhase.COMPLETE) 0 else phaseDuration())
    }
    var phaseTotalSeconds by remember(warmUpIndex, safeExerciseIndex, phase) {
        mutableIntStateOf(phaseDuration())
    }

    LaunchedEffect(voiceEnabled) {
        coach.enabled = voiceEnabled
        if (!voiceEnabled) coach.stop()
    }

    // Voice cues on phase/exercise transitions
    LaunchedEffect(warmUpIndex, safeExerciseIndex, phase) {
        when (phase) {
            PlayerPhase.GET_READY -> {
                val startLabel = if (warmUps.isNotEmpty()) "warm-up" else "practice"
                coach.speak(
                    "Get ready for ${routine.title}. Take a short rest before we begin $startLabel with ${firstMove.name}."
                )
                coach.pulseHaptic(40L)
            }
            PlayerPhase.WARM_UP -> {
                val move = currentWarmUp ?: return@LaunchedEffect
                val prefix = if (warmUpIndex == 0) "First warm-up: " else "Next warm-up: "
                coach.speak("$prefix${move.name}. ${move.coachingCue}")
                coach.pulseHaptic(40L)
            }
            PlayerPhase.WARM_UP_REST -> {
                val cue = if (nextWarmUp != null) {
                    "Nice work! Rest briefly. Next warm-up: ${nextWarmUp.name}."
                } else {
                    "Warm-up complete! Take a short rest before practice begins. First exercise: ${exercises.first().name}."
                }
                coach.speak(cue)
                coach.pulseHaptic(50L)
            }
            PlayerPhase.EXERCISE -> {
                val prefix = if (safeExerciseIndex == 0) "Let's begin practice! " else "Go! "
                coach.speak("$prefix${currentExercise.name}. ${currentExercise.coachingCue}")
                coach.pulseHaptic(45L)
            }
            PlayerPhase.REST -> {
                val cue = if (nextExercise != null) {
                    "Great job! Rest now. Up next: ${nextExercise.name}."
                } else {
                    "Final exercise complete! Take a moment to breathe and recover."
                }
                coach.speak(cue)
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

    fun advancePhase() {
        when (phase) {
            PlayerPhase.GET_READY -> {
                if (warmUps.isNotEmpty()) {
                    warmUpIndex = 0
                    phase = PlayerPhase.WARM_UP
                } else {
                    exerciseIndex = 0
                    phase = PlayerPhase.EXERCISE
                }
            }
            PlayerPhase.WARM_UP -> phase = PlayerPhase.WARM_UP_REST
            PlayerPhase.WARM_UP_REST -> {
                if (nextWarmUp != null) {
                    warmUpIndex++
                    phase = PlayerPhase.WARM_UP
                } else {
                    exerciseIndex = 0
                    phase = PlayerPhase.EXERCISE
                }
            }
            PlayerPhase.EXERCISE -> phase = PlayerPhase.REST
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
                advancePhase()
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
                    val stageAccent = when (phase) {
                        PlayerPhase.WARM_UP -> SolarAmber
                        PlayerPhase.GET_READY, PlayerPhase.WARM_UP_REST, PlayerPhase.REST -> VitalityTealLight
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
                                PlayerPhase.GET_READY -> "GET READY · BEFORE START"
                                PlayerPhase.WARM_UP -> "WARM-UP ${warmUpIndex + 1} OF ${warmUps.size}"
                                PlayerPhase.WARM_UP_REST -> if (isBeforeMainPractice) "REST · BEFORE PRACTICE" else "REST · WARM-UP"
                                PlayerPhase.REST -> if (isFinalRecovery) "FINAL RECOVERY" else "REST & RECOVER"
                                else -> "EXERCISE ${safeExerciseIndex + 1} OF ${exercises.size}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = stageAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    PlayerPhase.GET_READY -> 0f
                    PlayerPhase.WARM_UP -> warmUpIndex + 0.25f
                    PlayerPhase.WARM_UP_REST -> warmUpIndex + 0.75f
                    PlayerPhase.EXERCISE -> warmUps.size + safeExerciseIndex + 0.25f
                    PlayerPhase.REST -> warmUps.size + safeExerciseIndex + 0.75f
                    PlayerPhase.COMPLETE -> totalSteps.toFloat()
                } / totalSteps.coerceAtLeast(1).toFloat()

                val stageAccent = when (phase) {
                    PlayerPhase.WARM_UP -> SolarAmber
                    PlayerPhase.GET_READY, PlayerPhase.WARM_UP_REST, PlayerPhase.REST -> VitalityTealLight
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
                    phase == PlayerPhase.GET_READY -> firstMove
                    phase == PlayerPhase.WARM_UP && currentWarmUp != null -> currentWarmUp
                    phase == PlayerPhase.WARM_UP_REST -> nextWarmUp ?: exercises.first()
                    phase == PlayerPhase.REST && nextExercise != null -> nextExercise
                    else -> currentExercise
                }
                val demoAnimation = if (isFinalRecovery) {
                    DemoAnimationType.BREATH_FOCUS
                } else {
                    demoExercise.animationType
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PlayerCard,
                    border = BorderStroke(
                        1.dp,
                        when (phase) {
                            PlayerPhase.WARM_UP -> SolarAmber.copy(alpha = 0.45f)
                            PlayerPhase.GET_READY, PlayerPhase.WARM_UP_REST, PlayerPhase.REST -> VitalityTealLight.copy(alpha = 0.4f)
                            else -> PlayerOutline
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ExerciseDemoCanvas(
                            animationType = demoAnimation,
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
                                    text = when {
                                        phase == PlayerPhase.GET_READY -> "STARTING SOON"
                                        phase == PlayerPhase.WARM_UP -> "WARM-UP · ${demoExercise.targetMuscles.removePrefix("Warm-Up · ")}"
                                        isBeforeMainPractice -> "PRACTICE UP NEXT"
                                        phase == PlayerPhase.WARM_UP_REST -> "NEXT WARM-UP PREVIEW"
                                        isFinalRecovery -> "COOL DOWN & BREATHE"
                                        phase == PlayerPhase.REST -> "UP NEXT PREVIEW"
                                        else -> demoExercise.targetMuscles
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (phase) {
                                        PlayerPhase.WARM_UP -> SolarAmber
                                        PlayerPhase.GET_READY, PlayerPhase.WARM_UP_REST, PlayerPhase.REST -> VitalityTealLight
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
                        if (!isFinalRecovery) {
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
                }

                Spacer(Modifier.height(18.dp))

                // Phase Title
                Text(
                    text = when {
                        phase == PlayerPhase.GET_READY -> "Get Ready: ${firstMove.name}"
                        phase == PlayerPhase.WARM_UP -> currentWarmUp?.name ?: "Warm-Up"
                        isBeforeMainPractice -> "Practice Next: ${exercises.first().name}"
                        phase == PlayerPhase.WARM_UP_REST -> "Up Next: ${nextWarmUp?.name ?: exercises.first().name}"
                        isFinalRecovery -> "Recover After ${currentExercise.name}"
                        phase == PlayerPhase.REST -> "Up Next: ${nextExercise?.name ?: "Cool Down"}"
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
                            text = when {
                                phase == PlayerPhase.GET_READY -> "Set up your space and breathe steadily before starting. Tap +15s if you need more prep time."
                                phase == PlayerPhase.WARM_UP -> currentWarmUp?.coachingCue ?: "Move lightly and loosen your joints."
                                isBeforeMainPractice -> "Warm-up complete! Catch your breath before main practice begins. Tap +15s if you need longer."
                                phase == PlayerPhase.WARM_UP_REST -> "Shake out your limbs and take a calm breath between warm-up moves."
                                isFinalRecovery -> "Every exercise is done! Breathe deep and let your heart rate settle before finishing."
                                phase == PlayerPhase.REST -> "Breathe deep and shake out your limbs. Tap +15s if you need extra recovery."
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
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = DateKeyUtils.formatDuration(remainingSeconds),
                            style = MaterialTheme.typography.displayMedium,
                            color = PlayerText
                        )
                        Text(
                            text = when {
                                phase == PlayerPhase.GET_READY -> "GET READY"
                                phase == PlayerPhase.WARM_UP -> "WARM-UP"
                                isBeforeMainPractice -> "PREP REST"
                                phase == PlayerPhase.WARM_UP_REST -> "REST"
                                isFinalRecovery -> "RECOVERY"
                                phase == PlayerPhase.REST -> "REST"
                                else -> currentExercise.repsHint.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when (phase) {
                                PlayerPhase.WARM_UP -> SolarAmber
                                PlayerPhase.GET_READY, PlayerPhase.WARM_UP_REST, PlayerPhase.REST -> VitalityTealLight
                                else -> PlayerTextMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Skip Warm-Up action during WARM_UP (lands in before-practice rest)
                if (phase == PlayerPhase.WARM_UP) {
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            warmUpIndex = warmUps.lastIndex
                            phase = PlayerPhase.WARM_UP_REST
                            isPaused = false
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SolarAmber.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("player_skip_warmup_button")
                    ) {
                        Icon(
                            PulseIcons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Skip Warm-Up",
                            color = SolarAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Rest Adjust & Skip Controls during GET_READY, WARM_UP_REST, and REST
                if (phase.isRestLike()) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                remainingSeconds = (remainingSeconds - 5).coerceAtLeast(3)
                                phaseTotalSeconds = maxOf(phaseTotalSeconds, remainingSeconds)
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PlayerOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("player_rest_minus_button")
                        ) {
                            Icon(PulseIcons.Rounded.Remove, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("5s", color = PlayerText, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                remainingSeconds = (remainingSeconds + 15).coerceAtMost(600)
                                phaseTotalSeconds = maxOf(phaseTotalSeconds, remainingSeconds)
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, PlayerOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("player_rest_plus_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("15s", color = PlayerText, maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val skipLabel = when {
                        phase == PlayerPhase.GET_READY -> "Start Now"
                        isBeforeMainPractice -> "Start Practice"
                        isFinalRecovery -> "Finish Workout"
                        else -> "Skip Rest"
                    }
                    OutlinedButton(
                        onClick = { advancePhase() },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, VitalityTealLight.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("player_skip_rest_button")
                    ) {
                        Icon(
                            PulseIcons.Rounded.SkipNext,
                            contentDescription = null,
                            tint = VitalityTealLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            skipLabel,
                            color = VitalityTealLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                // Main Transport Controls
                val canGoPrev = phase != PlayerPhase.GET_READY && phase != PlayerPhase.COMPLETE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            when (phase) {
                                PlayerPhase.GET_READY -> Unit
                                PlayerPhase.WARM_UP -> {
                                    if (warmUpIndex > 0) {
                                        warmUpIndex--
                                        phase = PlayerPhase.WARM_UP_REST
                                    } else {
                                        phase = PlayerPhase.GET_READY
                                    }
                                }
                                PlayerPhase.WARM_UP_REST -> {
                                    phase = PlayerPhase.WARM_UP
                                }
                                PlayerPhase.EXERCISE -> {
                                    if (exerciseIndex > 0) {
                                        exerciseIndex--
                                        phase = PlayerPhase.REST
                                    } else if (warmUps.isNotEmpty()) {
                                        warmUpIndex = warmUps.lastIndex
                                        phase = PlayerPhase.WARM_UP_REST
                                    } else {
                                        phase = PlayerPhase.GET_READY
                                    }
                                }
                                PlayerPhase.REST -> {
                                    phase = PlayerPhase.EXERCISE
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
                                tint = if (phase.isRestLike() || phase == PlayerPhase.WARM_UP) PlayerBg else Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { advancePhase() },
                        shape = CircleShape,
                        color = PlayerCardElevated,
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("player_next_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                PulseIcons.Rounded.SkipNext,
                                contentDescription = when {
                                    phase == PlayerPhase.GET_READY -> "Start now"
                                    phase == PlayerPhase.WARM_UP -> "Rest after warm-up"
                                    isBeforeMainPractice -> "Start practice"
                                    phase == PlayerPhase.WARM_UP_REST -> "Next warm-up"
                                    isFinalRecovery -> "Finish workout"
                                    phase == PlayerPhase.REST -> "Skip rest"
                                    else -> "Rest after exercise"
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
