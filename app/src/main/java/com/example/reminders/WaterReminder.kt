package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object WaterReminderScheduler {
    const val CHANNEL_ID = "pulsehome_water_reminders"
    const val NOTIFICATION_ID = 4102
    private const val REQUEST_CODE = 4102
    const val EXTRA_START_HOUR = "extra_start_hour"
    const val EXTRA_END_HOUR = "extra_end_hour"
    const val EXTRA_FORCE_TEST = "extra_force_test"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Water Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Gentle reminders to drink water throughout your day"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    private const val PREFS_NAME = "pulsehome_reminder_sigs"
    private const val KEY_WATER_SIG = "water_sig"

    fun schedule(
        context: Context,
        enabled: Boolean,
        intervalMinutes: Int,
        startHour: Int,
        endHour: Int,
        forceReschedule: Boolean = false
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        val safeInterval = intervalMinutes.coerceIn(30, 360)
        val safeStart = startHour.coerceIn(0, 23)
        val safeEnd = endHour.coerceIn(1, 23)
        val signature = "$enabled|$safeInterval|$safeStart|$safeEnd"
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!forceReschedule && prefs.getString(KEY_WATER_SIG, null) == signature) {
            return
        }
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, WaterReminderReceiver::class.java).apply {
            putExtra(EXTRA_START_HOUR, safeStart)
            putExtra(EXTRA_END_HOUR, safeEnd)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pendingIntent = PendingIntent.getBroadcast(appContext, REQUEST_CODE, intent, flags)

        val scheduled = runCatching {
            alarmManager.cancel(pendingIntent)
            if (enabled) {
                val safeIntervalMs = safeInterval * 60_000L
                val triggerAt = System.currentTimeMillis() + safeIntervalMs
                alarmManager.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    safeIntervalMs,
                    pendingIntent
                )
            }
            true
        }.getOrDefault(false)
        if (scheduled) {
            prefs.edit().putString(KEY_WATER_SIG, signature).apply()
        }
    }

    fun sendNotificationNow(context: Context): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_notification)
            .setContentTitle("Time to hydrate")
            .setContentText("Have a glass of water (250 ml) to stay energized and sharp.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}

class WaterReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val forceTest = intent.getBooleanExtra(WaterReminderScheduler.EXTRA_FORCE_TEST, false)
        if (!forceTest) {
            val startHour = intent.getIntExtra(WaterReminderScheduler.EXTRA_START_HOUR, 8)
            val endHour = intent.getIntExtra(WaterReminderScheduler.EXTRA_END_HOUR, 21)
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val insideWindow = if (startHour <= endHour) {
                currentHour in startHour..endHour
            } else {
                currentHour >= startHour || currentHour <= endHour
            }
            if (!insideWindow) return
        }
        WaterReminderScheduler.sendNotificationNow(context)
    }
}
