package com.example.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.DateKeyUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import kotlin.math.sqrt

enum class StepSource(val badgeLabel: String, val label: String) {
    HARDWARE_COUNTER("LIVE", "Hardware step counter"),
    HARDWARE_DETECTOR("LIVE", "Hardware step detector"),
    ACCELEROMETER("ACCEL", "Accelerometer fallback"),
    NONE("LOG", "Manual logging")
}

data class StepSensorState(
    val sensorAvailable: Boolean = false,
    val hasPermission: Boolean = false,
    val sensorTodaySteps: Int = 0,
    val manualOffset: Int = 0,
    val totalTodaySteps: Int = 0,
    val strideCm: Int = StepCounterManager.DEFAULT_STRIDE_CM,
    val paceStepsPerMin: Int = 0,
    val source: StepSource = StepSource.NONE,
    val isListening: Boolean = false
) {
    val distanceKm: Double
        get() = totalTodaySteps * (strideCm / 100_000.0)

    val estimatedCalories: Int
        get() = (totalTodaySteps * (0.04 * (strideCm / 76.0))).toInt()

    val badgeLabel: String
        get() = when {
            isListening -> source.badgeLabel
            sensorAvailable && source != StepSource.ACCELEROMETER && !hasPermission -> "OFF"
            else -> "LOG"
        }

    val requiresActivityPermission: Boolean
        get() = source == StepSource.HARDWARE_COUNTER || source == StepSource.HARDWARE_DETECTOR
}

/**
 * Native step tracker with:
 * - TYPE_STEP_COUNTER primary (hardware FIFO batching for low battery impact)
 * - TYPE_STEP_DETECTOR secondary
 * - TYPE_ACCELEROMETER peak-detection fallback when no dedicated step hardware exists
 * - Reboot/midnight carryover safety (never wipes daily steps after a restart)
 * - Separate manualOffset so manual adjustments don't overwrite live sensor increments
 * - Customizable stride length & live walking pace estimate
 */
class StepCounterManager(context: Context) : SensorEventListener {
    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepCounterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = if (stepCounterSensor == null) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    } else null
    private val accelerometerSensor: Sensor? = if (stepCounterSensor == null && stepDetectorSensor == null) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    } else null

    private val activeSensor: Sensor? = stepCounterSensor ?: stepDetectorSensor ?: accelerometerSensor
    private val activeSource: StepSource = when {
        stepCounterSensor != null -> StepSource.HARDWARE_COUNTER
        stepDetectorSensor != null -> StepSource.HARDWARE_DETECTOR
        accelerometerSensor != null -> StepSource.ACCELEROMETER
        else -> StepSource.NONE
    }

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile private var cachedDate: String = prefs.getString(KEY_DATE, null).orEmpty()
    @Volatile private var cachedBaseline: Int = prefs.getInt(KEY_BASELINE, -1)
    @Volatile private var cachedLastCumulative: Int = prefs.getInt(KEY_LAST_CUMULATIVE, -1)
    @Volatile private var cachedCarryoverSteps: Int = readSavedIntForToday(KEY_CARRYOVER_STEPS)
    @Volatile private var cachedSessionSteps: Int = readSavedIntForToday(KEY_SESSION_STEPS)
    @Volatile private var cachedManualOffset: Int = readSavedIntForToday(KEY_MANUAL_OFFSET)
    @Volatile private var cachedStrideCm: Int = prefs.getInt(KEY_STRIDE_CM, DEFAULT_STRIDE_CM).coerceIn(MIN_STRIDE_CM, MAX_STRIDE_CM)
    @Volatile private var pendingWrites: Int = 0
    @Volatile private var cachedTodayKey: String = ""
    @Volatile private var nextMidnightMs: Long = 0L

    private fun getTodayKeyFast(nowMs: Long): String {
        val current = cachedTodayKey
        if (current.isNotEmpty() && nowMs < nextMidnightMs) {
            return current
        }
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        val today = DateKeyUtils.formatDateKey(cal.time)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        cachedTodayKey = today
        nextMidnightMs = cal.timeInMillis
        return today
    }

    // Accelerometer low-pass gravity filter & peak detection state
    private var gravityMagnitude = SensorManager.GRAVITY_EARTH
    private var lastAccelStepMs = 0L
    private var accelAboveThreshold = false

    // Rolling timestamps (ms) for live pace calculation
    private val stepTimestamps = ArrayDeque<Long>()

    private val _state = MutableStateFlow(buildState(isListening = false))
    val state: StateFlow<StepSensorState> = _state.asStateFlow()

    fun hasActivityPermission(): Boolean {
        if (activeSource == StepSource.ACCELEROMETER) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun refreshPermissionAndStart() {
        syncFromPrefsIfDateChanged()
        val granted = hasActivityPermission()
        emitState(isListening = _state.value.isListening, hasPermissionOverride = granted)
        if (granted && activeSensor != null) {
            start()
        }
    }

    fun start() {
        val sensor = activeSensor ?: return
        if (!hasActivityPermission() || _state.value.isListening) return

        val registered = runCatching {
            when (activeSource) {
                StepSource.HARDWARE_COUNTER, StepSource.HARDWARE_DETECTOR -> {
                    val batched = sensorManager?.registerListener(
                        this,
                        sensor,
                        SensorManager.SENSOR_DELAY_NORMAL,
                        MAX_BATCH_LATENCY_US
                    ) ?: false
                    batched || (sensorManager?.registerListener(
                        this,
                        sensor,
                        SensorManager.SENSOR_DELAY_UI
                    ) ?: false)
                }
                StepSource.ACCELEROMETER -> {
                    sensorManager?.registerListener(
                        this,
                        sensor,
                        SensorManager.SENSOR_DELAY_UI
                    ) ?: false
                }
                StepSource.NONE -> false
            }
        }.getOrDefault(false)

        emitState(isListening = registered, hasPermissionOverride = true)
    }

    fun stop() {
        flush(sync = false)
        stepTimestamps.clear()
        if (_state.value.isListening) {
            runCatching { sensorManager?.unregisterListener(this) }
            emitState(isListening = false)
        }
    }

    fun flush(sync: Boolean = false) {
        if (pendingWrites <= 0 || cachedDate.isEmpty()) return
        val editor = prefs.edit()
            .putString(KEY_DATE, cachedDate)
            .putInt(KEY_BASELINE, cachedBaseline)
            .putInt(KEY_LAST_CUMULATIVE, cachedLastCumulative)
            .putInt(KEY_CARRYOVER_STEPS, cachedCarryoverSteps)
            .putInt(KEY_SESSION_STEPS, cachedSessionSteps)
            .putInt(KEY_TODAY_STEPS, (cachedCarryoverSteps + cachedSessionSteps).coerceAtLeast(0))
            .putInt(KEY_MANUAL_OFFSET, cachedManualOffset)
            .putInt(KEY_STRIDE_CM, cachedStrideCm)
        if (sync) {
            editor.commit()
        } else {
            editor.apply()
        }
        pendingWrites = 0
    }

    fun setManualTotalSteps(targetTotal: Int) {
        syncFromPrefsIfDateChanged()
        val today = DateKeyUtils.todayKey()
        if (cachedDate != today) {
            cachedDate = today
            cachedCarryoverSteps = 0
            cachedSessionSteps = 0
            cachedBaseline = -1
            cachedLastCumulative = -1
        }
        val safeTarget = targetTotal.coerceIn(0, MAX_DAILY_STEPS)
        val hardwareSteps = (cachedCarryoverSteps + cachedSessionSteps).coerceAtLeast(0)
        cachedManualOffset = safeTarget - hardwareSteps
        pendingWrites++
        flush(sync = false)
        emitState(isListening = _state.value.isListening)
    }

    fun resetManualOffset() {
        if (cachedManualOffset == 0) return
        cachedManualOffset = 0
        pendingWrites++
        flush(sync = false)
        emitState(isListening = _state.value.isListening)
    }

    fun setStrideCm(strideCm: Int) {
        val clamped = strideCm.coerceIn(MIN_STRIDE_CM, MAX_STRIDE_CM)
        if (cachedStrideCm == clamped) return
        cachedStrideCm = clamped
        prefs.edit().putInt(KEY_STRIDE_CM, clamped).apply()
        emitState(isListening = _state.value.isListening)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val nowMs = System.currentTimeMillis()
        val today = getTodayKeyFast(nowMs)

        when (event.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val cumulative = event.values.firstOrNull()?.toInt() ?: return
                if (cachedDate != today) {
                    // Midnight rollover
                    cachedDate = today
                    cachedCarryoverSteps = 0
                    cachedSessionSteps = 0
                    cachedManualOffset = 0
                    cachedBaseline = cumulative
                    cachedLastCumulative = cumulative
                    stepTimestamps.clear()
                    pendingWrites = 1
                    flush(sync = false)
                    emitState(isListening = true)
                    return
                }

                // Reboot detected: cumulative sensor value dropped below prior reading or receiver cleared baseline
                val rebooted = cachedBaseline < 0 ||
                    (cachedLastCumulative >= 0 && cumulative < cachedLastCumulative) ||
                    cumulative < cachedBaseline
                if (rebooted) {
                    val priorSensorSteps = (cachedCarryoverSteps + cachedSessionSteps).coerceAtLeast(0)
                    cachedCarryoverSteps = priorSensorSteps
                    cachedSessionSteps = 0
                    cachedBaseline = cumulative
                    cachedLastCumulative = cumulative
                    pendingWrites = 1
                    flush(sync = true)
                    emitState(isListening = true)
                    return
                }

                val newSessionSteps = (cumulative - cachedBaseline).coerceAtLeast(0)
                val delta = newSessionSteps - cachedSessionSteps
                cachedLastCumulative = cumulative
                if (delta > 0) {
                    cachedSessionSteps = newSessionSteps
                    recordStepTicks(nowMs, delta.coerceAtMost(20))
                    pendingWrites++
                    if (pendingWrites >= PERSIST_EVERY_N_UPDATES) {
                        flush(sync = false)
                    }
                    emitState(isListening = true)
                }
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                val delta = event.values.count { it > 0f }.coerceAtLeast(1)
                incrementDiscreteSteps(today, nowMs, delta)
            }

            Sensor.TYPE_ACCELEROMETER -> {
                if (event.values.size < 3) return
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magnitude = sqrt(x * x + y * y + z * z)
                gravityMagnitude = GRAVITY_ALPHA * gravityMagnitude + (1f - GRAVITY_ALPHA) * magnitude
                val linearAccel = magnitude - gravityMagnitude

                if (linearAccel > ACCEL_STEP_THRESHOLD && !accelAboveThreshold) {
                    accelAboveThreshold = true
                    if (nowMs - lastAccelStepMs >= ACCEL_STEP_COOLDOWN_MS) {
                        lastAccelStepMs = nowMs
                        incrementDiscreteSteps(today, nowMs, 1)
                    }
                } else if (linearAccel < ACCEL_STEP_HYSTERESIS) {
                    accelAboveThreshold = false
                }
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun incrementDiscreteSteps(today: String, nowMs: Long, delta: Int) {
        if (cachedDate != today) {
            cachedDate = today
            cachedCarryoverSteps = 0
            cachedSessionSteps = delta
            cachedManualOffset = 0
            cachedBaseline = -1
            cachedLastCumulative = -1
            stepTimestamps.clear()
            recordStepTicks(nowMs, delta.coerceAtMost(10))
            pendingWrites = 1
            flush(sync = false)
        } else {
            cachedSessionSteps += delta
            recordStepTicks(nowMs, delta.coerceAtMost(10))
            pendingWrites++
            if (pendingWrites >= PERSIST_EVERY_N_UPDATES) {
                flush(sync = false)
            }
        }
        emitState(isListening = true)
    }

    private fun recordStepTicks(nowMs: Long, count: Int) {
        val cutoff = nowMs - PACE_WINDOW_MS
        while (stepTimestamps.isNotEmpty() && stepTimestamps.first() < cutoff) {
            stepTimestamps.removeFirst()
        }
        repeat(count) {
            stepTimestamps.addLast(nowMs)
        }
        while (stepTimestamps.size > 60) {
            stepTimestamps.removeFirst()
        }
    }

    private fun computePaceStepsPerMin(): Int {
        if (stepTimestamps.isEmpty()) return 0
        val nowMs = System.currentTimeMillis()
        val cutoff = nowMs - PACE_WINDOW_MS
        while (stepTimestamps.isNotEmpty() && stepTimestamps.first() < cutoff) {
            stepTimestamps.removeFirst()
        }
        if (stepTimestamps.size < 4) return 0
        val spanMs = (stepTimestamps.last() - stepTimestamps.first()).coerceAtLeast(1L)
        if (spanMs < 2_000L) return 0
        val rate = ((stepTimestamps.size - 1) * 60_000.0) / spanMs
        return rate.toInt().coerceIn(0, 240)
    }

    private fun syncFromPrefsIfDateChanged() {
        val today = DateKeyUtils.todayKey()
        val savedDate = prefs.getString(KEY_DATE, null).orEmpty()
        if (savedDate != today) {
            if (cachedDate != today) {
                cachedDate = today
                cachedBaseline = -1
                cachedLastCumulative = -1
                cachedCarryoverSteps = 0
                cachedSessionSteps = 0
                cachedManualOffset = 0
                stepTimestamps.clear()
            }
        } else if (cachedDate != today || prefs.getInt(KEY_BASELINE, -1) == -1 && cachedBaseline >= 0) {
            // Pick up rollover written by StepBootReceiver
            cachedDate = savedDate
            cachedBaseline = prefs.getInt(KEY_BASELINE, -1)
            cachedLastCumulative = prefs.getInt(KEY_LAST_CUMULATIVE, -1)
            cachedCarryoverSteps = prefs.getInt(KEY_CARRYOVER_STEPS, 0)
            cachedSessionSteps = prefs.getInt(KEY_SESSION_STEPS, 0)
            cachedManualOffset = prefs.getInt(KEY_MANUAL_OFFSET, 0)
        }
    }

    private fun readSavedIntForToday(key: String): Int {
        val today = DateKeyUtils.todayKey()
        val savedDate = prefs.getString(KEY_DATE, null)
        return if (savedDate == today) prefs.getInt(key, 0) else 0
    }

    private fun buildState(
        isListening: Boolean,
        hasPermissionOverride: Boolean = hasActivityPermission()
    ): StepSensorState {
        val sensorToday = (cachedCarryoverSteps + cachedSessionSteps).coerceAtLeast(0)
        val total = (sensorToday + cachedManualOffset).coerceAtLeast(0)
        return StepSensorState(
            sensorAvailable = activeSensor != null,
            hasPermission = hasPermissionOverride,
            sensorTodaySteps = sensorToday,
            manualOffset = cachedManualOffset,
            totalTodaySteps = total,
            strideCm = cachedStrideCm,
            paceStepsPerMin = if (isListening) computePaceStepsPerMin() else 0,
            source = activeSource,
            isListening = isListening
        )
    }

    private fun emitState(
        isListening: Boolean,
        hasPermissionOverride: Boolean = hasActivityPermission()
    ) {
        val next = buildState(isListening = isListening, hasPermissionOverride = hasPermissionOverride)
        if (next != _state.value) {
            _state.value = next
        }
    }

    companion object {
        const val PREFS_NAME = "pulsehome_step_sensor"
        const val DEFAULT_STRIDE_CM = 76
        const val MIN_STRIDE_CM = 50
        const val MAX_STRIDE_CM = 110
        private const val MAX_DAILY_STEPS = 200_000

        private const val KEY_DATE = "baseline_date"
        private const val KEY_BASELINE = "step_baseline"
        private const val KEY_LAST_CUMULATIVE = "last_cumulative_steps"
        private const val KEY_CARRYOVER_STEPS = "carryover_sensor_steps"
        private const val KEY_SESSION_STEPS = "session_sensor_steps"
        private const val KEY_TODAY_STEPS = "today_sensor_steps"
        private const val KEY_MANUAL_OFFSET = "manual_step_offset"
        private const val KEY_STRIDE_CM = "stride_length_cm"

        private const val PERSIST_EVERY_N_UPDATES = 10
        private const val MAX_BATCH_LATENCY_US = 60_000_000 // 60s hardware FIFO batching

        private const val PACE_WINDOW_MS = 15_000L
        private const val GRAVITY_ALPHA = 0.85f
        private const val ACCEL_STEP_THRESHOLD = 2.6f
        private const val ACCEL_STEP_HYSTERESIS = 0.9f
        private const val ACCEL_STEP_COOLDOWN_MS = 320L

        /**
         * Called by StepBootReceiver on BOOT_COMPLETED / MY_PACKAGE_REPLACED.
         * Folds current day's session steps into carryover so post-reboot counter resets never lose progress.
         */
        fun recordBootRollover(context: Context) {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val today = DateKeyUtils.todayKey()
            val savedDate = prefs.getString(KEY_DATE, null)
            if (savedDate != today) return

            val carryover = prefs.getInt(KEY_CARRYOVER_STEPS, 0)
            val session = prefs.getInt(KEY_SESSION_STEPS, 0)
            val legacyToday = prefs.getInt(KEY_TODAY_STEPS, 0)
            val totalPreserved = maxOf(carryover + session, legacyToday).coerceAtLeast(0)

            prefs.edit()
                .putString(KEY_DATE, today)
                .putInt(KEY_CARRYOVER_STEPS, totalPreserved)
                .putInt(KEY_SESSION_STEPS, 0)
                .putInt(KEY_TODAY_STEPS, totalPreserved)
                .putInt(KEY_BASELINE, -1)
                .putInt(KEY_LAST_CUMULATIVE, -1)
                .commit()
        }
    }
}
