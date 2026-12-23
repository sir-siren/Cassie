package com.cashcounter.ledger.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.RollingAmountText
import com.cashcounter.ledger.core.ui.filterAsciiDigits
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState
import com.cashcounter.ledger.feature.counter.CashCounterUiState

private val HeroCardShape = RoundedCornerShape(16.dp)
private val CompactBarShape = RoundedCornerShape(8.dp)
private val PiecesBadgeShape = RoundedCornerShape(8.dp)
private val InputBoxShape = RoundedCornerShape(8.dp)
private val CompactChipShape = RoundedCornerShape(4.dp)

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
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val heroBorder = BorderStroke(1.5.dp, if (palette.isDark) palette.calc.limeBorder else palette.strongBorder)

    if (isCompactTypingMode) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("counter_compact_total_bar"),
            shape = CompactBarShape,
            color = palette.heroCardBg,
            border = heroBorder,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    RollingAmountText(
                        text = state.formattedGrandTotal,
                        numericValue = state.grandTotalMinor,
                        color = palette.heroAmountColor,
                        maxFontSize = 20.sp,
                        minFontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = ExpressiveTheme.typography.numericHeadline,
                        enableScalePulse = false,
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
                        text = styledNumericText(subtitleLine),
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = palette.heroCardFg.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onDismissKeyboard()
                    },
                    shape = CompactChipShape,
                    color = palette.heroBadgeBg,
                    contentColor = palette.heroBadgeFg,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 34.dp)
                        .testTag("counter_hide_keyboard_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = CaisseIcons.KeyboardHide,
                            contentDescription = "Hide keyboard",
                            modifier = Modifier.size(14.dp),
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

    val motion = ExpressiveTheme.motion
    val compact = ExpressiveTheme.compactDensity
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("counter_total_card"),
        shape = HeroCardShape,
        color = palette.heroCardBg,
        border = heroBorder,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 15.dp,
                    vertical = when {
                        compact -> 11.dp
                        isExpanded -> 20.dp
                        else -> 16.dp
                    },
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
            ) {
                Text(
                    text = "LIVE REGISTER",
                    style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.heroCardFg,
                    maxLines = 1,
                )

                Spacer(modifier = Modifier.weight(1f))

                val hasTarget = state.expectedAmount != null
                val isMinimizedTarget = hasTarget && !showTargetInput
                val pillColors = when {
                    isMinimizedTarget && state.varianceStatus == TillVarianceStatus.EXCESS ->
                        palette.creditContainer to palette.onCreditContainer
                    isMinimizedTarget && state.varianceStatus == TillVarianceStatus.SHORTAGE ->
                        palette.debitContainer to palette.onDebitContainer
                    showTargetInput || hasTarget ->
                        palette.heroBadgeBg to palette.heroBadgeFg
                    else ->
                        palette.heroPillBg to palette.heroPillFg
                }
                val pillLeadingIcon = when {
                    isMinimizedTarget && state.varianceStatus == TillVarianceStatus.EXACT_MATCH -> CaisseIcons.CheckCircle
                    isMinimizedTarget && state.varianceStatus == TillVarianceStatus.EXCESS -> CaisseIcons.TrendingUp
                    isMinimizedTarget && state.varianceStatus == TillVarianceStatus.SHORTAGE -> CaisseIcons.TrendingDown
                    else -> CaisseIcons.Flag
                }
                val chevronRotation by animateFloatAsState(
                    targetValue = if (showTargetInput) 180f else 0f,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "expected_toggle_chevron",
                )
                val pillText = when {
                    isMinimizedTarget && state.formattedPillVariance.isNotEmpty() ->
                        "Target ${state.formattedExpectedAmount} · ${state.formattedPillVariance}"
                    hasTarget -> "Target ${state.formattedExpectedAmount}"
                    else -> "Expected Cash"
                }

                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Surface(
                        onClick = onToggleTargetInput,
                        shape = PiecesBadgeShape,
                        color = pillColors.first,
                        contentColor = pillColors.second,
                        modifier = Modifier.testTag("counter_reconcile_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (compact) 4.5.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = pillLeadingIcon,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = styledNumericText(pillText),
                                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (showTargetInput || hasTarget) {
                                Icon(
                                    imageVector = CaisseIcons.ExpandMore,
                                    contentDescription = stringResource(
                                        if (showTargetInput) R.string.minimize_expected_cash else R.string.expand_expected_cash,
                                    ),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .graphicsLayer { rotationZ = chevronRotation },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 6.dp else 10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        when {
                            compact -> 38.dp
                            isExpanded -> 48.dp
                            else -> 44.dp
                        },
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RollingAmountText(
                    text = state.formattedGrandTotal,
                    numericValue = state.grandTotalMinor,
                    color = palette.heroAmountColor,
                    maxFontSize = when {
                        compact -> 31.sp
                        isExpanded -> 40.sp
                        else -> 36.sp
                    },
                    minFontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = ExpressiveTheme.typography.numericHero,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("counter_grand_total_text"),
                )

                Surface(
                    shape = PiecesBadgeShape,
                    color = palette.heroBadgeBg,
                    modifier = Modifier
                        .widthIn(min = 62.dp, max = 138.dp)
                        .testTag("counter_notes_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = if (compact) 4.5.dp else 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    ) {
                        AutoSizeAmountText(
                            text = state.formattedTotalPieces,
                            color = palette.heroBadgeFg,
                            maxFontSize = if (compact) 14.sp else 15.sp,
                            minFontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("counter_notes_count_text"),
                        )
                        Text(
                            text = "PCS",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            fontSize = 9.5.sp,
                            color = palette.heroBadgeFg.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (compact) 5.dp else 8.dp))

            Text(
                text = state.amountInWords,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                ),
                color = palette.heroCardFg.copy(alpha = 0.85f),
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_amount_words"),
            )

            AnimatedVisibility(
                visible = showTargetInput,
                enter = expandVertically(animationSpec = motion.defaultSpatialSpec()) + fadeIn(animationSpec = motion.fastEffectsSpec()),
                exit = shrinkVertically(animationSpec = motion.fastSpatialSpec()) + fadeOut(animationSpec = motion.fastEffectsSpec()),
            ) {
                val expectedField = rememberCursorSafeTextFieldState(
                    externalValue = state.expectedAmountText,
                    key = "expected_cash_input",
                    sanitize = ::filterAsciiDigits,
                    onValueChange = onExpectedChange,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = InputBoxShape,
                        color = palette.heroCardFg.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Expected ${state.currency.symbol}",
                                style = ExpressiveTheme.typography.labelMediumEmphasized,
                                color = palette.heroCardFg.copy(alpha = 0.90f),
                            )
                            BasicTextField(
                                value = expectedField.value,
                                onValueChange = expectedField.onValueChange,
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
                                    .onFocusChanged { focusState ->
                                        onExpectedFocusChanged(focusState.isFocused)
                                        if (focusState.isFocused) expectedField.moveCursorToEnd()
                                    }
                                    .testTag("counter_expected_input"),
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (expectedField.value.text.isEmpty()) {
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
                            if (expectedField.value.text.isNotEmpty()) {
                                Surface(
                                    onClick = {
                                        expectedField.clear()
                                        onClearExpected()
                                    },
                                    shape = CompactChipShape,
                                    color = palette.heroCardFg.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("counter_expected_clear"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = CaisseIcons.Close,
                                            contentDescription = stringResource(R.string.clear_expected_cash),
                                            tint = palette.heroAmountColor,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = onToggleTargetInput,
                                shape = CompactChipShape,
                                color = palette.heroCardFg.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("counter_expected_minimize"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = CaisseIcons.ExpandMore,
                                        contentDescription = stringResource(R.string.minimize_expected_cash),
                                        tint = palette.heroAmountColor,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .graphicsLayer { rotationZ = 180f },
                                    )
                                }
                            }
                        }
                    }

                    if (state.varianceStatus != TillVarianceStatus.NONE) {
                        val (statusBg, statusFg, statusIcon, statusHeadline) = when (state.varianceStatus) {
                            TillVarianceStatus.EXACT_MATCH -> Quad(
                                palette.heroBadgeBg,
                                palette.heroBadgeFg,
                                CaisseIcons.CheckCircle,
                                "Exact Match: Till Balanced",
                            )
                            TillVarianceStatus.EXCESS -> Quad(
                                palette.creditContainer,
                                palette.onCreditContainer,
                                CaisseIcons.TrendingUp,
                                "Excess ${state.formattedVariance}",
                            )
                            TillVarianceStatus.SHORTAGE -> Quad(
                                palette.debitContainer,
                                palette.onDebitContainer,
                                CaisseIcons.TrendingDown,
                                "Shortage ${state.formattedVariance}",
                            )
                            TillVarianceStatus.NONE -> Quad(
                                palette.heroPillBg,
                                palette.heroPillFg,
                                CaisseIcons.Flag,
                                "",
                            )
                        }
                        Surface(
                            shape = InputBoxShape,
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
                                    text = styledNumericText(statusHeadline),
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
