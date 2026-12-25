package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.reminders.SleepReminderScheduler
import java.text.NumberFormat
import java.util.Locale

data class WidgetSnapshot(
    val steps: Int = 0,
    val stepsGoal: Int = 8000,
    val waterGlasses: Int = 0,
    val waterGoalGlasses: Int = 8,
    val caloriesLeft: Int = 2000,
    val habitsDone: Int = 0,
    val habitsTotal: Int = 0,
    val sleepEnabled: Boolean = false,
    val sleepHour: Int = 22,
    val sleepMinute: Int = 30,
    val wakeEnabled: Boolean = false,
    val wakeHour: Int = 6,
    val wakeMinute: Int = 30
)

object PulseHomeWidgetHelper {
    private const val PREFS_NAME = "pulsehome_widget_prefs"
    private const val KEY_STEPS = "steps"
    private const val KEY_STEPS_GOAL = "steps_goal"
    private const val KEY_WATER = "water"
    private const val KEY_WATER_GOAL = "water_goal"
    private const val KEY_KCAL_LEFT = "kcal_left"
    private const val KEY_HABITS_DONE = "habits_done"
    private const val KEY_HABITS_TOTAL = "habits_total"
    private const val KEY_SLEEP_ENABLED = "sleep_enabled"
    private const val KEY_SLEEP_HOUR = "sleep_hour"
    private const val KEY_SLEEP_MIN = "sleep_min"
    private const val KEY_WAKE_ENABLED = "wake_enabled"
    private const val KEY_WAKE_HOUR = "wake_hour"
    private const val KEY_WAKE_MIN = "wake_min"

    @Volatile private var lastSnapshot: WidgetSnapshot? = null
    private val intFormatLocal = ThreadLocal.withInitial { NumberFormat.getIntegerInstance(Locale.US) }

    fun updateSnapshot(context: Context, snapshot: WidgetSnapshot) {
        if (lastSnapshot == snapshot) return
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        lastSnapshot = snapshot
        prefs.edit()
            .putInt(KEY_STEPS, snapshot.steps)
            .putInt(KEY_STEPS_GOAL, snapshot.stepsGoal)
            .putInt(KEY_WATER, snapshot.waterGlasses)
            .putInt(KEY_WATER_GOAL, snapshot.waterGoalGlasses)
            .putInt(KEY_KCAL_LEFT, snapshot.caloriesLeft)
            .putInt(KEY_HABITS_DONE, snapshot.habitsDone)
            .putInt(KEY_HABITS_TOTAL, snapshot.habitsTotal)
            .putBoolean(KEY_SLEEP_ENABLED, snapshot.sleepEnabled)
            .putInt(KEY_SLEEP_HOUR, snapshot.sleepHour)
            .putInt(KEY_SLEEP_MIN, snapshot.sleepMinute)
            .putBoolean(KEY_WAKE_ENABLED, snapshot.wakeEnabled)
            .putInt(KEY_WAKE_HOUR, snapshot.wakeHour)
            .putInt(KEY_WAKE_MIN, snapshot.wakeMinute)
            .apply()
        refreshAllWidgets(appContext, snapshot)
    }

    fun readSnapshot(context: Context): WidgetSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            steps = prefs.getInt(KEY_STEPS, 0),
            stepsGoal = prefs.getInt(KEY_STEPS_GOAL, 8000).coerceAtLeast(1000),
            waterGlasses = prefs.getInt(KEY_WATER, 0),
            waterGoalGlasses = prefs.getInt(KEY_WATER_GOAL, 8).coerceAtLeast(1),
            caloriesLeft = prefs.getInt(KEY_KCAL_LEFT, 2000),
            habitsDone = prefs.getInt(KEY_HABITS_DONE, 0),
            habitsTotal = prefs.getInt(KEY_HABITS_TOTAL, 0),
            sleepEnabled = prefs.getBoolean(KEY_SLEEP_ENABLED, false),
            sleepHour = prefs.getInt(KEY_SLEEP_HOUR, 22),
            sleepMinute = prefs.getInt(KEY_SLEEP_MIN, 30),
            wakeEnabled = prefs.getBoolean(KEY_WAKE_ENABLED, false),
            wakeHour = prefs.getInt(KEY_WAKE_HOUR, 6),
            wakeMinute = prefs.getInt(KEY_WAKE_MIN, 30)
        )
    }

    fun refreshAllWidgets(context: Context, snapshotOverride: WidgetSnapshot? = null) {
        runCatching {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PulseHomeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val snapshot = snapshotOverride ?: readSnapshot(context)
            val views = buildRemoteViews(context, snapshot)
            ids.forEach { id ->
                manager.updateAppWidget(id, views)
            }
        }
    }

    fun buildRemoteViews(context: Context, snapshot: WidgetSnapshot): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_pulsehome_quick)
        val numberFormat = intFormatLocal.get()!!

        views.setTextViewText(R.id.widget_steps_value, numberFormat.format(snapshot.steps))
        views.setTextViewText(R.id.widget_steps_goal, "/ ${numberFormat.format(snapshot.stepsGoal)}")
        views.setTextViewText(R.id.widget_water_value, "${snapshot.waterGlasses}/${snapshot.waterGoalGlasses}")
        views.setTextViewText(R.id.widget_kcal_value, numberFormat.format(snapshot.caloriesLeft))
        views.setTextViewText(R.id.widget_habits_value, "${snapshot.habitsDone}/${snapshot.habitsTotal}")

        val scheduleParts = buildList {
            if (snapshot.sleepEnabled) {
                add("Bed ${SleepReminderScheduler.formatTime12h(snapshot.sleepHour, snapshot.sleepMinute)}")
            }
            if (snapshot.wakeEnabled) {
                add("Wake ${SleepReminderScheduler.formatTime12h(snapshot.wakeHour, snapshot.wakeMinute)}")
            }
        }
        val scheduleLabel = if (scheduleParts.isEmpty()) {
            context.getString(R.string.widget_default_schedule)
        } else {
            scheduleParts.joinToString(" · ")
        }
        views.setTextViewText(R.id.widget_schedule_text, scheduleLabel)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            5100,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
        return views
    }
}

class PulseHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val snapshot = PulseHomeWidgetHelper.readSnapshot(context)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(
                id,
                PulseHomeWidgetHelper.buildRemoteViews(context, snapshot)
            )
        }
    }
}
