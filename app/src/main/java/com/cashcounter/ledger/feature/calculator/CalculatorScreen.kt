package com.cashcounter.ledger.feature.calculator

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.designsystem.ExpressiveCalcKey
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.EmptyStateBox
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier

private val Radius8 = RoundedCornerShape(8.dp)

/**
 * Pure Ergonomic Pastel Calculator Screen:
 * - Clean header with dedicated 8dp Tape chip so the Display Deck stays spacious and uncluttered.
 * - Calm pastel readout card (8dp) with high-contrast tabular numbers, live evaluation preview,
 *   and a roomy 2-button action row (Set Target | Copy).
 * - Crisp 4-column 8dp quick business strip (Clear, Reset, +18% GST, Round ₹).
 * - Balanced 4×5 ergonomic 8dp keypad with distinct pastel tone zones for digits, utilities,
 *   operators, and primary equals.
 */
@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    windowTier: WindowSizeTier,
    showTapeSheet: Boolean,
    onOpenTape: () -> Unit,
    onDismissTape: () -> Unit,
    onCopyResult: () -> Unit,
    onApplyToTarget: () -> Unit,
    onResetCounts: () -> Unit,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    onQuickGst: () -> Unit,
    onQuickRound: () -> Unit,
    onSelectHistory: (CalculationRecord) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bottomClearance = LocalBottomBarClearance.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette

    Column(modifier = modifier.fillMaxSize()) {
        // Slim, balanced top bar: Title + 8dp Tape chip (compact layout)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 14.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Calculator",
                style = ExpressiveTheme.typography.editorialHeadline,
                color = cs.onBackground,
            )
            if (!windowTier.isDualPane) {
                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onOpenTape()
                    },
                    shape = Radius8,
                    color = if (state.history.isNotEmpty()) cs.secondaryContainer else cs.surfaceContainerLowest,
                    contentColor = if (state.history.isNotEmpty()) cs.onSecondaryContainer else cs.onSurfaceVariant,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (state.history.isNotEmpty()) {
                            cs.secondary.copy(alpha = 0.28f)
                        } else {
                            palette.border.copy(alpha = 0.7f)
                        },
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("calc_tape_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Open calculation tape",
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (state.history.isNotEmpty()) {
                                "Tape (${state.history.size})"
                            } else {
                                "Tape"
                            },
                            style = ExpressiveTheme.typography.labelMediumEmphasized,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (windowTier.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CalculatorReadoutDeck(
                        state = state,
                        onCopy = onCopyResult,
                        onApplyToTarget = onApplyToTarget,
                    )
                    CalculatorQuickActionsRow(
                        hasValue = state.numericValue != null && state.errorText == null,
                        onClearAll = onClearAll,
                        onResetCounts = onResetCounts,
                        onQuickGst = onQuickGst,
                        onQuickRound = onQuickRound,
                    )
                    CalculatorKeypad(
                        onDigit = onDigit,
                        onDecimal = onDecimal,
                        onOperator = onOperator,
                        onPercent = onPercent,
                        onBackspace = onBackspace,
                        onClearAll = onClearAll,
                        onEquals = onEquals,
                        modifier = Modifier.weight(1f),
                    )
                }
                LedgerCard(
                    modifier = Modifier
                        .weight(0.85f)
                        .fillMaxHeight(),
                    shape = Radius8,
                    contentPadding = 16.dp,
                ) {
                    CalculationTapeContent(
                        records = state.history,
                        onSelect = onSelectHistory,
                        onDelete = onDeleteHistory,
                        onClearAll = onClearHistory,
                        onExportPdf = onExportPdf,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = bottomClearance + 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CalculatorReadoutDeck(
                    state = state,
                    onCopy = onCopyResult,
                    onApplyToTarget = onApplyToTarget,
                )
                CalculatorQuickActionsRow(
                    hasValue = state.numericValue != null && state.errorText == null,
                    onClearAll = onClearAll,
                    onResetCounts = onResetCounts,
                    onQuickGst = onQuickGst,
                    onQuickRound = onQuickRound,
                )
                CalculatorKeypad(
                    onDigit = onDigit,
                    onDecimal = onDecimal,
                    onOperator = onOperator,
                    onPercent = onPercent,
                    onBackspace = onBackspace,
                    onClearAll = onClearAll,
                    onEquals = onEquals,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showTapeSheet && !windowTier.isDualPane) {
        CalculationTapeSheet(
            records = state.history,
            onDismiss = onDismissTape,
            onSelect = onSelectHistory,
            onDelete = onDeleteHistory,
            onClearAll = onClearHistory,
            onExportPdf = onExportPdf,
        )
    }
}

@Composable
private fun CalculatorReadoutDeck(
    state: CalculatorUiState,
    onCopy: () -> Unit,
    onApplyToTarget: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scrollState = rememberScrollState()
    LaunchedEffect(state.displayResult) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val dynamicFontSize = when {
        state.displayResult.length > 18 -> 26.sp
        state.displayResult.length > 12 -> 34.sp
        else -> 44.sp
    }
    val hasValue = state.numericValue != null && state.errorText == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = Radius8,
        color = palette.heroCardBg,
        border = BorderStroke(1.dp, cs.primary.copy(alpha = if (palette.isDark) 0.28f else 0.20f)),
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            // Top expression breadcrumb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (state.lastEvaluatedExpression.isNotEmpty()) {
                    Text(
                        text = state.lastEvaluatedExpression,
                        style = ExpressiveTheme.typography.numericBody,
                        color = palette.heroCardFg.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // High-contrast tabular display readout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.End,
            ) {
                Text(
                    text = state.displayResult,
                    style = ExpressiveTheme.typography.numericDisplay.copy(
                        fontSize = dynamicFontSize,
                        lineHeight = (dynamicFontSize.value + 6f).sp,
                    ),
                    color = if (state.errorText != null) {
                        palette.debit
                    } else {
                        palette.heroAmountColor
                    },
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.testTag("calc_display_text"),
                )
            }

            // Instant live evaluation preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.livePreview.isNotEmpty(),
                    enter = fadeIn(ExpressiveTheme.motion.fastEffectsSpec()),
                    exit = fadeOut(ExpressiveTheme.motion.fastEffectsSpec()),
                ) {
                    Text(
                        text = state.livePreview,
                        style = ExpressiveTheme.typography.numericHeadline.copy(fontSize = 18.sp),
                        color = palette.heroCardFg.copy(alpha = 0.84f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_live_preview"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.heroCardFg.copy(alpha = if (palette.isDark) 0.12f else 0.10f),
            )
            Spacer(modifier = Modifier.height(8.dp))

            // Clean, roomy 2-button action row: Set Target | Copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReadoutActionButton(
                    icon = Icons.Filled.Flag,
                    label = "Set Target",
                    enabled = hasValue,
                    containerColor = palette.heroBadgeBg,
                    contentColor = palette.heroBadgeFg,
                    border = null,
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onApplyToTarget()
                    },
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("calc_send_to_counter_button"),
                )
                ReadoutActionButton(
                    icon = Icons.Filled.ContentCopy,
                    label = "Copy",
                    enabled = hasValue,
                    containerColor = palette.heroPillBg,
                    contentColor = palette.heroPillFg,
                    border = BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.16f)),
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onCopy()
                    },
                    modifier = Modifier
                        .weight(0.8f)
                        .testTag("calc_copy_button"),
                )
            }
        }
    }
}

@Composable
private fun ReadoutActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    border: BorderStroke?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = Radius8,
        color = if (enabled) containerColor else palette.heroCardFg.copy(alpha = 0.08f),
        contentColor = if (enabled) contentColor else palette.heroCardFg.copy(alpha = 0.40f),
        border = if (enabled) border else null,
        modifier = modifier.height(40.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = ExpressiveTheme.typography.labelMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Ergonomic 4-Column Quick Business Tools Strip (8dp) positioned right above the keypad.
 */
@Composable
private fun CalculatorQuickActionsRow(
    hasValue: Boolean,
    onClearAll: () -> Unit,
    onResetCounts: () -> Unit,
    onQuickGst: () -> Unit,
    onQuickRound: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calc_quick_actions_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickActionTile(
            icon = Icons.Filled.ClearAll,
            label = "Clear",
            containerColor = palette.debitContainer,
            contentColor = palette.onDebitContainer,
            border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.25f)),
            hapticStyle = HapticStyle.HEAVY_CLEAR,
            onClick = onClearAll,
            modifier = Modifier
                .weight(0.9f)
                .testTag("calc_quick_clear_all"),
        )
        QuickActionTile(
            icon = Icons.Filled.RestartAlt,
            label = "Reset",
            containerColor = cs.secondaryContainer,
            contentColor = cs.onSecondaryContainer,
            border = BorderStroke(1.dp, cs.secondary.copy(alpha = 0.22f)),
            hapticStyle = HapticStyle.HEAVY_CLEAR,
            onClick = onResetCounts,
            modifier = Modifier
                .weight(0.95f)
                .testTag("calc_quick_reset_counts"),
        )
        QuickActionTile(
            icon = Icons.Filled.Percent,
            label = "+18% GST",
            enabled = hasValue,
            containerColor = cs.primaryContainer,
            contentColor = cs.onPrimaryContainer,
            border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.24f)),
            hapticStyle = HapticStyle.CONFIRM,
            onClick = onQuickGst,
            modifier = Modifier
                .weight(1.18f)
                .testTag("calc_quick_gst"),
        )
        QuickActionTile(
            icon = Icons.Filled.AutoFixHigh,
            label = "Round ₹",
            enabled = hasValue,
            containerColor = cs.tertiaryContainer,
            contentColor = cs.onTertiaryContainer,
            border = BorderStroke(1.dp, cs.tertiary.copy(alpha = 0.24f)),
            hapticStyle = HapticStyle.CLICK,
            onClick = onQuickRound,
            modifier = Modifier
                .weight(1.05f)
                .testTag("calc_quick_round"),
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    hapticStyle: HapticStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    border: BorderStroke? = null,
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = {
            when (hapticStyle) {
                HapticStyle.TICK -> CaisseHaptics.tick(view, hapticsEnabled)
                HapticStyle.CLICK -> CaisseHaptics.click(view, hapticsEnabled)
                HapticStyle.CONFIRM -> CaisseHaptics.confirm(view, hapticsEnabled)
                HapticStyle.HEAVY_CLEAR -> CaisseHaptics.heavyClear(view, hapticsEnabled)
                HapticStyle.NONE -> Unit
            }
            onClick()
        },
        enabled = enabled,
        shape = Radius8,
        color = if (enabled) containerColor else cs.surfaceContainerHigh,
        contentColor = if (enabled) contentColor else cs.onSurfaceVariant.copy(alpha = 0.45f),
        border = if (enabled) border else BorderStroke(1.dp, ExpressiveTheme.palette.border.copy(alpha = 0.4f)),
        modifier = modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 11.sp),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CalculatorKeypad(
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val digitBg = if (palette.isDark) cs.surfaceContainerHigh else cs.surfaceContainerLowest
    val digitBorder = BorderStroke(1.dp, palette.border.copy(alpha = if (palette.isDark) 0.55f else 0.78f))
    val digitFg = cs.onSurface

    val fnBg = cs.secondaryContainer
    val fnFg = cs.onSecondaryContainer
    val fnBorder = BorderStroke(1.dp, cs.secondary.copy(alpha = if (palette.isDark) 0.25f else 0.18f))

    val opBg = cs.tertiaryContainer
    val opFg = cs.onTertiaryContainer
    val opBorder = BorderStroke(1.dp, cs.tertiary.copy(alpha = if (palette.isDark) 0.26f else 0.20f))

    val eqBg = cs.primary
    val eqFg = cs.onPrimary

    val clearBg = palette.debitContainer
    val clearFg = palette.onDebitContainer
    val clearBorder = BorderStroke(1.dp, palette.debit.copy(alpha = 0.26f))

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Row 1: AC  ⌫  %  ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalcTextKey(
                label = "AC",
                containerColor = clearBg,
                contentColor = clearFg,
                onClick = onClearAll,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_ac"),
                hapticStyle = HapticStyle.HEAVY_CLEAR,
                border = clearBorder,
            )
            ExpressiveCalcKey(
                onClick = onBackspace,
                containerColor = fnBg,
                contentColor = fnFg,
                restingRadius = 8.dp,
                pressedRadius = 5.dp,
                border = fnBorder,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("calc_key_backspace"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    modifier = Modifier.size(22.dp),
                )
            }
            CalcTextKey(
                label = "%",
                containerColor = fnBg,
                contentColor = fnFg,
                onClick = onPercent,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_percent"),
                border = fnBorder,
            )
            CalcTextKey(
                label = "÷",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator('÷') },
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_div"),
                isOperator = true,
                border = opBorder,
            )
        }

        // Row 2: 7  8  9  ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalcTextKey("7", digitBg, digitFg, { onDigit("7") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_7"), border = digitBorder)
            CalcTextKey("8", digitBg, digitFg, { onDigit("8") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_8"), border = digitBorder)
            CalcTextKey("9", digitBg, digitFg, { onDigit("9") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_9"), border = digitBorder)
            CalcTextKey("×", opBg, opFg, { onOperator('×') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_mul"), isOperator = true, border = opBorder)
        }

        // Row 3: 4  5  6  −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalcTextKey("4", digitBg, digitFg, { onDigit("4") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_4"), border = digitBorder)
            CalcTextKey("5", digitBg, digitFg, { onDigit("5") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_5"), border = digitBorder)
            CalcTextKey("6", digitBg, digitFg, { onDigit("6") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_6"), border = digitBorder)
            CalcTextKey("−", opBg, opFg, { onOperator('−') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_sub"), isOperator = true, border = opBorder)
        }

        // Row 4: 1  2  3  +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalcTextKey("1", digitBg, digitFg, { onDigit("1") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_1"), border = digitBorder)
            CalcTextKey("2", digitBg, digitFg, { onDigit("2") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_2"), border = digitBorder)
            CalcTextKey("3", digitBg, digitFg, { onDigit("3") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_3"), border = digitBorder)
            CalcTextKey("+", opBg, opFg, { onOperator('+') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_add"), isOperator = true, border = opBorder)
        }

        // Row 5: 00  0  .  =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalcTextKey("00", digitBg, digitFg, { onDigit("00") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_00"), border = digitBorder)
            CalcTextKey("0", digitBg, digitFg, { onDigit("0") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_0"), border = digitBorder)
            CalcTextKey(".", digitBg, digitFg, onDecimal, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_dot"), border = digitBorder)
            CalcTextKey("=", eqBg, eqFg, onEquals, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_equals"), isOperator = true, hapticStyle = HapticStyle.CONFIRM)
        }
    }
}

@Composable
private fun CalcTextKey(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOperator: Boolean = false,
    hapticStyle: HapticStyle = HapticStyle.TICK,
    border: BorderStroke? = null,
) {
    ExpressiveCalcKey(
        onClick = onClick,
        containerColor = containerColor,
        contentColor = contentColor,
        restingRadius = 8.dp,
        pressedRadius = 5.dp,
        hapticStyle = hapticStyle,
        border = border,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = ExpressiveTheme.typography.numericHeadline.copy(
                fontSize = if (isOperator) 27.sp else if (label.length > 1) 19.sp else 25.sp,
                fontWeight = FontWeight.ExtraBold,
            ),
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalculationTapeSheet(
    records: List<CalculationRecord>,
    onDismiss: () -> Unit,
    onSelect: (CalculationRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onExportPdf: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
    ) {
        CalculationTapeContent(
            records = records,
            onSelect = onSelect,
            onDelete = onDelete,
            onClearAll = onClearAll,
            onExportPdf = onExportPdf,
            modifier = Modifier
                .fillMaxWidth()
                .height(440.dp)
                .padding(horizontal = 18.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun CalculationTapeContent(
    records: List<CalculationRecord>,
    onSelect: (CalculationRecord) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Calculation Tape",
                    style = ExpressiveTheme.typography.editorialHeadlineItalic,
                    color = cs.onSurface,
                )
                Text(
                    text = "Tap any entry to load back into display",
                    style = ExpressiveTheme.typography.editorialSubtitleItalic,
                    color = cs.onSurfaceVariant,
                )
            }
            if (records.isNotEmpty()) {
                Surface(
                    shape = Radius8,
                    color = cs.secondaryContainer,
                ) {
                    Text(
                        text = "${records.size} SAVED",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = cs.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (records.isEmpty()) {
            EmptyStateBox(
                icon = Icons.Filled.Calculate,
                title = "Tape is Empty",
                subtitle = "Press = on any calculation to save it to your calculation tape.",
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
            ) {
                itemsIndexed(
                    items = records,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "calc_tape_row" },
                ) { idx, item ->
                    ExpressiveSegmentedListSurface(
                        index = idx,
                        count = records.size,
                        isEmphasized = idx == 0,
                        emphasizedColor = cs.surfaceContainerLowest,
                        defaultColor = cs.surfaceContainerLowest,
                        onClick = { onSelect(item) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_tape_item_${item.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.expression,
                                    style = ExpressiveTheme.typography.numericBody,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "= ${item.result}",
                                    style = ExpressiveTheme.typography.numericTitle,
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateFormatter.formatDateTime(item.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.8f),
                                )
                            }
                            IconButton(
                                onClick = {
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    onDelete(item.id)
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Delete calculation",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Ergonomic bottom thumb dock for Tape actions (8dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphButton(
                    onClick = onExportPdf,
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_export_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Export calculation history to PDF",
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Export PDF",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
                ExpressiveMorphButton(
                    onClick = onClearAll,
                    containerColor = palette.debitContainer,
                    contentColor = palette.onDebitContainer,
                    border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.25f)),
                    hapticStyle = HapticStyle.HEAVY_CLEAR,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("calc_clear_tape_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteSweep,
                        contentDescription = "Clear calculation tape",
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Clear Tape",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                    )
                }
            }
        }
    }
}
