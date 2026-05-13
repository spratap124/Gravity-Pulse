package com.kiwigamez.grvitypulse

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.gravityshift.core.game.haptics.HapticsProvider

class AndroidHapticsProvider(context: Context) : HapticsProvider {

    private val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    override fun lightPulse() {
        vibrate(longArrayOf(0, 20), intArrayOf(0, 80))
    }

    override fun strongPulse() {
        vibrate(longArrayOf(0, 50), intArrayOf(0, 255))
    }

    override fun doublePulse() {
        vibrate(longArrayOf(0, 30, 60, 30), intArrayOf(0, 150, 0, 150))
    }

    override fun triplePulse() {
        vibrate(longArrayOf(0, 25, 50, 25, 50, 25), intArrayOf(0, 120, 0, 120, 0, 120))
    }

    private fun vibrate(timings: LongArray, amplitudes: IntArray) {
        if (!vibrator.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Vibration failed", t)
        }
    }

    private companion object {
        private const val TAG = "AndroidHaptics"
    }
}
