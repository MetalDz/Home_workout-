package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Athlete",
    val dailyCalorieGoal: Long = 2000L,
    val dailyWorkoutMinutesGoal: Long = 30L,
    val weeklyWorkoutsGoal: Long = 5L,
    val voiceCoachEnabled: Boolean = true,
    val restTimerSeconds: Long = 45L,
    val dailyStepsGoal: Long = 8000L,
    val dailyWaterGoalGlasses: Long = 8L,
    val waterReminderEnabled: Boolean = false,
    val waterReminderIntervalMinutes: Long = 120L,
    val waterReminderStartHour: Long = 8L,
    val waterReminderEndHour: Long = 21L,
    val sleepReminderEnabled: Boolean = false,
    val sleepHour: Long = 22L,
    val sleepMinute: Long = 30L,
    val wakeReminderEnabled: Boolean = false,
    val wakeHour: Long = 6L,
    val wakeMinute: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val stepsCount: Long = 0L,
    val waterGlasses: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val routineId: String = "",
    val routineTitle: String = "",
    val category: String = "",
    val durationSeconds: Long = 0L,
    val caloriesBurned: Long = 0L,
    val exercisesCompleted: Long = 0L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalorieLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entryType: String = "meal",
    val title: String = "",
    val mealCategory: String = "breakfast",
    val calories: Long = 0L,
    val proteinGrams: Long = 0L,
    val carbsGrams: Long = 0L,
    val fatGrams: Long = 0L,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "hydration",
    val targetCount: Long = 1L,
    val unit: String = "done",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class HabitCheck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val habitId: String = "",
    val dateKey: String = "",
    val progressCount: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class CalorieEntryType(val wireValue: String, val label: String) {
    MEAL("meal", "Meal"),
    BURN("burn", "Activity");

    companion object {
        fun fromWire(value: String): CalorieEntryType =
            entries.firstOrNull { it.wireValue == value } ?: MEAL
    }
}

enum class MealCategory(val wireValue: String, val label: String) {
    BREAKFAST("breakfast", "Breakfast"),
    LUNCH("lunch", "Lunch"),
    DINNER("dinner", "Dinner"),
    SNACK("snack", "Snack"),
    ACTIVITY("activity", "Activity");

    companion object {
        fun fromWire(value: String): MealCategory =
            entries.firstOrNull { it.wireValue == value } ?: SNACK

        val mealOptions = listOf(BREAKFAST, LUNCH, DINNER, SNACK)
    }
}

enum class HabitCategory(val wireValue: String, val label: String) {
    HYDRATION("hydration", "Hydration"),
    SLEEP("sleep", "Sleep"),
    MOVEMENT("movement", "Movement"),
    NUTRITION("nutrition", "Nutrition"),
    MINDFULNESS("mindfulness", "Mindfulness");

    companion object {
        fun fromWire(value: String): HabitCategory =
            entries.firstOrNull { it.wireValue == value } ?: MOVEMENT
    }
}

object DateKeyUtils {
    private val keyFormatLocal = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    private val shortDayFormatLocal = ThreadLocal.withInitial { SimpleDateFormat("EEE", Locale.getDefault()) }
    private val displayFormatLocal = ThreadLocal.withInitial { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }
    private val timeLabelFormatLocal = ThreadLocal.withInitial { SimpleDateFormat("EEE h:mm a", Locale.getDefault()) }

    private fun keyFormat(): SimpleDateFormat = keyFormatLocal.get()!!
    private fun shortDayFormat(): SimpleDateFormat = shortDayFormatLocal.get()!!
    private fun displayFormat(): SimpleDateFormat = displayFormatLocal.get()!!
    private fun timeLabelFormat(): SimpleDateFormat = timeLabelFormatLocal.get()!!

    fun formatDateKey(date: Date): String = keyFormat().format(date)

    fun todayKey(): String = formatDateKey(Date())

    fun formatCurrentTimeLabel(): String = timeLabelFormat().format(Date())

    fun shiftDateKey(dateKey: String, offsetDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat().parse(dateKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return keyFormat().format(cal.time)
    }

    fun lastNDays(days: Int, endDateKey: String = todayKey()): List<String> {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormat().parse(endDateKey) }.getOrNull()
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        return List(days) {
            val k = keyFormat().format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            k
        }
    }

    fun dayAbbrev(dateKey: String): String {
        val parsed = runCatching { keyFormat().parse(dateKey) }.getOrNull() ?: return ""
        return shortDayFormat().format(parsed).take(2)
    }

    fun dayNumber(dateKey: String): String = dateKey.takeLast(2).trimStart('0').ifEmpty { "0" }

    fun displayDate(dateKey: String): String {
        val cal = Calendar.getInstance()
        val fmt = keyFormat()
        val today = fmt.format(cal.time)
        if (dateKey == today) return "Today"
        cal.add(Calendar.DAY_OF_YEAR, -1)
        if (dateKey == fmt.format(cal.time)) return "Yesterday"
        cal.add(Calendar.DAY_OF_YEAR, 2)
        if (dateKey == fmt.format(cal.time)) return "Tomorrow"
        val parsed = runCatching { fmt.parse(dateKey) }.getOrNull()
        return if (parsed != null) displayFormat().format(parsed) else dateKey
    }

    fun formatDuration(totalSeconds: Int): String {
        val clamped = totalSeconds.coerceAtLeast(0)
        val mins = clamped / 60
        val secs = clamped % 60
        return if (secs < 10) "$mins:0$secs" else "$mins:$secs"
    }

    fun computeStreak(completedDateKeys: Set<String>, today: String = todayKey()): Int {
        if (completedDateKeys.isEmpty()) return 0
        val fmt = keyFormat()
        val cal = Calendar.getInstance()
        val parsedToday = runCatching { fmt.parse(today) }.getOrNull()
        if (parsedToday != null) cal.time = parsedToday
        var cursor = today
        if (!completedDateKeys.contains(cursor)) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursor = fmt.format(cal.time)
        }
        var streak = 0
        while (completedDateKeys.contains(cursor)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cursor = fmt.format(cal.time)
        }
        return streak
    }

    fun habitCheckDocId(habitId: String, dateKey: String): String = "${habitId}_${dateKey}"
}
