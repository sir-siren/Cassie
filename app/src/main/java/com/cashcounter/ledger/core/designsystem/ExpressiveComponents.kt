package com.cashcounter.ledger.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PrimaryRadius8Shape = RoundedCornerShape(8.dp)
private val CompactRadius4Shape = RoundedCornerShape(4.dp)
private val StepperSquircleShape = RoundedCornerShape(8.dp)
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
        targetValue = if (isPressed && enabled) 4.dp else 8.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "btn_corner_morph",
    )
    val effectiveShape = if (shape === PrimaryRadius8Shape) RoundedCornerShape(morphCorner) else shape
    val animatedBg by animateColorAsState(
        targetValue = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = motion.fastEffectsSpec(),
        label = "btn_bg_color",
    )
    val animatedFg by animateColorAsState(
        targetValue = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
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
 * Material 3 Expressive Full-Pill Toggle Switch with smooth layout-phase thumb glide.
 * Exposes standard [Role.Switch] semantics for TalkBack and UI test compatibility.
 */
@Composable
fun CaisseToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hapticsOverride: Boolean? = null,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = hapticsOverride ?: LocalHapticsEnabled.current

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> cs.surfaceContainerHighest
            checked -> cs.primary
            else -> cs.surfaceContainerHighest
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_track",
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> cs.onSurfaceVariant.copy(alpha = 0.45f)
            checked -> cs.onPrimary
            !palette.isDark -> Color(0xFFFFFBEE)
            else -> cs.onSurfaceVariant
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_thumb",
    )
    val thumbOffsetState = animateDpAsState(
        targetValue = if (checked) 24.dp else 4.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "caisse_toggle_offset",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(52.dp)
            .height(32.dp)
            .drawWithCache {
                val corner = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                onDrawBehind {
                    drawRoundRect(color = trackColor, cornerRadius = corner)
                }
            }
            .toggleable(
                value = checked,
                enabled = enabled,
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
            border = if (!checked && !palette.isDark) BorderStroke(0.5.dp, palette.border) else null,
            modifier = Modifier
                .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
                .size(24.dp),
        ) {}
    }
}

/**
 * Material 3 Expressive Full-Pill Segmented Control with smooth active highlight pill.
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
    unselectedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    itemTestTag: ((T) -> String)? = null,
) {
    val motion = ExpressiveTheme.motion
    val palette = ExpressiveTheme.palette
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PrimaryRadius8Shape,
        color = unselectedContainerColor,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { idx, option ->
                val isSelected = option == selected
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContainerColor else Color.Transparent,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "seg_bg_$idx",
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) selectedContentColor else unselectedContentColor,
                    animationSpec = motion.fastEffectsSpec(),
                    label = "seg_fg_$idx",
                )

                val baseMod = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .semantics { set(SemanticsProperties.Selected, isSelected) }

                Surface(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onSelect(option)
                    },
                    modifier = if (itemTestTag != null) {
                        baseMod.testTag(itemTestTag(option))
                    } else {
                        baseMod
                    },
                    shape = CompactRadius4Shape,
                    color = bgColor,
                    contentColor = fgColor,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = styledNumericText(labelOf(option)),
                            style = if (isSelected) {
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
    val shape = remember(index, count, isEmphasized) {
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

    val containerColor = if (isEmphasized) emphasizedColor else defaultColor
    val border = BorderStroke(if (isEmphasized) 1.5.dp else 1.dp, borderColor)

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
) {
    val view = LocalView.current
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

    val effectiveBg = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHigh
    val effectiveFg = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(46.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(StepperSquircleShape)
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
        shape = StepperSquircleShape,
        color = effectiveBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) {
                ExpressiveTheme.palette.border
            } else {
                ExpressiveTheme.palette.border.copy(alpha = 0.55f)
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

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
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
            val bgColor by animateColorAsState(
                targetValue = if (item.enabled) item.containerColor else MaterialTheme.colorScheme.surfaceContainerHighest,
                animationSpec = motion.fastEffectsSpec(),
                label = "conn_action_bg_$idx",
            )
            val fgColor by animateColorAsState(
                targetValue = if (item.enabled) item.contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f),
                animationSpec = motion.fastEffectsSpec(),
                label = "conn_action_fg_$idx",
            )

            val itemShape = when {
                items.size <= 1 -> PrimaryRadius8Shape
                idx == 0 -> ConnectedStartShape
                idx == lastIdx -> ConnectedEndShape
                else -> ConnectedMiddleShape
            }

            val baseMod = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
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
                border = BorderStroke(1.dp, palette.border),
                modifier = if (item.testTag != null) baseMod.testTag(item.testTag) else baseMod,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = item.label,
                        style = ExpressiveTheme.typography.labelMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
