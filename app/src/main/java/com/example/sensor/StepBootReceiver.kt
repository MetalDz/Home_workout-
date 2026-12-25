package com.example.sensor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Preserves today's accumulated sensor steps across device reboots and app updates
 * so TYPE_STEP_COUNTER resetting to 0 after restart never wipes daily progress.
 */
class StepBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        runCatching {
            StepCounterManager.recordBootRollover(ctx)
        }
    }
}
