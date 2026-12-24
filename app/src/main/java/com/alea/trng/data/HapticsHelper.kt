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

    fun tick() {
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)) {
            pulse(8L, 65)
        }
    }

    fun snap() {
        if (!playPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)) {
            pulse(14L, 120)
        }
    }

    fun thud() {
        val played = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            playPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
        } else {
            playPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
        }
        if (!played) {
            pulse(24L, 185)
        }
    }

    fun celebrate() {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            v.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_CLICK,
                VibrationEffect.Composition.PRIMITIVE_THUD
            )
        ) {
            runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 0)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 60)
                    .compose()
                v.vibrate(effect)
                return
            }
        }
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

    fun error() {
        if (!isEnabled()) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            v.vibrate(
                VibrationEffect.createWaveform(
                    longArrayOf(0, 16, 45, 16),
                    intArrayOf(0, 160, 0, 120),
                    -1
                )
            )
        }
    }

    private fun playPrimitive(primitive: Int, scale: Float): Boolean {
        if (!isEnabled()) return true
        val v = vibrator ?: return true
        if (!v.hasVibrator()) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            v.areAllPrimitivesSupported(primitive)
        ) {
            val ok = runCatching {
                val effect = VibrationEffect.startComposition()
                    .addPrimitive(primitive, scale.coerceIn(0f, 1f))
                    .compose()
                v.vibrate(effect)
            }.isSuccess
            if (ok) return true
        }
        return false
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
