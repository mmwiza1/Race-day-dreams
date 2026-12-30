package org.racedaydreams.coach.strength

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import org.racedaydreams.recording.RunRecordingService
import org.racedaydreams.storage.BlockCues

/**
 * A short signal when a workout timer changes, shorter still in its last three seconds. It uses the
 * notification volume.
 */
internal object GymBlockCue {
    fun play(context: Context, cues: BlockCues, countdown: Boolean) {
        // A run being recorded speaks for itself.
        if (RunRecordingService.status.value != null) return
        try {
            if (cues.vibration)
                context
                    .getSystemService(Vibrator::class.java)
                    ?.takeIf { it.hasVibrator() }
                    ?.vibrate(
                        VibrationEffect.createOneShot(
                            if (countdown) 60 else 250,
                            VibrationEffect.DEFAULT_AMPLITUDE,
                        )
                    )
            if (cues.sound) {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                if (countdown) tone.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
                else tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
                Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 500)
            }
        } catch (error: RuntimeException) {
            // The signal is optional; the clock and what is recorded never depend on it.
            android.util.Log.w("GymBlock", "Block signal unavailable.")
        }
    }
}
