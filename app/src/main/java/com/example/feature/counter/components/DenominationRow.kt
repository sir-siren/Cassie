package com.example.feature.counter.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.core.designsystem.ExpressiveRepeatStepperButton
import com.example.core.designsystem.ExpressiveSegmentedListSurface
import com.example.core.designsystem.ExpressiveTheme
import com.example.core.designsystem.GoogleSansFlexNumeric
import com.example.core.ui.AutoSizeAmountText
import com.example.core.ui.CaisseHaptics
import com.example.core.ui.LocalHapticsEnabled
import com.example.core.ui.denominationAccentColor
import com.example.feature.counter.CashCounterUiState
import com.example.feature.counter.DenominationRowState

/**
 * Color-coded Material 3 Expressive container that visually separates Banknotes (Iris Violet)
 * from Metallic Coins (Warm Honey Gold) for effortless scanning at a glance.
 */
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
) {
    val palette = ExpressiveTheme.palette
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

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveTheme.shapes.extraLarge,
        color = sectionBg,
        border = BorderStroke(
            width = if (hasActive) 1.5.dp else 1.dp,
            color = if (hasActive) sectionAccent.copy(alpha = 0.65f) else sectionBorder,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Surface(
                        shape = ExpressiveTheme.shapes.medium,
                        color = badgeBg,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = badgeFg,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = title,
                            style = ExpressiveTheme.typography.labelLargeEmphasized,
                            color = sectionAccent,
                        )
                        Text(
                            text = subtitle,
                            style = ExpressiveTheme.typography.editorialSubtitleItalic.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = if (hasActive) totalBg else MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (palette.isDark) 0.35f else 0.85f),
                    border = BorderStroke(1.dp, if (hasActive) sectionAccent.copy(alpha = 0.45f) else sectionBorder.copy(alpha = 0.7f)),
                ) {
                    AutoSizeAmountText(
                        text = formattedSectionTotal,
                        color = if (hasActive) totalFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxFontSize = 13.sp,
                        minFontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier
                            .widthIn(max = 180.dp)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }

            // Cash Bundle Presets for fast strap counting (±1, ±10, ±50, ±100)
            if (showBundlePresets && onStepMagnitudeChange != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "STEP",
                        style = ExpressiveTheme.typography.labelSmallEmphasized,
                        color = sectionAccent.copy(alpha = 0.85f),
                    )
                    CashCounterUiState.BUNDLE_STEP_OPTIONS.forEach { preset ->
                        val selected = stepMagnitude == preset
                        Surface(
                            onClick = {
                                CaisseHaptics.tick(view, hapticsEnabled)
                                onStepMagnitudeChange(preset)
                            },
                            shape = ExpressiveTheme.shapes.full,
                            color = if (selected) {
                                badgeBg
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (palette.isDark) 0.4f else 0.9f)
                            },
                            contentColor = if (selected) {
                                badgeFg
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = if (!selected) BorderStroke(0.75.dp, sectionBorder.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .testTag("notes_bundle_$preset"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (preset == 1) "±1" else "+$preset",
                                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                                )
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
                )
            }
        }
    }
}

/**
 * Adaptive 2-Tier Denomination Counter Card:
 * - Tier 1: Distinct Banknote/Coin Badge + Full Auto-Sizing Subtotal (ZERO ellipsis) + Per-Row Clear (×).
 * - Tier 2: Press-and-hold accelerating (−) stepper + unlimited quantity input + (+) stepper
 *   with section-matched Violet (Notes) / Amber-Gold (Coins) highlights and crisp haptics.
 */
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
) {
    val spec = row.spec
    val isActive = row.isActive
    var isFocused by remember { mutableStateOf(false) }
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val accent = remember(spec.value, spec.isCoin) { denominationAccentColor(spec.value, spec.isCoin) }

    val handleCountChange: (String) -> Unit = remember(spec.id, row.countText, onCountChange, view, hapticsEnabled) {
        { value ->
            if (value.length > row.countText.length) {
                CaisseHaptics.stepAdd(view, hapticsEnabled)
            } else if (value.length < row.countText.length) {
                CaisseHaptics.stepSubtract(view, hapticsEnabled)
            }
            onCountChange(spec.id, value)
        }
    }
    val handleStep: (Int) -> Unit = remember(spec.id, onStepCount) {
        { delta -> onStepCount(spec.id, delta) }
    }
    val handleClear: () -> Unit = remember(spec.id, onClear, view, hapticsEnabled) {
        {
            CaisseHaptics.click(view, hapticsEnabled)
            onClear(spec.id)
        }
    }

    val inputFontSize = remember(row.countText.length) {
        when {
            row.countText.length >= 14 -> 13.sp
            row.countText.length >= 10 -> 14.sp
            row.countText.length >= 7 -> 16.sp
            row.countText.length >= 5 -> 17.sp
            else -> 19.sp
        }
    }

    ExpressiveSegmentedListSurface(
        index = index,
        count = totalCount,
        isEmphasized = isActive,
        emphasizedColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        defaultColor = if (palette.isDark) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        borderColor = if (isActive) {
            sectionAccent
        } else {
            sectionBorder.copy(alpha = 0.6f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("denom_row_${spec.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Tier 1: Distinct Denomination Badge + Full-Number Auto-Sizing Subtotal + Per-Row Clear (×)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = if (spec.isCoin) ExpressiveTheme.shapes.full else ExpressiveTheme.shapes.medium,
                    color = accent,
                    modifier = Modifier.defaultMinSize(minWidth = 76.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "₹${spec.label}",
                            style = ExpressiveTheme.typography.numericTitle.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                        if (spec.isCoin) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "COIN",
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                fontSize = 8.sp,
                                color = Color.White.copy(alpha = 0.92f),
                                maxLines = 1,
                            )
                        }
                    }
                }

                AutoSizeAmountText(
                    text = row.formattedSubtotal,
                    color = if (isActive) {
                        sectionAccent
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxFontSize = 20.sp,
                    minFontSize = 12.sp,
                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                    maxLines = 2,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("denom_subtotal_${spec.id}"),
                )

                AnimatedVisibility(
                    visible = isActive,
                    enter = scaleIn(ExpressiveTheme.motion.fastSpatialSpec()) + fadeIn(ExpressiveTheme.motion.fastEffectsSpec()),
                    exit = scaleOut(ExpressiveTheme.motion.fastSpatialSpec()) + fadeOut(ExpressiveTheme.motion.fastEffectsSpec()),
                ) {
                    Surface(
                        onClick = handleClear,
                        shape = ExpressiveTheme.shapes.full,
                        color = palette.debitContainer,
                        contentColor = palette.onDebitContainer,
                        border = BorderStroke(1.dp, palette.debit.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("denom_clear_${spec.id}"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear ₹${spec.label} ${spec.displayKind} count",
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            // Tier 2: Full-Width Accelerating (−) Stepper + Unlimited Quantity Input + Accelerating (+) Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveRepeatStepperButton(
                    icon = Icons.Filled.Remove,
                    contentDescription = "Decrease ₹${spec.label} ${spec.displayKind} count",
                    enabled = isActive,
                    stepSign = -1,
                    stepMagnitude = stepMagnitude,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    onStep = handleStep,
                    modifier = Modifier.testTag("denom_dec_${spec.id}"),
                )

                Surface(
                    shape = ExpressiveTheme.shapes.large,
                    color = if (isActive || isFocused) {
                        sectionTotalBg.copy(alpha = if (palette.isDark) 0.42f else 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isFocused) 1.75.dp else if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive || isFocused) {
                            sectionAccent
                        } else {
                            sectionBorder.copy(alpha = 0.7f)
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val baseInputMod = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp)
                            .onFocusChanged { isFocused = it.isFocused }
                            .testTag("denom_input_${spec.id}")
                        BasicTextField(
                            value = row.countText,
                            onValueChange = handleCountChange,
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
                                    if (row.countText.isEmpty() && !isFocused) {
                                        Text(
                                            text = "0",
                                            style = ExpressiveTheme.typography.numericTitle.copy(
                                                fontSize = 17.sp,
                                                textAlign = TextAlign.Center,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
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
                    contentDescription = "Increase ₹${spec.label} ${spec.displayKind} count",
                    enabled = true,
                    stepSign = 1,
                    stepMagnitude = stepMagnitude,
                    containerColor = sectionTotalBg,
                    contentColor = sectionTotalFg,
                    onStep = handleStep,
                    modifier = Modifier.testTag("denom_inc_${spec.id}"),
                )
            }
        }
    }
}
