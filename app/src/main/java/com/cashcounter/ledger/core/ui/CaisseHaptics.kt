package com.cashcounter.ledger.core.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.compositionLocalOf

/**
 * Global toggle propagated from [com.cashcounter.ledger.core.model.UserSettings.hapticsEnabled].
 */
val LocalHapticsEnabled = compositionLocalOf { true }

enum class HapticAction {
    STEP_ADD,
    STEP_SUBTRACT,
    TICK,
    CLICK,
    CONFIRM,
    HEAVY_CLEAR,
}

enum class HapticDispatchMode {
    NONE,
    VIEW_FEEDBACK,
    CONFIRM_WAVEFORM_OR_VIEW,
}

data class HapticDecision(
    val mode: HapticDispatchMode,
    val viewFeedbackConstant: Int = 0,
)

/**
 * Pure Kotlin haptic policy so selection, system-setting compliance, and repeat rate-limiting
 * are unit-testable without hardware.
 *
 * Why View.performHapticFeedback is our default: calling Vibrator.vibrate directly succeeds
 * silently even when the user disabled system touch feedback or on devices whose OEM motor
 * ignores sub-15ms pulses. Routing ordinary taps through View.performHapticFeedback without
 * FLAG_IGNORE_* flags respects Android's system preference and uses the OEM's tuned waveform.
 */
object HapticFeedbackPolicy {
    const val MIN_REPEAT_INTERVAL_MS = 45L

    // Constants CONFIRM/REJECT (API 30+) are explicitly guarded by apiLevel >= Build.VERSION_CODES.R.
    @SuppressLint("InlinedApi")
    fun evaluate(
        action: HapticAction,
        inAppEnabled: Boolean,
        systemHapticsEnabled: Boolean,
        apiLevel: Int,
        nowElapsedMs: Long,
        lastRepeatMs: Long,
    ): HapticDecision {
        if (!inAppEnabled || !systemHapticsEnabled) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        val isRepeatable = action == HapticAction.STEP_ADD ||
            action == HapticAction.STEP_SUBTRACT ||
            action == HapticAction.TICK
        if (isRepeatable && lastRepeatMs >= 0L && (nowElapsedMs - lastRepeatMs) in 0 until MIN_REPEAT_INTERVAL_MS) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        return when (action) {
            HapticAction.STEP_ADD -> HapticDecision(
                mode = HapticDispatchMode.VIEW_FEEDBACK,
                viewFeedbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
            )
            HapticAction.STEP_SUBTRACT -> HapticDecision(
                mode = HapticDispatchMode.VIEW_FEEDBACK,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
            HapticAction.TICK -> HapticDecision(
                mode = HapticDispatchMode.VIEW_FEEDBACK,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
            )
            HapticAction.CLICK -> HapticDecision(
                mode = HapticDispatchMode.VIEW_FEEDBACK,
                viewFeedbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
            )
            HapticAction.CONFIRM -> HapticDecision(
                mode = HapticDispatchMode.CONFIRM_WAVEFORM_OR_VIEW,
                viewFeedbackConstant = if (apiLevel >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                },
            )
            HapticAction.HEAVY_CLEAR -> HapticDecision(
                mode = HapticDispatchMode.VIEW_FEEDBACK,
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
 * Tactile haptic dispatcher for Caisse.
 * Respects both the in-app Haptics toggle and Android's system touch-feedback preference.
 * Rate-limits rapid long-press repeats so the motor stays crisp instead of buzzing.
 */
object CaisseHaptics {

    @Volatile
    private var lastRepeatElapsedMs: Long = -1L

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
        val systemEnabled = isSystemHapticFeedbackEnabled(view.context)
        val now = SystemClock.elapsedRealtime()
        val decision = HapticFeedbackPolicy.evaluate(
            action = action,
            inAppEnabled = inAppEnabled,
            systemHapticsEnabled = systemEnabled,
            apiLevel = Build.VERSION.SDK_INT,
            nowElapsedMs = now,
            lastRepeatMs = lastRepeatElapsedMs,
        )
        if (decision.mode == HapticDispatchMode.NONE) return

        if (action == HapticAction.STEP_ADD ||
            action == HapticAction.STEP_SUBTRACT ||
            action == HapticAction.TICK
        ) {
            lastRepeatElapsedMs = now
        }

        when (decision.mode) {
            HapticDispatchMode.NONE -> Unit
            HapticDispatchMode.VIEW_FEEDBACK -> {
                // Deliberately pass no FLAG_IGNORE_* flags so Android's system haptic setting
                // remains authoritative and the OEM haptic profile is used.
                runCatching { view.performHapticFeedback(decision.viewFeedbackConstant) }
            }
            HapticDispatchMode.CONFIRM_WAVEFORM_OR_VIEW -> {
                val playedCustom = playConfirmWaveformIfSupported(view.context)
                if (!playedCustom) {
                    runCatching { view.performHapticFeedback(decision.viewFeedbackConstant) }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isSystemHapticFeedbackEnabled(context: Context): Boolean = runCatching {
        // Default to 1 (enabled) when the setting has never been written on the device.
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED,
            1,
        ) != 0
    }.getOrDefault(true)

    private fun playConfirmWaveformIfSupported(context: Context): Boolean {
        val vibrator = resolveVibrator(context) ?: return false
        val hasMotor = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
        if (!hasMotor) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
                // Two distinct taps (16ms -> 40ms gap -> 24ms) so Save/Export feels unmistakable
                // from a single key tap without lingering.
                val effect = VibrationEffect.createWaveform(
                    longArrayOf(0L, 16L, 40L, 24L),
                    intArrayOf(0, 140, 0, 210),
                    -1,
                )
                vibrator.vibrate(effect)
                true
            } else {
                // Without amplitude control, let View.performHapticFeedback(CONFIRM) handle it
                // rather than buzzing with a coarse fallback motor pulse.
                false
            }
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
