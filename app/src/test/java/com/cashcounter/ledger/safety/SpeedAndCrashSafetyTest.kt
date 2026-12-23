package com.cashcounter.ledger.safety

import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.safety.CaisseCrashShield
import com.cashcounter.ledger.core.safety.EmergencyDraftStore
import com.cashcounter.ledger.feature.counter.CashCounterUiState
import java.io.File
import java.math.BigInteger
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SpeedAndCrashSafetyTest {

    @Test
    fun allFourCurrencies_shareCachedDefaultRowLists() {
        for (currency in Currencies.all) {
            val notesA = CashCounterUiState.defaultNoteRows(currency)
            val notesB = CashCounterUiState.defaultNoteRows(currency)
            val coinsA = CashCounterUiState.defaultCoinRows(currency)
            val coinsB = CashCounterUiState.defaultCoinRows(currency)
            assertSame("Expected cached notes for ${currency.code}", notesA, notesB)
            assertSame("Expected cached coins for ${currency.code}", coinsA, coinsB)
        }
    }

    @Test
    fun currencyFormatter_zeroSubstringGroupingExactAcrossLengths() {
        CurrencyFormatter.clearCacheForTest()
        assertEquals("0", CurrencyFormatter.formatDigits("0", indianGrouping = true))
        assertEquals("999", CurrencyFormatter.formatDigits("999", indianGrouping = true))
        assertEquals("1,000", CurrencyFormatter.formatDigits("1000", indianGrouping = true))
        assertEquals("1,000", CurrencyFormatter.formatDigits("1000", indianGrouping = false))
        assertEquals("12,345", CurrencyFormatter.formatDigits("12345", indianGrouping = true))
        assertEquals("12,345", CurrencyFormatter.formatDigits("12345", indianGrouping = false))
        assertEquals("1,23,456", CurrencyFormatter.formatDigits("123456", indianGrouping = true))
        assertEquals("123,456", CurrencyFormatter.formatDigits("123456", indianGrouping = false))
        assertEquals("12,34,56,789", CurrencyFormatter.formatDigits("123456789", indianGrouping = true))
        assertEquals("123,456,789", CurrencyFormatter.formatDigits("123456789", indianGrouping = false))
        // Repeated call hits LRU cache identically
        assertEquals("12,34,56,789", CurrencyFormatter.formatDigits("123456789", indianGrouping = true))
    }

    @Test
    fun emergencyDraftStore_roundTripExpiryMalformedAndOversizeSafety() {
        val dir = Files.createTempDirectory("caisse_emergency_test").toFile()
        try {
            val now = 1_767_225_600_000L
            val draft = EmergencyDraftStore.CounterEmergencyDraft(
                counts = mapOf("N500" to BigInteger.valueOf(7L), "N100" to BigInteger.valueOf(3L)),
                flowType = CashFlowType.CASH_OUT,
                shiftTag = ShiftTag.MORNING,
                partyName = "Apex Traders",
                remark = "Counter handover",
                expectedAmountText = "4000",
            )
            val json = EmergencyDraftStore.encodeSnapshot(
                counter = draft,
                calculatorExpression = "1500+18%",
                savedAtMillis = now,
            )
            assertTrue(EmergencyDraftStore.writeRaw(dir, json))

            val readCounter = EmergencyDraftStore.readCounterFromDirForTest(dir, nowMillis = now + 5_000L)
            assertNotNull(readCounter)
            assertEquals(draft.counts, readCounter!!.counts)
            assertEquals(CashFlowType.CASH_OUT, readCounter.flowType)
            assertEquals(ShiftTag.MORNING, readCounter.shiftTag)
            assertEquals("Apex Traders", readCounter.partyName)
            assertEquals("Counter handover", readCounter.remark)
            assertEquals("4000", readCounter.expectedAmountText)
            assertEquals("1500+18%", EmergencyDraftStore.readCalcFromDirForTest(dir, nowMillis = now + 5_000L))

            // Expired snapshot (> 7 days) is ignored and deleted
            val expired = EmergencyDraftStore.readCounterFromDirForTest(dir, nowMillis = now + 8L * 86_400_000L)
            assertNull(expired)
            assertFalse(File(dir, "caisse_emergency_draft.json").exists())

            // Malformed JSON is rejected and cleaned up
            assertTrue(EmergencyDraftStore.writeRaw(dir, "{not valid json"))
            assertNull(EmergencyDraftStore.readCounterFromDirForTest(dir, nowMillis = now))
            assertFalse(File(dir, "caisse_emergency_draft.json").exists())

            // Oversized payload (> 32 KB) is rejected before writing
            assertFalse(EmergencyDraftStore.writeRaw(dir, "x".repeat(40_000)))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun crashShield_gitHubIssueUrlIsValidatedCappedAndSanitized() {
        val diagnostic = """
            Caisse v3.4.0 (API 36) [main]
            Type: IllegalStateException
              at MainActivity.onCreate(:90)
        """.trimIndent()

        val url = CaisseCrashShield.buildGitHubIssueUrl(
            diagnosticSummary = diagnostic,
            repo = "sir-siren/Cassie",
            versionName = "3.4.0",
        )
        assertTrue(url.startsWith("https://github.com/sir-siren/Cassie/issues/new?title="))
        assertTrue(url.contains("IllegalStateException"))
        assertTrue("Issue URL exceeded safe browser limit: ${url.length}", url.length <= 1_800)

        // Malicious repo falls back safely
        val fallbackUrl = CaisseCrashShield.buildGitHubIssueUrl(
            diagnosticSummary = diagnostic,
            repo = "evil.com/phish?x=1",
            versionName = "3.4.0",
        )
        assertTrue(fallbackUrl.startsWith("https://github.com/sir-siren/Cassie/issues/new?"))

        // Very long diagnostic truncates safely without trailing broken % escape
        val hugeUrl = CaisseCrashShield.buildGitHubIssueUrl(
            diagnosticSummary = "Type: RuntimeException\n" + "%!@#".repeat(600),
            repo = "sir-siren/Cassie",
            versionName = "3.4.0",
        )
        assertTrue(hugeUrl.length <= 1_800)
        assertFalse(hugeUrl.endsWith("%"))
    }
}
