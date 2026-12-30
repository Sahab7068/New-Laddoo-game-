package com.example.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Android-compatible optional haptic feedback manager honoring the user's Haptics toggle.
 * Covers all 7 distinct gameplay tactile patterns cleanly across API 24–37+.
 */
class HapticManager(context: Context) {

    @Volatile var enabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    fun buttonTap() = oneShot(durationMs = 12L, amplitude = 48)
    fun tileSelect() = oneShot(durationMs = 16L, amplitude = 62)
    fun successfulSwap() = oneShot(durationMs = 20L, amplitude = 75)
    fun match() = oneShot(durationMs = 26L, amplitude = 95)

    fun largeCombo() = waveform(
        timings = longArrayOf(0, 22, 36, 32),
        amplitudes = intArrayOf(0, 110, 0, 155)
    )

    fun specialBlast() = waveform(
        timings = longArrayOf(0, 35, 30, 55, 25, 40),
        amplitudes = intArrayOf(0, 165, 0, 220, 0, 140)
    )

    fun victory() = waveform(
        timings = longArrayOf(0, 30, 40, 30, 40, 65),
        amplitudes = intArrayOf(0, 120, 0, 150, 0, 200)
    )

    private fun oneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        if (!enabled || !v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun waveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        if (!enabled || !v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1)
            }
        }
    }
}
