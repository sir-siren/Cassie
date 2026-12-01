package com.example.feature.calculator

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
import com.example.core.common.DateFormatter
import com.example.core.designsystem.ExpressiveCalcKey
import com.example.core.designsystem.ExpressiveMorphButton
import com.example.core.designsystem.ExpressiveSegmentedListSurface
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.HapticStyle
import com.example.core.model.CalculationRecord
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.EmptyStateBox
import com.example.core.ui.LedgerCard
import com.example.core.ui.LocalBottomBarClearance
import com.example.core.ui.LocalHapticsEnabled
import com.example.core.ui.WindowSizeTier

/**
 * Ergonomic One-Handed Calculator Screen:
 * - Zero top-corner reaching: Tape, Set Target, and Copy sit together along the lower edge
 *   of the emerald readout card right above the quick business tools and sculpted keypad.
 * - Clean single-row quick business pills (Clear, Reset, +18% GST, Round ₹) with crisp legibility.
 * - Spacious 10dp keypad gutters and tactile spring-morphing squircle keys weighted toward the thumb zone.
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

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Calculator",
            style = ExpressiveTheme.typography.editorialHeadline,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        )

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
                        showTapePill = false,
                        historyCount = state.history.size,
                        onOpenTape = onOpenTape,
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
                    shape = ExpressiveTheme.shapes.extraLarge,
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
                    .padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = bottomClearance + 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CalculatorReadoutDeck(
                    state = state,
                    showTapePill = true,
                    historyCount = state.history.size,
                    onOpenTape = onOpenTape,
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
    showTapePill: Boolean,
    historyCount: Int,
    onOpenTape: () -> Unit,
    onCopy: () -> Unit,
    onApplyToTarget: () -> Unit,
) {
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
        else -> 46.sp
    }
    val hasValue = state.numericValue != null && state.errorText == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveTheme.shapes.asymmetricHero,
        color = palette.heroCardBg,
        shadowElevation = if (palette.isDark) 0.dp else ExpressiveTheme.elevation.level2,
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
                        color = palette.heroCardFg.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Massive high-contrast Google Sans Flex readout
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
                        palette.debitContainer
                    } else {
                        palette.heroAmountColor
                    },
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.testTag("calc_display_text"),
                )
            }

            // Live instant evaluation preview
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
                        style = ExpressiveTheme.typography.numericHeadline.copy(fontSize = 19.sp),
                        color = palette.heroCardFg.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_live_preview"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Thumb-closer bottom readout utility dock: Tape | Set Target | Copy
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showTapePill) {
                    ReadoutActionPill(
                        icon = Icons.Filled.History,
                        label = if (historyCount > 0) "Tape ($historyCount)" else "Tape",
                        enabled = true,
                        containerColor = palette.heroCardFg.copy(alpha = 0.16f),
                        contentColor = palette.heroCardFg,
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            onOpenTape()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("calc_tape_button"),
                    )
                }
                ReadoutActionPill(
                    icon = Icons.Filled.Flag,
                    label = "Set Target",
                    enabled = hasValue,
                    containerColor = palette.heroPillBg,
                    contentColor = palette.heroPillFg,
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onApplyToTarget()
                    },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("calc_send_to_counter_button"),
                )
                ReadoutActionPill(
                    icon = Icons.Filled.ContentCopy,
                    label = "Copy",
                    enabled = hasValue,
                    containerColor = palette.heroBadgeBg,
                    contentColor = palette.heroBadgeFg,
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onCopy()
                    },
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("calc_copy_button"),
                )
            }
        }
    }
}

@Composable
private fun ReadoutActionPill(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ExpressiveTheme.shapes.full,
        color = if (enabled) containerColor else palette.heroCardFg.copy(alpha = 0.09f),
        contentColor = if (enabled) contentColor else palette.heroCardFg.copy(alpha = 0.42f),
        modifier = modifier.height(38.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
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
 * Clean Single-Line Ergonomic Quick Business Actions Strip positioned directly above the keypad.
 */
@Composable
private fun CalculatorQuickActionsRow(
    hasValue: Boolean,
    onClearAll: () -> Unit,
    onResetCounts: () -> Unit,
    onQuickGst: () -> Unit,
    onQuickRound: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calc_quick_actions_row"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickActionPill(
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
        QuickActionPill(
            icon = Icons.Filled.RestartAlt,
            label = "Reset",
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            border = BorderStroke(1.dp, palette.border.copy(alpha = 0.55f)),
            hapticStyle = HapticStyle.HEAVY_CLEAR,
            onClick = onResetCounts,
            modifier = Modifier
                .weight(0.95f)
                .testTag("calc_quick_reset_counts"),
        )
        QuickActionPill(
            icon = Icons.Filled.Percent,
            label = "+18% GST",
            enabled = hasValue,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            hapticStyle = HapticStyle.CONFIRM,
            onClick = onQuickGst,
            modifier = Modifier
                .weight(1.2f)
                .testTag("calc_quick_gst"),
        )
        QuickActionPill(
            icon = Icons.Filled.AutoFixHigh,
            label = "Round ₹",
            enabled = hasValue,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            hapticStyle = HapticStyle.CLICK,
            onClick = onQuickRound,
            modifier = Modifier
                .weight(1.05f)
                .testTag("calc_quick_round"),
        )
    }
}

@Composable
private fun QuickActionPill(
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
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
        border = if (enabled) border else null,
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
    val palette = ExpressiveTheme.palette
    val digitBg = if (palette.isDark) {
        MaterialTheme.colorScheme.surfaceContainerHigh
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }
    val digitBorder = if (palette.isDark) null else BorderStroke(1.dp, palette.border.copy(alpha = 0.7f))
    val digitFg = MaterialTheme.colorScheme.onSurface
    val fnBg = MaterialTheme.colorScheme.secondaryContainer
    val fnFg = MaterialTheme.colorScheme.onSecondaryContainer
    val opBg = MaterialTheme.colorScheme.tertiaryContainer
    val opFg = MaterialTheme.colorScheme.onTertiaryContainer
    val eqBg = MaterialTheme.colorScheme.primary
    val eqFg = MaterialTheme.colorScheme.onPrimary
    val clearBg = palette.debitContainer
    val clearFg = palette.onDebitContainer

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Row 1: AC  ⌫  %  ÷
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalcTextKey("AC", clearBg, clearFg, onClearAll, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_ac"), hapticStyle = HapticStyle.HEAVY_CLEAR)
            ExpressiveCalcKey(
                onClick = onBackspace,
                containerColor = fnBg,
                contentColor = fnFg,
                restingRadius = 22.dp,
                pressedRadius = 11.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("calc_key_backspace"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Backspace",
                    modifier = Modifier.size(23.dp),
                )
            }
            CalcTextKey("%", fnBg, fnFg, onPercent, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_percent"))
            CalcTextKey("÷", opBg, opFg, { onOperator('÷') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_div"), isOperator = true)
        }

        // Row 2: 7  8  9  ×
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalcTextKey("7", digitBg, digitFg, { onDigit("7") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_7"), border = digitBorder)
            CalcTextKey("8", digitBg, digitFg, { onDigit("8") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_8"), border = digitBorder)
            CalcTextKey("9", digitBg, digitFg, { onDigit("9") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_9"), border = digitBorder)
            CalcTextKey("×", opBg, opFg, { onOperator('×') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_mul"), isOperator = true)
        }

        // Row 3: 4  5  6  −
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalcTextKey("4", digitBg, digitFg, { onDigit("4") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_4"), border = digitBorder)
            CalcTextKey("5", digitBg, digitFg, { onDigit("5") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_5"), border = digitBorder)
            CalcTextKey("6", digitBg, digitFg, { onDigit("6") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_6"), border = digitBorder)
            CalcTextKey("−", opBg, opFg, { onOperator('−') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_sub"), isOperator = true)
        }

        // Row 4: 1  2  3  +
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalcTextKey("1", digitBg, digitFg, { onDigit("1") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_1"), border = digitBorder)
            CalcTextKey("2", digitBg, digitFg, { onDigit("2") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_2"), border = digitBorder)
            CalcTextKey("3", digitBg, digitFg, { onDigit("3") }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_3"), border = digitBorder)
            CalcTextKey("+", opBg, opFg, { onOperator('+') }, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_add"), isOperator = true)
        }

        // Row 5: 00  0  .  =
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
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
        restingRadius = 22.dp,
        pressedRadius = 11.dp,
        hapticStyle = hapticStyle,
        border = border,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = ExpressiveTheme.typography.numericHeadline.copy(
                fontSize = if (isOperator) 28.sp else if (label.length > 1) 20.sp else 26.sp,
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
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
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
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Tap any entry to load back into display",
                    style = ExpressiveTheme.typography.editorialSubtitleItalic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (records.isNotEmpty()) {
                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = "${records.size} SAVED",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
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
                        emphasizedColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "= ${item.result}",
                                    style = ExpressiveTheme.typography.numericTitle,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateFormatter.formatDateTime(item.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Ergonomic bottom thumb dock for Tape actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphButton(
                    onClick = onExportPdf,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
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
