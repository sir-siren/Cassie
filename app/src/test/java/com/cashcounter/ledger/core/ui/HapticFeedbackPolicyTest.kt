package com.cashcounter.ledger.core.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HapticFeedbackPolicyTest {

    @Test
    fun evaluate_returnsNoneWhenInAppHapticsDisabled() {
        for (action in HapticAction.entries) {
            val decision = HapticFeedbackPolicy.evaluate(
                action = action,
                inAppEnabled = false,
                apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
                nowElapsedMs = 1_000L,
                lastRepeatMs = -1L,
            )
            assertEquals("Expected NONE for $action when haptics OFF", HapticDispatchMode.NONE, decision.mode)
        }
    }

    @Test
    fun evaluate_producesDistinctWaveProfilesForCalculatorNumbersSymbolsAndButtons() {
        val key = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_KEY,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, key.mode)
        assertEquals(key.timings.size, key.amplitudes.size)
        assertTrue("Wave key must have rising-crest-falling stages", key.timings.size >= 4)
        assertTrue("Wave crest must exceed attack", key.amplitudes[2] > key.amplitudes[1])
        assertTrue("Wave taper must fall below crest", key.amplitudes[3] < key.amplitudes[2])

        val symbol = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_SYMBOL,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, symbol.mode)
        assertEquals(symbol.timings.size, symbol.amplitudes.size)
        assertTrue(
            "Calculator symbols should have deeper wave crest than digits",
            symbol.amplitudes.max() > key.amplitudes.max(),
        )

        val click = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CLICK,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.TIRAMISU,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, click.mode)
        assertTrue(click.fallbackTimings.isNotEmpty())
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, click.viewFeedbackConstant)
    }

    @Test
    fun evaluate_usesApi30ConfirmAndRejectFallbackConstantsWithApi24Fallbacks() {
        val confirmApi30 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.R,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, confirmApi30.mode)
        assertEquals(HapticFeedbackConstants.CONFIRM, confirmApi30.viewFeedbackConstant)

        val confirmApi24 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, confirmApi24.mode)
        assertEquals(HapticFeedbackConstants.VIRTUAL_KEY, confirmApi24.viewFeedbackConstant)

        val clearApi30 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.HEAVY_CLEAR,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.R,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, clearApi30.mode)
        assertEquals(HapticFeedbackConstants.REJECT, clearApi30.viewFeedbackConstant)

        val clearApi24 = HapticFeedbackPolicy.evaluate(
            action = HapticAction.HEAVY_CLEAR,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.N,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, clearApi24.mode)
        assertEquals(HapticFeedbackConstants.LONG_PRESS, clearApi24.viewFeedbackConstant)
    }

    @Test
    fun evaluate_rateLimitsStepperRepeatsWithoutThrottlingCalculatorKeysOrButtons() {
        val throttledStep = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_ADD,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_020L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.NONE, throttledStep.mode)

        val allowedAtBoundary = HapticFeedbackPolicy.evaluate(
            action = HapticAction.STEP_ADD,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_000L + HapticFeedbackPolicy.MIN_REPEAT_INTERVAL_MS,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, allowedAtBoundary.mode)

        val rapidCalcDigit = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_KEY,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_005L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, rapidCalcDigit.mode)

        val rapidCalcSymbol = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_SYMBOL,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_005L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, rapidCalcSymbol.mode)

        val unthrottledConfirm = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            apiLevel = Build.VERSION_CODES.UPSIDE_DOWN_CAKE,
            nowElapsedMs = 1_005L,
            lastRepeatMs = 1_000L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, unthrottledConfirm.mode)
    }
}
