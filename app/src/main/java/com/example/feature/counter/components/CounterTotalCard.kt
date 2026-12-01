package com.example.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.GoogleSansFlexNumeric
import com.example.core.model.TillVarianceStatus
import com.example.core.ui.AutoSizeAmountText
import com.example.feature.counter.CashCounterUiState

/**
 * Sleek, High-Clarity Ergonomic Live Register Hero Banner:
 * - Maximizes vertical viewport space for banknotes while keeping the Grand Total,
 *   Pieces Counter, Amount in Words, and Till Target Reconciliation unmistakable at a glance.
 * - Zero truncation: auto-sizing tabular numerals scale seamlessly into crores.
 */
@Composable
fun CounterTotalCard(
    state: CashCounterUiState,
    isExpanded: Boolean,
    showTargetInput: Boolean,
    onToggleTargetInput: () -> Unit,
    onExpectedChange: (String) -> Unit,
    onClearExpected: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactTypingMode: Boolean = false,
    onExpectedFocusChanged: (Boolean) -> Unit = {},
    onDismissKeyboard: () -> Unit = {},
) {
    val palette = ExpressiveTheme.palette
    val glowColor = palette.heroGlow

    if (isCompactTypingMode) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("counter_compact_total_bar"),
            shape = ExpressiveTheme.shapes.large,
            color = palette.heroCardBg,
            shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level1,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    AutoSizeAmountText(
                        text = state.formattedGrandTotal,
                        color = palette.heroAmountColor,
                        maxFontSize = 22.sp,
                        minFontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        style = ExpressiveTheme.typography.numericHeadline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("counter_grand_total_text"),
                    )
                    val subtitleLine = when (state.varianceStatus) {
                        TillVarianceStatus.EXACT_MATCH -> "${state.formattedTotalPieces} pcs • Exact Match"
                        TillVarianceStatus.EXCESS -> "${state.formattedTotalPieces} pcs • Excess ${state.formattedVariance}"
                        TillVarianceStatus.SHORTAGE -> "${state.formattedTotalPieces} pcs • Shortage ${state.formattedVariance}"
                        TillVarianceStatus.NONE -> "${state.formattedTotalPieces} pcs • ${state.amountInWords}"
                    }
                    Text(
                        text = subtitleLine,
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroCardFg.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    onClick = onDismissKeyboard,
                    shape = ExpressiveTheme.shapes.full,
                    color = palette.heroBadgeBg,
                    contentColor = palette.heroBadgeFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("counter_hide_keyboard_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardHide,
                            contentDescription = "Hide keyboard",
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Done",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                        )
                    }
                }
            }
        }
        return
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveTheme.shapes.asymmetricHero,
        color = palette.heroCardBg,
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val center = Offset(size.width * 0.90f, size.height * 0.14f)
                    val radius = size.width * 0.65f
                    val brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    )
                    onDrawBehind {
                        drawCircle(brush = brush, radius = radius, center = center)
                    }
                }
                .padding(horizontal = 18.dp, vertical = if (isExpanded) 18.dp else 12.dp),
        ) {
            // Top bar: Compact LIVE REGISTER eyebrow + Interactive Target toggle pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "LIVE REGISTER",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = palette.heroCardFg.copy(alpha = 0.78f),
                )

                Surface(
                    onClick = onToggleTargetInput,
                    shape = ExpressiveTheme.shapes.full,
                    color = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeBg else palette.heroPillBg,
                    contentColor = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeFg else palette.heroPillFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .testTag("counter_reconcile_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (state.expectedAmount != null) {
                                "Target ${state.formattedExpectedAmount}"
                            } else {
                                "Expected Cash"
                            },
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Main Hero Row: Auto-Sizing Grand Total + Adaptive Pieces Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AutoSizeAmountText(
                    text = state.formattedGrandTotal,
                    color = palette.heroAmountColor,
                    maxFontSize = if (isExpanded) 42.sp else 34.sp,
                    minFontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    style = ExpressiveTheme.typography.numericHero,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("counter_grand_total_text"),
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.heroBadgeBg,
                    modifier = Modifier
                        .widthIn(min = 66.dp, max = 136.dp)
                        .testTag("counter_notes_badge"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AutoSizeAmountText(
                            text = state.formattedTotalPieces,
                            color = palette.heroBadgeFg,
                            maxFontSize = 17.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("counter_notes_count_text"),
                        )
                        Text(
                            text = "PCS",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            fontSize = 9.sp,
                            color = palette.heroBadgeFg.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = state.amountInWords,
                style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                ),
                color = palette.heroCardFg.copy(alpha = 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_amount_words"),
            )

            // Expandable Expected Cash Input + Live Variance Banner
            AnimatedVisibility(
                visible = showTargetInput,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = ExpressiveTheme.shapes.large,
                        color = palette.heroCardFg.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Expected ₹",
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = palette.heroCardFg.copy(alpha = 0.90f),
                            )
                            BasicTextField(
                                value = state.expectedAmountText,
                                onValueChange = onExpectedChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { onDismissKeyboard() },
                                ),
                                textStyle = TextStyle(
                                    fontFamily = GoogleSansFlexNumeric,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    fontFeatureSettings = "tnum",
                                    color = palette.heroAmountColor,
                                ),
                                cursorBrush = SolidColor(palette.heroAmountColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { onExpectedFocusChanged(it.isFocused) }
                                    .testTag("counter_expected_input"),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (state.expectedAmountText.isEmpty()) {
                                            Text(
                                                text = "Enter POS / target total",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.heroCardFg.copy(alpha = 0.58f),
                                            )
                                        }
                                        inner()
                                    }
                                },
                            )
                            if (state.expectedAmountText.isNotEmpty()) {
                                Surface(
                                    onClick = onClearExpected,
                                    shape = ExpressiveTheme.shapes.full,
                                    color = palette.heroCardFg.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("counter_expected_clear"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear expected target",
                                            tint = palette.heroAmountColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.varianceStatus != TillVarianceStatus.NONE) {
                        val (statusBg, statusFg, statusIcon, statusHeadline) = when (state.varianceStatus) {
                            TillVarianceStatus.EXACT_MATCH -> Quad(
                                palette.heroBadgeBg,
                                palette.heroBadgeFg,
                                Icons.Filled.CheckCircle,
                                "Exact Match — Till Balanced",
                            )
                            TillVarianceStatus.EXCESS -> Quad(
                                palette.creditContainer,
                                palette.onCreditContainer,
                                Icons.AutoMirrored.Filled.TrendingUp,
                                "Excess ${state.formattedVariance}",
                            )
                            TillVarianceStatus.SHORTAGE -> Quad(
                                palette.debitContainer,
                                palette.onDebitContainer,
                                Icons.AutoMirrored.Filled.TrendingDown,
                                "Shortage ${state.formattedVariance}",
                            )
                            TillVarianceStatus.NONE -> Quad(
                                palette.heroPillBg,
                                palette.heroPillFg,
                                Icons.Filled.Flag,
                                "",
                            )
                        }
                        Surface(
                            shape = ExpressiveTheme.shapes.medium,
                            color = statusBg,
                            contentColor = statusFg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {}
                                .testTag("counter_variance_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = statusIcon,
                                    contentDescription = state.varianceStatus.label,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = statusHeadline,
                                    style = ExpressiveTheme.typography.labelLargeEmphasized,
                                    maxLines = 2,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
