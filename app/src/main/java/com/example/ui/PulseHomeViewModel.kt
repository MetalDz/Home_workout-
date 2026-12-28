package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalorieEntryType
import com.example.data.CalorieLog
import com.example.data.DailyActivity
import com.example.data.DateKeyUtils
import com.example.data.Habit
import com.example.data.HabitCategory
import com.example.data.HabitCheck
import com.example.data.MealCategory
import com.example.data.PulseHomeRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.toFriendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DailyTrendPoint(
    val dateKey: String,
    val label: String,
    val activeMinutes: Int,
    val caloriesBurned: Int,
    val caloriesConsumed: Int,
    val habitsCompleted: Int,
    val totalHabits: Int,
    val steps: Int,
    val waterGlasses: Int
)

data class PulseDashboardData(
    val profile: UserProfile,
    val workoutLogs: List<WorkoutLog>,
    val calorieLogs: List<CalorieLog>,
    val habits: List<Habit>,
    val habitChecks: List<HabitCheck>,
    val dailyActivities: List<DailyActivity>
)

class PulseHomeViewModel(
    private val repository: PulseHomeRepository,
    val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _selectedCalorieDate = MutableStateFlow(DateKeyUtils.todayKey())
    val selectedCalorieDate: StateFlow<String> = _selectedCalorieDate.asStateFlow()

    private val _selectedHabitDate = MutableStateFlow(DateKeyUtils.todayKey())
    val selectedHabitDate: StateFlow<String> = _selectedHabitDate.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private fun <T> unwrapAndCatch(
        tag: String,
        flow: kotlinx.coroutines.flow.Flow<T>
    ): kotlinx.coroutines.flow.Flow<UiState<T>> =
        flow.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error in $tag", rootError)
                emit(UiState.Error(rootError.toFriendlyFirestoreMessage()))
            }

    private val coreStreams = combine(
        unwrapAndCatch("profile", repository.observeProfile(currentUserId)),
        unwrapAndCatch("workouts", repository.observeWorkoutLogs(currentUserId)),
        unwrapAndCatch("calories", repository.observeCalorieLogs(currentUserId)),
        unwrapAndCatch("habits", repository.observeHabits(currentUserId)),
        unwrapAndCatch("habitChecks", repository.observeHabitChecks(currentUserId))
    ) { profileState, workoutsState, caloriesState, habitsState, checksState ->
        val firstError = listOf(profileState, workoutsState, caloriesState, habitsState, checksState)
            .filterIsInstance<UiState.Error>()
            .firstOrNull()
        if (firstError != null) {
            firstError
        } else if (
            profileState is UiState.Success &&
            workoutsState is UiState.Success &&
            caloriesState is UiState.Success &&
            habitsState is UiState.Success &&
            checksState is UiState.Success
        ) {
            val resolvedProfile = profileState.data ?: UserProfile(
                userId = currentUserId,
                displayName = defaultDisplayName.ifBlank { "Athlete" }
            )
            UiState.Success(
                PulseDashboardData(
                    profile = resolvedProfile,
                    workoutLogs = workoutsState.data,
                    calorieLogs = caloriesState.data,
                    habits = habitsState.data,
                    habitChecks = checksState.data,
                    dailyActivities = emptyList()
                )
            )
        } else {
            UiState.Loading
        }
    }

    val dashboardState: StateFlow<UiState<PulseDashboardData>> = combine(
        coreStreams,
        unwrapAndCatch("dailyActivity", repository.observeDailyActivity(currentUserId))
    ) { coreState, activityState ->
        when {
            coreState is UiState.Error -> coreState
            activityState is UiState.Error -> activityState
            coreState is UiState.Success && activityState is UiState.Success -> {
                UiState.Success(coreState.data.copy(dailyActivities = activityState.data))
            }
            else -> UiState.Loading
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading
    )

    init {
        viewModelScope.launch {
            repository.ensureProfile(currentUserId, defaultDisplayName)
        }
    }

    fun selectCalorieDate(dateKey: String) {
        _selectedCalorieDate.value = dateKey
    }

    fun selectHabitDate(dateKey: String) {
        _selectedHabitDate.value = dateKey
    }

    fun toggleVoiceCoach(enabled: Boolean) {
        viewModelScope.launch {
            val res = repository.updateVoiceCoachEnabled(currentUserId, enabled)
            res.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun saveGoals(
        displayName: String,
        dailyCalorieGoal: Int,
        dailyWorkoutMinutesGoal: Int,
        weeklyWorkoutsGoal: Int,
        restTimerSeconds: Int,
        dailyStepsGoal: Int,
        dailyWaterGoalGlasses: Int,
        voiceCoachEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfileGoals(
                userId = currentUserId,
                displayName = displayName,
                dailyCalorieGoal = dailyCalorieGoal,
                dailyWorkoutMinutesGoal = dailyWorkoutMinutesGoal,
                weeklyWorkoutsGoal = weeklyWorkoutsGoal,
                restTimerSeconds = restTimerSeconds,
                dailyStepsGoal = dailyStepsGoal,
                dailyWaterGoalGlasses = dailyWaterGoalGlasses,
                voiceCoachEnabled = voiceCoachEnabled
            )
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Daily goals updated.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun setTodaySteps(steps: Int) {
        viewModelScope.launch {
            val res = repository.upsertDailySteps(
                userId = currentUserId,
                dateKey = DateKeyUtils.todayKey(),
                stepsCount = steps
            )
            res.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun setTodayWater(glasses: Int) {
        viewModelScope.launch {
            val res = repository.upsertDailyWater(
                userId = currentUserId,
                dateKey = DateKeyUtils.todayKey(),
                waterGlasses = glasses
            )
            res.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun saveWaterReminderSettings(
        enabled: Boolean,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int,
        dailyWaterGoalGlasses: Int
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateWaterReminderSettings(
                userId = currentUserId,
                enabled = enabled,
                intervalMinutes = intervalMinutes,
                startHour = startHour,
                endHour = endHour,
                dailyWaterGoalGlasses = dailyWaterGoalGlasses
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit(
                    if (enabled) "Water reminders scheduled every ${intervalMinutes}m."
                    else "Water reminders turned off."
                )
            }.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun saveSleepWakeSettings(
        sleepEnabled: Boolean,
        sleepHour: Int,
        sleepMinute: Int,
        wakeEnabled: Boolean,
        wakeHour: Int,
        wakeMinute: Int
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateSleepWakeSettings(
                userId = currentUserId,
                sleepEnabled = sleepEnabled,
                sleepHour = sleepHour,
                sleepMinute = sleepMinute,
                wakeEnabled = wakeEnabled,
                wakeHour = wakeHour,
                wakeMinute = wakeMinute
            )
            _isBusy.value = false
            res.onSuccess {
                _messages.tryEmit(
                    when {
                        sleepEnabled && wakeEnabled -> "Sleep & wake-up reminders scheduled."
                        sleepEnabled -> "Bedtime reminder scheduled."
                        wakeEnabled -> "Wake-up reminder scheduled."
                        else -> "Sleep & wake-up reminders turned off."
                    }
                )
            }.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun recordCompletedWorkout(
        routineId: String,
        routineTitle: String,
        category: String,
        durationSeconds: Int,
        caloriesBurned: Int,
        exercisesCompleted: Int
    ) {
        viewModelScope.launch {
            val res = repository.logWorkout(
                userId = currentUserId,
                routineId = routineId,
                routineTitle = routineTitle,
                category = category,
                durationSeconds = durationSeconds,
                caloriesBurned = caloriesBurned,
                exercisesCompleted = exercisesCompleted,
                dateKey = DateKeyUtils.todayKey()
            )
            res.onSuccess { _messages.tryEmit("Workout saved! +$caloriesBurned kcal burned.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun deleteWorkoutLog(logId: String) {
        viewModelScope.launch {
            val res = repository.deleteWorkoutLog(currentUserId, logId)
            res.onSuccess { _messages.tryEmit("Workout removed from history.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun addCalorieEntry(
        entryType: CalorieEntryType,
        title: String,
        mealCategory: MealCategory,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        dateKey: String = _selectedCalorieDate.value
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addCalorieLog(
                userId = currentUserId,
                entryType = entryType,
                title = title,
                mealCategory = mealCategory,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                dateKey = dateKey
            )
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Logged \"$title\" ($calories kcal).") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun updateCalorieEntry(
        logId: String,
        entryType: CalorieEntryType,
        title: String,
        mealCategory: MealCategory,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        dateKey: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateCalorieLog(
                userId = currentUserId,
                logId = logId,
                entryType = entryType,
                title = title,
                mealCategory = mealCategory,
                calories = calories,
                proteinGrams = proteinGrams,
                carbsGrams = carbsGrams,
                fatGrams = fatGrams,
                dateKey = dateKey
            )
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Entry updated.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun deleteCalorieEntry(logId: String) {
        viewModelScope.launch {
            val res = repository.deleteCalorieLog(currentUserId, logId)
            res.onSuccess { _messages.tryEmit("Entry deleted.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun addHabit(
        title: String,
        category: HabitCategory,
        targetCount: Int,
        unit: String,
        note: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addHabit(
                userId = currentUserId,
                title = title,
                category = category,
                targetCount = targetCount,
                unit = unit,
                note = note
            )
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Habit \"$title\" added.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun updateHabit(
        habitId: String,
        title: String,
        category: HabitCategory,
        targetCount: Int,
        unit: String,
        note: String?
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateHabit(
                userId = currentUserId,
                habitId = habitId,
                title = title,
                category = category,
                targetCount = targetCount,
                unit = unit,
                note = note
            )
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Habit updated.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            val res = repository.deleteHabit(currentUserId, habitId)
            res.onSuccess { _messages.tryEmit("Habit deleted.") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun loadStarterHabits() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addStarterHabits(currentUserId)
            _isBusy.value = false
            res.onSuccess { _messages.tryEmit("Starter lifestyle habits added!") }
                .onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun updateHabitProgress(
        habit: Habit,
        dateKey: String,
        newProgress: Int
    ) {
        viewModelScope.launch {
            val res = repository.setHabitCheckProgress(
                userId = currentUserId,
                habitId = habit.id,
                dateKey = dateKey,
                newProgress = newProgress,
                targetCount = habit.targetCount.toInt().coerceAtLeast(1)
            )
            res.onFailure { _messages.tryEmit(it.toFriendlyFirestoreMessage()) }
        }
    }

    fun buildSevenDayTrends(
        data: PulseDashboardData,
        todayKey: String = DateKeyUtils.todayKey()
    ): List<DailyTrendPoint> {
        val days = DateKeyUtils.lastNDays(7, todayKey)
        val totalHabits = data.habits.size
        val workoutsByDay = data.workoutLogs.groupBy { it.dateKey }
        val caloriesByDay = data.calorieLogs.groupBy { it.dateKey }
        val completedHabitsByDay = data.habitChecks
            .asSequence()
            .filter { it.completed }
            .groupingBy { it.dateKey }
            .eachCount()
        val activityByDay = data.dailyActivities.associateBy { it.dateKey }

        return days.map { key ->
            val dayWorkouts = workoutsByDay[key].orEmpty()
            var workoutSeconds = 0L
            var workoutBurn = 0L
            for (w in dayWorkouts) {
                workoutSeconds += w.durationSeconds
                workoutBurn += w.caloriesBurned
            }
            val dayCalories = caloriesByDay[key].orEmpty()
            var manualBurn = 0L
            var consumed = 0L
            for (c in dayCalories) {
                if (c.entryType == CalorieEntryType.BURN.wireValue) {
                    manualBurn += c.calories
                } else {
                    consumed += c.calories
                }
            }
            val activity = activityByDay[key]
            DailyTrendPoint(
                dateKey = key,
                label = DateKeyUtils.dayAbbrev(key),
                activeMinutes = (workoutSeconds / 60L).toInt(),
                caloriesBurned = (workoutBurn + manualBurn).toInt(),
                caloriesConsumed = consumed.toInt(),
                habitsCompleted = completedHabitsByDay[key] ?: 0,
                totalHabits = totalHabits,
                steps = (activity?.stepsCount ?: 0L).toInt(),
                waterGlasses = (activity?.waterGlasses ?: 0L).toInt()
            )
        }
    }

    fun computeHabitStreak(
        habitId: String,
        checks: List<HabitCheck>,
        todayKey: String = DateKeyUtils.todayKey()
    ): Int {
        val completedDays = checks
            .filter { it.habitId == habitId && it.completed }
            .map { it.dateKey }
            .toSet()
        return DateKeyUtils.computeStreak(completedDays, todayKey)
    }

    fun computeWorkoutStreak(
        logs: List<WorkoutLog>,
        todayKey: String = DateKeyUtils.todayKey()
    ): Int {
        val activeDays = logs.map { it.dateKey }.toSet()
        return DateKeyUtils.computeStreak(activeDays, todayKey)
    }

    companion object {
        private const val TAG = "PulseHomeVM"
    }
}
