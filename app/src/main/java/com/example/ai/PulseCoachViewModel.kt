package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.WorkoutCatalog
import com.example.data.WorkoutRoutine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val TAG = "PulseCoachViewModel"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_HISTORY_MESSAGES = 12

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class CoachContextSnapshot(
    val firstName: String = "Athlete",
    val workoutStreakDays: Int = 0,
    val activeMinutesToday: Int = 0,
    val activeMinutesGoal: Int = 30,
    val caloriesConsumed: Int = 0,
    val caloriesBurned: Int = 0,
    val caloriesLeft: Int = 0,
    val caloriesGoal: Int = 2000,
    val stepsToday: Int = 0,
    val stepsGoal: Int = 8000,
    val distanceKm: Double = 0.0,
    val stepCalories: Int = 0,
    val stepSourceLabel: String = "Manual logging",
    val manualStepOffset: Int = 0,
    val strideCm: Int = 76,
    val paceStepsPerMin: Int = 0,
    val waterGlasses: Int = 0,
    val waterGoalGlasses: Int = 8,
    val habitsDone: Int = 0,
    val habitsTotal: Int = 0,
    val sleepReminderEnabled: Boolean = false,
    val sleepHour: Int = 23,
    val sleepMinute: Int = 0,
    val wakeReminderEnabled: Boolean = false,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 0,
    val currentTimeLabel: String = ""
) {
    fun formatPromptContext(): String {
        val sleepInfo = if (sleepReminderEnabled) {
            "bedtime reminder %02d:%02d".format(Locale.US, sleepHour, sleepMinute)
        } else {
            "bedtime reminder off"
        }
        val wakeInfo = if (wakeReminderEnabled) {
            "wake-up reminder %02d:%02d".format(Locale.US, wakeHour, wakeMinute)
        } else {
            "wake-up reminder off"
        }
        val distanceStr = String.format(Locale.US, "%.2f km", distanceKm)
        val paceNote = if (paceStepsPerMin > 0) " | Current pace: $paceStepsPerMin spm" else ""
        val offsetNote = if (manualStepOffset != 0) " (manual offset $manualStepOffset)" else ""
        return buildString {
            appendLine("[Live PulseHome Snapshot]")
            appendLine("User: $firstName | Time: $currentTimeLabel")
            appendLine("Streak: $workoutStreakDays day(s) | Active today: $activeMinutesToday / $activeMinutesGoal min")
            appendLine("Calories: $caloriesConsumed eaten, $caloriesBurned burned, $caloriesLeft left (goal $caloriesGoal kcal)")
            appendLine("Steps: $stepsToday / $stepsGoal ($distanceStr, ~$stepCalories walking kcal, stride ${strideCm}cm, source: $stepSourceLabel$offsetNote)$paceNote")
            appendLine("Water: $waterGlasses / $waterGoalGlasses glasses")
            appendLine("Habits done today: $habitsDone / $habitsTotal")
            appendLine("Sleep schedule: $sleepInfo, $wakeInfo")
        }.trim()
    }
}

data class CoachMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val matchedRoutineId: String? = null
)

data class DailyCoachInsight(
    val headline: String,
    val checkInSummary: String,
    val actionTips: List<String>,
    val recommendedRoutineId: String,
    val recommendedReason: String,
    val hydrationNudge: String,
    val stepTip: String
)

data class CustomWorkoutRequest(
    val focusArea: String,
    val difficulty: String,
    val durationMinutes: Int,
    val note: String
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data class Error(val message: String, val failedPrompt: String? = null) : CoachUiState
}

sealed interface DailyInsightUiState {
    data object Idle : DailyInsightUiState
    data object Loading : DailyInsightUiState
    data class Success(val insight: DailyCoachInsight) : DailyInsightUiState
    data class Error(val message: String) : DailyInsightUiState
}

sealed interface CustomPlanUiState {
    data object Idle : CustomPlanUiState
    data object Loading : CustomPlanUiState
    data class Success(val routine: WorkoutRoutine, val rationale: String) : CustomPlanUiState
    data class Error(val message: String) : CustomPlanUiState
}

class PulseCoachViewModel : ViewModel() {

    private val routineIds: List<String> by lazy {
        WorkoutCatalog.routines.map { it.id }
    }

    private val routinesByTitleLength: List<Pair<String, String>> by lazy {
        WorkoutCatalog.routines
            .sortedByDescending { it.title.length }
            .map { it.title.lowercase(Locale.ROOT) to it.id }
    }

    private val allExerciseIds: List<String> by lazy {
        WorkoutCatalog.allExercises.map { it.id }
    }

    private val availableRoutinesSummary: String by lazy {
        WorkoutCatalog.routines.joinToString(separator = "; ") { routine ->
            "[id=${routine.id}] ${routine.title} (${routine.category}, ${routine.difficulty}, ${routine.estimatedMinutes} min, ~${routine.estimatedCalories} kcal)"
        }
    }

    private val availableExercisesSummary: String by lazy {
        WorkoutCatalog.allExercises.joinToString(separator = "; ") { ex ->
            "[id=${ex.id}] ${ex.name} (${ex.targetMuscles}, ${ex.durationSeconds}s)"
        }
    }

    private val coachSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are Pulse Coach, a calm, encouraging personal home-workout, breathwork, and daily lifestyle assistant built into PulseHome.
                Keep replies concise, practical, and easy to read on a phone (usually 2–5 short sentences or a tight bullet list).
                Use the live PulseHome snapshot included with each user message to check in naturally on their real progress (steps, distance, walking calories, pace, water, calories, habits, active minutes, streak, and sleep/wake schedule) without repeating raw data mechanically.
                When suggesting workouts, prioritize routines from this exact PulseHome library by exact title: $availableRoutinesSummary. Every routine begins with a short guided warm-up before the main exercises.
                You coach Beginner, Medium, and Advanced training including tendon & joint conditioning (isometric calf/patellar/hamstring/wrist/grip holds, slow eccentric lowering, and Yi Jin Jing tendon pulls), active recovery & cool-down resets (Child's Pose, legs-up-the-wall, figure-4 release, cat-cow, physiological sigh), stomach vacuum (transverse abdominis / TVA) breathing holds, mental focus & box breathing (4-4-4-4), targeted upper/lower/core/back-posture workouts, calisthenics progressions, and Kung Fu Long Fist (Changquan) stance fundamentals.
                For tendon exercises, encourage calm 30–45s isometric holds or slow 3–4s eccentrics at pain-free tension (never pushing through sharp joint pain) and steady progression across weeks.
                For recovery sessions, keep effort light (2–3/10), lengthen exhales to calm the nervous system, and avoid forcing stretches past comfortable range.
                For stomach vacuums, remind users to exhale completely first, draw the navel gently up and inward without straining the neck, and never hold to dizziness.
                Avoid filler, markdown tables, or overly long lectures. For medical concerns, sharp pain, or injuries, advise pausing and consulting a qualified healthcare professional.
                """.trimIndent()
            )
        }
    }

    private val dailyInsightSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "headline" to Schema.string(description = "Short motivating headline (3-6 words) tailored to today's snapshot"),
                "checkInSummary" to Schema.string(description = "2 crisp sentences summarizing how today is going across steps, habits, active time, and sleep rhythm"),
                "actionTips" to Schema.array(
                    items = Schema.string(),
                    description = "Exactly 3 short, specific action items for the rest of today"
                ),
                "recommendedRoutineId" to Schema.enumeration(
                    values = routineIds,
                    description = "Exact routine id from PulseHome library best suited for today"
                ),
                "recommendedReason" to Schema.string(description = "1 short sentence explaining why this routine fits today's energy and progress"),
                "hydrationNudge" to Schema.string(description = "1 concise hydration tip based on current water glasses"),
                "stepTip" to Schema.string(description = "1 concise walking or pace tip based on current steps and distance")
            )
        )
    }

    private val customWorkoutSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Crisp 2-5 word routine title"),
                "subtitle" to Schema.string(description = "1 concise motivating sentence describing the routine goal"),
                "rationale" to Schema.string(description = "1 short sentence explaining why these exact moves fit the user's focus, level, and time"),
                "exerciseIds" to Schema.array(
                    items = Schema.enumeration(
                        values = allExerciseIds,
                        description = "Exact exercise id from the PulseHome master exercise library"
                    ),
                    description = "Ordered list of 4 to 7 exercises forming a cohesive flow"
                )
            )
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
                maxOutputTokens = 768
            }
        )

    private fun createStructuredModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                // Shared with internal thinking tokens; 4096 avoids ResponseStoppedException.
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryChatModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val primaryInsightModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, dailyInsightSchema)
    }
    private val fallbackInsightModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, dailyInsightSchema)
    }

    private val primaryPlanModel by lazy {
        createStructuredModel("gemini-4-hydrogen", ThinkingLevel.LOW, customWorkoutSchema)
    }
    private val fallbackPlanModel by lazy {
        createStructuredModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, customWorkoutSchema)
    }

    private val modelHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow<List<CoachMessage>>(emptyList())
    val messages: StateFlow<List<CoachMessage>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    private val _insightState = MutableStateFlow<DailyInsightUiState>(DailyInsightUiState.Idle)
    val insightState: StateFlow<DailyInsightUiState> = _insightState.asStateFlow()

    private val _customPlanState = MutableStateFlow<CustomPlanUiState>(CustomPlanUiState.Idle)
    val customPlanState: StateFlow<CustomPlanUiState> = _customPlanState.asStateFlow()

    private var lastSnapshot: CoachContextSnapshot = CoachContextSnapshot()
    private var lastPlanRequest: CustomWorkoutRequest? = null
    private var activeChatJob: Job? = null
    private var activeInsightJob: Job? = null
    private var activePlanJob: Job? = null

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun detectMentionedRoutineId(replyText: String): String? {
        val lower = replyText.lowercase(Locale.ROOT)
        return routinesByTitleLength.firstOrNull { (titleLower, _) -> lower.contains(titleLower) }?.second
    }

    fun sendMessage(rawText: String, snapshot: CoachContextSnapshot) {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) return
        if (_uiState.value is CoachUiState.Loading || _uiState.value is CoachUiState.Streaming) return

        lastSnapshot = snapshot
        val enrichedPrompt = "${snapshot.formatPromptContext()}\n\nUser message: $cleanText"

        val lastFailed = (_uiState.value as? CoachUiState.Error)?.failedPrompt
        if (lastFailed != cleanText) {
            _messages.value = _messages.value + CoachMessage(isUser = true, text = cleanText)
        }

        _uiState.value = CoachUiState.Loading

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            try {
                val historySnapshot = modelHistory.toList()
                val replyText = runWithFallback(
                    primary = primaryChatModel,
                    fallback = fallbackChatModel
                ) { model ->
                    _uiState.value = CoachUiState.Loading
                    val chat = model.startChat(history = historySnapshot)
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.value = CoachUiState.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString().trim()
                }

                if (replyText.isNotBlank()) {
                    modelHistory.add(content("user") { text(enrichedPrompt) })
                    modelHistory.add(content("model") { text(replyText) })
                    while (modelHistory.size > MAX_HISTORY_MESSAGES) {
                        modelHistory.removeAt(0)
                    }
                    _messages.value = _messages.value + CoachMessage(
                        isUser = false,
                        text = replyText,
                        matchedRoutineId = detectMentionedRoutineId(replyText)
                    )
                    _uiState.value = CoachUiState.Idle
                    if (BuildConfig.DEBUG) {
                        Log.d(TAG, "Coach replied (${replyText.length} chars)")
                    }
                } else {
                    _uiState.value = CoachUiState.Error(
                        message = "Pulse Coach returned an empty reply. Please try again.",
                        failedPrompt = cleanText
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach request timed out after fallback attempt", e)
                _uiState.value = CoachUiState.Error(
                    message = "Coach took too long to respond. Please check your connection and try again.",
                    failedPrompt = cleanText
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach generation failed", e)
                _uiState.value = CoachUiState.Error(
                    message = e.localizedMessage ?: "Could not reach Pulse Coach right now.",
                    failedPrompt = cleanText
                )
            }
        }
    }

    fun generateDailyBrief(snapshot: CoachContextSnapshot) {
        if (_insightState.value is DailyInsightUiState.Loading) return
        lastSnapshot = snapshot
        _insightState.value = DailyInsightUiState.Loading

        val prompt = buildString {
            appendLine(snapshot.formatPromptContext())
            appendLine()
            appendLine("Available PulseHome routines (choose one exact id for recommendedRoutineId):")
            appendLine(availableRoutinesSummary)
            appendLine()
            append("Generate a structured daily brief tailored to this exact moment and progress. Keep every field concise and practical.")
        }

        activeInsightJob?.cancel()
        activeInsightJob = viewModelScope.launch {
            try {
                val jsonString = runWithFallback(
                    primary = primaryInsightModel,
                    fallback = fallbackInsightModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _insightState.value = DailyInsightUiState.Error("Daily brief returned an empty response.")
                    return@launch
                }

                val cleanedJson = stripJsonFences(jsonString)
                val json = JSONObject(cleanedJson)
                val tipsArray = json.optJSONArray("actionTips")
                val actionTips = if (tipsArray != null) {
                    (0 until tipsArray.length())
                        .map { tipsArray.optString(it).trim() }
                        .filter { it.isNotEmpty() }
                        .take(3)
                } else {
                    emptyList()
                }
                val headline = json.optString("headline").trim().ifEmpty { "Today's Pulse Brief" }
                val checkInSummary = json.optString("checkInSummary").trim()
                    .ifEmpty { "Here is a focused summary based on your activity today." }

                val rawRoutineId = json.optString("recommendedRoutineId").trim()
                val validRoutineId = WorkoutCatalog.routineByIdOrNull(rawRoutineId)?.id
                    ?: routineIds.firstOrNull().orEmpty()

                _insightState.value = DailyInsightUiState.Success(
                    DailyCoachInsight(
                        headline = headline,
                        checkInSummary = checkInSummary,
                        actionTips = actionTips,
                        recommendedRoutineId = validRoutineId,
                        recommendedReason = json.optString("recommendedReason").trim(),
                        hydrationNudge = json.optString("hydrationNudge").trim(),
                        stepTip = json.optString("stepTip").trim()
                    )
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily brief timed out after fallback attempt", e)
                _insightState.value = DailyInsightUiState.Error(
                    "Daily brief timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate or parse daily brief JSON", e)
                _insightState.value = DailyInsightUiState.Error(
                    e.localizedMessage ?: "Could not generate today's brief right now."
                )
            }
        }
    }

    private fun stripJsonFences(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("```")) {
            val firstNewline = cleaned.indexOf('\n')
            cleaned = if (firstNewline >= 0) cleaned.substring(firstNewline + 1) else cleaned.removePrefix("```")
            cleaned = cleaned.removeSuffix("```").trim()
        }
        val startIdx = cleaned.indexOf('{')
        val endIdx = cleaned.lastIndexOf('}')
        return if (startIdx >= 0 && endIdx > startIdx) {
            cleaned.substring(startIdx, endIdx + 1)
        } else {
            cleaned
        }
    }

    fun generateCustomWorkout(
        request: CustomWorkoutRequest,
        snapshot: CoachContextSnapshot
    ) {
        if (_customPlanState.value is CustomPlanUiState.Loading) return
        lastSnapshot = snapshot
        lastPlanRequest = request
        _customPlanState.value = CustomPlanUiState.Loading

        val targetExerciseCount = when {
            request.durationMinutes <= 6 -> 4
            request.durationMinutes <= 11 -> 6
            else -> 7
        }

        val prompt = buildString {
            appendLine(snapshot.formatPromptContext())
            appendLine()
            appendLine("Build a custom home workout with these preferences:")
            appendLine("- Focus area: ${request.focusArea}")
            appendLine("- Level: ${request.difficulty}")
            appendLine("- Target length: ~${request.durationMinutes} min (choose roughly $targetExerciseCount exercises)")
            if (request.note.isNotBlank()) {
                appendLine("- Extra user preference: ${request.note.trim()}")
            }
            appendLine()
            appendLine("Master PulseHome exercise library (ONLY pick exact ids from this list):")
            appendLine(availableExercisesSummary)
            appendLine()
            append("Sequence the exercises logically (easy activation to peak work to calmer finish). Every routine automatically receives a category warm-up inside the app.")
        }

        activePlanJob?.cancel()
        activePlanJob = viewModelScope.launch {
            try {
                val jsonString = runWithFallback(
                    primary = primaryPlanModel,
                    fallback = fallbackPlanModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }

                if (jsonString.isBlank()) {
                    _customPlanState.value = CustomPlanUiState.Error("Workout builder returned an empty response.")
                    return@launch
                }

                val json = JSONObject(stripJsonFences(jsonString))
                val title = json.optString("title").trim().ifEmpty { "${request.focusArea} Session" }
                val subtitle = json.optString("subtitle").trim().ifEmpty { "${request.difficulty} custom home routine" }
                val rationale = json.optString("rationale").trim()
                val idsArray = json.optJSONArray("exerciseIds")
                val resolvedExercises = if (idsArray != null) {
                    (0 until idsArray.length())
                        .mapNotNull { WorkoutCatalog.exerciseById(idsArray.optString(it).trim()) }
                        .distinctBy { it.id }
                } else {
                    emptyList()
                }

                if (resolvedExercises.isEmpty()) {
                    _customPlanState.value = CustomPlanUiState.Error("Could not match exercises for that plan. Please try again.")
                    return@launch
                }

                val routine = WorkoutRoutine(
                    id = "ai_custom_${UUID.randomUUID().toString().take(8)}",
                    title = title,
                    subtitle = subtitle,
                    category = request.focusArea,
                    difficulty = request.difficulty,
                    equipment = "No Equipment",
                    imageRes = WorkoutCatalog.imageForCategory(request.focusArea),
                    accentTag = "AI Built",
                    exercises = resolvedExercises
                )
                _customPlanState.value = CustomPlanUiState.Success(routine, rationale)
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "Built custom workout '${routine.title}' with ${resolvedExercises.size} exercises")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Custom workout generation timed out", e)
                _customPlanState.value = CustomPlanUiState.Error("Workout builder timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate custom workout JSON", e)
                _customPlanState.value = CustomPlanUiState.Error(
                    e.localizedMessage ?: "Could not build custom workout right now."
                )
            }
        }
    }

    fun retryLastMessage() {
        val failed = (_uiState.value as? CoachUiState.Error)?.failedPrompt ?: return
        sendMessage(failed, lastSnapshot)
    }

    fun retryDailyBrief() {
        generateDailyBrief(lastSnapshot)
    }

    fun retryCustomWorkout() {
        val req = lastPlanRequest ?: return
        generateCustomWorkout(req, lastSnapshot)
    }

    fun clearChat() {
        activeChatJob?.cancel()
        activeChatJob = null
        modelHistory.clear()
        _messages.value = emptyList()
        _uiState.value = CoachUiState.Idle
    }
}
