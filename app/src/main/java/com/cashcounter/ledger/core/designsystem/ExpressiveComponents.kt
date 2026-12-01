package com.cashcounter.ledger.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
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

/**
 * Ergonomic 8dp Tactile Button with spring press compression and crisp native haptics.
 */
@Composable
fun ExpressiveMorphButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    hapticStyle: HapticStyle = HapticStyle.CLICK,
    content: @Composable RowScope.() -> Unit,
) {
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed && enabled) 5.dp else 8.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "btn_corner_morph",
    )
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "btn_scale_spring",
    )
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

    val shape = RoundedCornerShape(cornerRadius)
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
        interactionSource = interactionSource,
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            },
        shape = shape,
        color = animatedBg,
        contentColor = animatedFg,
        border = border,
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
    TICK,
    CLICK,
    CONFIRM,
    HEAVY_CLEAR,
    NONE,
}

/**
 * Crisp 8dp Ergonomic Toggle Switch matching the unified 8dp pastel geometry.
 * Exposes standard [Role.Switch] semantics for full TalkBack and UI test compatibility.
 */
@Composable
fun CaisseToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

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
            else -> cs.onSurfaceVariant
        },
        animationSpec = motion.fastEffectsSpec(),
        label = "caisse_toggle_thumb",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 4.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "caisse_toggle_offset",
    )

    val trackShape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .width(46.dp)
            .height(28.dp)
            .clip(trackShape)
            .background(trackColor)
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
            shape = RoundedCornerShape(6.dp),
            color = thumbColor,
            border = if (!checked && !palette.isDark) BorderStroke(0.5.dp, palette.border) else null,
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(20.dp),
        ) {}
    }
}

/**
 * Equal-Width 8dp Ergonomic Segmented Control with crisp pastel contrast and zero width jumping.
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
        shape = RoundedCornerShape(8.dp),
        color = unselectedContainerColor,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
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
                    shape = RoundedCornerShape(6.dp),
                    color = bgColor,
                    contentColor = fgColor,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = labelOf(option),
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
 * Zero-jank 8dp Segmented List Surface optimized for 60/120fps LazyColumn scrolling.
 */
@Composable
fun ExpressiveSegmentedListSurface(
    index: Int,
    count: Int,
    isEmphasized: Boolean,
    modifier: Modifier = Modifier,
    emphasizedColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    defaultColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = if (isEmphasized) {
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
 * Press-and-Hold Accelerating Tactile 8dp Stepper Button for Cash Counter (+/-).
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
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = ExpressiveTheme.motion.fastSpatialSpec(),
        label = "repeat_stepper_scale",
    )
    val shape = remember(isPressed, enabled) {
        RoundedCornerShape(if (isPressed && enabled) 5.dp else 8.dp)
    }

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
            .clip(shape)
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
        shape = shape,
        color = effectiveBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) ExpressiveTheme.palette.border.copy(alpha = 0.5f) else ExpressiveTheme.palette.border.copy(alpha = 0.4f),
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
 * Tactile 8dp Ergonomic Calculator Key with spring compression and native haptics.
 */
@Composable
fun ExpressiveCalcKey(
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    restingRadius: Dp = 8.dp,
    pressedRadius: Dp = 5.dp,
    hapticStyle: HapticStyle = HapticStyle.TICK,
    border: BorderStroke? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val cornerRadius by animateDpAsState(
        targetValue = if (isPressed) pressedRadius else restingRadius,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_key_radius",
    )
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "calc_key_scale",
    )
    val shape = RoundedCornerShape(cornerRadius)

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
        interactionSource = interactionSource,
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            },
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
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
 * Clean 8dp Icon Badge Container.
 */
@Composable
fun ExpressiveCookieBadge(
    containerColor: Color,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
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
 * Ergonomic 8dp Connected Action Bar for Counter, History Detail, and Settings exports.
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

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { idx, item ->
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()

            val radius by animateDpAsState(
                targetValue = if (isPressed && item.enabled) 5.dp else 8.dp,
                animationSpec = motion.fastSpatialSpec(),
                label = "conn_action_radius_$idx",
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

            val baseMod = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 46.dp)

            Surface(
                onClick = {
                    CaisseHaptics.click(view, hapticsEnabled)
                    item.onClick()
                },
                enabled = item.enabled,
                interactionSource = interactionSource,
                shape = RoundedCornerShape(radius),
                color = bgColor,
                contentColor = fgColor,
                border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
                modifier = if (item.testTag != null) baseMod.testTag(item.testTag) else baseMod,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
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
