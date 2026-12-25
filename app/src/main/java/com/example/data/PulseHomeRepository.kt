package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class PulseHomeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before writing.")
        check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user operation." }
        return uid
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)

    private fun <T> safeSnapshotFlow(
        userId: String,
        path: String,
        source: Flow<T>
    ): Flow<T> = flow {
        requireUserId(userId)
        emitAll(
            source.catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    // --- Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId",
            source = userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        )

    suspend fun ensureProfile(userId: String, defaultDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = defaultDisplayName.trim().ifEmpty { "Athlete" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "dailyCalorieGoal" to 2000L,
                    "dailyWorkoutMinutesGoal" to 30L,
                    "weeklyWorkoutsGoal" to 5L,
                    "voiceCoachEnabled" to true,
                    "restTimerSeconds" to 45L,
                    "dailyStepsGoal" to 8000L,
                    "dailyWaterGoalGlasses" to 8L,
                    "waterReminderEnabled" to false,
                    "waterReminderIntervalMinutes" to 120L,
                    "waterReminderStartHour" to 8L,
                    "waterReminderEndHour" to 21L,
                    "sleepReminderEnabled" to false,
                    "sleepHour" to 22L,
                    "sleepMinute" to 30L,
                    "wakeReminderEnabled" to false,
                    "wakeHour" to 6L,
                    "wakeMinute" to 30L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileGoals(
        userId: String,
        displayName: String,
        dailyCalorieGoal: Int,
        dailyWorkoutMinutesGoal: Int,
        weeklyWorkoutsGoal: Int,
        restTimerSeconds: Int,
        dailyStepsGoal: Int,
        dailyWaterGoalGlasses: Int,
        voiceCoachEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().ifEmpty { "Athlete" }.take(60)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val fields = mapOf(
                "displayName" to safeName,
                "dailyCalorieGoal" to dailyCalorieGoal.coerceIn(800, 8000).toLong(),
                "dailyWorkoutMinutesGoal" to dailyWorkoutMinutesGoal.coerceIn(5, 300).toLong(),
                "weeklyWorkoutsGoal" to weeklyWorkoutsGoal.coerceIn(1, 14).toLong(),
                "restTimerSeconds" to restTimerSeconds.coerceIn(10, 600).toLong(),
                "dailyStepsGoal" to dailyStepsGoal.coerceIn(1000, 50000).toLong(),
                "dailyWaterGoalGlasses" to dailyWaterGoalGlasses.coerceIn(1, 30).toLong(),
                "voiceCoachEnabled" to voiceCoachEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(fields).await()
            } else {
                docRef.set(
                    fields + mapOf(
                        "userId" to uid,
                        "waterReminderEnabled" to false,
                        "waterReminderIntervalMinutes" to 120L,
                        "waterReminderStartHour" to 8L,
                        "waterReminderEndHour" to 21L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWaterReminderSettings(
        userId: String,
        enabled: Boolean,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int,
        dailyWaterGoalGlasses: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val safeEnd = endHour.coerceIn(1, 23)
            val safeStart = startHour.coerceIn(0, 23)
            val updates = mapOf(
                "waterReminderEnabled" to enabled,
                "waterReminderIntervalMinutes" to intervalMinutes.coerceIn(30, 360).toLong(),
                "waterReminderStartHour" to safeStart.toLong(),
                "waterReminderEndHour" to safeEnd.toLong(),
                "dailyWaterGoalGlasses" to dailyWaterGoalGlasses.coerceIn(1, 30).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(updates).await()
            } else {
                docRef.set(
                    updates + mapOf(
                        "userId" to uid,
                        "displayName" to "Athlete",
                        "dailyCalorieGoal" to 2000L,
                        "dailyWorkoutMinutesGoal" to 30L,
                        "weeklyWorkoutsGoal" to 5L,
                        "voiceCoachEnabled" to true,
                        "restTimerSeconds" to 45L,
                        "dailyStepsGoal" to 8000L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSleepWakeSettings(
        userId: String,
        sleepEnabled: Boolean,
        sleepHour: Int,
        sleepMinute: Int,
        wakeEnabled: Boolean,
        wakeHour: Int,
        wakeMinute: Int
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            val updates = mapOf(
                "sleepReminderEnabled" to sleepEnabled,
                "sleepHour" to sleepHour.coerceIn(0, 23).toLong(),
                "sleepMinute" to sleepMinute.coerceIn(0, 59).toLong(),
                "wakeReminderEnabled" to wakeEnabled,
                "wakeHour" to wakeHour.coerceIn(0, 23).toLong(),
                "wakeMinute" to wakeMinute.coerceIn(0, 59).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (snap.exists()) {
                docRef.update(updates).await()
            } else {
                docRef.set(
                    updates + mapOf(
                        "userId" to uid,
                        "displayName" to "Athlete",
                        "dailyCalorieGoal" to 2000L,
                        "dailyWorkoutMinutesGoal" to 30L,
                        "weeklyWorkoutsGoal" to 5L,
                        "voiceCoachEnabled" to true,
                        "restTimerSeconds" to 45L,
                        "dailyStepsGoal" to 8000L,
                        "dailyWaterGoalGlasses" to 8L,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVoiceCoachEnabled(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "voiceCoachEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to "Athlete",
                        "dailyCalorieGoal" to 2000L,
                        "dailyWorkoutMinutesGoal" to 30L,
                        "weeklyWorkoutsGoal" to 5L,
                        "voiceCoachEnabled" to enabled,
                        "restTimerSeconds" to 45L,
                        "dailyStepsGoal" to 8000L,
                        "dailyWaterGoalGlasses" to 8L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Daily Activity (Steps & Water) ---

    fun observeDailyActivity(userId: String): Flow<List<DailyActivity>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/dailyActivity",
            source = userDoc(userId).collection("dailyActivity")
                .snapshots()
                .map { snapshot ->
                    withContext(Dispatchers.Default) {
                        snapshot.toObjects(
                            DailyActivity::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )

    suspend fun upsertDailySteps(
        userId: String,
        dateKey: String,
        stepsCount: Int
    ): Result<Unit> {
        val path = "users/$userId/dailyActivity/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeSteps = stepsCount.coerceIn(0, 200000).toLong()
            val docRef = userDoc(uid).collection("dailyActivity").document(dateKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "stepsCount" to safeSteps,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "stepsCount" to safeSteps,
                        "waterGlasses" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertDailyWater(
        userId: String,
        dateKey: String,
        waterGlasses: Int
    ): Result<Unit> {
        val path = "users/$userId/dailyActivity/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val safeGlasses = waterGlasses.coerceIn(0, 50).toLong()
            val docRef = userDoc(uid).collection("dailyActivity").document(dateKey)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "waterGlasses" to safeGlasses,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "stepsCount" to 0L,
                        "waterGlasses" to safeGlasses,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Workout Logs ---

    fun observeWorkoutLogs(userId: String): Flow<List<WorkoutLog>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/workoutLogs",
            source = userDoc(userId).collection("workoutLogs")
                .snapshots()
                .map { snapshot ->
                    withContext(Dispatchers.Default) {
                        snapshot.toObjects(
                            WorkoutLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<WorkoutLog> { it.createdAt?.seconds ?: 0L }
                                .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
                        )
                    }
                }
        )

    suspend fun logWorkout(
        userId: String,
        routineId: String,
        routineTitle: String,
        category: String,
        durationSeconds: Int,
        caloriesBurned: Int,
        exercisesCompleted: Int,
        dateKey: String = DateKeyUtils.todayKey()
    ): Result<Unit> {
        var path = "users/$userId/workoutLogs"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid).collection("workoutLogs").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "routineId" to routineId.take(80).ifBlank { "custom" },
                "routineTitle" to routineTitle.trim().take(100).ifBlank { "Workout" },
                "category" to category.trim().take(40).ifBlank { "Full Body" },
                "durationSeconds" to durationSeconds.coerceIn(1, 18000).toLong(),
                "caloriesBurned" to caloriesBurned.coerceIn(1, 5000).toLong(),
                "exercisesCompleted" to exercisesCompleted.coerceIn(1, 100).toLong(),
                "dateKey" to dateKey,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkoutLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/workoutLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "Log ID must not be blank" }
            userDoc(uid).collection("workoutLogs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Calorie Logs ---

    fun observeCalorieLogs(userId: String): Flow<List<CalorieLog>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/calorieLogs",
            source = userDoc(userId).collection("calorieLogs")
                .snapshots()
                .map { snapshot ->
                    withContext(Dispatchers.Default) {
                        snapshot.toObjects(
                            CalorieLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareByDescending<CalorieLog> { it.createdAt?.seconds ?: 0L }
                                .thenByDescending { it.createdAt?.nanoseconds ?: 0 }
                        )
                    }
                }
        )

    suspend fun addCalorieLog(
        userId: String,
        entryType: CalorieEntryType,
        title: String,
        mealCategory: MealCategory,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        dateKey: String
    ): Result<Unit> {
        var path = "users/$userId/calorieLogs"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Please enter a name." }
            require(calories in 1..10000) { "Calories must be between 1 and 10,000." }
            val docRef = userDoc(uid).collection("calorieLogs").document()
            path = docRef.path
            val resolvedCategory = if (entryType == CalorieEntryType.BURN) {
                MealCategory.ACTIVITY.wireValue
            } else {
                mealCategory.wireValue
            }
            val payload = mapOf(
                "userId" to uid,
                "entryType" to entryType.wireValue,
                "title" to cleanTitle,
                "mealCategory" to resolvedCategory,
                "calories" to calories.coerceIn(1, 10000).toLong(),
                "proteinGrams" to proteinGrams.coerceIn(0, 500).toLong(),
                "carbsGrams" to carbsGrams.coerceIn(0, 1000).toLong(),
                "fatGrams" to fatGrams.coerceIn(0, 500).toLong(),
                "dateKey" to dateKey,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCalorieLog(
        userId: String,
        logId: String,
        entryType: CalorieEntryType,
        title: String,
        mealCategory: MealCategory,
        calories: Int,
        proteinGrams: Int,
        carbsGrams: Int,
        fatGrams: Int,
        dateKey: String
    ): Result<Unit> {
        val path = "users/$userId/calorieLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(100)
            require(logId.isNotBlank()) { "Entry ID must not be blank" }
            require(cleanTitle.isNotEmpty()) { "Please enter a name." }
            require(calories in 1..10000) { "Calories must be between 1 and 10,000." }
            val resolvedCategory = if (entryType == CalorieEntryType.BURN) {
                MealCategory.ACTIVITY.wireValue
            } else {
                mealCategory.wireValue
            }
            userDoc(uid).collection("calorieLogs").document(logId).update(
                mapOf(
                    "entryType" to entryType.wireValue,
                    "title" to cleanTitle,
                    "mealCategory" to resolvedCategory,
                    "calories" to calories.coerceIn(1, 10000).toLong(),
                    "proteinGrams" to proteinGrams.coerceIn(0, 500).toLong(),
                    "carbsGrams" to carbsGrams.coerceIn(0, 1000).toLong(),
                    "fatGrams" to fatGrams.coerceIn(0, 500).toLong(),
                    "dateKey" to dateKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalorieLog(userId: String, logId: String): Result<Unit> {
        val path = "users/$userId/calorieLogs/$logId"
        return try {
            val uid = requireUserId(userId)
            require(logId.isNotBlank()) { "Entry ID must not be blank" }
            userDoc(uid).collection("calorieLogs").document(logId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Habits & Daily Checks ---

    fun observeHabits(userId: String): Flow<List<Habit>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/habits",
            source = userDoc(userId).collection("habits")
                .snapshots()
                .map { snapshot ->
                    withContext(Dispatchers.Default) {
                        snapshot.toObjects(
                            Habit::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedWith(
                            compareBy<Habit> { it.createdAt?.seconds ?: 0L }
                                .thenBy { it.createdAt?.nanoseconds ?: 0 }
                        )
                    }
                }
        )

    fun observeHabitChecks(userId: String): Flow<List<HabitCheck>> =
        safeSnapshotFlow(
            userId = userId,
            path = "users/$userId/habitChecks",
            source = userDoc(userId).collection("habitChecks")
                .snapshots()
                .map { snapshot ->
                    withContext(Dispatchers.Default) {
                        snapshot.toObjects(
                            HabitCheck::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )

    suspend fun addHabit(
        userId: String,
        title: String,
        category: HabitCategory,
        targetCount: Int,
        unit: String,
        note: String?
    ): Result<Unit> {
        var path = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(80)
            val cleanUnit = unit.trim().take(24).ifBlank { "done" }
            val cleanNote = note?.trim()?.take(200)?.ifEmpty { null }
            require(cleanTitle.isNotEmpty()) { "Please enter a habit title." }
            require(targetCount in 1..50000) { "Target must be between 1 and 50,000." }
            val docRef = userDoc(uid).collection("habits").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.wireValue,
                "targetCount" to targetCount.coerceIn(1, 50000).toLong(),
                "unit" to cleanUnit,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHabit(
        userId: String,
        habitId: String,
        title: String,
        category: HabitCategory,
        targetCount: Int,
        unit: String,
        note: String?
    ): Result<Unit> {
        val path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank" }
            val cleanTitle = title.trim().take(80)
            val cleanUnit = unit.trim().take(24).ifBlank { "done" }
            val cleanNote = note?.trim()?.take(200)?.ifEmpty { null }
            require(cleanTitle.isNotEmpty()) { "Please enter a habit title." }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "category" to category.wireValue,
                "targetCount" to targetCount.coerceIn(1, 50000).toLong(),
                "unit" to cleanUnit,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            updates["note"] = cleanNote ?: FieldValue.delete()
            userDoc(uid).collection("habits").document(habitId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHabit(userId: String, habitId: String): Result<Unit> {
        val path = "users/$userId/habits/$habitId"
        return try {
            val uid = requireUserId(userId)
            require(habitId.isNotBlank()) { "Habit ID must not be blank" }
            userDoc(uid).collection("habits").document(habitId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addStarterHabits(userId: String): Result<Unit> {
        val path = "users/$userId/habits"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()
            HabitAndFoodTemplates.starterHabits.forEach { template ->
                val ref = userDoc(uid).collection("habits").document()
                val payload = mapOf(
                    "userId" to uid,
                    "title" to template.title,
                    "category" to template.category.wireValue,
                    "targetCount" to template.targetCount.toLong(),
                    "unit" to template.unit,
                    "note" to template.note,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setHabitCheckProgress(
        userId: String,
        habitId: String,
        dateKey: String,
        newProgress: Int,
        targetCount: Int
    ): Result<Unit> {
        val checkId = DateKeyUtils.habitCheckDocId(habitId, dateKey)
        val path = "users/$userId/habitChecks/$checkId"
        return try {
            val uid = requireUserId(userId)
            val clamped = newProgress.coerceIn(0, 50000)
            val completed = clamped >= targetCount.coerceAtLeast(1)
            val docRef = userDoc(uid).collection("habitChecks").document(checkId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "progressCount" to clamped.toLong(),
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "habitId" to habitId,
                        "dateKey" to dateKey,
                        "progressCount" to clamped.toLong(),
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
