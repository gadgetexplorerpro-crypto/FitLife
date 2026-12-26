package com.example.workout.animation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Native Android Voice Coaching engine backed by android.speech.tts.TextToSpeech.
 * Announces exercise names, "3, 2, 1, go", halfway cues, last 5 seconds, and live form cues.
 */
class WorkoutVoiceCoach(context: Context) {
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady: Boolean = false
    var enabled: Boolean = true

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.US
                    tts?.setSpeechRate(1.02f)
                    isReady = true
                }
            }
        } catch (_: Exception) {
            isReady = false
        }
    }

    fun speak(message: String, flushQueue: Boolean = true) {
        if (!enabled || !isReady || message.isBlank()) return
        try {
            val mode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(message, mode, null, "fitlife_coach_${System.nanoTime()}")
        } catch (_: Exception) {
            // Gracefully ignore if device TTS engine is unavailable
        }
    }

    fun announceExerciseStart(exerciseName: String, firstCue: String?) {
        val cueText = if (!firstCue.isNullOrBlank()) ". $firstCue" else ""
        speak("Up now: $exerciseName. 3, 2, 1, go!$cueText")
    }

    fun announceCountdown(secondsLeft: Int) {
        if (secondsLeft in 1..5) {
            speak("$secondsLeft", flushQueue = true)
        }
    }

    fun announceHalfway(cue: String?) {
        val tail = if (!cue.isNullOrBlank()) ". $cue" else ""
        speak("Halfway there! Keep strong form$tail")
    }

    fun announceRest(nextExerciseName: String?, restSeconds: Int) {
        val nextText = if (!nextExerciseName.isNullOrBlank()) " Next up: $nextExerciseName." else ""
        speak("Set complete! Rest for $restSeconds seconds.$nextText")
    }

    fun announceWorkoutComplete(calories: Int) {
        speak("Workout complete! Incredible effort. You burned around $calories calories.")
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        isReady = false
    }
}

@Composable
fun rememberWorkoutVoiceCoach(enabled: Boolean): WorkoutVoiceCoach {
    val context = LocalContext.current
    val coach = remember(context) { WorkoutVoiceCoach(context) }
    coach.enabled = enabled
    DisposableEffect(coach) {
        onDispose { coach.shutdown() }
    }
    return coach
}

/**
 * Native Android tactile vibration feedback for set start, set end, countdowns, and completion.
 */
object WorkoutHaptics {
    private fun getVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun vibratePattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        val vibrator = getVibrator(context) ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    fun setStart(context: Context) {
        vibratePattern(context, longArrayOf(0, 70, 60, 110), intArrayOf(0, 180, 0, 255))
    }

    fun setEnd(context: Context) {
        vibratePattern(context, longArrayOf(0, 120, 70, 120), intArrayOf(0, 220, 0, 220))
    }

    fun countdownTick(context: Context) {
        vibratePattern(context, longArrayOf(0, 35), intArrayOf(0, 140))
    }

    fun workoutComplete(context: Context) {
        vibratePattern(context, longArrayOf(0, 90, 60, 90, 60, 240), intArrayOf(0, 180, 0, 210, 0, 255))
    }
}

/**
 * Keeps the Android display awake during active workout playback (native Wake Lock equivalent).
 * Automatically clears FLAG_KEEP_SCREEN_ON when the workout player closes or pauses.
 */
@Composable
fun KeepScreenAwakeEffect(keepAwake: Boolean) {
    val context = LocalContext.current
    DisposableEffect(context, keepAwake) {
        val activity = context.findActivity()
        if (keepAwake) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Respects Android's system-wide reduced-motion / animator duration scale accessibility setting.
 */
fun isSystemReducedMotionEnabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        )
        scale <= 0.01f
    } catch (_: Exception) {
        false
    }
}
