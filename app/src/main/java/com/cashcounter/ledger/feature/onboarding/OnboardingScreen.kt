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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cashcounter.ledger.R
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.designsystem.CaisseIcons
import com.cashcounter.ledger.core.designsystem.ExpressiveConnectedButtonGroup
import com.cashcounter.ledger.core.designsystem.ExpressiveCookieBadge
import com.cashcounter.ledger.core.designsystem.ExpressiveMorphButton
import com.cashcounter.ledger.core.designsystem.ExpressiveSegmentedListSurface
import com.cashcounter.ledger.core.designsystem.ExpressiveTheme
import com.cashcounter.ledger.core.designsystem.GoogleSansFlexNumeric
import com.cashcounter.ledger.core.designsystem.HapticStyle
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.CaisseHaptics
import com.cashcounter.ledger.core.ui.LedgerCard
import com.cashcounter.ledger.core.ui.LocalHapticsEnabled
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.math.BigInteger
import kotlinx.coroutines.launch

private val HeroCardShape = RoundedCornerShape(20.dp)
private val FeatureCardShape = RoundedCornerShape(16.dp)
private val IconBadgeShape = RoundedCornerShape(12.dp)
private val BrandChipShape = RoundedCornerShape(12.dp)
private val IndicatorBarShape = RoundedCornerShape(8.dp)
private val SampleMinorAmount = BigInteger.valueOf(1_250_000L) // 12,500.00 major units

/**
 * Polished Material 3 Expressive onboarding flow aligned with Caisse's warm cream
 * light theme and OLED obsidian dark theme (signature lime, mint, and amber accents).
 * Uses unified [CaisseIcons] (zero Material Icons dependency), 48dp minimum touch
 * targets, safe-area insets, and instant Battery Saver motion snapping.
 */
@Composable
fun OnboardingScreen(
    themeMode: String,
    wordsLanguage: WordsLanguage,
    onSelectThemeMode: (String) -> Unit,
    onSelectWordsLanguage: (WordsLanguage) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    currencyCode: String = Currencies.INR.code,
    onSelectCurrency: (String) -> Unit = {},
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val motion = ExpressiveTheme.motion
    val palette = ExpressiveTheme.palette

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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: brand mark + 48dp Skip action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = BrandChipShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_caisse_logo),
                            contentDescription = "Caisse logo",
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Caisse",
                            style = ExpressiveTheme.typography.editorialBrand.copy(fontSize = 18.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                TextButton(
                    onClick = {
                        CaisseHaptics.click(view, hapticsEnabled)
                        onComplete()
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("onboarding_skip"),
                ) {
                    Text(
                        text = "Skip",
                        style = ExpressiveTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    0 -> OnboardingCounterPage(activeCurrency = Currencies.byCode(currencyCode))
                    1 -> OnboardingPrivacyPage()
                    else -> OnboardingPersonalizePage(
                        themeMode = themeMode,
                        currencyCode = currencyCode,
                        wordsLanguage = wordsLanguage,
                        onSelectThemeMode = onSelectThemeMode,
                        onSelectCurrency = onSelectCurrency,
                        onSelectWordsLanguage = onSelectWordsLanguage,
                    )
                }
            }

            // Crisp pill indicators (snaps instantly in Battery Saver)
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
                            palette.heroCardFg
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        animationSpec = motion.fastEffectsSpec(),
                        label = "onboard_dot_c_$idx",
                    )
                    val activeFill = if (isCurrent && !palette.isDark) palette.calc.limeFill else color
                    Surface(
                        shape = IndicatorBarShape,
                        color = if (isCurrent && palette.isDark) palette.calc.limeFill else activeFill,
                        border = if (isCurrent && !palette.isDark) {
                            BorderStroke(1.dp, palette.heroCardFg.copy(alpha = 0.25f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .width(width)
                            .height(8.dp),
                    ) {}
                }
            }

            // Primary CTA using signature high-contrast lime fill on both light & dark themes
            val isLastPage = pagerState.currentPage == 2
            ExpressiveMorphButton(
                onClick = {
                    if (isLastPage) {
                        onComplete()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                hapticStyle = if (isLastPage) HapticStyle.CONFIRM else HapticStyle.CLICK,
                containerColor = palette.calc.limeFill,
                contentColor = palette.heroCardFg,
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
                    imageVector = if (isLastPage) CaisseIcons.Check else CaisseIcons.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun OnboardingCounterPage(activeCurrency: CurrencyConfig) {
    val palette = ExpressiveTheme.palette
    val sampleFormatted = remember(activeCurrency.code) {
        CurrencyFormatter.formatMinorUnits(SampleMinorAmount, activeCurrency, activeCurrency.useIndianGrouping)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = HeroCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (palette.isDark) {
                    palette.calc.limeFill.copy(alpha = 0.35f)
                } else {
                    palette.heroCardFg.copy(alpha = 0.14f)
                },
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Multi-currency mini register preview pill row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Currencies.all.forEach { cfg ->
                        val isActive = cfg.code == activeCurrency.code
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isActive) {
                                palette.heroPillBg
                            } else {
                                palette.heroCardFg.copy(alpha = if (palette.isDark) 0.12f else 0.08f)
                            },
                        ) {
                            Text(
                                text = "${cfg.symbol} ${cfg.code}",
                                style = ExpressiveTheme.typography.labelSmallEmphasized,
                                color = palette.heroCardFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Sample live balance readout
                Text(
                    text = sampleFormatted,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = GoogleSansFlexNumeric,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                    ),
                    color = palette.heroAmountColor,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = "Every Note Accounted For",
                    style = ExpressiveTheme.typography.editorialHeadlineItalic.copy(fontSize = 22.sp),
                    color = palette.heroCardFg,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "Count banknotes and coins across INR, USD, GBP, and EUR with instant totals, rolling digits, and live amount in words.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.heroCardFg.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.TouchApp,
            title = "Speed-Tuned Bundle Steppers",
            subtitle = "Switch between ±1, +10, +50, and +100, hold to accelerate, or type any count directly.",
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.CalculateFilled,
            title = "Exact Cash & GST Calculator",
            subtitle = "Compute totals, GST, or rounding with decimal precision and push targets straight to your till.",
            badgeBg = MaterialTheme.colorScheme.tertiaryContainer,
            badgeFg = MaterialTheme.colorScheme.onTertiaryContainer,
        )
    }
}

@Composable
private fun OnboardingPrivacyPage() {
    val palette = ExpressiveTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ExpressiveCookieBadge(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            shape = ExpressiveTheme.shapes.cookie12,
            modifier = Modifier.size(80.dp),
        ) {
            Icon(
                imageVector = CaisseIcons.Lock,
                contentDescription = "Private on-device storage",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Private & Offline",
            style = ExpressiveTheme.typography.editorialHeadlineItalic,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Your cash slips never leave your phone unless you export or back them up yourself.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(modifier = Modifier.height(18.dp))

        FeatureHighlightRow(
            icon = CaisseIcons.Security,
            title = "Locked on Your Device",
            subtitle = "Optional biometric lock, privacy screen, and zero ads, tracking, or accounts.",
            badgeBg = MaterialTheme.colorScheme.primaryContainer,
            badgeFg = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.SaveAlt,
            title = "Passphrase-Protected Backups",
            subtitle = "Save portable .caisse backups with safe preview confirmation before restoring.",
            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
            badgeFg = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.height(10.dp))
        FeatureHighlightRow(
            icon = CaisseIcons.Download,
            title = "Clean PDF & CSV Reports",
            subtitle = "Export individual slips, calculation history, and period audits with zero storage permissions.",
            badgeBg = palette.coinsTotalBg,
            badgeFg = palette.coinsTotalFg,
        )
    }
}

@Composable
private fun OnboardingPersonalizePage(
    themeMode: String,
    currencyCode: String,
    wordsLanguage: WordsLanguage,
    onSelectThemeMode: (String) -> Unit,
    onSelectCurrency: (String) -> Unit,
    onSelectWordsLanguage: (WordsLanguage) -> Unit,
) {
    val activeCurrency = Currencies.byCode(currencyCode)
    val isInr = activeCurrency.code == Currencies.INR.code
    val palette = ExpressiveTheme.palette
    val previewWords = remember(activeCurrency.code, wordsLanguage) {
        NumberToWordsConverter.convertMinorUnits(SampleMinorAmount, activeCurrency, wordsLanguage)
    }
    val previewAmount = remember(activeCurrency.code) {
        CurrencyFormatter.formatMinorUnits(SampleMinorAmount, activeCurrency, activeCurrency.useIndianGrouping)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            ExpressiveCookieBadge(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                shape = IconBadgeShape,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = CaisseIcons.Palette,
                    contentDescription = "Personalize Caisse",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Tailor Your Register",
                    style = ExpressiveTheme.typography.editorialHeadlineItalic.copy(fontSize = 24.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "You can adjust these anytime in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Live preview card updating immediately on currency / theme / language selection
        Surface(
            shape = FeatureCardShape,
            color = palette.heroCardBg,
            border = BorderStroke(
                1.dp,
                if (palette.isDark) palette.calc.limeFill.copy(alpha = 0.28f) else palette.heroCardFg.copy(alpha = 0.14f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "LIVE PREVIEW • ${activeCurrency.displayName.uppercase()}",
                    style = ExpressiveTheme.typography.labelSmallEmphasized,
                    color = palette.heroCardFg.copy(alpha = 0.72f),
                )
                Text(
                    text = previewAmount,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = GoogleSansFlexNumeric,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.heroAmountColor,
                )
                Text(
                    text = previewWords,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.heroCardFg.copy(alpha = 0.85f),
                )
            }
        }

        LedgerCard(
            modifier = Modifier.fillMaxWidth(),
            shape = FeatureCardShape,
            contentPadding = 16.dp,
        ) {
            Text(
                text = "Appearance",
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
                text = "Primary Currency",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            ExpressiveConnectedButtonGroup(
                options = Currencies.all.map { it.code },
                selected = activeCurrency.code,
                labelOf = { code ->
                    val cfg = Currencies.byCode(code)
                    "${cfg.symbol} ${cfg.code}"
                },
                onSelect = onSelectCurrency,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                itemTestTag = { "onboarding_currency_${it.lowercase()}" },
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Amount in Words",
                style = ExpressiveTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (isInr) {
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
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("onboarding_lang_${lang.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        imageVector = CaisseIcons.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = IconBadgeShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_words_intl_note"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "English (International) · ${activeCurrency.unitName}",
                            style = ExpressiveTheme.typography.bodyMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Short-scale Thousand, Million & Billion formatting for ${activeCurrency.displayName} (${activeCurrency.symbol}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
    badgeBg: Color,
    badgeFg: Color,
) {
    LedgerCard(
        modifier = Modifier.fillMaxWidth(),
        shape = FeatureCardShape,
        contentPadding = 14.dp,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = IconBadgeShape,
                color = badgeBg,
                modifier = Modifier.size(44.dp),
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
