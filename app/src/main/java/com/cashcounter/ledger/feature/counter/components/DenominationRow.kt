package com.cashcounter.ledger.feature.counter.components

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
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.DarkCoinsStepLabel
import com.cashcounter.ledger.core.designsystem.DarkStepChipUnselectedBorder
import com.cashcounter.ledger.core.designsystem.DarkStepPillBg
import com.cashcounter.ledger.core.designsystem.DarkStepPillBorder
import com.cashcounter.ledger.core.designsystem.ExpressiveRepeatStepperButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.LightCoinsStepLabel
import com.cashcounter.ledger.core.designsystem.LightStepChipUnselectedBorder
import com.cashcounter.ledger.core.designsystem.LightStepPillBg
import com.cashcounter.ledger.core.designsystem.LightStepPillBorder
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.core.ui.denominationBadgeColors
import com.cashcounter.ledger.core.ui.rememberCursorSafeTextFieldState
import com.cashcounter.ledger.core.ui.sanitizeDenominationDigits
import com.cashcounter.ledger.feature.counter.CashCounterUiState
import com.cashcounter.ledger.feature.counter.DenominationRowState

private val SectionContainerShape = RoundedCornerShape(16.dp)
private val CountInputShape = RoundedCornerShape(8.dp)
private val LightCountInputShape = RoundedCornerShape(10.dp)
private val LightPillShape8 = RoundedCornerShape(8.dp)
private val IconTileShape = RoundedCornerShape(4.dp)
private val ChipShape4 = RoundedCornerShape(4.dp)

@Composable
fun DenominationSectionContainer(
    title: String,
    subtitle: String,
    isCoinsSection: Boolean,
    icon: ImageVector,
    formattedSectionTotal: String,
    rows: List<DenominationRowState>,
    stepMagnitude: Int,
    showBundlePresets: Boolean,
    onStepMagnitudeChange: ((Int) -> Unit)?,
    focusRequesters: List<FocusRequester>,
    focusOffset: Int,
    totalFocusCount: Int,
    onClearFocus: () -> Unit,
    onCountChange: (String, String) -> Unit,
    onStepCount: (String, Int) -> Unit,
    onClearDenomination: (String) -> Unit,
    modifier: Modifier = Modifier,
    currencySymbol: String = "₹",
) {
    val palette = ExpressiveTheme.palette
    val compact = ExpressiveTheme.compactDensity
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val hasActive = rows.any { it.isActive }

    val sectionBg = if (isCoinsSection) palette.coinsContainerBg else palette.notesContainerBg
    val sectionBorder = if (isCoinsSection) palette.coinsContainerBorder else palette.notesContainerBorder
    val sectionAccent = if (isCoinsSection) palette.coinsAccent else palette.notesAccent
    val badgeBg = if (isCoinsSection) palette.coinsBadgeBg else palette.notesBadgeBg
    val badgeFg = if (isCoinsSection) palette.coinsBadgeFg else palette.notesBadgeFg
    val totalBg = if (isCoinsSection) palette.coinsTotalBg else palette.notesTotalBg
    val totalFg = if (isCoinsSection) palette.coinsTotalFg else palette.notesTotalFg

    val isDark = palette.isDark

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = SectionContainerShape,
        color = sectionBg,
        border = BorderStroke(
            width = 1.5.dp,
            color = palette.strongBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 6.dp else 13.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Surface(
                        shape = if (isCoinsSection) CircleShape else LightPillShape8,
                        color = badgeBg,
                        modifier = Modifier.size(if (compact) 22.dp else 28.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = title,
                            style = ExpressiveTheme.typography.labelLargeEmphasized.copy(fontSize = 13.sp),
                            color = sectionAccent,
                        )
                        Text(
                            text = "• $subtitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = LightPillShape8,
                    color = totalBg,
                ) {
                    AutoSizeAmountText(
                        text = formattedSectionTotal,
                        color = totalFg,
                        maxFontSize = 12.5.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier
                            .widthIn(max = 170.dp)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            if (showBundlePresets && onStepMagnitudeChange != null) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "STEP",
                            style = ExpressiveTheme.typography.labelSmallEmphasized,
                            color = when {
                                isCoinsSection -> if (isDark) DarkCoinsStepLabel else LightCoinsStepLabel
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                        CashCounterUiState.BUNDLE_STEP_OPTIONS.forEach { preset ->
                            val selected = stepMagnitude == preset
                            Surface(
                                onClick = {
                                    CaisseHaptics.tick(view, hapticsEnabled)
                                    onStepMagnitudeChange(preset)
                                },
                                shape = if (selected) CircleShape else LightPillShape8,
                                color = if (selected) {
                                    if (isDark) DarkStepPillBg else LightStepPillBg
                                } else {
                                    if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceBright
                                },
                                contentColor = if (selected) {
                                    if (isDark) DarkStepPillBorder else LightStepPillBorder
                                } else {
                                    if (isCoinsSection) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = when {
                                        selected -> if (isDark) DarkStepPillBorder else LightStepPillBorder
                                        isDark -> DarkStepChipUnselectedBorder
                                        else -> LightStepChipUnselectedBorder
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = if (compact) 25.dp else 34.dp)
                                    .testTag(if (isCoinsSection) "coins_bundle_$preset" else "notes_bundle_$preset"),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = if (compact) 2.5.dp else 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (preset == 1) "±1" else "+$preset",
                                        style = ExpressiveTheme.typography.numericLabel.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            rows.forEachIndexed { index, row ->
                val globalIndex = focusOffset + index
                val requester = focusRequesters.getOrNull(globalIndex)
                val nextRequester = focusRequesters.getOrNull(globalIndex + 1)
                val isLastField = globalIndex >= totalFocusCount - 1
                DenominationRow(
                    index = index,
                    totalCount = rows.size,
                    row = row,
                    sectionAccent = sectionAccent,
                    sectionTotalBg = totalBg,
                    sectionTotalFg = totalFg,
                    sectionBorder = sectionBorder,
                    stepMagnitude = stepMagnitude,
                    focusRequester = requester,
                    isLastField = isLastField,
                    onNextFocus = {
                        if (nextRequester != null) {
                            runCatching { nextRequester.requestFocus() }
                        } else {
                            onClearFocus()
                        }
                    },
                    onCountChange = onCountChange,
                    onStepCount = onStepCount,
                    onClear = onClearDenomination,
                    currencySymbol = currencySymbol,
                )
            }
        }
    }
}

@Composable
fun DenominationRow(
    index: Int,
    totalCount: Int,
    row: DenominationRowState,
    sectionAccent: Color,
    sectionTotalBg: Color,
    sectionTotalFg: Color,
    sectionBorder: Color,
    stepMagnitude: Int,
    focusRequester: FocusRequester?,
    isLastField: Boolean,
    onNextFocus: () -> Unit,
    onCountChange: (String, String) -> Unit,
    onStepCount: (String, Int) -> Unit,
    onClear: (String) -> Unit,
    currencySymbol: String = "₹",
) {
    val spec = row.spec
    val isActive = row.isActive
    var isFocused by remember { mutableStateOf(false) }
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val compact = ExpressiveTheme.compactDensity
    val badgeColors = remember(spec.minorUnitValue, spec.isCoin, palette.isDark) {
        denominationBadgeColors(
            value = if (spec.isSubUnit) spec.minorUnitValue else spec.value,
            isCoin = spec.isCoin,
            isDark = palette.isDark,
            isSubUnit = spec.isSubUnit,
        )
    }

    val handleCountChange: (String) -> Unit = remember(spec.id, onCountChange) {
        { value -> onCountChange(spec.id, value) }
    }
    val textFieldState = rememberCursorSafeTextFieldState(
        externalValue = row.countText,
        key = spec.id,
        sanitize = ::sanitizeDenominationDigits,
        onValueChange = { next ->
            if (next.length > row.countText.length) {
                CaisseHaptics.stepAdd(view, hapticsEnabled)
            } else if (next.length < row.countText.length) {
                CaisseHaptics.stepSubtract(view, hapticsEnabled)
            }
            handleCountChange(next)
        },
    )
    val localText = textFieldState.value.text

    val handleStep: (Int) -> Unit = remember(spec.id, onStepCount) {
        { delta -> onStepCount(spec.id, delta) }
    }
    val handleClear: () -> Unit = remember(spec.id, onClear, view, hapticsEnabled, textFieldState) {
        {
            CaisseHaptics.click(view, hapticsEnabled)
            textFieldState.clear()
            onClear(spec.id)
        }
    }

    val inputFontSize = remember(localText.length, compact) {
        val base = if (compact) 15.sp else 17.sp
        when {
            localText.length >= 11 -> 11.sp
            localText.length >= 8 -> 13.sp
            localText.length >= 5 -> 14.sp
            else -> base
        }
    }

    val isDark = palette.isDark

    ExpressiveSegmentedListSurface(
        index = index,
        count = totalCount,
        isEmphasized = isActive,
        emphasizedColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
        defaultColor = MaterialTheme.colorScheme.surface,
        borderColor = if (isActive && isDark) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else palette.strongBorder,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("denom_row_${spec.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 11.dp,
                    vertical = if (compact) 2.5.dp else 10.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Surface(
                        shape = LightPillShape8,
                        color = badgeColors.fill,
                        border = BorderStroke(1.25.dp, badgeColors.border),
                        modifier = Modifier.defaultMinSize(minWidth = if (compact) 50.dp else 68.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = if (compact) 6.dp else 10.dp,
                                vertical = if (compact) 1.5.dp else 4.5.dp,
                            ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            val badgeLabel = spec.formattedBadgeLabel(currencySymbol)
                            Text(
                                text = badgeLabel,
                                style = ExpressiveTheme.typography.numericTitle.copy(
                                    fontSize = if (compact) 12.sp else 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = badgeColors.content,
                                maxLines = 1,
                            )
                            if (spec.isCoin) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "C",
                                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                                    fontSize = 8.sp,
                                    color = badgeColors.content.copy(alpha = 0.90f),
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (isActive || localText.isNotEmpty()) {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            Surface(
                                onClick = handleClear,
                                shape = ChipShape4,
                                color = palette.debitContainer,
                                contentColor = palette.onDebitContainer,
                                border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .requiredSize(if (compact) 20.dp else 26.dp)
                                    .testTag("denom_clear_${spec.id}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear ${spec.formattedBadgeLabel(currencySymbol)} ${spec.displayKind} count",
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                AutoSizeAmountText(
                    text = row.formattedSubtotal,
                    color = if (isActive) {
                        if (palette.isDark) MaterialTheme.colorScheme.onSurface else sectionAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    },
                    maxFontSize = if (compact) 12.sp else 15.sp,
                    minFontSize = 10.sp,
                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                    maxLines = 1,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("denom_subtotal_${spec.id}"),
                )
            }

            val stepperSize = if (compact) 32.dp else 44.dp
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp),
                ) {
                ExpressiveRepeatStepperButton(
                    icon = CaisseIcons.Remove,
                    contentDescription = "Decrease ${spec.formattedBadgeLabel(currencySymbol)} ${spec.displayKind} count",
                    enabled = isActive,
                    stepSign = -1,
                    stepMagnitude = stepMagnitude,
                    containerColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    borderColor = palette.strongBorder,
                    buttonSize = stepperSize,
                    onStep = handleStep,
                    modifier = Modifier.testTag("denom_dec_${spec.id}"),
                )

                Surface(
                    shape = LightCountInputShape,
                    color = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isFocused) 1.5.dp else 1.dp,
                        color = if (isFocused && isDark) MaterialTheme.colorScheme.primary else palette.strongBorder,
                    ),
                    modifier = Modifier
                        .width(if (localText.length >= 6) 86.dp else 64.dp)
                        .height(stepperSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val baseInputMod = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                            .onFocusChanged { focusState ->
                                val gained = focusState.isFocused && !isFocused
                                isFocused = focusState.isFocused
                                if (gained) textFieldState.moveCursorToEnd()
                            }
                            .testTag("denom_input_${spec.id}")
                        BasicTextField(
                            value = textFieldState.value,
                            onValueChange = textFieldState.onValueChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = if (isLastField) ImeAction.Done else ImeAction.Next,
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = { onNextFocus() },
                                onDone = { onNextFocus() },
                            ),
                            textStyle = TextStyle(
                                fontFamily = GoogleSansFlexNumeric,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = inputFontSize,
                                fontFeatureSettings = "tnum",
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            ),
                            cursorBrush = SolidColor(sectionAccent),
                            modifier = if (focusRequester != null) {
                                baseInputMod.focusRequester(focusRequester)
                            } else {
                                baseInputMod
                            },
                            decorationBox = { inner ->
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (localText.isEmpty() && !isFocused) {
                                        Text(
                                            text = "0",
                                            style = ExpressiveTheme.typography.numericTitle.copy(
                                                fontSize = if (compact) 14.sp else 15.5.sp,
                                                textAlign = TextAlign.Center,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        )
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                }

                ExpressiveRepeatStepperButton(
                    icon = Icons.Filled.Add,
                    contentDescription = "Increase ${spec.formattedBadgeLabel(currencySymbol)} ${spec.displayKind} count",
                    enabled = true,
                    stepSign = 1,
                    stepMagnitude = stepMagnitude,
                    containerColor = palette.calc.limeFill,
                    contentColor = palette.heroCardFg,
                    borderColor = palette.calc.limeBorder,
                    buttonSize = stepperSize,
                    onStep = handleStep,
                    modifier = Modifier.testTag("denom_inc_${spec.id}"),
                )
                }
            }
        }
    }
}
