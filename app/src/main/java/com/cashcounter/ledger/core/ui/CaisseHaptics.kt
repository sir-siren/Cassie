package com.cashcounter.ledger.core.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.compositionLocalOf

/**
 * Global toggle propagated from [com.cashcounter.ledger.core.model.UserSettings.hapticsEnabled].
 */
val LocalHapticsEnabled = compositionLocalOf { true }

/**
 * Native Android platform tactile haptics helper.
 * Uses real [HapticFeedbackConstants] on the host [View] for crisp, low-latency mechanical
 * feedback across Android 7 (API 24) through Android 16 (API 36), respecting the user's setting.
 */
object CaisseHaptics {

    /** Crisp mechanical detent for incrementing (+) a cash denomination. */
    fun stepAdd(view: View, enabled: Boolean) {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_TICK
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        view.performHapticFeedback(constant)
    }

    /** Lighter tactile release pulse for decrementing (−) a cash denomination. */
    fun stepSubtract(view: View, enabled: Boolean) {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        } else {
            HapticFeedbackConstants.CLOCK_TICK
        }
        view.performHapticFeedback(constant)
    }

    /** Crisp mechanical detent for keypad keys and tab switches. */
    fun tick(view: View, enabled: Boolean) {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Clean tactile click for switches, segmented buttons, quick actions, and per-row clear. */
    fun click(view: View, enabled: Boolean) {
        if (!enabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** Positive confirmation pulse for Save Slip, Equals, Export CSV/PDF, and Onboarding complete. */
    fun confirm(view: View, enabled: Boolean) {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.VIRTUAL_KEY
        }
        view.performHapticFeedback(constant)
    }

    /** Distinct heavier feedback for destructive resets (Clear All, Clear Saved Data). */
    fun heavyClear(view: View, enabled: Boolean) {
        if (!enabled) return
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.REJECT
        } else {
            HapticFeedbackConstants.LONG_PRESS
        }
        view.performHapticFeedback(constant)
    }
}
