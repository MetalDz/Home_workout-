package com.example.coach

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class VoiceCoach(context: Context, initialEnabled: Boolean = true) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var ready: Boolean = false
    @Volatile private var shutdownCalled: Boolean = false
    @Volatile private var pendingSpeech: Pair<String, Boolean>? = null
    @Volatile var enabled: Boolean = initialEnabled

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    init {
        runCatching {
            tts = TextToSpeech(appContext, this)
        }.onFailure {
            Log.w(TAG, "TextToSpeech unavailable: ${it.message}")
        }
    }

    override fun onInit(status: Int) {
        if (shutdownCalled) return
        if (status == TextToSpeech.SUCCESS) {
            val langResult = tts?.setLanguage(Locale.US)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.getDefault()
            }
            tts?.setSpeechRate(1.0f)
            tts?.setPitch(1.02f)
            ready = true
            // Flush queued initial cue so the very first warm-up/exercise prompt is never dropped.
            pendingSpeech?.let { (message, flush) ->
                pendingSpeech = null
                speak(message, flush)
            }
        } else {
            ready = false
            pendingSpeech = null
            Log.w(TAG, "TTS initialization failed with status=$status")
        }
    }

    fun speak(message: String, flush: Boolean = true) {
        if (!enabled || shutdownCalled || message.isBlank()) return
        if (!ready) {
            pendingSpeech = message to flush
            return
        }
        val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        runCatching {
            tts?.speak(message, mode, null, "pulse_${System.nanoTime()}")
        }
    }

    fun setRate(rate: Float) {
        if (ready) {
            tts?.setSpeechRate(rate.coerceIn(0.75f, 1.4f))
        }
    }

    fun pulseHaptic(durationMs: Long = 35L) {
        val v = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    fun stop() {
        pendingSpeech = null
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        shutdownCalled = true
        pendingSpeech = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "VoiceCoach"
    }
}
