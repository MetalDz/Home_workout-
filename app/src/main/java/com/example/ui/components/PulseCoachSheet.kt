package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.CoachContextSnapshot
import com.example.ai.CoachMessage
import com.example.ai.CoachUiState
import com.example.ai.CustomPlanUiState
import com.example.ai.CustomWorkoutRequest
import com.example.ai.DailyCoachInsight
import com.example.ai.DailyInsightUiState
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutRoutine
import com.example.ui.theme.SkyHydration
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.VitalityTeal
import java.util.Locale
import com.example.ui.icons.PulseIcons

private val QUICK_COACH_PROMPTS = listOf(
    "Check on me today",
    "Post-workout recovery flow",
    "Tendon strength routine",
    "Stomach vacuum form guide",
    "5-min focus breathing",
    "Analyze my steps",
    "Beginner upper body plan",
    "Quick Kung Fu stance tip",
    "Review my sleep schedule"
)

private val BUILDER_FOCUS_AREAS = listOf(
    "Recovery",
    "Tendon & Joints",
    "Vacuum Belly",
    "Focus",
    "Core",
    "Upper Body",
    "Lower Body",
    "Back & Posture",
    "Calisthenics",
    "Kung Fu",
    "Full Body",
    "HIIT"
)

private val BUILDER_LEVELS = listOf("Beginner", "Medium", "Advanced")
private val BUILDER_DURATIONS = listOf(5, 10, 15)

enum class CoachSheetTab {
    CHAT,
    DAILY_BRIEF,
    BUILD_PLAN
}

@Composable
fun CoachQuickButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.35f)),
        modifier = modifier
            .height(48.dp)
            .testTag("open_coach_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 12.dp else 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = PulseIcons.Rounded.AutoAwesome,
                contentDescription = "Open Pulse Coach assistant",
                tint = VitalityTeal,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Coach",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PulseCoachSheet(
    snapshot: CoachContextSnapshot,
    messages: List<CoachMessage>,
    uiState: CoachUiState,
    insightState: DailyInsightUiState,
    customPlanState: CustomPlanUiState,
    initialTab: CoachSheetTab = CoachSheetTab.CHAT,
    onSendMessage: (String) -> Unit,
    onRetryChat: () -> Unit,
    onClearChat: () -> Unit,
    onGenerateBrief: () -> Unit,
    onRetryBrief: () -> Unit,
    onGenerateCustomPlan: (CustomWorkoutRequest) -> Unit,
    onRetryCustomPlan: () -> Unit,
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = uiState is CoachUiState.Loading || uiState is CoachUiState.Streaming

    LaunchedEffect(activeTab, messages.size, uiState) {
        if (activeTab == CoachSheetTab.CHAT) {
            val totalItems = messages.size +
                (if (uiState is CoachUiState.Loading || uiState is CoachUiState.Streaming || uiState is CoachUiState.Error) 1 else 0)
            if (totalItems > 0) {
                if (uiState is CoachUiState.Streaming) {
                    listState.scrollToItem(totalItems - 1)
                } else {
                    listState.animateScrollToItem(totalItems - 1)
                }
            }
        }
    }

    val submitCurrentInput: () -> Unit = {
        val trimmed = inputText.trim()
        if (trimmed.isNotEmpty() && !isBusy) {
            onSendMessage(trimmed)
            inputText = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = VitalityTeal.copy(alpha = 0.14f),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = PulseIcons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = VitalityTeal,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Pulse Coach",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(VitalityTeal)
                        )
                    }
                    Text(
                        text = "Chat, daily briefs & custom workouts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (activeTab == CoachSheetTab.CHAT && messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("coach_clear_button")
                    ) {
                        Icon(
                            imageVector = PulseIcons.Rounded.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("coach_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Pulse Coach",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Mode toggle: Chat | Brief | Build Plan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoachModePill(
                    selected = activeTab == CoachSheetTab.CHAT,
                    icon = PulseIcons.Rounded.ChatBubbleOutline,
                    label = "Chat",
                    onClick = { activeTab = CoachSheetTab.CHAT },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_tab_chat")
                )
                CoachModePill(
                    selected = activeTab == CoachSheetTab.DAILY_BRIEF,
                    icon = PulseIcons.Rounded.Insights,
                    label = "Brief",
                    onClick = {
                        activeTab = CoachSheetTab.DAILY_BRIEF
                        if (insightState is DailyInsightUiState.Idle) {
                            onGenerateBrief()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_tab_brief")
                )
                CoachModePill(
                    selected = activeTab == CoachSheetTab.BUILD_PLAN,
                    icon = PulseIcons.Rounded.FitnessCenter,
                    label = "Build",
                    onClick = { activeTab = CoachSheetTab.BUILD_PLAN },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_tab_build_plan")
                )
            }

            Spacer(Modifier.height(8.dp))

            // Live context pill strip
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    val kmText = remember(snapshot.distanceKm) {
                        String.format(Locale.US, "%.1f km", snapshot.distanceKm)
                    }
                    ContextMiniPill(
                        icon = PulseIcons.AutoMirrored.Rounded.DirectionsWalk,
                        label = "${snapshot.stepsToday} · $kmText",
                        tint = VitalityTeal
                    )
                }
                item {
                    ContextMiniPill(
                        icon = PulseIcons.Rounded.WaterDrop,
                        label = "${snapshot.waterGlasses}/${snapshot.waterGoalGlasses} water",
                        tint = SkyHydration
                    )
                }
                item {
                    ContextMiniPill(
                        icon = PulseIcons.Rounded.LocalFireDepartment,
                        label = "${snapshot.caloriesLeft} kcal left",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                item {
                    ContextMiniPill(
                        icon = Icons.Rounded.CheckCircle,
                        label = "${snapshot.habitsDone}/${snapshot.habitsTotal} habits",
                        tint = VitalityTeal
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                CoachSheetTab.DAILY_BRIEF -> {
                    DailyBriefPanel(
                        snapshot = snapshot,
                        insightState = insightState,
                        onGenerateBrief = onGenerateBrief,
                        onRetryBrief = onRetryBrief,
                        onOpenRoutine = onOpenRoutine,
                        onStartRoutine = onStartRoutine,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                CoachSheetTab.BUILD_PLAN -> {
                    CustomWorkoutBuilderPanel(
                        customPlanState = customPlanState,
                        onGenerateCustomPlan = onGenerateCustomPlan,
                        onRetryCustomPlan = onRetryCustomPlan,
                        onOpenRoutine = onOpenRoutine,
                        onStartRoutine = onStartRoutine,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }

                CoachSheetTab.CHAT -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (messages.isEmpty() && uiState is CoachUiState.Idle) {
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "Ready to check in, ${snapshot.firstName}?",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Ask about stomach vacuum technique, focus breathwork, Beginner/Medium/Advanced progressions, or tap Build to generate a custom workout right now.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        items(messages, key = { it.id }) { msg ->
                            val matchedRoutine = if (!msg.isUser && msg.matchedRoutineId != null) {
                                WorkoutCatalog.routineByIdOrNull(msg.matchedRoutineId)
                            } else null
                            CoachMessageBubble(
                                message = msg,
                                matchedRoutine = matchedRoutine,
                                onStartRoutine = onStartRoutine
                            )
                        }

                        when (uiState) {
                            CoachUiState.Loading -> {
                                item(key = "coach_loading") {
                                    CoachThinkingBubble("Checking your day...")
                                }
                            }
                            is CoachUiState.Streaming -> {
                                item(key = "coach_streaming") {
                                    CoachMessageBubble(
                                        message = CoachMessage(
                                            id = "streaming",
                                            isUser = false,
                                            text = uiState.text
                                        ),
                                        isStreaming = true
                                    )
                                }
                            }
                            is CoachUiState.Error -> {
                                item(key = "coach_error") {
                                    CoachErrorBanner(
                                        message = uiState.message,
                                        onRetry = onRetryChat
                                    )
                                }
                            }
                            CoachUiState.Idle -> Unit
                        }
                    }

                    // Quick prompts
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(QUICK_COACH_PROMPTS) { prompt ->
                            AssistChip(
                                onClick = { if (!isBusy) onSendMessage(prompt) },
                                enabled = !isBusy,
                                label = {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    labelColor = MaterialTheme.colorScheme.onSurface
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("coach_quick_prompt_${prompt.lowercase().replace(" ", "_").replace("?", "")}")
                            )
                        }
                    }

                    // Input bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    text = "Ask Pulse Coach...",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            singleLine = false,
                            maxLines = 3,
                            enabled = !isBusy,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { submitCurrentInput() }
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("coach_message_input")
                        )

                        val canSend by remember(isBusy) {
                            derivedStateOf { inputText.isNotBlank() && !isBusy }
                        }
                        Surface(
                            onClick = { if (canSend) submitCurrentInput() },
                            shape = CircleShape,
                            color = if (canSend) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("coach_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send message to Pulse Coach",
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoachModePill(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomWorkoutBuilderPanel(
    customPlanState: CustomPlanUiState,
    onGenerateCustomPlan: (CustomWorkoutRequest) -> Unit,
    onRetryCustomPlan: () -> Unit,
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFocus by rememberSaveable { mutableStateOf("Vacuum Belly") }
    var selectedLevel by rememberSaveable { mutableStateOf("Beginner") }
    var selectedMinutes by rememberSaveable { mutableIntStateOf(10) }
    var noteText by rememberSaveable { mutableStateOf("") }
    val isLoading = customPlanState is CustomPlanUiState.Loading

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AI Custom Workout Builder",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose your target area, level, and time. Gemini assembles a real animated routine with a warm-up and voice cues.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Focus area", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BUILDER_FOCUS_AREAS.forEach { focus ->
                            FilterChip(
                                selected = selectedFocus == focus,
                                onClick = { selectedFocus = focus },
                                label = { Text(focus, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VitalityTeal.copy(alpha = 0.16f),
                                    selectedLabelColor = VitalityTeal
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("builder_focus_${focus.lowercase().replace(" ", "_").replace("&", "and")}")
                            )
                        }
                    }

                    Text("Level", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BUILDER_LEVELS.forEach { level ->
                            val tint = when (level) {
                                "Beginner" -> VitalityTeal
                                "Medium" -> SolarAmber
                                else -> MaterialTheme.colorScheme.primary
                            }
                            FilterChip(
                                selected = selectedLevel == level,
                                onClick = { selectedLevel = level },
                                label = { Text(level) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tint.copy(alpha = 0.16f),
                                    selectedLabelColor = tint
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("builder_level_${level.lowercase()}")
                            )
                        }
                    }

                    Text("Length", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BUILDER_DURATIONS.forEach { mins ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                label = { Text("$mins min") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("builder_duration_$mins")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(120) },
                        label = { Text("Optional goal or constraint") },
                        placeholder = { Text("e.g., quiet, knee-friendly, morning focus") },
                        singleLine = true,
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("builder_note_input")
                    )

                    Button(
                        onClick = {
                            onGenerateCustomPlan(
                                CustomWorkoutRequest(
                                    focusArea = selectedFocus,
                                    difficulty = selectedLevel,
                                    durationMinutes = selectedMinutes,
                                    note = noteText
                                )
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("builder_generate_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Building your routine...")
                        } else {
                            Icon(PulseIcons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Custom Workout")
                        }
                    }
                }
            }
        }

        when (customPlanState) {
            CustomPlanUiState.Idle, CustomPlanUiState.Loading -> Unit
            is CustomPlanUiState.Error -> {
                item {
                    CoachErrorBanner(
                        message = customPlanState.message,
                        onRetry = onRetryCustomPlan
                    )
                }
            }
            is CustomPlanUiState.Success -> {
                item {
                    val routine = customPlanState.routine
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_generated_routine_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PulseAsyncImage(
                                    resId = routine.imageRes,
                                    contentDescription = routine.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "CUSTOM AI PLAN · ${routine.difficulty.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VitalityTeal,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = routine.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${routine.estimatedMinutes} min · ~${routine.estimatedCalories} kcal · ${routine.exercises.size} moves",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = customPlanState.rationale,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    routine.exercises.forEachIndexed { idx, ex ->
                                        Text(
                                            text = "${idx + 1}. ${ex.name} (${ex.durationSeconds}s)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onOpenRoutine(routine) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("builder_view_details_button")
                                ) {
                                    Text("Preview")
                                }
                                Button(
                                    onClick = { onStartRoutine(routine) },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("builder_start_now_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start Now")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyBriefPanel(
    snapshot: CoachContextSnapshot,
    insightState: DailyInsightUiState,
    onGenerateBrief: () -> Unit,
    onRetryBrief: () -> Unit,
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (insightState) {
            DailyInsightUiState.Idle -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Today's Personalized Brief",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Generate a quick check-in based on your live steps, distance, hydration, habits, calories, and sleep rhythm—with a recommended workout ready to launch.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onGenerateBrief,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("generate_daily_brief_button")
                            ) {
                                Icon(PulseIcons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Generate Today's Brief")
                            }
                        }
                    }
                }
            }

            DailyInsightUiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = VitalityTeal
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Building your daily brief for ${snapshot.firstName}...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            is DailyInsightUiState.Error -> {
                item {
                    CoachErrorBanner(
                        message = insightState.message,
                        onRetry = onRetryBrief
                    )
                }
            }

            is DailyInsightUiState.Success -> {
                val insight = insightState.insight
                val recommendedRoutine = WorkoutCatalog.routineById(insight.recommendedRoutineId)

                item {
                    DailyBriefCard(
                        insight = insight,
                        routine = recommendedRoutine,
                        onOpenRoutine = onOpenRoutine,
                        onStartRoutine = onStartRoutine,
                        onRefresh = onGenerateBrief
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyBriefCard(
    insight: DailyCoachInsight,
    routine: WorkoutRoutine,
    onOpenRoutine: (WorkoutRoutine) -> Unit,
    onStartRoutine: (WorkoutRoutine) -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_brief_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = insight.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_daily_brief_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh daily brief",
                            tint = VitalityTeal
                        )
                    }
                }
                Text(
                    text = insight.checkInSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SkyHydration.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, SkyHydration.copy(alpha = 0.25f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(PulseIcons.Rounded.WaterDrop, contentDescription = null, tint = SkyHydration, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hydration", style = MaterialTheme.typography.labelMedium, color = SkyHydration, fontWeight = FontWeight.Bold)
                    }
                    Text(insight.hydrationNudge, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = VitalityTeal.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.25f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(PulseIcons.AutoMirrored.Rounded.DirectionsWalk, contentDescription = null, tint = VitalityTeal, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Steps", style = MaterialTheme.typography.labelMedium, color = VitalityTeal, fontWeight = FontWeight.Bold)
                    }
                    Text(insight.stepTip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        if (insight.actionTips.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Next Focus",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    insight.actionTips.forEachIndexed { idx, tip ->
                        Row(verticalAlignment = Alignment.Top) {
                            Surface(
                                shape = CircleShape,
                                color = SolarAmber.copy(alpha = 0.18f),
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SolarAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("brief_recommended_routine_card")
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulseAsyncImage(
                        resId = routine.imageRes,
                        contentDescription = routine.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "RECOMMENDED TODAY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = routine.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${routine.estimatedMinutes} min · ~${routine.estimatedCalories} kcal · ${routine.difficulty}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = insight.recommendedReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onOpenRoutine(routine) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("brief_view_routine_button")
                    ) {
                        Text("Details")
                    }
                    Button(
                        onClick = { onStartRoutine(routine) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("brief_start_routine_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Start Now")
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMiniPill(
    icon: ImageVector,
    label: String,
    tint: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CoachMessageBubble(
    message: CoachMessage,
    isStreaming: Boolean = false,
    matchedRoutine: WorkoutRoutine? = null,
    onStartRoutine: ((WorkoutRoutine) -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (message.isUser) 20.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 20.dp
            ),
            color = if (message.isUser) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurface
                )
                if (isStreaming) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = VitalityTeal
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Writing...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        if (matchedRoutine != null && onStartRoutine != null) {
            Spacer(Modifier.height(6.dp))
            Surface(
                onClick = { onStartRoutine(matchedRoutine) },
                shape = RoundedCornerShape(50),
                color = VitalityTeal.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, VitalityTeal.copy(alpha = 0.35f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("chat_start_routine_${matchedRoutine.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = VitalityTeal, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Start ${matchedRoutine.title}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CoachThinkingBubble(label: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = 6.dp,
                bottomEnd = 20.dp
            ),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = VitalityTeal
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CoachErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_error_banner"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = PulseIcons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("coach_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Retry")
            }
        }
    }
}
