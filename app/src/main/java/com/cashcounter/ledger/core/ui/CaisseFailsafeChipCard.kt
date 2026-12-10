package com.cashcounter.ledger.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.safety.FailsafeNotice

private val FailsafeChipShape = RoundedCornerShape(16.dp)
private val FailsafeBadgeShape = RoundedCornerShape(10.dp)

/**
 * Floating failsafe info chip card that informs the user cleanly when a runtime error
 * is caught and contained, with a clear Close (×) button.
 */
@Composable
fun CaisseFailsafeChipCard(
    notice: FailsafeNotice?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val palette = ExpressiveTheme.palette
    val motion = ExpressiveTheme.motion
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    AnimatedVisibility(
        visible = notice != null,
        enter = slideInVertically(
            animationSpec = motion.defaultSpatialSpec(),
            initialOffsetY = { -it },
        ) + fadeIn(animationSpec = motion.fastEffectsSpec()),
        exit = slideOutVertically(
            animationSpec = motion.fastSpatialSpec(),
            targetOffsetY = { -it },
        ) + fadeOut(animationSpec = motion.fastEffectsSpec()),
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val active = notice ?: return@AnimatedVisibility
        Surface(
            shape = FailsafeChipShape,
            color = cs.surface,
            contentColor = cs.onSurface,
            border = BorderStroke(1.25.dp, palette.calc.pinkBorder),
            shadowElevation = if (palette.isDark) 0.dp else 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("failsafe_info_chip_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = FailsafeBadgeShape,
                    color = palette.calc.pinkFill,
                    contentColor = palette.calc.pinkContent,
                    border = BorderStroke(1.dp, palette.calc.pinkBorder),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = CaisseIcons.Security,
                            contentDescription = "Failsafe notice",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = active.title,
                        style = ExpressiveTheme.typography.labelLargeEmphasized.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = active.detail,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("failsafe_chip_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close notice",
                        tint = cs.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
