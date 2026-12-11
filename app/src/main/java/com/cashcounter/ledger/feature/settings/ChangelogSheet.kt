package com.cashcounter.ledger.feature.settings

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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogChangesCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogDesignCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogIconBg
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogNewCard
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedAccent
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBadge
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBorder
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedBullet
import com.cashcounter.ledger.core.designsystem.DarkChangelogSpeedCard
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogChangesCard
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogDesignCard
import com.cashcounter.ledger.core.designsystem.LightChangelogIconBg
import com.cashcounter.ledger.core.designsystem.LightChangelogNewAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogNewBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogNewBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogNewCard
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedAccent
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBadge
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBorder
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedBullet
import com.cashcounter.ledger.core.designsystem.LightChangelogSpeedCard
import com.cashcounter.ledger.core.designsystem.styledNumericText
import com.cashcounter.ledger.core.ui.ApplyWindowBlurBehind
import com.cashcounter.ledger.core.ui.RegisterBackdropBlurEffect
import com.cashcounter.ledger.domain.update.ChangelogCategory
import com.cashcounter.ledger.domain.update.ChangelogRelease

private val CardShape = RoundedCornerShape(20.dp)
private val HeaderIconShape = RoundedCornerShape(14.dp)
private val HeaderCloseShape = RoundedCornerShape(10.dp)

private const val DEFAULT_HEIGHT_FRACTION = 0.75f
private const val EXPANDED_HEIGHT_FRACTION = 1.0f

private data class SectionVisuals(
    val cardBg: Color,
    val cardBorder: Color,
    val badgeBg: Color,
    val badgeFg: Color,
    val bulletColor: Color,
)

/**
 * GitHub-style structured release notes drawer used both offline ("What's New")
 * and online ("View Changelog" on an available GitHub release).
 * Opens cleanly at 3/4 screen height (0.75f) with a blurred backdrop scrim,
 * and smoothly expands to 4/4 full screen only when the user drags the top handle up.
 */
@Composable
fun ChangelogSheet(
    release: ChangelogRelease,
    onDismiss: () -> Unit,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val isDark = palette.isDark
    val density = LocalDensity.current

    var entered by remember { mutableStateOf(false) }
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var dragDeltaPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) { entered = true }

    RegisterBackdropBlurEffect()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        ApplyWindowBlurBehind()
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val containerHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
            val baseFraction = if (isExpanded) EXPANDED_HEIGHT_FRACTION else DEFAULT_HEIGHT_FRACTION
            val liveFraction = (baseFraction - (dragDeltaPx / containerHeightPx)).coerceIn(0.45f, 1.0f)
            val animatedFraction by animateFloatAsState(
                targetValue = liveFraction,
                animationSpec = motion.defaultSpatialSpec(),
                label = "changelog_height_fraction",
            )
            val safeFraction = animatedFraction.coerceIn(0.45f, 1.0f)
            val topCornerRadius by animateDpAsState(
                targetValue = if (safeFraction >= 0.98f) 0.dp else 24.dp,
                animationSpec = motion.fastEffectsSpec(),
                label = "changelog_top_corner",
            )
            val safeTopCorner = topCornerRadius.coerceAtLeast(0.dp)
            val sheetHeightDp = (maxHeight * safeFraction).coerceAtLeast(120.dp)

            val dragState = rememberDraggableState { delta ->
                dragDeltaPx += delta
            }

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
                    .widthIn(max = 640.dp)
                    .height(sheetHeightDp),
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = safeTopCorner, topEnd = safeTopCorner),
                    color = if (isDark) cs.background else cs.surface,
                    contentColor = cs.onSurface,
                    border = if (safeFraction < 0.98f) BorderStroke(1.dp, palette.strongBorder) else null,
                    shadowElevation = if (isDark) 0.dp else 12.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("settings_changelog_sheet"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isExpanded) Modifier.statusBarsPadding() else Modifier)
                            .navigationBarsPadding(),
                    ) {
                        // Draggable Top Handle + Header (pull up for 4/4 full screen, pull down to snap 3/4 or dismiss)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .draggable(
                                    state = dragState,
                                    orientation = Orientation.Vertical,
                                    onDragStopped = { velocity ->
                                        val effectiveFraction = (baseFraction - (dragDeltaPx / containerHeightPx))
                                        when {
                                            !isExpanded && (effectiveFraction > 0.84f || velocity < -600f) -> {
                                                isExpanded = true
                                            }
                                            isExpanded && (effectiveFraction < 0.86f || velocity > 600f) -> {
                                                isExpanded = false
                                            }
                                            !isExpanded && (effectiveFraction < 0.56f || velocity > 900f) -> {
                                                onDismiss()
                                            }
                                        }
                                        dragDeltaPx = 0f
                                    },
                                )
                                .testTag("settings_changelog_drag_handle"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 48.dp, height = 4.dp)
                                        .background(cs.onSurface.copy(alpha = 0.65f), CircleShape),
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 10.dp, top = 2.dp, bottom = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = HeaderIconShape,
                                    color = if (isDark) DarkChangelogIconBg else LightChangelogIconBg,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = CaisseIcons.NewReleases,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = styledNumericText(
                                            if (primaryActionLabel == null) {
                                                "What's New"
                                            } else {
                                                "What's New in v${release.version}"
                                            },
                                        ),
                                        style = ExpressiveTheme.typography.screenHeader.copy(
                                            fontSize = 30.sp,
                                            lineHeight = 35.sp,
                                        ),
                                        color = cs.onSurface,
                                    )
                                    val metaLine = buildString {
                                        if (release.subtitle.isNotBlank()) append(release.subtitle)
                                        if (release.publishedAt.isNotBlank()) {
                                            if (isNotEmpty()) append(" • ")
                                            append(release.publishedAt)
                                        }
                                    }
                                    if (metaLine.isNotBlank()) {
                                        Text(
                                            text = styledNumericText(metaLine),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(HeaderCloseShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = "Close",
                                            onClick = onDismiss,
                                        )
                                        .testTag("settings_changelog_close"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = HeaderCloseShape,
                                        color = palette.calc.equalsFill,
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Close",
                                                tint = palette.calc.equalsContent,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (release.sections.isEmpty()) {
                                Surface(
                                    shape = CardShape,
                                    color = cs.surface,
                                    border = BorderStroke(1.dp, palette.strongBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "No release notes published for this version.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp),
                                    )
                                }
                            } else {
                                release.sections.forEach { section ->
                                    val visuals = when (section.category) {
                                        ChangelogCategory.NEW_FEATURES -> if (isDark) {
                                            SectionVisuals(
                                                cardBg = DarkChangelogNewCard,
                                                cardBorder = DarkChangelogNewBorder,
                                                badgeBg = DarkChangelogNewBadge,
                                                badgeFg = DarkChangelogNewAccent,
                                                bulletColor = DarkChangelogNewAccent,
                                            )
                                        } else {
                                            SectionVisuals(
                                                cardBg = LightChangelogNewCard,
                                                cardBorder = LightChangelogNewBorder,
                                                badgeBg = LightChangelogNewBadge,
                                                badgeFg = LightChangelogNewAccent,
                                                bulletColor = LightChangelogNewAccent,
                                            )
                                        }
                                        ChangelogCategory.VISUAL_UPGRADES -> if (isDark) {
                                            SectionVisuals(
                                                cardBg = DarkChangelogDesignCard,
                                                cardBorder = DarkChangelogDesignBorder,
                                                badgeBg = DarkChangelogDesignBadge,
                                                badgeFg = DarkChangelogDesignAccent,
                                                bulletColor = DarkChangelogDesignAccent,
                                            )
                                        } else {
                                            SectionVisuals(
                                                cardBg = LightChangelogDesignCard,
                                                cardBorder = LightChangelogDesignBorder,
                                                badgeBg = LightChangelogDesignBadge,
                                                badgeFg = LightChangelogDesignAccent,
                                                bulletColor = LightChangelogDesignAccent,
                                            )
                                        }
                                        ChangelogCategory.PERFORMANCE_SECURITY -> if (isDark) {
                                            SectionVisuals(
                                                cardBg = DarkChangelogSpeedCard,
                                                cardBorder = DarkChangelogSpeedBorder,
                                                badgeBg = DarkChangelogSpeedBadge,
                                                badgeFg = DarkChangelogSpeedAccent,
                                                bulletColor = DarkChangelogSpeedBullet,
                                            )
                                        } else {
                                            SectionVisuals(
                                                cardBg = LightChangelogSpeedCard,
                                                cardBorder = LightChangelogSpeedBorder,
                                                badgeBg = LightChangelogSpeedBadge,
                                                badgeFg = LightChangelogSpeedAccent,
                                                bulletColor = LightChangelogSpeedBullet,
                                            )
                                        }
                                        ChangelogCategory.FIXES_REMOVALS -> if (isDark) {
                                            SectionVisuals(
                                                cardBg = DarkChangelogChangesCard,
                                                cardBorder = DarkChangelogChangesBorder,
                                                badgeBg = DarkChangelogChangesBadge,
                                                badgeFg = DarkChangelogChangesAccent,
                                                bulletColor = DarkChangelogChangesAccent,
                                            )
                                        } else {
                                            SectionVisuals(
                                                cardBg = LightChangelogChangesCard,
                                                cardBorder = LightChangelogChangesBorder,
                                                badgeBg = LightChangelogChangesBadge,
                                                badgeFg = LightChangelogChangesAccent,
                                                bulletColor = LightChangelogChangesAccent,
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = CardShape,
                                        color = visuals.cardBg,
                                        border = BorderStroke(1.dp, visuals.cardBorder),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 18.dp, vertical = 18.dp),
                                        ) {
                                            Surface(shape = CircleShape, color = visuals.badgeBg) {
                                                Text(
                                                    text = section.category.badgeLabel,
                                                    style = ExpressiveTheme.typography.labelSmallEmphasized.copy(
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        letterSpacing = 0.5.sp,
                                                    ),
                                                    color = visuals.badgeFg,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = section.title,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontSize = 19.sp,
                                                    lineHeight = 24.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = cs.onSurface,
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Column(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                section.items.forEach { bullet ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                        verticalAlignment = Alignment.Top,
                                                    ) {
                                                        Text(
                                                            text = "•",
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontSize = 15.sp,
                                                                lineHeight = 21.sp,
                                                                fontWeight = FontWeight.Bold,
                                                            ),
                                                            color = visuals.bulletColor,
                                                        )
                                                        Text(
                                                            text = styledNumericText(bullet),
                                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                                fontSize = 14.5.sp,
                                                                lineHeight = 21.sp,
                                                                fontWeight = FontWeight.Normal,
                                                            ),
                                                            color = cs.onSurface,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (primaryActionLabel != null && onPrimaryAction != null) {
                                ExpressiveMorphButton(
                                    onClick = onPrimaryAction,
                                    containerColor = palette.calc.limeFill,
                                    contentColor = palette.heroCardFg,
                                    border = BorderStroke(1.dp, palette.calc.limeBorder),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_changelog_primary_action"),
                                ) {
                                    Text(primaryActionLabel, style = ExpressiveTheme.typography.labelLargeEmphasized)
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }
                }
            }
        }
    }
}
