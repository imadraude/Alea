package com.alea.trng.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsHelper(
    context: Context,
    private val isEnabled: () -> Boolean
) {
    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun tick() = pulse(8L, 70)

    fun snap() = pulse(14L, 120)

    fun thud() = pulse(24L, 185)

    fun celebrate() {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            v.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 18, 50, 26),
                    intArrayOf(0, 140, 0, 220),
                    -1
                )
            )
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
        }
    }
}
