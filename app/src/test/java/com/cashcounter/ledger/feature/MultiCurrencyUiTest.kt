package com.cashcounter.ledger.feature

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.cashcounter.ledger.core.designsystem.CashLedgerTheme
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.ui.WindowSizeTier
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import com.cashcounter.ledger.feature.settings.SettingsScreen
import com.cashcounter.ledger.feature.settings.SettingsUiState
import com.cashcounter.ledger.widget.CaisseWidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class MultiCurrencyUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settingsCurrencySelector_switchesBetweenInrUsdGbpEur_andGuardsRupeeWordsToInrOnly() {
        var settings by mutableStateOf(UserSettings(currencyCode = "INR", wordsLanguage = WordsLanguage.EN_IN))

        composeRule.setContent {
            val activeCurrency = settings.currency
            CashLedgerTheme(themeMode = "LIGHT", compactDensity = false) {
                SettingsScreen(
                    state = SettingsUiState(settings = settings, currency = activeCurrency),
                    windowTier = WindowSizeTier.COMPACT,
                    listState = rememberLazyListState(),
                    showWipeConfirm = false,
                    onThemeModeChange = {},
                    onCompactDensityChange = {},
                    onShopNameChange = {},
                    onCurrencyChange = { code ->
                        val resolved = Currencies.byCode(code)
                        val nextLang = when {
                            resolved.code != Currencies.INR.code -> WordsLanguage.EN_INTL
                            settings.currencyCode != Currencies.INR.code && settings.wordsLanguage == WordsLanguage.EN_INTL -> WordsLanguage.EN_IN
                            else -> settings.wordsLanguage
                        }
                        settings = settings.copy(currencyCode = resolved.code, wordsLanguage = nextLang)
                    },
                    onShowCoinsChange = {},
                    onHapticsEnabledChange = {},
                    onKeepScreenAwakeChange = {},
                    onConfirmBeforeClearChange = {},
                    onAutoDetectShiftChange = {},
                    onDefaultGstChange = {},
                    onWordsLanguageChange = { settings = settings.copy(wordsLanguage = it) },
                    onPrivacyScreenChange = {},
                    onAppLockChange = {},
                    onBackupReminderDaysChange = {},
                    onExportCashPdf = {},
                    onExportCsv = {},
                    onExportCalcPdf = {},
                    onExportBackup = {},
                    onRestoreBackup = {},
                    onRequestWipe = {},
                    onDismissWipe = {},
                    onConfirmWipe = {},
                    onCheckForUpdates = {},
                    onDownloadUpdate = {},
                    onInstallUpdate = {},
                )
            }
        }
        composeRule.waitForIdle()

        // Scroll to Counter & Calculator section.
        composeRule.onNodeWithTag("settings_list").performScrollToKey("settings_counter_calc")
        composeRule.waitForIdle()

        // All 4 currencies are visible with updated coin subtitles and denomination summary.
        composeRule.onNodeWithText("₹1 to ₹20").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_inr").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_usd").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_gbp").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_eur").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_denominations_summary").performScrollTo().assertIsDisplayed()

        // Switch to US Dollar ($ USD).
        composeRule.onNodeWithTag("settings_currency_usd").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("USD", settings.currencyCode)
        assertEquals(WordsLanguage.EN_INTL, settings.wordsLanguage)
        composeRule.onNodeWithTag("settings_words_intl_currency_note").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("English (International) · Dollars").assertIsDisplayed()
        composeRule.onNodeWithText("*Valid legal tender, but rarely seen in everyday circulation.").performScrollTo().assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("indian rupee only", substring = true, ignoreCase = true)
                .fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("settings_show_coins_switch").performScrollTo()
        composeRule.onNodeWithText("1¢ to $1*").assertIsDisplayed()

        // Switch to British Pound (£ GBP).
        composeRule.onNodeWithTag("settings_currency_gbp").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("GBP", settings.currencyCode)
        composeRule.onNodeWithTag("settings_words_intl_currency_note").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("English (International) · Pounds").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_show_coins_switch").performScrollTo()
        composeRule.onNodeWithText("1p to £2").assertIsDisplayed()

        // Switch to Euro (€ EUR).
        composeRule.onNodeWithTag("settings_currency_eur").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("EUR", settings.currencyCode)
        composeRule.onNodeWithTag("settings_words_intl_currency_note").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("English (International) · Euros").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_currency_denominations_summary").performScrollTo().assertIsDisplayed()
        assertEquals(
            0,
            composeRule.onAllNodesWithText("€500", substring = true).fetchSemanticsNodes().size,
        )
        composeRule.onNodeWithTag("settings_show_coins_switch").performScrollTo()
        composeRule.onNodeWithText("1c to €2").assertIsDisplayed()

        // Switch back to Indian Rupee (₹ INR) -> restores English (Indian) and hides the non-INR note.
        composeRule.onNodeWithTag("settings_currency_inr").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("INR", settings.currencyCode)
        assertEquals(WordsLanguage.EN_IN, settings.wordsLanguage)
        assertEquals(0, composeRule.onAllNodesWithTag("settings_words_intl_currency_note").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag("settings_show_coins_switch").performScrollTo()
        composeRule.onNodeWithText("₹1 to ₹20").assertIsDisplayed()

        // Zero technical storage jargon displayed.
        for (term in listOf("SQLite", "SQLCipher", "AES-256", "Keystore", "Encrypted")) {
            assertEquals(
                0,
                composeRule.onAllNodesWithText(term, substring = true, ignoreCase = true)
                    .fetchSemanticsNodes().size,
            )
        }
    }

    @Test
    fun multiCurrencyExportsReceiptsWidgetAndBackup_preserveCurrencyAndNeverLeakRupees() {
        val usdRecord = CashCountRecord(
            id = 1L,
            timestamp = 1_700_000_000_000L,
            currencyCode = "USD",
            counts = mapOf("N100" to BigInteger.valueOf(12), "N20" to BigInteger.valueOf(5)),
            cashTotal = BigInteger.valueOf(1_300L),
            grandTotal = BigInteger.valueOf(1_300L),
            totalPieces = BigInteger.valueOf(17L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Broadway Coffee",
        )
        val gbpRecord = CashCountRecord(
            id = 2L,
            timestamp = 1_700_000_001_000L,
            currencyCode = "GBP",
            counts = mapOf("N50" to BigInteger.valueOf(4), "C2" to BigInteger.valueOf(5)),
            cashTotal = BigInteger.valueOf(210L),
            grandTotal = BigInteger.valueOf(210L),
            totalPieces = BigInteger.valueOf(9L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Soho Bakery",
        )
        val eurRecord = CashCountRecord(
            id = 3L,
            timestamp = 1_700_000_002_000L,
            currencyCode = "EUR",
            counts = mapOf("N200" to BigInteger.valueOf(3), "C1" to BigInteger.valueOf(1)),
            cashTotal = BigInteger.valueOf(601L),
            grandTotal = BigInteger.valueOf(601L),
            totalPieces = BigInteger.valueOf(4L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Berlin Books",
        )

        // Receipts
        val usdSlip = ReceiptFormatter.formatCashSlip(usdRecord, WordsLanguage.EN_IN)
        assertTrue(usdSlip.contains("$1,300"))
        assertTrue(usdSlip.contains("One Thousand Three Hundred Dollars Only"))
        assertFalse(usdSlip.contains("Rupee", ignoreCase = true))

        val gbpSlip = ReceiptFormatter.formatCashSlip(gbpRecord, WordsLanguage.EN_IN)
        assertTrue(gbpSlip.contains("£210"))
        assertTrue(gbpSlip.contains("Two Hundred Ten Pounds Only"))
        assertFalse(gbpSlip.contains("Rupee", ignoreCase = true))

        val eurSlip = ReceiptFormatter.formatCashSlip(eurRecord, WordsLanguage.EN_IN)
        assertTrue(eurSlip.contains("€601"))
        assertTrue(eurSlip.contains("Six Hundred One Euros Only"))
        assertFalse(eurSlip.contains("Rupee", ignoreCase = true))

        // INR + EN_INTL omits Rupee/Rupees; INR + EN_IN includes Rupees
        assertEquals("One Thousand Only", NumberToWordsConverter.convert(1_000L, Currencies.INR, WordsLanguage.EN_INTL))
        assertEquals("One Thousand Rupees Only", NumberToWordsConverter.convert(1_000L, Currencies.INR, WordsLanguage.EN_IN))

        // CSV single non-INR currency & mixed currencies
        val usdCsv = HistoryCsvExporter.exportToCsv(listOf(usdRecord))
        assertTrue(usdCsv.contains("Cash_Total_USD"))
        assertTrue(usdCsv.contains("USD_100_Note"))
        val mixedCsv = HistoryCsvExporter.exportToCsv(listOf(usdRecord, gbpRecord, eurRecord))
        assertTrue(mixedCsv.contains(",Currency,"))
        assertTrue(mixedCsv.contains(",USD,"))
        assertTrue(mixedCsv.contains(",GBP,"))
        assertTrue(mixedCsv.contains(",EUR,"))

        // PDF exports for GBP & EUR succeed cleanly
        val pdfBytes = ByteArrayOutputStream().use { out ->
            assertTrue(CashSlipPdfExporter.exportSingleSlipToPdf(gbpRecord, WordsLanguage.EN_INTL, out))
            out.toByteArray()
        }
        assertEquals("%PDF-", String(pdfBytes, 0, 5, Charsets.US_ASCII))

        // Widget snapshots respect active currency & record currency
        val emptyGbpWidget = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(currencyCode = "GBP"),
            latestRecord = null,
            totalSlips = 0,
        )
        assertEquals("£0", emptyGbpWidget.totalDisplay)

        val eurWidget = CaisseWidgetUpdater.buildSnapshot(
            settings = UserSettings(currencyCode = "EUR"),
            latestRecord = eurRecord,
            totalSlips = 1,
        )
        assertEquals("€601", eurWidget.totalDisplay)

        // Backup round-trip preserves currencyCode in both settings and records
        val encoded = BackupCodec.encodeChecked(
            cashCounts = listOf(usdRecord, gbpRecord, eurRecord),
            calculations = emptyList(),
            portableSettings = PortableSettings.fromUserSettings(
                UserSettings(currencyCode = "GBP", wordsLanguage = WordsLanguage.EN_INTL),
            ),
        ) as BackupEncodeResult.Success
        val decoded = BackupCodec.decode(encoded.jsonContent.toByteArray(Charsets.UTF_8)) as BackupImportResult.Success
        assertEquals("GBP", decoded.bundle.portableSettings?.currencyCode)
        assertEquals(listOf("USD", "GBP", "EUR"), decoded.bundle.cashCounts.map { it.currencyCode })
    }
}
