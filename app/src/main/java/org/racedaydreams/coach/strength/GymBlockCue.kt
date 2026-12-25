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

/** 0.34: a short signal when an interval or block changes. It uses the notification volume. */
internal object GymBlockCue {
    fun play(context: Context, cues: BlockCues) {
        // A run being recorded speaks for itself.
        if (RunRecordingService.status.value != null) return
        try {
            if (cues.vibration)
                context
                    .getSystemService(Vibrator::class.java)
                    ?.takeIf { it.hasVibrator() }
                    ?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
            if (cues.sound) {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 300)
                Handler(Looper.getMainLooper()).postDelayed({ tone.release() }, 500)
            }
        } catch (error: RuntimeException) {
            // The signal is optional; the clock and what is recorded never depend on it.
            android.util.Log.w("GymBlock", "Block signal unavailable.")
        }
    }
}
