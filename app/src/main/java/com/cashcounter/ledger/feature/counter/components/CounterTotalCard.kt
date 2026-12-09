package com.cashcounter.ledger.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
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
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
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
    val isLight = !palette.isDark
    val heroBorder = BorderStroke(if (isLight) 1.5.dp else 1.dp, if (isLight) palette.strongBorder else palette.border)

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
                    AutoSizeAmountText(
                        text = state.formattedGrandTotal,
                        color = palette.heroAmountColor,
                        maxFontSize = 20.sp,
                        minFontSize = 13.sp,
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
                    border = if (palette.isDark) BorderStroke(1.dp, palette.strongBorder) else null,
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
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = motion.defaultSpatialSpec()),
        shape = HeroCardShape,
        color = palette.heroCardBg,
        border = heroBorder,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (isExpanded) 12.dp else 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (state.drawerName.isNotBlank() && state.drawerName != "Main Till") {
                            state.drawerName.uppercase()
                        } else {
                            "LIVE REGISTER"
                        },
                        style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                            fontSize = if (isLight) 11.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isLight) palette.heroCardFg else palette.heroCardFg.copy(alpha = 0.84f),
                        maxLines = 1,
                    )
                    if (state.totalBankBundles.signum() > 0) {
                        Surface(
                            shape = if (isLight) PiecesBadgeShape else CompactChipShape,
                            color = palette.heroPillBg,
                            border = if (isLight) null else BorderStroke(1.dp, palette.border),
                            modifier = Modifier.testTag("counter_bundles_badge"),
                        ) {
                            Text(
                                text = "${state.totalBankBundles}B",
                                style = ExpressiveTheme.typography.numericLabel.copy(fontSize = 10.sp),
                                color = palette.heroPillFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Surface(
                        onClick = onToggleTargetInput,
                        shape = if (isLight) PiecesBadgeShape else CompactChipShape,
                        color = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeBg else palette.heroPillBg,
                        contentColor = if (showTargetInput || state.expectedAmount != null) palette.heroBadgeFg else palette.heroPillFg,
                        border = when {
                            isLight -> null
                            showTargetInput || state.expectedAmount != null -> BorderStroke(1.dp, palette.strongBorder)
                            else -> BorderStroke(1.dp, palette.border)
                        },
                        modifier = Modifier.testTag("counter_reconcile_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (isLight) 10.dp else 8.dp,
                                vertical = if (isLight) 5.dp else 4.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = CaisseIcons.Flag,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = styledNumericText(
                                    if (state.expectedAmount != null) {
                                        "Target ${state.formattedExpectedAmount}"
                                    } else {
                                        "Expected Cash"
                                    },
                                ),
                                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AutoSizeAmountText(
                    text = state.formattedGrandTotal,
                    color = palette.heroAmountColor,
                    maxFontSize = if (isExpanded) 34.sp else 25.sp,
                    minFontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    style = ExpressiveTheme.typography.numericHero,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("counter_grand_total_text"),
                )

                Surface(
                    shape = PiecesBadgeShape,
                    color = palette.heroBadgeBg,
                    border = if (palette.isDark) BorderStroke(1.dp, palette.strongBorder) else null,
                    modifier = Modifier
                        .widthIn(min = 58.dp, max = 132.dp)
                        .testTag("counter_notes_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        AutoSizeAmountText(
                            text = state.formattedTotalPieces,
                            color = palette.heroBadgeFg,
                            maxFontSize = 14.sp,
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

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = state.amountInWords,
                style = if (isLight) {
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    )
                } else {
                    ExpressiveTheme.typography.editorialSubtitleItalic.copy(
                        fontSize = 11.5.sp,
                        lineHeight = 14.5.sp,
                    )
                },
                color = palette.heroCardFg.copy(alpha = if (isLight) 0.85f else 0.90f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_amount_words"),
            )

            if (state.hasDigitalSettlement) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = if (isLight) PiecesBadgeShape else CompactChipShape,
                    color = palette.heroPillBg,
                    border = if (isLight) null else BorderStroke(1.dp, palette.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("counter_shift_grand_total_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = styledNumericText("+ Digital ${state.formattedDigitalTotal}"),
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = palette.heroPillFg.copy(alpha = 0.85f),
                        )
                        Text(
                            text = styledNumericText("Shift Total ${state.formattedShiftGrandTotal}"),
                            style = ExpressiveTheme.typography.labelMediumEmphasized.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isLight) palette.heroCardBg else palette.heroAmountColor,
                        )
                    }
                }
            }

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
                                text = "Expected ₹",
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
