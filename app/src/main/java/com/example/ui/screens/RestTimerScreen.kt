package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.coach.VoiceCoach
import com.example.data.DateKeyUtils
import com.example.ui.components.CircularProgressRing
import com.example.ui.theme.PlayerBg
import com.example.ui.theme.PlayerCard
import com.example.ui.theme.PlayerCardElevated
import com.example.ui.theme.PlayerOutline
import com.example.ui.theme.PlayerText
import com.example.ui.theme.PlayerTextMuted
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.VitalityTealLight
import kotlinx.coroutines.delay
import com.example.ui.icons.PulseIcons

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestTimerScreen(
    initialRestSeconds: Int,
    voiceCoachEnabled: Boolean,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val coach = remember(context) { VoiceCoach(context, voiceCoachEnabled) }
    DisposableEffect(Unit) { onDispose { coach.shutdown() } }

    var voiceOn by remember { mutableStateOf(voiceCoachEnabled) }
    var hiitMode by remember { mutableStateOf(false) }

    // Simple rest state
    var restPreset by remember { mutableIntStateOf(initialRestSeconds.coerceIn(15, 300)) }
    // HIIT interval state
    var workSeconds by remember { mutableIntStateOf(40) }
    var hiitRestSeconds by remember { mutableIntStateOf(20) }
    var totalRounds by remember { mutableIntStateOf(6) }
    var currentRound by remember { mutableIntStateOf(1) }
    var inWorkInterval by remember { mutableStateOf(true) }

    var running by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var phaseTotal by remember { mutableIntStateOf(restPreset) }
    var remaining by remember { mutableIntStateOf(restPreset) }

    LaunchedEffect(voiceOn) { coach.enabled = voiceOn }

    fun resetTimer() {
        running = false
        completed = false
        currentRound = 1
        inWorkInterval = true
        phaseTotal = if (hiitMode) workSeconds else restPreset
        remaining = phaseTotal
    }

    LaunchedEffect(hiitMode, restPreset, workSeconds, hiitRestSeconds) {
        if (!running && !completed) {
            currentRound = 1
            inWorkInterval = true
            phaseTotal = if (hiitMode) workSeconds else restPreset
            remaining = phaseTotal
        }
    }

    LaunchedEffect(running) {
        while (running) {
            delay(1000L)
            if (remaining > 1) {
                remaining--
                if (remaining in 1..3) {
                    coach.speak("$remaining")
                    coach.pulseHaptic(25L)
                }
            } else {
                if (!hiitMode) {
                    coach.speak("Rest complete. Time for your next set!")
                    coach.pulseHaptic(110L)
                    running = false
                    completed = true
                    remaining = 0
                } else {
                    if (inWorkInterval) {
                        inWorkInterval = false
                        phaseTotal = hiitRestSeconds
                        remaining = hiitRestSeconds
                        coach.speak("Rest for $hiitRestSeconds seconds.")
                        coach.pulseHaptic(70L)
                    } else if (currentRound < totalRounds) {
                        currentRound++
                        inWorkInterval = true
                        phaseTotal = workSeconds
                        remaining = workSeconds
                        coach.speak("Round $currentRound. Go!")
                        coach.pulseHaptic(70L)
                    } else {
                        coach.speak("HIIT session complete! Well done.")
                        coach.pulseHaptic(140L)
                        running = false
                        completed = true
                        remaining = 0
                    }
                }
            }
        }
    }

    val activeColor = if (hiitMode && inWorkInterval) PulseCoral else VitalityTealLight
    val progress = if (phaseTotal > 0) remaining.toFloat() / phaseTotal.toFloat() else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlayerBg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("rest_timer_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close timer", tint = PlayerText)
                }
                Text(
                    text = if (hiitMode) "HIIT Interval Timer" else "Rest Timer",
                    style = MaterialTheme.typography.titleLarge,
                    color = PlayerText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                IconButton(
                    onClick = { voiceOn = !voiceOn },
                    modifier = Modifier.testTag("rest_timer_voice_toggle")
                ) {
                    Icon(
                        imageVector = if (voiceOn) PulseIcons.Rounded.VolumeUp else PulseIcons.Rounded.VolumeOff,
                        contentDescription = if (voiceOn) "Mute voice cues" else "Enable voice cues",
                        tint = if (voiceOn) VitalityTealLight else PlayerTextMuted
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !hiitMode,
                    onClick = {
                        if (hiitMode) {
                            hiitMode = false
                            resetTimer()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = VitalityTealLight,
                        activeContentColor = PlayerBg,
                        inactiveContainerColor = PlayerCard,
                        inactiveContentColor = PlayerTextMuted,
                        activeBorderColor = VitalityTealLight,
                        inactiveBorderColor = PlayerOutline
                    )
                ) { Text("Simple Rest") }
                SegmentedButton(
                    selected = hiitMode,
                    onClick = {
                        if (!hiitMode) {
                            hiitMode = true
                            resetTimer()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = PulseCoral,
                        activeContentColor = Color.White,
                        inactiveContainerColor = PlayerCard,
                        inactiveContentColor = PlayerTextMuted,
                        activeBorderColor = PulseCoral,
                        inactiveBorderColor = PlayerOutline
                    )
                ) { Text("HIIT Intervals") }
            }

            Spacer(Modifier.height(36.dp))

            CircularProgressRing(
                progress = progress,
                color = activeColor,
                trackColor = PlayerOutline,
                strokeWidth = 16.dp,
                modifier = Modifier.size(248.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = when {
                            completed && hiitMode -> "SESSION COMPLETE!"
                            completed -> "REST COMPLETE!"
                            hiitMode -> if (inWorkInterval) "WORK · R$currentRound/$totalRounds" else "REST · R$currentRound/$totalRounds"
                            running -> "RECOVERING"
                            else -> "READY"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = activeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = DateKeyUtils.formatDuration(remaining),
                        style = MaterialTheme.typography.displayLarge,
                        color = PlayerText,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            if (!hiitMode) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(30, 45, 60, 90, 120).forEach { secs ->
                        FilterChip(
                            selected = restPreset == secs,
                            onClick = {
                                running = false
                                completed = false
                                restPreset = secs
                                phaseTotal = secs
                                remaining = secs
                            },
                            label = { Text("${secs}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VitalityTealLight,
                                selectedLabelColor = PlayerBg,
                                containerColor = PlayerCard,
                                labelColor = PlayerText
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = {
                            completed = false
                            remaining = (remaining - 15).coerceAtLeast(5)
                            phaseTotal = maxOf(phaseTotal, remaining)
                        },
                        border = BorderStroke(1.dp, PlayerOutline),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(PulseIcons.Rounded.Remove, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("15s", color = PlayerText)
                    }
                    OutlinedButton(
                        onClick = {
                            completed = false
                            remaining = (remaining + 15).coerceAtMost(600)
                            phaseTotal = maxOf(phaseTotal, remaining)
                        },
                        border = BorderStroke(1.dp, PlayerOutline),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = PlayerText, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("15s", color = PlayerText)
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = PlayerCard,
                    border = BorderStroke(1.dp, PlayerOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IntervalStepperRow("Work", "${workSeconds}s",
                            onDec = { completed = false; workSeconds = (workSeconds - 5).coerceAtLeast(10) },
                            onInc = { completed = false; workSeconds = (workSeconds + 5).coerceAtMost(180) }
                        )
                        IntervalStepperRow("Rest", "${hiitRestSeconds}s",
                            onDec = { completed = false; hiitRestSeconds = (hiitRestSeconds - 5).coerceAtLeast(5) },
                            onInc = { completed = false; hiitRestSeconds = (hiitRestSeconds + 5).coerceAtMost(120) }
                        )
                        IntervalStepperRow("Rounds", "$totalRounds",
                            onDec = { completed = false; totalRounds = (totalRounds - 1).coerceAtLeast(1) },
                            onInc = { completed = false; totalRounds = (totalRounds + 1).coerceAtMost(20) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(32.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { resetTimer() },
                    shape = CircleShape,
                    color = PlayerCardElevated,
                    modifier = Modifier
                        .size(60.dp)
                        .testTag("rest_timer_reset_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Reset timer",
                            tint = PlayerText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        if (completed) {
                            completed = false
                            currentRound = 1
                            inWorkInterval = true
                            phaseTotal = if (hiitMode) workSeconds else restPreset
                            remaining = phaseTotal
                            running = true
                        } else {
                            running = !running
                        }
                        if (running && hiitMode) {
                            coach.speak(if (inWorkInterval) "Round $currentRound. Go!" else "Rest.")
                        } else if (running) {
                            coach.speak("Rest timer started.")
                        }
                    },
                    shape = CircleShape,
                    color = activeColor,
                    modifier = Modifier
                        .size(80.dp)
                        .testTag("rest_timer_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (running) PulseIcons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (running) "Pause timer" else "Start timer",
                            tint = if (activeColor == VitalityTealLight) PlayerBg else Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun IntervalStepperRow(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = PlayerText)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDec) {
                Icon(PulseIcons.Rounded.Remove, contentDescription = "Decrease $label", tint = PlayerText)
            }
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = PlayerText,
                maxLines = 1,
                modifier = Modifier.widthIn(min = 56.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            IconButton(onClick = onInc) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = PlayerText)
            }
        }
    }
}
