package com.cashcounter.ledger.feature.calculator

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveCalcKey
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexDisplay
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.EmptyStateBox
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalBottomBarClearance
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.WindowSizeTier
import java.math.BigDecimal

private val LightReadoutDeckShape = RoundedCornerShape(16.dp)
private val DarkReadoutDeckShape = RoundedCornerShape(12.dp)
private val TapeCardShape = RoundedCornerShape(14.dp)
private val LightTapeCardShape = RoundedCornerShape(16.dp)
private val TopSheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
private val LightHistoryButtonShape = RoundedCornerShape(14.dp)
private val LightActionButtonShape = RoundedCornerShape(12.dp)
private val DarkActionButtonShape = RoundedCornerShape(8.dp)
private val LightQuickChipShape = RoundedCornerShape(10.dp)
private val DarkQuickChipShape = RoundedCornerShape(8.dp)
private val ChipShape4 = RoundedCornerShape(6.dp)
private val LightTapeBadgeShape = RoundedCornerShape(8.dp)

@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    windowTier: WindowSizeTier,
    showTapeSheet: Boolean,
    onOpenTape: () -> Unit,
    onDismissTape: () -> Unit,
    onCopyResult: () -> Unit,
    onApplyToTarget: () -> Unit,
    onOpenSplitter: () -> Unit,
    onResetCounts: () -> Unit,
    onDigit: (String) -> Unit,
    onDecimal: () -> Unit,
    onOperator: (Char) -> Unit,
    onPercent: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEquals: () -> Unit,
    onQuickGst: () -> Unit,
    onReverseGst: () -> Unit,
    onQuickDiscount: () -> Unit,
    onOpenMargin: () -> Unit,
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
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val gstRate = state.settings.defaultGstPercent
    val hasValue = state.numericValue != null && state.errorText == null
    val hasNonZeroValue = hasValue && state.numericValue?.compareTo(BigDecimal.ZERO) != 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(calc.screenBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.tab_calculator),
                style = ExpressiveTheme.typography.screenHeader,
                color = calc.inkPrimary,
            )
            if (!windowTier.isDualPane) {
                val historyInteraction = remember { MutableInteractionSource() }
                val historyPressed by historyInteraction.collectIsPressedAsState()
                val historyCorner by animateDpAsState(
                    targetValue = if (historyPressed) 12.dp else 8.dp,
                    animationSpec = ExpressiveTheme.motion.fastSpatialSpec(),
                    label = "calc_history_corner",
                )
                val historyScale by animateFloatAsState(
                    targetValue = if (historyPressed) 0.96f else 1f,
                    animationSpec = ExpressiveTheme.motion.fastSpatialSpec(),
                    label = "calc_history_scale",
                )
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Surface(
                        onClick = {
                            CaisseHaptics.click(view, hapticsEnabled)
                            onOpenTape()
                        },
                        interactionSource = historyInteraction,
                        shape = RoundedCornerShape(historyCorner),
                        color = calc.cardBg,
                        contentColor = calc.inkPrimary,
                        border = BorderStroke(1.dp, calc.cardBorder),
                        modifier = Modifier
                            .height(40.dp)
                            .graphicsLayer {
                                scaleX = historyScale
                                scaleY = historyScale
                            }
                            .testTag("calc_tape_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Icon(
                                imageVector = CaisseIcons.History,
                                contentDescription = "Open calculation tape",
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = styledNumericText(
                                    if (state.history.isNotEmpty()) "History (${state.history.size})" else "History",
                                ),
                                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        if (windowTier.isDualPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                        hasNonZeroValue = hasNonZeroValue,
                        defaultGstRate = gstRate,
                        onClearAll = onClearAll,
                        onResetCounts = onResetCounts,
                        onQuickGst = onQuickGst,
                        onQuickRound = onQuickRound,
                        onOpenSplitter = onOpenSplitter,
                        onReverseGst = onReverseGst,
                        onQuickDiscount = onQuickDiscount,
                        onOpenMargin = onOpenMargin,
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
                    shape = LightTapeCardShape,
                    containerColor = calc.cardBg,
                    borderColor = calc.cardBorder,
                    contentPadding = 12.dp,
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
                    .padding(
                        start = 8.dp,
                        end = 8.dp,
                        top = 4.dp,
                        bottom = bottomClearance + 12.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalculatorReadoutDeck(
                    state = state,
                    onCopy = onCopyResult,
                    onApplyToTarget = onApplyToTarget,
                )
                CalculatorQuickActionsRow(
                    hasNonZeroValue = hasNonZeroValue,
                    defaultGstRate = gstRate,
                    onClearAll = onClearAll,
                    onResetCounts = onResetCounts,
                    onQuickGst = onQuickGst,
                    onQuickRound = onQuickRound,
                    onOpenSplitter = onOpenSplitter,
                    onReverseGst = onReverseGst,
                    onQuickDiscount = onQuickDiscount,
                    onOpenMargin = onOpenMargin,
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
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val scrollState = rememberScrollState()
    LaunchedEffect(state.displayResult) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    val dynamicFontSize = when {
        state.displayResult.length > 18 -> 26.sp
        state.displayResult.length > 14 -> 36.sp
        state.displayResult.length > 10 -> 48.sp
        else -> 64.sp
    }
    val hasValue = state.numericValue != null && state.errorText == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LightReadoutDeckShape,
        color = calc.cardBg,
        border = BorderStroke(1.dp, calc.cardBorder),
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (state.lastEvaluatedExpression.isNotEmpty()) {
                    Text(
                        text = state.lastEvaluatedExpression,
                        style = ExpressiveTheme.typography.numericBody,
                        color = calc.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.displayResult,
                    style = ExpressiveTheme.typography.numericDisplay.copy(
                        fontSize = dynamicFontSize,
                        lineHeight = (dynamicFontSize.value + 6f).sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = if (state.errorText != null) palette.debit else calc.inkPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.testTag("calc_display_text"),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                if (state.livePreview.isNotEmpty()) {
                    Text(
                        text = state.livePreview,
                        style = ExpressiveTheme.typography.numericHeadline.copy(fontSize = 18.sp),
                        color = calc.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("calc_live_preview"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReadoutActionButton(
                    icon = CaisseIcons.Flag,
                    label = "Set Target",
                    enabled = hasValue,
                    containerColor = calc.limeFill,
                    contentColor = calc.limeContent,
                    border = BorderStroke(1.dp, calc.limeBorder),
                    shape = LightActionButtonShape,
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onApplyToTarget()
                    },
                    modifier = Modifier
                        .weight(1.65f)
                        .testTag("calc_send_to_counter_button"),
                )
                ReadoutActionButton(
                    icon = CaisseIcons.ContentCopy,
                    label = "Copy",
                    enabled = hasValue,
                    containerColor = calc.cardBg,
                    contentColor = calc.inkPrimary,
                    border = BorderStroke(1.dp, calc.cardBorder),
                    shape = LightActionButtonShape,
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onCopy()
                    },
                    modifier = Modifier
                        .weight(1f)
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
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val motion = ExpressiveTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed && enabled) 12.dp else 8.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_readout_btn_corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_readout_btn_scale",
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = if (enabled) containerColor else calc.cardBg,
        contentColor = if (enabled) contentColor else calc.chipDisabledContent,
        border = if (enabled) border else BorderStroke(1.dp, calc.chipDisabledBorder),
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Tactile quick-action toolbar right above the keypad.
 * First 4 visible chips match the clean retail silhouette (Clear, Reset, +X% GST, Round),
 * followed seamlessly on horizontal scroll by Split, −X% GST, −10%, and Margin.
 */
@Composable
private fun CalculatorQuickActionsRow(
    hasNonZeroValue: Boolean,
    defaultGstRate: Int,
    onClearAll: () -> Unit,
    onResetCounts: () -> Unit,
    onQuickGst: () -> Unit,
    onQuickRound: () -> Unit,
    onOpenSplitter: () -> Unit,
    onReverseGst: () -> Unit,
    onQuickDiscount: () -> Unit,
    onOpenMargin: () -> Unit,
) {
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val isDark = palette.isDark

    val neutralFill = if (isDark) calc.cardBg else Color(0xFFFFFFFF)
    val neutralInk = if (isDark) calc.inkPrimary else calc.inkMuted
    val neutralBorder = BorderStroke(1.dp, if (isDark) calc.cardBorder else calc.chipDisabledBorder)

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val chipGap = 8.dp
        val availableWidth = (maxWidth - chipGap * 2).coerceAtLeast(240.dp)
        val clearWidth = availableWidth * 0.305f
        val gstWidth = availableWidth * 0.3475f
        val roundWidth = availableWidth * 0.3475f

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("calc_quick_actions_row"),
            horizontalArrangement = Arrangement.spacedBy(chipGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickActionTile(
                icon = Icons.Filled.Close,
                label = "Clear",
                containerColor = calc.pinkFill,
                contentColor = calc.pinkContent,
                border = BorderStroke(1.dp, calc.pinkBorder),
                hapticStyle = HapticStyle.HEAVY_CLEAR,
                onClick = onClearAll,
                modifier = Modifier
                    .width(clearWidth)
                    .testTag("calc_quick_clear_all"),
            )
            QuickActionTile(
                icon = null,
                label = "+ $defaultGstRate% GST",
                enabled = hasNonZeroValue,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onQuickGst,
                modifier = Modifier
                    .width(gstWidth)
                    .testTag("calc_quick_gst"),
            )
            QuickActionTile(
                icon = CaisseIcons.AutoFixHigh,
                label = "Round",
                enabled = hasNonZeroValue,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.CLICK,
                onClick = onQuickRound,
                modifier = Modifier
                    .width(roundWidth)
                    .testTag("calc_quick_round"),
            )
            QuickActionTile(
                icon = CaisseIcons.RestartAlt,
                label = "Reset",
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.HEAVY_CLEAR,
                onClick = onResetCounts,
                modifier = Modifier.testTag("calc_quick_reset_counts"),
            )
            QuickActionTile(
                icon = CaisseIcons.CallSplit,
                label = "Split",
                enabled = hasNonZeroValue,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.CLICK,
                onClick = onOpenSplitter,
                modifier = Modifier.testTag("calc_split_notes_button"),
            )
            QuickActionTile(
                icon = CaisseIcons.TrendingDown,
                label = "−$defaultGstRate% GST",
                enabled = hasNonZeroValue,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onReverseGst,
                modifier = Modifier.testTag("calc_quick_reverse_gst"),
            )
            QuickActionTile(
                icon = CaisseIcons.Percent,
                label = "−10%",
                enabled = hasNonZeroValue,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.CLICK,
                onClick = onQuickDiscount,
                modifier = Modifier.testTag("calc_quick_discount"),
            )
            QuickActionTile(
                icon = CaisseIcons.TrendingUp,
                label = "Margin",
                enabled = true,
                containerColor = neutralFill,
                contentColor = neutralInk,
                border = neutralBorder,
                hapticStyle = HapticStyle.TICK,
                onClick = onOpenMargin,
                modifier = Modifier.testTag("calc_quick_margin"),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector?,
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
    val palette = ExpressiveTheme.palette
    val calc = palette.calc
    val motion = ExpressiveTheme.motion
    val isDark = palette.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed && enabled) 12.dp else 8.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_quick_chip_corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_quick_chip_scale",
    )
    Surface(
        onClick = {
            when (hapticStyle) {
                HapticStyle.WAVE_KEY -> CaisseHaptics.waveKey(view, hapticsEnabled)
                HapticStyle.WAVE_SYMBOL -> CaisseHaptics.waveSymbol(view, hapticsEnabled)
                HapticStyle.TICK -> CaisseHaptics.tick(view, hapticsEnabled)
                HapticStyle.CLICK -> CaisseHaptics.click(view, hapticsEnabled)
                HapticStyle.CONFIRM -> CaisseHaptics.confirm(view, hapticsEnabled)
                HapticStyle.HEAVY_CLEAR -> CaisseHaptics.heavyClear(view, hapticsEnabled)
                HapticStyle.NONE -> Unit
            }
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = if (enabled) containerColor else if (isDark) calc.cardBg else Color(0xFFFFFFFF),
        contentColor = if (enabled) contentColor else calc.chipDisabledContent.copy(alpha = if (isDark) 0.75f else 0.65f),
        border = if (enabled) border else BorderStroke(1.dp, calc.chipDisabledBorder.copy(alpha = if (isDark) 0.85f else 0.65f)),
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = styledNumericText(label),
                style = ExpressiveTheme.typography.labelMediumEmphasized.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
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
    val calc = palette.calc

    val keyRestingRadius = 8.dp
    val keyPressedRadius = 12.dp
    val keyGap = 8.dp

    val digitBg = calc.digitFill
    val digitFg = calc.digitContent
    val digitBorder = BorderStroke(1.dp, calc.digitBorder)

    val opBg = calc.limeFill
    val opFg = calc.limeContent
    val opBorder = BorderStroke(1.dp, calc.limeBorder)

    val clearBg = calc.pinkFill
    val clearFg = calc.pinkContent
    val clearBorder = BorderStroke(1.dp, calc.pinkBorder)

    val zeroBg = calc.zeroKeyFill
    val zeroFg = calc.zeroKeyContent
    val zeroBorder = BorderStroke(1.dp, calc.zeroKeyBorder)

    val eqBg = calc.equalsFill
    val eqFg = calc.equalsContent
    val eqBorder = BorderStroke(1.dp, calc.equalsBorder)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(keyGap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap),
        ) {
            CalcTextKey(
                label = "AC",
                containerColor = clearBg,
                contentColor = clearFg,
                onClick = onClearAll,
                restingRadius = keyRestingRadius,
                pressedRadius = keyPressedRadius,
                isOperator = true,
                hapticStyle = HapticStyle.HEAVY_CLEAR,
                border = clearBorder,
                fontSizeSp = 23f,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_ac"),
            )
            ExpressiveCalcKey(
                onClick = onBackspace,
                containerColor = digitBg,
                contentColor = digitFg,
                restingRadius = keyRestingRadius,
                pressedRadius = keyPressedRadius,
                hapticStyle = HapticStyle.WAVE_SYMBOL,
                border = digitBorder,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_backspace"),
            ) {
                Icon(
                    imageVector = CaisseIcons.Backspace,
                    contentDescription = "Backspace",
                    modifier = Modifier.size(24.dp),
                )
            }
            CalcTextKey(
                label = "%",
                containerColor = opBg,
                contentColor = opFg,
                onClick = onPercent,
                restingRadius = keyRestingRadius,
                pressedRadius = keyPressedRadius,
                isOperator = true,
                hapticStyle = HapticStyle.WAVE_SYMBOL,
                border = opBorder,
                fontSizeSp = 25f,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_percent"),
            )
            CalcTextKey(
                label = "÷",
                containerColor = opBg,
                contentColor = opFg,
                onClick = { onOperator('÷') },
                restingRadius = keyRestingRadius,
                pressedRadius = keyPressedRadius,
                isOperator = true,
                hapticStyle = HapticStyle.WAVE_SYMBOL,
                border = opBorder,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_div"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap),
        ) {
            CalcTextKey("7", digitBg, digitFg, { onDigit("7") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_7"), border = digitBorder)
            CalcTextKey("8", digitBg, digitFg, { onDigit("8") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_8"), border = digitBorder)
            CalcTextKey("9", digitBg, digitFg, { onDigit("9") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_9"), border = digitBorder)
            CalcTextKey("×", opBg, opFg, { onOperator('×') }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_mul"), isOperator = true, hapticStyle = HapticStyle.WAVE_SYMBOL, border = opBorder)
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap),
        ) {
            CalcTextKey("4", digitBg, digitFg, { onDigit("4") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_4"), border = digitBorder)
            CalcTextKey("5", digitBg, digitFg, { onDigit("5") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_5"), border = digitBorder)
            CalcTextKey("6", digitBg, digitFg, { onDigit("6") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_6"), border = digitBorder)
            CalcTextKey("−", opBg, opFg, { onOperator('−') }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_sub"), isOperator = true, hapticStyle = HapticStyle.WAVE_SYMBOL, border = opBorder)
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap),
        ) {
            CalcTextKey("1", digitBg, digitFg, { onDigit("1") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_1"), border = digitBorder)
            CalcTextKey("2", digitBg, digitFg, { onDigit("2") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_2"), border = digitBorder)
            CalcTextKey("3", digitBg, digitFg, { onDigit("3") }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_3"), border = digitBorder)
            CalcTextKey("+", opBg, opFg, { onOperator('+') }, keyRestingRadius, keyPressedRadius, Modifier.weight(1f).fillMaxHeight().testTag("calc_key_add"), isOperator = true, hapticStyle = HapticStyle.WAVE_SYMBOL, border = opBorder)
        }
        // Bottom row: Left half = full 2-column matte-black 0 key (pixel-aligned with columns 1-2);
        // Right half = '.' and vibrant lavender-violet '=' (pixel-aligned with columns 3-4).
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(keyGap),
        ) {
            CalcTextKey(
                label = "0",
                containerColor = zeroBg,
                contentColor = zeroFg,
                onClick = { onDigit("0") },
                restingRadius = keyRestingRadius,
                pressedRadius = keyPressedRadius,
                border = zeroBorder,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_0"),
            )
            Row(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(keyGap),
            ) {
                CalcTextKey(
                    label = ".",
                    containerColor = digitBg,
                    contentColor = digitFg,
                    onClick = onDecimal,
                    restingRadius = keyRestingRadius,
                    pressedRadius = keyPressedRadius,
                    border = digitBorder,
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_dot"),
                )
                CalcTextKey(
                    label = "=",
                    containerColor = eqBg,
                    contentColor = eqFg,
                    onClick = onEquals,
                    restingRadius = keyRestingRadius,
                    pressedRadius = keyPressedRadius,
                    isOperator = true,
                    hapticStyle = HapticStyle.CONFIRM,
                    border = eqBorder,
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("calc_key_equals"),
                )
            }
        }
    }
}

@Composable
private fun CalcTextKey(
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    restingRadius: androidx.compose.ui.unit.Dp,
    pressedRadius: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isOperator: Boolean = false,
    hapticStyle: HapticStyle = HapticStyle.WAVE_KEY,
    border: BorderStroke? = null,
    fontSizeSp: Float? = null,
) {
    val useCondensedFlex = !isOperator && label.length == 1
    val resolvedSize = fontSizeSp ?: when {
        isOperator -> 28f
        label.length > 1 -> 22f
        else -> 30f
    }
    ExpressiveCalcKey(
        onClick = onClick,
        containerColor = containerColor,
        contentColor = contentColor,
        restingRadius = restingRadius,
        pressedRadius = pressedRadius,
        hapticStyle = hapticStyle,
        border = border,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = if (useCondensedFlex) {
                ExpressiveTheme.typography.numericHeadline.copy(
                    fontSize = resolvedSize.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.sp,
                )
            } else {
                ExpressiveTheme.typography.headlineSmallEmphasized.copy(
                    fontFamily = GoogleSansFlexDisplay,
                    fontSize = resolvedSize.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = if (label.length > 1) 0.2.sp else 0.sp,
                )
            },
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
    val palette = ExpressiveTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.calc.screenBg,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = TopSheetShape,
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
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
    val calc = palette.calc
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
                    color = calc.inkPrimary,
                )
                Text(
                    text = "Tap any entry to load back into display",
                    style = ExpressiveTheme.typography.editorialSubtitleItalic,
                    color = calc.inkMuted,
                )
            }
            if (records.isNotEmpty()) {
                Surface(
                    shape = LightTapeBadgeShape,
                    color = calc.limeFill,
                    border = BorderStroke(1.dp, calc.limeBorder),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = styledNumericText("${records.size} SAVED"),
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = calc.limeContent,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (records.isEmpty()) {
            EmptyStateBox(
                icon = CaisseIcons.CalculateFilled,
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
                        emphasizedColor = calc.cardBg,
                        defaultColor = calc.cardBg,
                        borderColor = if (idx == 0 && palette.isDark) calc.limeFill.copy(alpha = 0.65f) else calc.cardBorder,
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
                                    color = calc.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "= ${item.result}",
                                    style = ExpressiveTheme.typography.numericTitle,
                                    color = calc.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val formattedStamp = remember(item.id, item.timestamp) {
                                    DateFormatter.formatDateTime(item.timestamp)
                                }
                                Text(
                                    text = styledNumericText(formattedStamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = calc.inkMuted,
                                )
                            }
                            IconButton(
                                onClick = {
                                    CaisseHaptics.click(view, hapticsEnabled)
                                    onDelete(item.id)
                                },
                            ) {
                                Icon(
                                    imageVector = CaisseIcons.DeleteOutline,
                                    contentDescription = "Delete calculation",
                                    tint = calc.inkMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExpressiveMorphButton(
                    onClick = onExportPdf,
                    containerColor = calc.limeFill,
                    contentColor = calc.limeContent,
                    border = BorderStroke(1.dp, calc.limeBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("calc_export_pdf_button"),
                ) {
                    Icon(CaisseIcons.PictureAsPdf, contentDescription = "Export calculation history to PDF", modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export PDF", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
                ExpressiveMorphButton(
                    onClick = onClearAll,
                    containerColor = calc.pinkFill,
                    contentColor = calc.pinkContent,
                    border = BorderStroke(1.dp, calc.pinkBorder),
                    hapticStyle = HapticStyle.HEAVY_CLEAR,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1f).testTag("calc_clear_tape_button"),
                ) {
                    Icon(CaisseIcons.DeleteSweep, contentDescription = "Clear calculation tape", modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Tape", style = ExpressiveTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}
