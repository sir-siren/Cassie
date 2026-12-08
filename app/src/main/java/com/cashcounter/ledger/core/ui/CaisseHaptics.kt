package com.cashcounter.ledger.core.ui

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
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

enum class HapticAction {
    WAVE_KEY,
    WAVE_SYMBOL,
    STEP_ADD,
    STEP_SUBTRACT,
    TICK,
    CLICK,
    CONFIRM,
    HEAVY_CLEAR,
}

enum class HapticDispatchMode {
    NONE,
    WAVEFORM,
}

class HapticDecision(
    val mode: HapticDispatchMode,
    val timings: LongArray = EMPTY_LONGS,
    val amplitudes: IntArray = EMPTY_INTS,
    val fallbackTimings: LongArray = EMPTY_LONGS,
    val viewFeedbackConstant: Int = 0,
) {
    companion object {
        private val EMPTY_LONGS = longArrayOf()
        private val EMPTY_INTS = intArrayOf()
    }
}

/**
 * Pure Kotlin wave-haptic policy so waveform profiles, in-app toggle gating, and stepper
 * repeat rate-limiting are unit-testable without hardware.
 *
 * When the user enables the in-app Haptics toggle, every button and calculator key plays a
 * tactile rising-crest-falling wave via [Vibrator] with [VibrationAttributes.USAGE_MEDIA]
 * (API 33+) / [AudioAttributes.USAGE_MEDIA] (API 26–32) so OEM "system touch haptics off"
 * switches never silently silence Caisse's explicit in-app haptics preference. When the in-app
 * toggle is OFF, zero vibration is emitted.
 */
object HapticFeedbackPolicy {
    const val MIN_REPEAT_INTERVAL_MS = 38L

    // Smooth wave-like tactile profiles: rise -> crest -> gentle taper
    private val WAVE_KEY_TIMINGS = longArrayOf(0L, 12L, 16L, 12L)
    private val WAVE_KEY_AMPS = intArrayOf(0, 110, 215, 95)
    private val WAVE_KEY_FALLBACK = longArrayOf(0L, 16L, 14L, 12L)

    private val WAVE_SYMBOL_TIMINGS = longArrayOf(0L, 14L, 18L, 14L)
    private val WAVE_SYMBOL_AMPS = intArrayOf(0, 135, 245, 115)
    private val WAVE_SYMBOL_FALLBACK = longArrayOf(0L, 20L, 16L, 14L)

    private val STEP_ADD_TIMINGS = longArrayOf(0L, 10L, 16L, 12L)
    private val STEP_ADD_AMPS = intArrayOf(0, 105, 225, 140)
    private val STEP_ADD_FALLBACK = longArrayOf(0L, 16L)

    private val STEP_SUB_TIMINGS = longArrayOf(0L, 12L, 14L, 10L)
    private val STEP_SUB_AMPS = intArrayOf(0, 185, 115, 70)
    private val STEP_SUB_FALLBACK = longArrayOf(0L, 12L)

    private val TICK_TIMINGS = longArrayOf(0L, 10L, 14L, 10L)
    private val TICK_AMPS = intArrayOf(0, 95, 190, 85)
    private val TICK_FALLBACK = longArrayOf(0L, 14L)

    private val CLICK_TIMINGS = longArrayOf(0L, 12L, 16L, 12L)
    private val CLICK_AMPS = intArrayOf(0, 120, 225, 100)
    private val CLICK_FALLBACK = longArrayOf(0L, 18L, 12L, 10L)

    private val CONFIRM_TIMINGS = longArrayOf(0L, 14L, 24L, 18L, 12L)
    private val CONFIRM_AMPS = intArrayOf(0, 150, 0, 255, 120)
    private val CONFIRM_FALLBACK = longArrayOf(0L, 18L, 28L, 26L)

    private val HEAVY_CLEAR_TIMINGS = longArrayOf(0L, 20L, 24L, 26L)
    private val HEAVY_CLEAR_AMPS = intArrayOf(0, 235, 0, 175)
    private val HEAVY_CLEAR_FALLBACK = longArrayOf(0L, 24L, 26L, 26L)

    // Constants CONFIRM/REJECT (API 30+) are explicitly guarded by apiLevel >= Build.VERSION_CODES.R.
    @SuppressLint("InlinedApi")
    fun evaluate(
        action: HapticAction,
        inAppEnabled: Boolean,
        apiLevel: Int,
        nowElapsedMs: Long,
        lastRepeatMs: Long,
    ): HapticDecision {
        if (!inAppEnabled) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        val isHoldRepeatable = action == HapticAction.STEP_ADD || action == HapticAction.STEP_SUBTRACT
        if (isHoldRepeatable && lastRepeatMs >= 0L && (nowElapsedMs - lastRepeatMs) in 0 until MIN_REPEAT_INTERVAL_MS) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        return when (action) {
            HapticAction.WAVE_KEY -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = WAVE_KEY_TIMINGS,
                amplitudes = WAVE_KEY_AMPS,
                fallbackTimings = WAVE_KEY_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
            )
            HapticAction.WAVE_SYMBOL -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = WAVE_SYMBOL_TIMINGS,
                amplitudes = WAVE_SYMBOL_AMPS,
                fallbackTimings = WAVE_SYMBOL_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
            )
            HapticAction.STEP_ADD -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = STEP_ADD_TIMINGS,
                amplitudes = STEP_ADD_AMPS,
                fallbackTimings = STEP_ADD_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
            )
            HapticAction.STEP_SUBTRACT -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = STEP_SUB_TIMINGS,
                amplitudes = STEP_SUB_AMPS,
                fallbackTimings = STEP_SUB_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
            HapticAction.TICK -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = TICK_TIMINGS,
                amplitudes = TICK_AMPS,
                fallbackTimings = TICK_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
            HapticAction.CLICK -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = CLICK_TIMINGS,
                amplitudes = CLICK_AMPS,
                fallbackTimings = CLICK_FALLBACK,
                viewFeedbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
            )
            HapticAction.CONFIRM -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = CONFIRM_TIMINGS,
                amplitudes = CONFIRM_AMPS,
                fallbackTimings = CONFIRM_FALLBACK,
                viewFeedbackConstant = if (apiLevel >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                },
            )
            HapticAction.HEAVY_CLEAR -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = HEAVY_CLEAR_TIMINGS,
                amplitudes = HEAVY_CLEAR_AMPS,
                fallbackTimings = HEAVY_CLEAR_FALLBACK,
                viewFeedbackConstant = if (apiLevel >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                },
            )
        }
    }
}

/**
 * Tactile wave-haptic dispatcher for Caisse.
 * Emits smooth wave-like vibration across calculator numbers, symbols, steppers, and all buttons
 * whenever the in-app Haptics toggle is ON, and emits zero vibration when OFF.
 */
object CaisseHaptics {

    @Volatile
    private var lastRepeatElapsedMs: Long = -1L

    fun waveKey(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.WAVE_KEY, enabled)
    }

    fun waveSymbol(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.WAVE_SYMBOL, enabled)
    }

    fun stepAdd(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.STEP_ADD, enabled)
    }

    fun stepSubtract(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.STEP_SUBTRACT, enabled)
    }

    fun tick(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.TICK, enabled)
    }

    fun click(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.CLICK, enabled)
    }

    fun confirm(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.CONFIRM, enabled)
    }

    fun heavyClear(view: View, enabled: Boolean) {
        dispatch(view, HapticAction.HEAVY_CLEAR, enabled)
    }

    internal fun resetRateLimiterForTest() {
        lastRepeatElapsedMs = -1L
    }

    private fun dispatch(view: View, action: HapticAction, inAppEnabled: Boolean) {
        if (!inAppEnabled) return
        val now = SystemClock.elapsedRealtime()
        val decision = HapticFeedbackPolicy.evaluate(
            action = action,
            inAppEnabled = inAppEnabled,
            apiLevel = Build.VERSION.SDK_INT,
            nowElapsedMs = now,
            lastRepeatMs = lastRepeatElapsedMs,
        )
        if (decision.mode == HapticDispatchMode.NONE) return

        if (action == HapticAction.STEP_ADD || action == HapticAction.STEP_SUBTRACT) {
            lastRepeatElapsedMs = now
        }

        val vibrated = playWaveform(view.context, decision)
        if (!vibrated) {
            runCatching {
                view.performHapticFeedback(
                    decision.viewFeedbackConstant,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
                )
            }
        }
    }

    private fun playWaveform(context: Context, decision: HapticDecision): Boolean {
        val vibrator = resolveVibrator(context) ?: return false
        val hasMotor = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
        if (!hasMotor) return false

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(decision.timings, decision.amplitudes, -1)
                } else if (decision.fallbackTimings.size == 2) {
                    VibrationEffect.createOneShot(
                        decision.fallbackTimings[1],
                        VibrationEffect.DEFAULT_AMPLITUDE,
                    )
                } else {
                    VibrationEffect.createWaveform(decision.fallbackTimings, -1)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_MEDIA)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, audioAttrs)
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(decision.fallbackTimings, -1)
            }
            true
        }.getOrDefault(false)
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        val appContext = context.applicationContext ?: context
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()
}
