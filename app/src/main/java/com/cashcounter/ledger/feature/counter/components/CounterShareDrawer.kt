package com.cashcounter.ledger.feature.counter.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.DarkUndoContainer
import com.cashcounter.ledger.core.designsystem.DarkUndoIcon
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LightUndoContainer
import com.cashcounter.ledger.core.designsystem.LightUndoIcon
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.ui.AutoSizeAmountText
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.feature.counter.CashCounterUiState

private val ShareDrawerShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
private val SharePreviewShape = RoundedCornerShape(16.dp)
private val ShareOptionIconShape = RoundedCornerShape(12.dp)
private val CloseButtonShape = RoundedCornerShape(12.dp)

/**
 * 2/3-height pop-open share & export drawer with blurred backdrop scrim,
 * close (X) icon, live slip preview, and 3 export formats (Image, PDF, CSV).
 */
@Composable
fun CounterShareDrawer(
    state: CashCounterUiState,
    onDismiss: () -> Unit,
    onExportImage: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isDark = palette.isDark

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            if (dialogWindow != null) {
                dialogWindow.setDimAmount(0.42f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dialogWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    dialogWindow.attributes = dialogWindow.attributes.apply {
                        blurBehindRadius = 36
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Frosted dim backdrop scrim; tap outside to close
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.50f else 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )

            AnimatedVisibility(
                visible = entered,
                enter = slideInVertically(
                    animationSpec = motion.defaultSpatialSpec(),
                    initialOffsetY = { it / 2 },
                ) + fadeIn(animationSpec = motion.fastEffectsSpec()),
                exit = slideOutVertically(
                    animationSpec = motion.fastSpatialSpec(),
                    targetOffsetY = { it / 2 },
                ) + fadeOut(animationSpec = motion.fastEffectsSpec()),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .fillMaxHeight(0.67f),
            ) {
                Surface(
                    shape = ShareDrawerShape,
                    color = cs.background,
                    contentColor = cs.onBackground,
                    border = BorderStroke(1.25.dp, palette.strongBorder),
                    shadowElevation = if (isDark) 0.dp else 12.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("counter_share_drawer"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        // Top handle pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(cs.onSurfaceVariant.copy(alpha = 0.35f)),
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Header Row with X close icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Share & Export",
                                    style = ExpressiveTheme.typography.screenHeader.copy(
                                        fontSize = 26.sp,
                                        lineHeight = 30.sp,
                                    ),
                                    color = cs.onBackground,
                                )
                                Text(
                                    text = "Export this cash slip in crisp white-theme layout",
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                Surface(
                                    onClick = {
                                        CaisseHaptics.click(view, hapticsEnabled)
                                        onDismiss()
                                    },
                                    shape = CloseButtonShape,
                                    color = cs.surface,
                                    contentColor = cs.onSurface,
                                    border = BorderStroke(1.dp, palette.strongBorder),
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("counter_share_drawer_close"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Close share drawer",
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Live slip summary preview card
                        Surface(
                            shape = SharePreviewShape,
                            color = palette.heroCardBg,
                            border = BorderStroke(
                                width = 1.25.dp,
                                color = if (isDark) palette.calc.limeBorder else palette.strongBorder,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = state.flowType.label.uppercase(),
                                        style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 0.6.sp,
                                        ),
                                        color = palette.heroCardFg,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = palette.heroBadgeBg,
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = styledNumericText("${state.formattedTotalPieces} PCS"),
                                                style = ExpressiveTheme.typography.labelSmallEmphasized.copy(fontSize = 10.5.sp),
                                                color = palette.heroBadgeFg,
                                            )
                                        }
                                    }
                                }

                                AutoSizeAmountText(
                                    text = state.formattedGrandTotal,
                                    color = palette.heroAmountColor,
                                    maxFontSize = 30.sp,
                                    minFontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    style = ExpressiveTheme.typography.numericHero,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                val metaText = buildList {
                                    if (state.shiftTag.label.isNotBlank() && state.shiftTag.name != "NONE") {
                                        add(state.shiftTag.label)
                                    }
                                    if (state.partyName.isNotBlank()) add(state.partyName)
                                }.joinToString(" • ").ifEmpty { state.amountInWords }

                                Text(
                                    text = metaText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                    color = palette.heroCardFg.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3 Export Action Buttons
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ShareFormatCard(
                                icon = CaisseIcons.Image,
                                title = "Export as Image",
                                subtitle = "Share crisp white-theme PNG receipt card",
                                iconContainerColor = palette.calc.limeFill,
                                iconContentColor = palette.heroCardFg,
                                iconBorderColor = palette.calc.limeBorder,
                                onClick = {
                                    onDismiss()
                                    onExportImage()
                                },
                                modifier = Modifier.testTag("counter_share_image_button"),
                            )

                            ShareFormatCard(
                                icon = CaisseIcons.PictureAsPdf,
                                title = "Export as PDF",
                                subtitle = "Save print-ready A4 white-theme cash slip",
                                iconContainerColor = palette.calc.equalsFill,
                                iconContentColor = palette.calc.equalsContent,
                                iconBorderColor = palette.calc.equalsBorder,
                                onClick = {
                                    onDismiss()
                                    onExportPdf()
                                },
                                modifier = Modifier.testTag("counter_export_pdf_button"),
                            )

                            ShareFormatCard(
                                icon = CaisseIcons.Download,
                                title = "Export as CSV File",
                                subtitle = "Save spreadsheet with denomination breakdown",
                                iconContainerColor = if (isDark) DarkUndoContainer else LightUndoContainer,
                                iconContentColor = if (isDark) DarkUndoIcon else LightUndoIcon,
                                iconBorderColor = if (isDark) DarkUndoIcon.copy(alpha = 0.35f) else LightUndoIcon.copy(alpha = 0.45f),
                                onClick = {
                                    onDismiss()
                                    onExportCsv()
                                },
                                modifier = Modifier.testTag("counter_export_csv_button"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareFormatCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconContainerColor: Color,
    iconContentColor: Color,
    iconBorderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (isPressed) 18.dp else 14.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "share_opt_corner",
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = motion.fastSpatialSpec(),
        label = "share_opt_scale",
    )

    Surface(
        onClick = {
            CaisseHaptics.click(view, hapticsEnabled)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(corner),
        color = cs.surface,
        contentColor = cs.onSurface,
        border = BorderStroke(1.dp, palette.strongBorder),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = ShareOptionIconShape,
                color = iconContainerColor,
                contentColor = iconContentColor,
                border = BorderStroke(1.dp, iconBorderColor),
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleSmallEmphasized.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = cs.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = CaisseIcons.CallMade,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
