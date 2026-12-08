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
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.cashcounter.ledger.core.model.HapticIntensity
import kotlin.math.roundToInt

/**
 * Global toggle & intensity propagated from [com.cashcounter.ledger.core.model.UserSettings].
 */
val LocalHapticsEnabled = compositionLocalOf { true }
val LocalHapticIntensity = compositionLocalOf { HapticIntensity.MEDIUM }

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

enum class HapticHardwareTier(val label: String) {
    ENVELOPE_API36("Hardware Wave Envelope"),
    LRA_PRIMITIVES("LRA Hardware Primitives"),
    AMPLITUDE_WAVEFORM("Amplitude Waveform"),
    CALIBRATED_ERM("Calibrated Motor Pulse"),
    CLASSIC_LEGACY("Classic Motor + Touch"),
    NONE("No Motor Detected"),
}

@Immutable
data class HapticsDeviceStatus(
    val hasVibrator: Boolean,
    val tier: HapticHardwareTier,
    val hasAmplitudeControl: Boolean,
    val supportsPrimitives: Boolean,
    val supportsEnvelopes: Boolean,
    val systemTouchFeedbackEnabled: Boolean,
)

class HapticDecision(
    val mode: HapticDispatchMode,
    val timings: LongArray = EMPTY_LONGS,
    val amplitudes: IntArray = EMPTY_INTS,
    val fallbackTimings: LongArray = EMPTY_LONGS,
    val fallbackDurationMs: Long = 22L,
    val predefinedEffectId: Int = -1,
    val viewFeedbackConstant: Int = 0,
    val intensityScale: Float = HapticIntensity.MEDIUM.scale,
) {
    companion object {
        private val EMPTY_LONGS = longArrayOf()
        private val EMPTY_INTS = intArrayOf()
    }
}

/**
 * Pure Kotlin 4-tier hardware-native wave-haptic policy so waveform profiles, intensity scaling,
 * in-app toggle gating, and stepper repeat rate-limiting are 100% unit-testable without hardware.
 *
 * Uses Android's official foreground touch/hardware feedback vibration channels
 * ([VibrationAttributes.USAGE_TOUCH] on API 33+, [AudioAttributes.USAGE_ASSISTANCE_SONIFICATION]
 * on API 26–32) instead of USAGE_MEDIA, preventing OEM Android 13–18 silent muting.
 */
object HapticFeedbackPolicy {
    const val MIN_REPEAT_INTERVAL_MS = 38L

    // Calibrated wave-like tactile profiles: ERM-perceptible rise -> crest -> smooth taper
    private val WAVE_KEY_TIMINGS = longArrayOf(0L, 16L, 20L, 14L)
    private val WAVE_KEY_AMPS = intArrayOf(0, 125, 225, 105)
    private val WAVE_KEY_FALLBACK = longArrayOf(0L, 22L, 14L, 14L)

    private val WAVE_SYMBOL_TIMINGS = longArrayOf(0L, 18L, 22L, 16L)
    private val WAVE_SYMBOL_AMPS = intArrayOf(0, 145, 250, 120)
    private val WAVE_SYMBOL_FALLBACK = longArrayOf(0L, 26L, 16L, 16L)

    private val STEP_ADD_TIMINGS = longArrayOf(0L, 14L, 20L, 14L)
    private val STEP_ADD_AMPS = intArrayOf(0, 115, 230, 135)
    private val STEP_ADD_FALLBACK = longArrayOf(0L, 22L)

    private val STEP_SUB_TIMINGS = longArrayOf(0L, 16L, 16L, 12L)
    private val STEP_SUB_AMPS = intArrayOf(0, 195, 120, 75)
    private val STEP_SUB_FALLBACK = longArrayOf(0L, 18L)

    private val TICK_TIMINGS = longArrayOf(0L, 14L, 16L, 12L)
    private val TICK_AMPS = intArrayOf(0, 105, 195, 90)
    private val TICK_FALLBACK = longArrayOf(0L, 18L)

    private val CLICK_TIMINGS = longArrayOf(0L, 16L, 20L, 14L)
    private val CLICK_AMPS = intArrayOf(0, 130, 235, 110)
    private val CLICK_FALLBACK = longArrayOf(0L, 24L, 14L, 12L)

    private val CONFIRM_TIMINGS = longArrayOf(0L, 18L, 26L, 24L, 14L)
    private val CONFIRM_AMPS = intArrayOf(0, 165, 0, 255, 130)
    private val CONFIRM_FALLBACK = longArrayOf(0L, 24L, 28L, 30L)

    private val HEAVY_CLEAR_TIMINGS = longArrayOf(0L, 24L, 26L, 30L)
    private val HEAVY_CLEAR_AMPS = intArrayOf(0, 240, 0, 185)
    private val HEAVY_CLEAR_FALLBACK = longArrayOf(0L, 28L, 26L, 32L)

    fun selectHardwareTier(
        apiLevel: Int,
        hasVibrator: Boolean,
        hasAmplitudeControl: Boolean,
        supportsPrimitives: Boolean,
        supportsEnvelopes: Boolean,
    ): HapticHardwareTier = when {
        !hasVibrator -> HapticHardwareTier.NONE
        apiLevel >= 36 && supportsEnvelopes -> HapticHardwareTier.ENVELOPE_API36
        apiLevel >= Build.VERSION_CODES.R && supportsPrimitives -> HapticHardwareTier.LRA_PRIMITIVES
        apiLevel >= Build.VERSION_CODES.O && hasAmplitudeControl -> HapticHardwareTier.AMPLITUDE_WAVEFORM
        apiLevel >= Build.VERSION_CODES.O -> HapticHardwareTier.CALIBRATED_ERM
        else -> HapticHardwareTier.CLASSIC_LEGACY
    }

    private fun scaleAmplitudes(base: IntArray, scale: Float): IntArray {
        val clamped = scale.coerceIn(0.35f, 1.0f)
        return IntArray(base.size) { idx ->
            val raw = base[idx]
            if (raw <= 0) 0 else (raw * clamped).roundToInt().coerceIn(32, 255)
        }
    }

    private fun scaleDuration(baseMs: Long, scale: Float): Long {
        val factor = 0.72f + (0.38f * scale.coerceIn(0.35f, 1.0f))
        return (baseMs * factor).roundToInt().toLong().coerceAtLeast(14L)
    }

    // Constants CONFIRM/REJECT (API 30+) and EFFECT_* (API 29+) are explicitly guarded by apiLevel.
    @SuppressLint("InlinedApi")
    fun evaluate(
        action: HapticAction,
        inAppEnabled: Boolean,
        apiLevel: Int,
        nowElapsedMs: Long,
        lastRepeatMs: Long,
        intensity: HapticIntensity = HapticIntensity.MEDIUM,
    ): HapticDecision {
        if (!inAppEnabled) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        val isHoldRepeatable = action == HapticAction.STEP_ADD || action == HapticAction.STEP_SUBTRACT
        if (isHoldRepeatable && lastRepeatMs >= 0L && (nowElapsedMs - lastRepeatMs) in 0 until MIN_REPEAT_INTERVAL_MS) {
            return HapticDecision(HapticDispatchMode.NONE)
        }
        val scale = intensity.scale
        val predefinedTick = if (apiLevel >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_TICK else -1
        val predefinedClick = if (apiLevel >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_CLICK else -1
        val predefinedHeavy = if (apiLevel >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_HEAVY_CLICK else -1
        val predefinedDouble = if (apiLevel >= Build.VERSION_CODES.Q) VibrationEffect.EFFECT_DOUBLE_CLICK else -1

        return when (action) {
            HapticAction.WAVE_KEY -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = WAVE_KEY_TIMINGS,
                amplitudes = scaleAmplitudes(WAVE_KEY_AMPS, scale),
                fallbackTimings = WAVE_KEY_FALLBACK,
                fallbackDurationMs = scaleDuration(22L, scale),
                predefinedEffectId = predefinedClick,
                viewFeedbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
                intensityScale = scale,
            )
            HapticAction.WAVE_SYMBOL -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = WAVE_SYMBOL_TIMINGS,
                amplitudes = scaleAmplitudes(WAVE_SYMBOL_AMPS, scale),
                fallbackTimings = WAVE_SYMBOL_FALLBACK,
                fallbackDurationMs = scaleDuration(26L, scale),
                predefinedEffectId = predefinedHeavy,
                viewFeedbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
                intensityScale = scale,
            )
            HapticAction.STEP_ADD -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = STEP_ADD_TIMINGS,
                amplitudes = scaleAmplitudes(STEP_ADD_AMPS, scale),
                fallbackTimings = STEP_ADD_FALLBACK,
                fallbackDurationMs = scaleDuration(20L, scale),
                predefinedEffectId = predefinedClick,
                viewFeedbackConstant = HapticFeedbackConstants.KEYBOARD_TAP,
                intensityScale = scale,
            )
            HapticAction.STEP_SUBTRACT -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = STEP_SUB_TIMINGS,
                amplitudes = scaleAmplitudes(STEP_SUB_AMPS, scale),
                fallbackTimings = STEP_SUB_FALLBACK,
                fallbackDurationMs = scaleDuration(18L, scale),
                predefinedEffectId = predefinedTick,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
                intensityScale = scale,
            )
            HapticAction.TICK -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = TICK_TIMINGS,
                amplitudes = scaleAmplitudes(TICK_AMPS, scale),
                fallbackTimings = TICK_FALLBACK,
                fallbackDurationMs = scaleDuration(18L, scale),
                predefinedEffectId = predefinedTick,
                viewFeedbackConstant = HapticFeedbackConstants.CLOCK_TICK,
                intensityScale = scale,
            )
            HapticAction.CLICK -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = CLICK_TIMINGS,
                amplitudes = scaleAmplitudes(CLICK_AMPS, scale),
                fallbackTimings = CLICK_FALLBACK,
                fallbackDurationMs = scaleDuration(24L, scale),
                predefinedEffectId = predefinedClick,
                viewFeedbackConstant = HapticFeedbackConstants.VIRTUAL_KEY,
                intensityScale = scale,
            )
            HapticAction.CONFIRM -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = CONFIRM_TIMINGS,
                amplitudes = scaleAmplitudes(CONFIRM_AMPS, scale),
                fallbackTimings = CONFIRM_FALLBACK,
                fallbackDurationMs = scaleDuration(30L, scale),
                predefinedEffectId = predefinedDouble,
                viewFeedbackConstant = if (apiLevel >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.CONFIRM
                } else {
                    HapticFeedbackConstants.VIRTUAL_KEY
                },
                intensityScale = scale,
            )
            HapticAction.HEAVY_CLEAR -> HapticDecision(
                mode = HapticDispatchMode.WAVEFORM,
                timings = HEAVY_CLEAR_TIMINGS,
                amplitudes = scaleAmplitudes(HEAVY_CLEAR_AMPS, scale),
                fallbackTimings = HEAVY_CLEAR_FALLBACK,
                fallbackDurationMs = scaleDuration(34L, scale),
                predefinedEffectId = predefinedHeavy,
                viewFeedbackConstant = if (apiLevel >= Build.VERSION_CODES.R) {
                    HapticFeedbackConstants.REJECT
                } else {
                    HapticFeedbackConstants.LONG_PRESS
                },
                intensityScale = scale,
            )
        }
    }
}

/**
 * 4-tier hardware-native tactile wave-haptic dispatcher for Caisse (Android 7 → Android 17/18).
 * Emits zero vibration when the in-app Haptics toggle is OFF.
 */
object CaisseHaptics {

    @Volatile
    private var lastRepeatElapsedMs: Long = -1L

    @Volatile
    private var activeIntensity: HapticIntensity = HapticIntensity.MEDIUM

    fun setActiveIntensity(intensity: HapticIntensity) {
        activeIntensity = intensity
    }

    fun waveKey(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.WAVE_KEY, enabled, intensity)
    }

    fun waveSymbol(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.WAVE_SYMBOL, enabled, intensity)
    }

    fun stepAdd(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.STEP_ADD, enabled, intensity)
    }

    fun stepSubtract(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.STEP_SUBTRACT, enabled, intensity)
    }

    fun tick(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.TICK, enabled, intensity)
    }

    fun click(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.CLICK, enabled, intensity)
    }

    fun confirm(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.CONFIRM, enabled, intensity)
    }

    fun heavyClear(view: View, enabled: Boolean, intensity: HapticIntensity = activeIntensity) {
        dispatch(view, HapticAction.HEAVY_CLEAR, enabled, intensity)
    }

    /** Plays a live wave calibration pulse from Settings regardless of repeat throttling. */
    fun playTestWave(view: View, intensity: HapticIntensity = activeIntensity): Boolean {
        val decision = HapticFeedbackPolicy.evaluate(
            action = HapticAction.CONFIRM,
            inAppEnabled = true,
            apiLevel = Build.VERSION.SDK_INT,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            lastRepeatMs = -1L,
            intensity = intensity,
        )
        val vibrated = playNativeEffect(view.context, HapticAction.CONFIRM, decision)
        if (!vibrated) {
            return runCatching {
                view.performHapticFeedback(
                    decision.viewFeedbackConstant,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
                )
            }.getOrDefault(false)
        }
        return true
    }

    fun inspectDevice(context: Context): HapticsDeviceStatus {
        val vibrator = resolveVibrator(context)
        val hasMotor = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val hasAmplitude = if (hasMotor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)
        } else {
            false
        }
        val supportsPrimitives = if (hasMotor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                vibrator?.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_CLICK,
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                ) == true
            }.getOrDefault(false)
        } else {
            false
        }
        val supportsEnvelopes = if (hasMotor && Build.VERSION.SDK_INT >= 36) {
            runCatching { vibrator?.areEnvelopeEffectsSupported() == true }.getOrDefault(false)
        } else {
            false
        }
        val systemTouchOn = runCatching {
            @Suppress("DEPRECATION")
            Settings.System.getInt(
                context.contentResolver,
                Settings.System.HAPTIC_FEEDBACK_ENABLED,
                1,
            ) != 0
        }.getOrDefault(true)

        val tier = HapticFeedbackPolicy.selectHardwareTier(
            apiLevel = Build.VERSION.SDK_INT,
            hasVibrator = hasMotor,
            hasAmplitudeControl = hasAmplitude,
            supportsPrimitives = supportsPrimitives,
            supportsEnvelopes = supportsEnvelopes,
        )
        return HapticsDeviceStatus(
            hasVibrator = hasMotor,
            tier = tier,
            hasAmplitudeControl = hasAmplitude,
            supportsPrimitives = supportsPrimitives,
            supportsEnvelopes = supportsEnvelopes,
            systemTouchFeedbackEnabled = systemTouchOn,
        )
    }

    internal fun resetRateLimiterForTest() {
        lastRepeatElapsedMs = -1L
    }

    private fun dispatch(
        view: View,
        action: HapticAction,
        inAppEnabled: Boolean,
        intensity: HapticIntensity,
    ) {
        if (!inAppEnabled) return
        val now = SystemClock.elapsedRealtime()
        val decision = HapticFeedbackPolicy.evaluate(
            action = action,
            inAppEnabled = inAppEnabled,
            apiLevel = Build.VERSION.SDK_INT,
            nowElapsedMs = now,
            lastRepeatMs = lastRepeatElapsedMs,
            intensity = intensity,
        )
        if (decision.mode == HapticDispatchMode.NONE) return

        if (action == HapticAction.STEP_ADD || action == HapticAction.STEP_SUBTRACT) {
            lastRepeatElapsedMs = now
        }

        val vibrated = playNativeEffect(view.context, action, decision)
        if (!vibrated) {
            runCatching {
                view.performHapticFeedback(
                    decision.viewFeedbackConstant,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING,
                )
            }
        }
    }

    private fun playNativeEffect(
        context: Context,
        action: HapticAction,
        decision: HapticDecision,
    ): Boolean {
        val vibrator = resolveVibrator(context) ?: return false
        val hasMotor = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
        if (!hasMotor) return false

        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = buildBestVibrationEffect(vibrator, action, decision)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val usage = if (action == HapticAction.WAVE_KEY || action == HapticAction.WAVE_SYMBOL) {
                        VibrationAttributes.USAGE_HARDWARE_FEEDBACK
                    } else {
                        VibrationAttributes.USAGE_TOUCH
                    }
                    val attrs = VibrationAttributes.Builder()
                        .setUsage(usage)
                        .build()
                    vibrator.vibrate(effect, attrs)
                } else {
                    @Suppress("DEPRECATION")
                    val audioAttrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(effect, audioAttrs)
                }
            } else {
                @Suppress("DEPRECATION")
                if (decision.fallbackTimings.size > 2) {
                    vibrator.vibrate(decision.fallbackTimings, -1)
                } else {
                    vibrator.vibrate(decision.fallbackDurationMs)
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun buildBestVibrationEffect(
        vibrator: Vibrator,
        action: HapticAction,
        decision: HapticDecision,
    ): VibrationEffect {
        // Tier 1 (Android 16+ / API 36+): Hardware frequency + amplitude wave envelope
        if (Build.VERSION.SDK_INT >= 36 && runCatching { vibrator.areEnvelopeEffectsSupported() }.getOrDefault(false)) {
            buildApi36EnvelopeEffect(vibrator, action, decision.intensityScale)?.let { return it }
        }

        // Tier 2 (Android 11+ / API 30+): LRA hardware primitive wave composition
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            buildPrimitiveCompositionEffect(vibrator, action, decision.intensityScale)?.let { return it }
        }

        // Tier 3a (API 26+ with amplitude control): Smooth rising-crest-tapering amplitude waveform
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)
        ) {
            return VibrationEffect.createWaveform(decision.timings, decision.amplitudes, -1)
        }

        // Tier 3b (API 29+ without amplitude control): OEM-tuned predefined click/tick/heavy effect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val predefined = when (decision.predefinedEffectId) {
                VibrationEffect.EFFECT_TICK -> VibrationEffect.EFFECT_TICK
                VibrationEffect.EFFECT_CLICK -> VibrationEffect.EFFECT_CLICK
                VibrationEffect.EFFECT_HEAVY_CLICK -> VibrationEffect.EFFECT_HEAVY_CLICK
                VibrationEffect.EFFECT_DOUBLE_CLICK -> VibrationEffect.EFFECT_DOUBLE_CLICK
                else -> -1
            }
            if (predefined >= 0) {
                return VibrationEffect.createPredefined(predefined)
            }
        }

        // Tier 3c (API 26–28 ERM fallback): Calibrated duration guaranteed to spin up ERM motor
        return if (decision.fallbackTimings.size > 2) {
            VibrationEffect.createWaveform(decision.fallbackTimings, -1)
        } else {
            VibrationEffect.createOneShot(decision.fallbackDurationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        }
    }

    @SuppressLint("NewApi")
    private fun buildApi36EnvelopeEffect(
        vibrator: Vibrator,
        action: HapticAction,
        intensityScale: Float,
    ): VibrationEffect? = runCatching {
        val resonant = vibrator.resonantFrequency
        if (resonant.isNaN() || resonant <= 0f) return@runCatching null
        val range = vibrator.frequencyProfile?.getFrequencyRange(0.2f) ?: return@runCatching null
        val minStep = vibrator.envelopeEffectInfo.minControlPointDurationMillis.coerceAtLeast(10L)
        val lowFreq = range.lower.coerceAtMost(resonant)
        val highFreq = range.upper.coerceAtLeast(resonant)
        val peak = (0.85f * intensityScale).coerceIn(0.30f, 1.0f)
        val mid = (peak * 0.55f).coerceIn(0.18f, peak)

        val builder = VibrationEffect.WaveformEnvelopeBuilder()
        when (action) {
            HapticAction.CONFIRM -> {
                builder
                    .addControlPoint(mid, lowFreq, minStep)
                    .addControlPoint(peak, resonant, minStep + 8L)
                    .addControlPoint(0f, lowFreq, minStep)
                    .addControlPoint(peak, highFreq.coerceAtMost(resonant * 1.15f), minStep + 10L)
                    .addControlPoint(0f, lowFreq, minStep)
            }
            HapticAction.HEAVY_CLEAR -> {
                builder
                    .addControlPoint(peak, lowFreq, minStep + 10L)
                    .addControlPoint(mid, resonant, minStep + 8L)
                    .addControlPoint(0f, lowFreq, minStep)
            }
            else -> {
                builder
                    .addControlPoint(mid, lowFreq, minStep)
                    .addControlPoint(peak, resonant, minStep + 6L)
                    .addControlPoint(0f, lowFreq, minStep)
            }
        }
        builder.build()
    }.getOrNull()

    @SuppressLint("NewApi")
    private fun buildPrimitiveCompositionEffect(
        vibrator: Vibrator,
        action: HapticAction,
        intensityScale: Float,
    ): VibrationEffect? = runCatching {
        val scale = intensityScale.coerceIn(0.35f, 1.0f)
        val hasLowTick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        val hasQuickFall = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL)
        val hasThud = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
        val hasClickAndTick = vibrator.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_CLICK,
            VibrationEffect.Composition.PRIMITIVE_TICK,
        )
        if (!hasClickAndTick) return@runCatching null

        val comp = VibrationEffect.startComposition()
        when (action) {
            HapticAction.WAVE_KEY -> {
                if (hasLowTick) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (0.55f * scale).coerceIn(0.2f, 1f))
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.90f * scale).coerceIn(0.3f, 1f), 10)
                } else {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.65f * scale).coerceIn(0.25f, 1f))
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.90f * scale).coerceIn(0.3f, 1f), 10)
                }
            }
            HapticAction.WAVE_SYMBOL -> {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.95f * scale).coerceIn(0.35f, 1f))
                if (hasQuickFall) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, (0.75f * scale).coerceIn(0.25f, 1f), 12)
                } else {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.70f * scale).coerceIn(0.25f, 1f), 12)
                }
            }
            HapticAction.STEP_ADD -> {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.85f * scale).coerceIn(0.3f, 1f))
            }
            HapticAction.STEP_SUBTRACT -> {
                val prim = if (hasLowTick) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else VibrationEffect.Composition.PRIMITIVE_TICK
                comp.addPrimitive(prim, (0.80f * scale).coerceIn(0.3f, 1f))
            }
            HapticAction.TICK -> {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.75f * scale).coerceIn(0.25f, 1f))
            }
            HapticAction.CLICK -> {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.90f * scale).coerceIn(0.3f, 1f))
            }
            HapticAction.CONFIRM -> {
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, (0.80f * scale).coerceIn(0.3f, 1f))
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale, 36)
            }
            HapticAction.HEAVY_CLEAR -> {
                if (hasThud) {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, scale)
                } else {
                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, scale)
                }
                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, (0.75f * scale).coerceIn(0.25f, 1f), 28)
            }
        }
        comp.compose()
    }.getOrNull()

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
