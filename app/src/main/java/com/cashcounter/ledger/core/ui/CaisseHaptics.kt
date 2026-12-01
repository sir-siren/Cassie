package com.cashcounter.ledger.core.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.compositionLocalOf

/**
 * Global toggle propagated from [com.cashcounter.ledger.core.model.UserSettings.hapticsEnabled].
 */
val LocalHapticsEnabled = compositionLocalOf { true }

/**
 * Reliable, crisp native Android tactile haptics helper.
 * Drives the hardware [Vibrator] / [VibratorManager] directly with tuned short mechanical
 * [VibrationEffect] pulses across Android 7 (API 24) through Android 16 (API 36), with a
 * [View.performHapticFeedback] fallback when no vibrator motor is available.
 * Always respects the user's in-app Haptics toggle.
 */
object CaisseHaptics {

    /** Crisp mechanical detent for incrementing (+) a cash denomination. */
    fun stepAdd(view: View, enabled: Boolean) {
        if (!enabled) return
        vibratePulse(
            view = view,
            durationMs = 15L,
            amplitude = 145,
            fallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
        )
    }

    /** Slightly lighter mechanical detent for decrementing (−) a cash denomination. */
    fun stepSubtract(view: View, enabled: Boolean) {
        if (!enabled) return
        vibratePulse(
            view = view,
            durationMs = 11L,
            amplitude = 110,
            fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
        )
    }

    /** Crisp mechanical click for calculator keys, chips, and tab switches. */
    fun tick(view: View, enabled: Boolean) {
        if (!enabled) return
        vibratePulse(
            view = view,
            durationMs = 12L,
            amplitude = 125,
            fallbackConstant = HapticFeedbackConstants.CLOCK_TICK,
        )
    }

    /** Clear tactile click for switches, segmented buttons, quick actions, and per-row clear. */
    fun click(view: View, enabled: Boolean) {
        if (!enabled) return
        vibratePulse(
            view = view,
            durationMs = 18L,
            amplitude = 165,
            fallbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }

    /** Satisfying double-pulse confirmation for Save Slip, Equals, Export, and Backup/Restore. */
    fun confirm(view: View, enabled: Boolean) {
        if (!enabled) return
        val vibrator = resolveVibrator(view.context)
        if (vibrator != null && vibrator.hasVibrator()) {
            val handled = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = if (vibrator.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, 18L, 38L, 24L),
                            intArrayOf(0, 155, 0, 215),
                            -1,
                        )
                    } else {
                        VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    vibrator.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(28L)
                }
                true
            }.getOrDefault(false)
            if (handled) return
        }
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
    }

    /** Distinct heavier feedback for destructive resets (Clear All, Delete Slip, Clear Saved Data). */
    fun heavyClear(view: View, enabled: Boolean) {
        if (!enabled) return
        vibratePulse(
            view = view,
            durationMs = 38L,
            amplitude = 230,
            fallbackConstant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.REJECT
            } else {
                HapticFeedbackConstants.LONG_PRESS
            },
        )
    }

    private fun vibratePulse(
        view: View,
        durationMs: Long,
        amplitude: Int,
        fallbackConstant: Int,
    ) {
        val vibrator = resolveVibrator(view.context)
        if (vibrator != null && vibrator.hasVibrator()) {
            val handled = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val resolvedAmplitude = if (vibrator.hasAmplitudeControl()) {
                        amplitude.coerceIn(1, 255)
                    } else {
                        VibrationEffect.DEFAULT_AMPLITUDE
                    }
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, resolvedAmplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
                true
            }.getOrDefault(false)
            if (handled) return
        }
        view.performHapticFeedback(fallbackConstant, HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING)
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        val appContext = context.applicationContext ?: context
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
