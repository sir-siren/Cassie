package com.cashcounter.ledger.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PrimaryRadius8Shape = RoundedCornerShape(8.dp)
private val CompactRadius4Shape = RoundedCornerShape(4.dp)
private val StepperSquircleShape = RoundedCornerShape(8.dp)
private val LightRounded10Shape = RoundedCornerShape(10.dp)
private val LightRounded12Shape = RoundedCornerShape(12.dp)
private val LightRounded14Shape = RoundedCornerShape(14.dp)
private val LightToggleThumbShape = RoundedCornerShape(6.dp)
private val LightTogglePillThumbShape = RoundedCornerShape(11.dp)
private val ConnectedStartShape = RoundedCornerShape(
    topStart = 8.dp,
    bottomStart = 8.dp,
    topEnd = 4.dp,
    bottomEnd = 4.dp,
)
private val ConnectedMiddleShape = RoundedCornerShape(4.dp)
private val ConnectedEndShape = RoundedCornerShape(
    topStart = 4.dp,
    bottomStart = 4.dp,
    topEnd = 8.dp,
    bottomEnd = 8.dp,
)

/**
 * Material 3 Expressive Tactile Button (8dp radius) with zero-recomposition GPU scale bounce
 * and crisp native haptics.
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    disabledContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
    border: BorderStroke? = null,
    shape: Shape = PrimaryRadius8Shape,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    hapticStyle: HapticStyle = HapticStyle.CLICK,
    content: @Composable RowScope.() -> Unit,
) {
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val palette = ExpressiveTheme.palette

    val scaleState = animateFloatAsState(
        targetValue = when {
            isPressed && enabled -> 0.96f
            isHovered && enabled -> 1.015f
            else -> 1f
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "btn_scale_spring",
    )
    val morphCorner by animateDpAsState(
        targetValue = if (!palette.isDark) {
            if (isPressed && enabled) 8.dp else 12.dp
        } else {
            if (isPressed && enabled) 4.dp else 8.dp
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "btn_corner_morph",
    )
    val effectiveShape = if (shape === PrimaryRadius8Shape) RoundedCornerShape(morphCorner) else shape
    val animatedBg by animateColorAsState(
        targetValue = if (enabled) containerColor else disabledContainerColor,
        animationSpec = motion.fastEffectsSpec(),
        label = "btn_bg_color",
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) contentColor else disabledContentColor,
        animationSpec = motion.fastEffectsSpec(),
        label = "btn_fg_color",
    )
    val effectiveBorder = when {
        isHovered && enabled -> BorderStroke(1.25.dp, palette.strongBorder)
        border != null -> border
        else -> null
    }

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
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            },
        shape = effectiveShape,
        color = animatedBg,
        contentColor = animatedFg,
        border = effectiveBorder,
    ) {
        CompositionLocalProvider(LocalContentColor provides animatedFg) {
            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

enum class HapticStyle {
    WAVE_KEY,
    WAVE_SYMBOL,
    TICK,
    CLICK,
    CONFIRM,
    HEAVY_CLEAR,
    NONE,
}

/**
 * Material 3 Expressive Toggle Switch with spring-driven thumb glide, press squish/stretch,
 * and smooth color transitions. Exposes standard [Role.Switch] semantics for TalkBack and UI tests.
 */
@Composable
fun CaisseToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hapticsOverride: Boolean? = null,
    pillTrack: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = hapticsOverride ?: LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> cs.surfaceContainerHighest
            checked && isLight -> palette.calc.limeFill
            checked -> cs.primary
            isLight -> cs.surface
            else -> cs.surfaceContainerHighest
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_track",
    )
    val trackBorderColor by animateColorAsState(
        targetValue = when {
            !isLight -> Color.Transparent
            !enabled -> palette.border.copy(alpha = 0.4f)
            checked -> palette.calc.limeBorder.copy(alpha = 0.35f)
            else -> palette.strongBorder
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_border",
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> cs.onSurfaceVariant.copy(alpha = 0.45f)
            isLight -> palette.strongBorder
            checked -> cs.onPrimary
            else -> cs.onSurfaceVariant
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_thumb",
    )
    val baseThumbSize = if (isLight) 22.dp else 24.dp
    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) baseThumbSize + 4.dp else baseThumbSize,
        animationSpec = motion.toggleSpringSpec(),
        label = "caisse_toggle_thumb_w",
    )
    val thumbOffsetState = animateDpAsState(
        targetValue = if (isLight) {
            if (checked) (48.dp - thumbWidth) else 4.dp
        } else {
            if (checked) (48.dp - thumbWidth) else 4.dp
        },
        animationSpec = motion.toggleSpringSpec(),
        label = "caisse_toggle_offset",
    )
    val trackScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "caisse_toggle_scale",
    )

    if (isLight) {
        val trackShape = if (pillTrack) RoundedCornerShape(15.dp) else PrimaryRadius8Shape
        val thumbShape = if (pillTrack) LightTogglePillThumbShape else LightToggleThumbShape
        Surface(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .width(52.dp)
                .height(30.dp)
                .graphicsLayer {
                    scaleX = trackScale
                    scaleY = trackScale
                }
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Switch,
                    onValueChange = { next ->
                        CaisseHaptics.click(view, hapticsEnabled)
                        onCheckedChange(next)
                    },
                ),
            shape = trackShape,
            color = trackColor,
            border = BorderStroke(1.dp, trackBorderColor),
        ) {
            Box(contentAlignment = Alignment.CenterStart) {
                Surface(
                    shape = thumbShape,
                    color = thumbColor,
                    modifier = Modifier
                        .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
                        .size(width = thumbWidth, height = 22.dp),
                ) {}
            }
        }
        return
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(32.dp)
            .graphicsLayer {
                scaleX = trackScale
                scaleY = trackScale
            }
            .drawWithCache {
                val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                onDrawBehind {
                    drawRoundRect(color = trackColor, cornerRadius = corner)
                }
            }
            .toggleable(
                value = checked,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = { next ->
                    CaisseHaptics.click(view, hapticsEnabled)
                    onCheckedChange(next)
                },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            shape = CompactRadius4Shape,
            color = thumbColor,
            modifier = Modifier
                .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
                .size(width = thumbWidth, height = 24.dp),
        ) {}
    }
}

/**
 * Material 3 Expressive Segmented Control with a buttery smooth spring-gliding active pill.
 */
@Composable
fun <T> ExpressiveConnectedButtonGroup(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    selectedContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    selectedBorderColor: Color? = null,
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    itemTestTag: ((T) -> String)? = null,
) {
    if (options.isEmpty()) return

    val motion = ExpressiveTheme.motion
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isLight = !palette.isDark

    val effectiveOuterColor = if (isLight && unselectedContainerColor == MaterialTheme.colorScheme.surfaceContainerLow) {
        MaterialTheme.colorScheme.surface
    } else {
        unselectedContainerColor
    }
    val effectiveSelectedBg = if (isLight && selectedContainerColor == MaterialTheme.colorScheme.primaryContainer) {
        palette.calc.limeFill
    } else {
        selectedContainerColor
    }
    val effectiveSelectedFg = if (isLight && selectedContentColor == MaterialTheme.colorScheme.onPrimaryContainer) {
        palette.strongBorder
    } else {
        selectedContentColor
    }
    val effectiveUnselectedFg = if (isLight && unselectedContentColor == MaterialTheme.colorScheme.onSurfaceVariant) {
        palette.strongBorder
    } else {
        unselectedContentColor
    }

    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val itemShape = if (isLight) LightRounded10Shape else CompactRadius4Shape
    val slotGap = 4.dp
    val density = LocalDensity.current
    var containerWidthPx by remember { mutableIntStateOf(0) }
    val animatedIndexState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = motion.slidingPillSpec(),
        label = "seg_pill_index",
    )

    val animatedPillBg by animateColorAsState(
        targetValue = effectiveSelectedBg,
        animationSpec = motion.fastEffectsSpec(),
        label = "seg_pill_bg",
    )
    val animatedPillBorder by animateColorAsState(
        targetValue = selectedBorderColor ?: palette.calc.limeBorder,
        animationSpec = motion.fastEffectsSpec(),
        label = "seg_pill_border",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = if (isLight) LightRounded14Shape else PrimaryRadius8Shape,
        color = effectiveOuterColor,
        border = BorderStroke(1.dp, if (isLight) palette.strongBorder else palette.border),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(IntrinsicSize.Min)
                .onSizeChanged { containerWidthPx = it.width },
        ) {
            val count = options.size
            val gapPx = with(density) { slotGap.toPx() }
            val slotWidthPx = ((containerWidthPx - gapPx * (count - 1)) / count).coerceAtLeast(0f)

            // Sliding active pill layer gliding behind the option labels (zero-recomposition placement)
            if (slotWidthPx > 0f) {
                Surface(
                    shape = itemShape,
                    color = animatedPillBg,
                    border = if (isLight) BorderStroke(1.dp, animatedPillBorder) else null,
                    modifier = Modifier
                        .offset {
                            IntOffset(((slotWidthPx + gapPx) * animatedIndexState.value).roundToInt(), 0)
                        }
                        .width(with(density) { slotWidthPx.toDp() })
                        .fillMaxHeight(),
                ) {}
            }

            // Interactive option slots rendered on top of the sliding pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(slotGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { idx, option ->
                    val isSelected = option == selected
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val fgColor by animateColorAsState(
                        targetValue = if (isSelected) effectiveSelectedFg else effectiveUnselectedFg,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "seg_fg_$idx",
                    )
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.95f else 1f,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "seg_press_$idx",
                    )

                    val baseMod = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = if (isLight) 42.dp else 40.dp)
                        .clip(itemShape)
                        .semantics { set(SemanticsProperties.Selected, isSelected) }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Tab,
                            onClick = {
                                CaisseHaptics.click(view, hapticsEnabled)
                                onSelect(option)
                            },
                        )
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }

                    Box(
                        modifier = (if (itemTestTag != null) baseMod.testTag(itemTestTag(option)) else baseMod)
                            .padding(horizontal = 10.dp, vertical = if (isLight) 10.dp else 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = styledNumericText(labelOf(option)),
                            style = if (isLight) {
                                if (isSelected) {
                                    ExpressiveTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                }
                            } else if (isSelected) {
                                ExpressiveTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Zero-jank Material 3 Expressive Segmented List Surface (20dp outer, 8dp inner corners)
 * with remembered shapes for 60/120fps LazyColumn scrolling on low-end devices.
 */
@Composable
fun ExpressiveSegmentedListSurface(
    index: Int,
    count: Int,
    isEmphasized: Boolean,
    modifier: Modifier = Modifier,
    emphasizedColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = if (isEmphasized && ExpressiveTheme.palette.isDark) {
        MaterialTheme.colorScheme.primary
    } else {
        ExpressiveTheme.palette.border
    },
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val palette = ExpressiveTheme.palette
    val shape = remember(index, count, isEmphasized, palette.isDark) {
        if (!palette.isDark) {
            LightRounded10Shape
        } else {
            val (topRadius, bottomRadius) = segmentedItemCorners(
                index = index,
                count = count,
                isEmphasized = isEmphasized,
                outerRadius = 8.dp,
                innerRadius = 4.dp,
                activeRadius = 8.dp,
            )
            RoundedCornerShape(
                topStart = topRadius,
                topEnd = topRadius,
                bottomStart = bottomRadius,
                bottomEnd = bottomRadius,
            )
        }
    }

    val containerColor = if (isEmphasized) emphasizedColor else defaultColor
    val borderWidth = if (isEmphasized && palette.isDark) 1.5.dp else 1.dp
    val border = BorderStroke(borderWidth, borderColor)

    if (onClick != null) {
        Surface(
            onClick = {
                CaisseHaptics.click(view, hapticsEnabled)
                onClick()
            },
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = border,
            content = content,
        )
    }
}

/**
 * Press-and-Hold Accelerating Tactile Material 3 Expressive Squircle Stepper Button (+/-).
 */
@Composable
fun ExpressiveRepeatStepperButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    stepSign: Int,
    containerColor: Color,
    contentColor: Color,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
    stepMagnitude: Int = 1,
    borderColor: Color? = null,
) {
    val view = LocalView.current
    val palette = ExpressiveTheme.palette
    val isLight = !palette.isDark
    val hapticsEnabled = LocalHapticsEnabled.current
    val currentOnStep by rememberUpdatedState(onStep)
    val currentEnabled by rememberUpdatedState(enabled)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentMagnitude by rememberUpdatedState(stepMagnitude.coerceAtLeast(1))

    var isPressed by remember { mutableStateOf(false) }
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = ExpressiveTheme.motion.fastSpatialSpec(),
        label = "repeat_stepper_scale",
    )

    val effectiveBg = when {
        enabled -> containerColor
        isLight -> containerColor
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val effectiveFg = when {
        enabled -> contentColor
        isLight -> contentColor.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
    }
    val buttonShape = if (isLight) LightRounded10Shape else StepperSquircleShape

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(if (isLight) 42.dp else 46.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(buttonShape)
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                this.role = Role.Button
                onClick(label = contentDescription) {
                    if (currentEnabled) {
                        if (stepSign > 0) {
                            CaisseHaptics.stepAdd(view, currentHaptics)
                        } else {
                            CaisseHaptics.stepSubtract(view, currentHaptics)
                        }
                        currentOnStep(stepSign * currentMagnitude)
                    }
                    true
                }
            }
            .pointerInput(stepSign) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (!currentEnabled) return@awaitEachGesture
                        isPressed = true

                        if (stepSign > 0) {
                            CaisseHaptics.stepAdd(view, currentHaptics)
                        } else {
                            CaisseHaptics.stepSubtract(view, currentHaptics)
                        }
                        currentOnStep(stepSign * currentMagnitude)

                        val holdJob = launch {
                            delay(340L)
                            var elapsedMs = 340L
                            var tickCount = 0
                            while (currentEnabled) {
                                val (stepSize, intervalMs, hapticEvery) = when {
                                    elapsedMs < 1_200L -> Triple(currentMagnitude, 130L, 1)
                                    elapsedMs < 2_400L -> Triple(currentMagnitude, 65L, 2)
                                    elapsedMs < 3_800L -> Triple(currentMagnitude * 5, 70L, 2)
                                    elapsedMs < 5_500L -> Triple(currentMagnitude * 10, 65L, 2)
                                    else -> Triple(currentMagnitude * 50, 65L, 3)
                                }
                                currentOnStep(stepSign * stepSize)
                                tickCount++
                                if (tickCount % hapticEvery == 0) {
                                    if (stepSign > 0) {
                                        CaisseHaptics.stepAdd(view, currentHaptics)
                                    } else {
                                        CaisseHaptics.stepSubtract(view, currentHaptics)
                                    }
                                }
                                delay(intervalMs)
                                elapsedMs += intervalMs
                            }
                        }

                        waitForUpOrCancellation()
                        holdJob.cancel()
                        isPressed = false
                    }
                }
            },
        shape = buttonShape,
        color = effectiveBg,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                borderColor != null -> if (enabled || isLight) borderColor else borderColor.copy(alpha = 0.55f)
                enabled || isLight -> palette.border
                else -> palette.border.copy(alpha = 0.55f)
            },
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = effectiveFg,
            )
        }
    }
}

/**
 * Tactile Material 3 Expressive Pill-Squircle Calculator Key (22dp radius) with zero-allocation
 * GPU scale compression and crisp native haptics.
 */
@Composable
fun ExpressiveCalcKey(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    restingRadius: Dp = 22.dp,
    pressedRadius: Dp = 14.dp,
    hapticStyle: HapticStyle = HapticStyle.TICK,
    border: BorderStroke? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val palette = ExpressiveTheme.palette

    val scaleState = animateFloatAsState(
        targetValue = when {
            isPressed -> 0.93f
            isHovered -> 1.02f
            else -> 1f
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_key_scale",
    )
    val keyCorner by animateDpAsState(
        // Light theme follows the caller's Figma radii (12dp resting); dark keeps the
        // original crisp 8dp/4dp corners regardless of the passed radii.
        targetValue = if (palette.isDark) {
            if (isPressed) 4.dp else 8.dp
        } else if (isPressed) {
            pressedRadius
        } else {
            restingRadius
        },
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_key_corner",
    )
    val effectiveBorder = when {
        isHovered -> BorderStroke(1.25.dp, palette.strongBorder)
        border != null -> border
        else -> null
    }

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
        interactionSource = interactionSource,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .hoverable(interactionSource = interactionSource)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            },
        shape = RoundedCornerShape(keyCorner),
        color = containerColor,
        contentColor = contentColor,
        border = effectiveBorder,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            Box(
                contentAlignment = Alignment.Center,
                content = content,
            )
        }
    }
}

/**
 * Material 3 Expressive Scalloped Cookie Icon Badge Container.
 */
@Composable
fun ExpressiveCookieBadge(
    containerColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveTheme.shapes.cookie12,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** Descriptor for an action inside [ExpressiveConnectedActionBar]. */
data class ConnectedActionItem(
    val label: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val testTag: String? = null,
    val enabled: Boolean = true,
    val borderColor: Color? = null,
    val onClick: () -> Unit,
)

/**
 * Material 3 Expressive Connected Pill Button Group:
 * Outer items carry generous 22dp pill ends while adjacent inner edges kiss with crisp 8dp radii.
 */
@Composable
fun ExpressiveConnectedActionBar(
    items: List<ConnectedActionItem>,
    modifier: Modifier = Modifier,
) {
    val motion = ExpressiveTheme.motion
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val lastIdx = items.lastIndex

    val isLight = !palette.isDark

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (isLight) 8.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { idx, item ->
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val scaleState = animateFloatAsState(
                targetValue = if (isPressed && item.enabled) 0.955f else 1f,
                animationSpec = motion.fastSpatialSpec(),
                label = "conn_action_scale_$idx",
            )
            val lightCorner by animateDpAsState(
                targetValue = if (isPressed && item.enabled) 8.dp else 12.dp,
                animationSpec = motion.fastSpatialSpec(),
                label = "conn_action_corner_$idx",
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    item.enabled -> item.containerColor
                    isLight -> item.containerColor
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = motion.fastEffectsSpec(),
                label = "conn_action_bg_$idx",
            )
            val fgColor by animateColorAsState(
                targetValue = when {
                    item.enabled -> item.contentColor
                    isLight -> item.contentColor.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
                },
                animationSpec = motion.fastEffectsSpec(),
                label = "conn_action_fg_$idx",
            )

            val itemShape = when {
                isLight -> RoundedCornerShape(lightCorner)
                items.size <= 1 -> PrimaryRadius8Shape
                idx == 0 -> ConnectedStartShape
                idx == lastIdx -> ConnectedEndShape
                else -> ConnectedMiddleShape
            }

            val baseMod = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = if (isLight) 50.dp else 48.dp)
                .graphicsLayer {
                    val s = scaleState.value
                    scaleX = s
                    scaleY = s
                }

            Surface(
                onClick = {
                    CaisseHaptics.click(view, hapticsEnabled)
                    item.onClick()
                },
                enabled = item.enabled,
                interactionSource = interactionSource,
                shape = itemShape,
                color = bgColor,
                contentColor = fgColor,
                border = BorderStroke(
                    width = 1.dp,
                    color = item.borderColor ?: if (isLight) palette.strongBorder else palette.border,
                ),
                modifier = if (item.testTag != null) baseMod.testTag(item.testTag) else baseMod,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier.size(if (isLight) 17.dp else 16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        style = if (isLight) {
                            ExpressiveTheme.typography.labelLargeEmphasized
                        } else {
                            ExpressiveTheme.typography.labelMediumEmphasized
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
