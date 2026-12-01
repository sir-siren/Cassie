package com.cashcounter.ledger.core.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Test

class HapticFeedbackPolicyTest {

    @Test
    fun evaluate_returnsNoneWhenInAppOrSystemHapticsDisabled() {
        val inAppOff = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CLICK,
            inAppEnabled = false,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_000L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.NONE, inAppOff.mode)

        val systemOff = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            systemHapticsEnabled = false,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_000L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.NONE, systemOff.mode)
    }

    @Test
    fun evaluate_routesStandardTapsToViewFeedbackAcrossApiLevels() {
        val add = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_ADD,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, add.mode)
        assertEquals(HapticFeedbackConstants.KEYBOARD_TAP, add.viewFeedbackConstant)

        val sub = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_SUBTRACT,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, sub.mode)
        assertEquals(HapticFeedbackConstants.CLOCK_TICK, sub.viewFeedbackConstant)

        val click = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CLICK,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, click.mode)
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, click.viewFeedbackConstant)
    }

    @Test
    fun evaluate_usesApi30ConfirmAndRejectConstantsWithApi24Fallbacks() {
        val confirmApi30 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.R,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.CONFIRM_WAVEFORM_OR_VIEW, confirmApi30.mode)
        assertEquals(HapticFeedbackConstants.CONFIRM, confirmApi30.viewFeedbackConstant)

        val confirmApi24 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.CONFIRM_WAVEFORM_OR_VIEW, confirmApi24.mode)
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, confirmApi24.viewFeedbackConstant)

        val clearApi30 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.HEAVY_CLEAR,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.R,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, clearApi30.mode)
        assertEquals(HapticFeedbackConstants.REJECT, clearApi30.viewFeedbackConstant)

        val clearApi24 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.HEAVY_CLEAR,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, clearApi24.mode)
        assertEquals(HapticFeedbackConstants.LONG_PRESS, clearApi24.viewFeedbackConstant)
    }

    @Test
    fun evaluate_rateLimitsRepeatableTapsWithoutThrottlingConfirmOrClick() {
        val throttledStep = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_ADD,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_020L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.NONE, throttledStep.mode)

        val allowedAtBoundary = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_ADD,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_000L + HapticFeedbackPolicy.MIN_REPEAT_INTERVAL_MS,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, allowedAtBoundary.mode)

        val unthrottledConfirm = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_005L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.CONFIRM_WAVEFORM_OR_VIEW, unthrottledConfirm.mode)

        val unthrottledClick = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CLICK,
            inAppEnabled = true,
            systemHapticsEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_005L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.VIEW_FEEDBACK, unthrottledClick.mode)
    }
}
