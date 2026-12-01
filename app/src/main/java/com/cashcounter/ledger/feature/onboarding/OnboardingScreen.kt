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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.TouchApp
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
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import kotlinx.coroutines.launch

/**
 * First-time expressive onboarding flow for Caisse.
 * Introduces fast cash tallying, private offline storage with CSV & PDF export, and theme/language preferences.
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
            // Top bar with brand chip + Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = ExpressiveTheme.shapes.full,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                    modifier = Modifier.testTag("onboarding_skip"),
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

            // Expressive Pill Page Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 12.dp),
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
                        shape = ExpressiveTheme.shapes.full,
                        color = color,
                        modifier = Modifier
                            .width(width)
                            .height(8.dp),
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
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = ExpressiveTheme.shapes.asymmetricHero,
            color = palette.heroCardBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (palette.isDark) 0.28f else 0.20f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveCookieBadge(
                    containerColor = CaisseBrandMint,
                    shape = ExpressiveTheme.shapes.cookie12,
                    modifier = Modifier.size(84.dp),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_caisse_logo),
                        contentDescription = "Caisse brand icon",
                        modifier = Modifier.size(50.dp),
                    )
                }
                Text(
                    text = "Count INR Cash at 120fps",
                    style = ExpressiveTheme.typography.editorialHeadlineItalic,
                    color = palette.heroAmountColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Built for active Indian notes (₹500 down to ₹1 coins) with auto-sizing crore totals that never clip.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.heroCardFg.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        FeatureHighlightRow(
            icon = Icons.Filled.TouchApp,
            title = "Press-and-Hold Steppers",
            subtitle = "Tap for ±1 or press and hold to ramp smoothly through large note bundles.",
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = Icons.Filled.Payments,
            title = "One-Tap Row Clear & Quick GST",
            subtitle = "Reset any single denomination instantly or compute +18% GST in the built-in Calculator.",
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
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ExpressiveCookieBadge(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            shape = ExpressiveTheme.shapes.cookie12,
            modifier = Modifier.size(92.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Private register storage",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Private On-Device Register",
            style = ExpressiveTheme.typography.editorialHeadlineItalic,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Every register slip and calculation stays right on your device — no accounts, no cloud uploads, and zero tracking.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))
        FeatureHighlightRow(
            icon = Icons.Filled.Download,
            title = "CSV & PDF Exports",
            subtitle = "Export cash slips to CSV or your calculation tape to a formatted PDF anytime.",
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
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ExpressiveCookieBadge(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            shape = ExpressiveTheme.shapes.cookie12,
            modifier = Modifier.size(76.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Palette,
                contentDescription = "Personalize Caisse",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Make Caisse Yours",
            style = ExpressiveTheme.typography.editorialHeadlineItalic,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Pick your preferred theme and amount-in-words language. You can change these anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))

        LedgerCard(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveTheme.shapes.extraLarge,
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
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                                .padding(horizontal = 14.dp, vertical = 10.dp),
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
        shape = ExpressiveTheme.shapes.largeIncreased,
        contentPadding = 14.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = ExpressiveTheme.shapes.medium,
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
            Column(modifier = Modifier.weight(1f)) {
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
