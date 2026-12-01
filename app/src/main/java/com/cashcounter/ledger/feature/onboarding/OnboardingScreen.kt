package com.cashcounter.ledger.feature.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.designsystem.CaisseBrandMint
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import kotlinx.coroutines.launch

private val Radius8 = RoundedCornerShape(8.dp)

/**
 * Clean, distraction-free onboarding flow for Caisse.
 * Pure solid pastel 8dp cards covering cash counting, offline privacy, and theme/language setup.
 */
@Composable
fun OnboardingScreen(
    themeMode: String,
    wordsLanguage: WordsLanguage,
    onSelectThemeMode: (String) -> Unit,
    onSelectWordsLanguage: (WordsLanguage) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val motion = ExpressiveTheme.motion

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with crisp brand mark + Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = Radius8,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_caisse_logo),
                            contentDescription = "Caisse logo",
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Caisse",
                            style = ExpressiveTheme.typography.editorialBrand.copy(fontSize = 18.sp),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                TextButton(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onComplete()
                    },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("onboarding_skip"),
                ) {
                    Text(
                        text = "Skip",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
            ) { page ->
                when (page) {
                    0 -> OnboardingCounterPage()
                    1 -> OnboardingPrivacyPage()
                    else -> OnboardingPersonalizePage(
                        themeMode = themeMode,
                        wordsLanguage = wordsLanguage,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectWordsLanguage = onSelectWordsLanguage,
                    )
                }
            }

            // Clean 8dp Bar Page Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 14.dp),
            ) {
                repeat(3) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val width by animateDpAsState(
                        targetValue = if (isCurrent) 28.dp else 8.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "onboard_dot_w_$idx",
                    )
                    val color by animateColorAsState(
                        targetValue = if (isCurrent) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "onboard_dot_c_$idx",
                    )
                    Surface(
                        shape = Radius8,
                        color = color,
                        modifier = Modifier
                            .width(width)
                            .height(6.dp),
                    ) {}
                }
            }

            // Primary Action CTA
            val isLastPage = pagerState.currentPage == 2
            ExpressiveMorphButton(
                onClick = {
                    if (isLastPage) {
                        CaisseHaptics.confirm(view, hapticsEnabled)
                        onComplete()
                    } else {
                        CaisseHaptics.tick(view, hapticsEnabled)
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 15.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag(if (isLastPage) "onboarding_get_started" else "onboarding_next"),
            ) {
                Text(
                    text = if (isLastPage) "Start Counting" else "Next",
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = if (isLastPage) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OnboardingCounterPage() {
    val palette = ExpressiveTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = Radius8,
            color = palette.heroCardBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (palette.isDark) 0.28f else 0.20f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = CaisseBrandMint,
                    shape = Radius8,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.size(72.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_caisse_logo),
                            contentDescription = "Caisse brand icon",
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                Text(
                    text = "Fast, Clear Cash Counting",
                    style = ExpressiveTheme.typography.editorialHeadlineItalic,
                    color = palette.heroAmountColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Count Indian notes and coins with instant totals and amount in words.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.heroCardFg.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.TouchApp,
            title = "Quick Bundle Steps",
            subtitle = "Switch between ±1, +10, +50, and +100 or type any count directly.",
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.PaymentsFilled,
            title = "Built-in Cash Calculator",
            subtitle = "Compute totals or +18% GST and send amounts straight to your till target.",
            badgeBg = MaterialTheme.colorScheme.tertiaryContainer,
            badgeFg = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun OnboardingPrivacyPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = Radius8,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
            modifier = Modifier.size(76.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Private register storage",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Private & Offline",
            style = ExpressiveTheme.typography.editorialHeadlineItalic,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Every cash slip and calculation stays right on your phone — no accounts, no cloud uploads, and no ads.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(modifier = Modifier.height(22.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.Download,
            title = "CSV & PDF Exports",
            subtitle = "Export cash slips to CSV or formatted PDFs whenever you need them.",
            badgeBg = ExpressiveTheme.palette.coinsTotalBg,
            badgeFg = ExpressiveTheme.palette.coinsTotalFg,
        )
    }
}

@Composable
private fun OnboardingPersonalizePage(
    themeMode: String,
    wordsLanguage: WordsLanguage,
    onSelectThemeMode: (String) -> Unit,
    onSelectWordsLanguage: (WordsLanguage) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = Radius8,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
            modifier = Modifier.size(68.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = CaisseIcons.Palette,
                    contentDescription = "Personalize Caisse",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Make Caisse Yours",
            style = ExpressiveTheme.typography.editorialHeadlineItalic,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Choose your theme and amount-in-words language. You can change these anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))

        LedgerCard(
            modifier = Modifier.fillMaxWidth(),
            shape = Radius8,
            contentPadding = 16.dp,
        ) {
            Text(
                text = "Theme",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveConnectedButtonGroup(
                options = listOf("SYSTEM", "LIGHT", "DARK"),
                selected = themeMode,
                labelOf = {
                    when (it) {
                        "LIGHT" -> "Light"
                        "DARK" -> "Dark"
                        else -> "System"
                    }
                },
                onSelect = onSelectThemeMode,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                itemTestTag = { "onboarding_theme_${it.lowercase()}" },
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Amount in Words",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                WordsLanguage.entries.forEachIndexed { idx, lang ->
                    val selected = wordsLanguage == lang
                    ExpressiveSegmentedListSurface(
                        index = idx,
                        count = WordsLanguage.entries.size,
                        isEmphasized = selected,
                        emphasizedColor = MaterialTheme.colorScheme.primaryContainer,
                        defaultColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        onClick = { onSelectWordsLanguage(lang) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_lang_${lang.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lang.displayName,
                                style = if (selected) {
                                    ExpressiveTheme.typography.bodyMediumEmphasized
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeBg: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeFg: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    LedgerCard(
        modifier = Modifier.fillMaxWidth(),
        shape = Radius8,
        contentPadding = 14.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = Radius8,
                color = badgeBg,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = ExpressiveTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
