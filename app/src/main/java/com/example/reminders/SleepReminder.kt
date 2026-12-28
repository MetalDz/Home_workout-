package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object SleepReminderScheduler {
    const val CHANNEL_ID = "pulsehome_sleep_reminders"
    private const val SLEEP_NOTIFICATION_ID = 4201
    private const val WAKE_NOTIFICATION_ID = 4202
    private const val SLEEP_REQUEST_CODE = 4201
    private const val WAKE_REQUEST_CODE = 4202
    const val EXTRA_IS_WAKE_UP = "extra_is_wake_up"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Sleep & Wake-Up Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Daily bedtime wind-down and morning wake-up reminders"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private const val PREFS_NAME = "pulsehome_reminder_sigs"
    private const val KEY_SLEEP_SIG = "sleep_wake_sig"

    fun schedule(
        context: Context,
        sleepEnabled: Boolean,
        sleepHour: Int,
        sleepMinute: Int,
        wakeEnabled: Boolean,
        wakeHour: Int,
        wakeMinute: Int,
        forceReschedule: Boolean = false
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val safeSleepH = sleepHour.coerceIn(0, 23)
        val safeSleepM = sleepMinute.coerceIn(0, 59)
        val safeWakeH = wakeHour.coerceIn(0, 23)
        val safeWakeM = wakeMinute.coerceIn(0, 59)
        val signature = "$sleepEnabled|$safeSleepH|$safeSleepM|$wakeEnabled|$safeWakeH|$safeWakeM"
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!forceReschedule && prefs.getString(KEY_SLEEP_SIG, null) == signature) {
            return
        }
        val sleepOk = scheduleDailyAlarm(
            context = appContext,
            requestCode = SLEEP_REQUEST_CODE,
            isWakeUp = false,
            enabled = sleepEnabled,
            hour = safeSleepH,
            minute = safeSleepM
        )
        val wakeOk = scheduleDailyAlarm(
            context = appContext,
            requestCode = WAKE_REQUEST_CODE,
            isWakeUp = true,
            enabled = wakeEnabled,
            hour = safeWakeH,
            minute = safeWakeM
        )
        if (sleepOk && wakeOk) {
            prefs.edit().putString(KEY_SLEEP_SIG, signature).apply()
        }
    }

    private fun scheduleDailyAlarm(
        context: Context,
        requestCode: Int,
        isWakeUp: Boolean,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra(EXTRA_IS_WAKE_UP, isWakeUp)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent, flags)

        return runCatching {
            alarmManager.cancel(pendingIntent)
            if (enabled) {
                val triggerAt = nextOccurrenceMillis(hour, minute)
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    AlarmManager.INTERVAL_DAY,
                    pendingIntent
                )
            }
            true
        }.getOrDefault(false)
    }

    private fun nextOccurrenceMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun sendNotificationNow(context: Context, isWakeUp: Boolean): Boolean {
        ensureChannel(context)
        if (!WaterReminderScheduler.hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            if (isWakeUp) WAKE_REQUEST_CODE else SLEEP_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isWakeUp) "Good morning — time to rise" else "Time to wind down for sleep"
        val body = if (isWakeUp) {
            "Start with a glass of water, deep breathing, and your morning routine."
        } else {
            "Dim screens, relax your shoulders, and prepare for restful recovery."
        }
        val icon = if (isWakeUp) R.drawable.ic_wake_notification else R.drawable.ic_sleep_notification
        val notificationId = if (isWakeUp) WAKE_NOTIFICATION_ID else SLEEP_NOTIFICATION_ID

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun formatTime12h(hour24: Int, minute: Int): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val suffix = if (h < 12) "AM" else "PM"
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        val minStr = if (m < 10) "0$m" else "$m"
        return "$hour12:$minStr $suffix"
    }

    fun sleepDurationLabel(sleepHour: Int, sleepMinute: Int, wakeHour: Int, wakeMinute: Int): String {
        val sleepTotal = sleepHour.coerceIn(0, 23) * 60 + sleepMinute.coerceIn(0, 59)
        val wakeTotal = wakeHour.coerceIn(0, 23) * 60 + wakeMinute.coerceIn(0, 59)
        val diff = ((wakeTotal - sleepTotal) + 1440) % 1440
        val hrs = diff / 60
        val mins = diff % 60
        return if (mins == 0) "${hrs}h sleep" else "${hrs}h ${mins}m sleep"
    }
}

class SleepReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val isWakeUp = intent.getBooleanExtra(SleepReminderScheduler.EXTRA_IS_WAKE_UP, false)
        SleepReminderScheduler.sendNotificationNow(context, isWakeUp)
    }
}
