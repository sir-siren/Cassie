package com.cashcounter.ledger.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.LocalPowerSaveMode
import java.math.BigInteger
import kotlin.math.floor

/**
 * Smooth rolling odometer currency display paired with a subtle GPU-only spring scale micro-pulse.
 *
 * - Direction-aware: digits roll upward when [numericValue] increases and downward when it decreases.
 * - Right-anchored slot keys: inserting new leading digits (e.g. `₹500` -> `₹1,500`) keeps unchanged
 *   trailing digits steady while only the changed/new positions roll.
 * - Auto-sizing: uses [rememberTextMeasurer] to fit long amounts on a single line without ellipsis.
 * - Accessible & test-friendly: merges into a single semantic text node containing the full [text].
 */
@Composable
fun RollingAmountText(
    text: String,
    numericValue: BigInteger,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxFontSize: TextUnit = 36.sp,
    minFontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    style: TextStyle = ExpressiveTheme.typography.numericHero,
    enableScalePulse: Boolean = true,
) {
    // Track numeric roll direction without writing Compose state during composition.
    val directionTracker = remember { RollDirectionTracker(numericValue) }
    val comparison = numericValue.compareTo(directionTracker.lastValue)
    val rollDirection = if (comparison != 0) {
        if (comparison > 0) 1 else -1
    } else {
        directionTracker.direction
    }
    SideEffect {
        if (comparison != 0) {
            directionTracker.direction = rollDirection
            directionTracker.lastValue = numericValue
        }
    }

    val powerSaveMode = LocalPowerSaveMode.current
    val pulseEnabled = enableScalePulse && !powerSaveMode

    // Subtle GPU-only spring scale pulse on value updates (skipped on initial composition & Battery Saver).
    val scaleAnim = remember { Animatable(1f) }
    val pulseTracker = remember { PulseInitTracker() }
    LaunchedEffect(numericValue, pulseEnabled) {
        if (!pulseTracker.initialized) {
            pulseTracker.initialized = true
            return@LaunchedEffect
        }
        if (!pulseEnabled) return@LaunchedEffect
        val peak = if (rollDirection >= 0) 1.035f else 0.975f
        scaleAnim.snapTo(peak)
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.58f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val baseStyle = remember(style, color, fontWeight) {
        style.copy(
            fontFamily = GoogleSansFlexNumeric,
            color = color,
            fontWeight = fontWeight,
            fontFeatureSettings = "tnum",
        )
    }

    var availableWidthPx by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .onSizeChanged { newSize ->
                if (newSize.width > 0 && newSize.width != availableWidthPx) {
                    availableWidthPx = newSize.width
                }
            }
            .clearAndSetSemantics {
                this.text = AnnotatedString(text)
            }
            .graphicsLayer {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxWidthPx = availableWidthPx
        val fittedFontSize = remember(text, maxWidthPx, maxFontSize, minFontSize, baseStyle, density) {
            resolveFittingFontSize(
                text = text,
                maxWidthPx = maxWidthPx,
                maxFontSize = maxFontSize,
                minFontSize = minFontSize,
                baseStyle = baseStyle,
                textMeasurer = textMeasurer,
            )
        }
        val resolvedStyle = remember(baseStyle, fittedFontSize) {
            baseStyle.copy(fontSize = fittedFontSize)
        }

        // Split leading non-digit prefix (sign / currency symbol) from the formatted numeric body
        // so the prefix stays anchored while digits key from the right edge.
        val bodyStart = remember(text) {
            val idx = text.indexOfFirst { it.isDigit() }
            if (idx < 0) text.length else idx
        }
        val prefix = remember(text, bodyStart) { text.substring(0, bodyStart) }
        val numericBody = remember(text, bodyStart) { text.substring(bodyStart) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            if (prefix.isNotEmpty()) {
                AnimatedContent(
                    targetState = prefix,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                    },
                    label = "currency_prefix",
                ) { symbol ->
                    BasicText(
                        text = symbol,
                        style = resolvedStyle,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                }
            }

            val bodyLen = numericBody.length
            for (i in 0 until bodyLen) {
                val ch = numericBody[i]
                val rightAnchoredSlot = bodyLen - 1 - i
                key(rightAnchoredSlot) {
                    if (ch.isDigit()) {
                        OdometerDigitSlot(
                            char = ch,
                            direction = rollDirection,
                            style = resolvedStyle,
                        )
                    } else {
                        // Grouping commas stay crisp without needless vertical spin.
                        BasicText(
                            text = ch.toString(),
                            style = resolvedStyle,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OdometerDigitSlot(
    char: Char,
    direction: Int,
    style: TextStyle,
) {
    AnimatedContent(
        targetState = char,
        transitionSpec = {
            odometerTransform(direction = direction)
        },
        label = "odometer_digit",
    ) { targetChar ->
        Box(contentAlignment = Alignment.Center) {
            BasicText(
                text = targetChar.toString(),
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

private fun AnimatedContentTransitionScope<Char>.odometerTransform(direction: Int): ContentTransform {
    val slideSpec = spring<androidx.compose.ui.unit.IntOffset>(
        dampingRatio = 0.78f,
        stiffness = 520f,
    )
    val enter = slideInVertically(animationSpec = slideSpec) { fullHeight ->
        if (direction >= 0) fullHeight else -fullHeight
    } + fadeIn(animationSpec = tween(durationMillis = 120))
    val exit = slideOutVertically(animationSpec = slideSpec) { fullHeight ->
        if (direction >= 0) -fullHeight else fullHeight
    } + fadeOut(animationSpec = tween(durationMillis = 100))
    return (enter togetherWith exit).using(SizeTransform(clip = true))
}

private fun resolveFittingFontSize(
    text: String,
    maxWidthPx: Int,
    maxFontSize: TextUnit,
    minFontSize: TextUnit,
    baseStyle: TextStyle,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
): TextUnit {
    if (maxWidthPx <= 0 || text.isEmpty()) return maxFontSize
    val maxSp = floor(maxFontSize.value).toInt()
    val minSp = floor(minFontSize.value).toInt().coerceAtMost(maxSp)
    // Reserve a tiny horizontal buffer so tabular digit glyphs never clip on the right edge.
    val availableWidth = (maxWidthPx - 2).coerceAtLeast(1)

    // Fast path: check maxFontSize first (covers >95% of everyday cash totals in 1 measure).
    val maxMeasured = textMeasurer.measure(
        text = text,
        style = baseStyle.copy(fontSize = maxFontSize),
        maxLines = 1,
        softWrap = false,
    )
    if (maxMeasured.size.width <= availableWidth) {
        return maxFontSize
    }

    // Binary search between minSp and maxSp - 1 for O(log N) exact fit on large totals.
    var low = minSp
    var high = (maxSp - 1).coerceAtLeast(minSp)
    var best = minSp
    while (low <= high) {
        val mid = (low + high) ushr 1
        val measured = textMeasurer.measure(
            text = text,
            style = baseStyle.copy(fontSize = mid.sp),
            maxLines = 1,
            softWrap = false,
        )
        if (measured.size.width <= availableWidth) {
            best = mid
            low = mid + 1
        } else {
            high = mid - 1
        }
    }
    return best.sp
}

private class RollDirectionTracker(
    var lastValue: BigInteger,
    var direction: Int = 1,
)

private class PulseInitTracker(
    var initialized: Boolean = false,
)
