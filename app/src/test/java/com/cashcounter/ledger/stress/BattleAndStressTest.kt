package com.cashcounter.ledger.stress

import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.calculator.math.CalculatorEngine
import com.cashcounter.ledger.domain.counter.math.CountCodec
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import com.cashcounter.ledger.domain.history.AnalyticsRange
import com.cashcounter.ledger.domain.history.HistoryAnalyticsEngine
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import java.math.BigDecimal
import java.math.BigInteger
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Production battle, fuzz, extreme-scale, adversarial, and concurrency stress tests
 * validating Caisse's financial kernels under heavy real-world load.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BattleAndStressTest {

    @Test
    fun fuzz_countCodecRoundTripAndExactMinorTotals_10000Cycles() {
        val rng = Random(42L)
        for (cycle in 0 until 10_000) {
            val currency = Currencies.all[cycle % Currencies.all.size]
            val denoms = currency.denominations
            val counts = LinkedHashMap<String, BigInteger>()
            var expectedMinor = BigInteger.ZERO
            var expectedPieces = BigInteger.ZERO

            for (spec in denoms) {
                val qty = if (rng.nextBoolean()) {
                    BigInteger.valueOf(rng.nextInt(5_000).toLong())
                } else {
                    BigInteger.ZERO
                }
                if (qty.signum() > 0) {
                    counts[spec.id] = qty
                    expectedMinor = expectedMinor.add(spec.subtotalMinor(qty))
                    expectedPieces = expectedPieces.add(qty)
                }
            }

            val encoded = CountCodec.encodeCounts(counts)
            val decoded = CountCodec.decodeCounts(encoded)
            assertEquals("Round-trip mismatch at cycle $cycle for ${currency.code}", counts, decoded)

            val (actualMinor, actualPieces) = CountCodec.computeTotalsMinor(decoded)
            assertEquals("Minor total mismatch at cycle $cycle", expectedMinor, actualMinor)
            assertEquals("Piece count mismatch at cycle $cycle", expectedPieces, actualPieces)
            assertTrue(actualMinor.signum() >= 0)
            assertTrue(actualPieces.signum() >= 0)
        }
    }

    @Test
    fun extremeScale_hundredDigitCountsAndWordsAllLanguages() {
        val hugeQty = BigInteger("9" + "0".repeat(95))
        for (currency in Currencies.all) {
            val topDenom = currency.denominations.first()
            val counts = mapOf(topDenom.id to hugeQty)
            val (totalMinor, pieces) = CountCodec.computeTotalsMinor(counts)
            assertEquals(hugeQty, pieces)
            assertEquals(topDenom.subtotalMinor(hugeQty), totalMinor)

            val formatted = CurrencyFormatter.formatMinorUnits(totalMinor, currency, currency.useIndianGrouping)
            assertTrue(formatted.startsWith(currency.symbol))
            assertTrue(formatted.length > 90)

            for (lang in WordsLanguage.entries) {
                val words = NumberToWordsConverter.convertMinorUnits(totalMinor, currency, lang)
                assertTrue("Words should be non-blank for ${currency.code}/$lang", words.isNotBlank())
            }
        }
    }

    @Test
    fun countCodec_adversarialMalformedInputsNeverCrash() {
        val badInputs = listOf(
            "",
            "   ",
            ",,,",
            "INVALID",
            "N500:-10,N100:abc,:::,,P25:9999999999999999999999999999999",
            "N500:0,C1:0",
            "N500:" + "9".repeat(500),
            "\u0000\n\r\t",
            "N500:12,N500:5",
        )
        for (raw in badInputs) {
            val decoded = CountCodec.decodeCounts(raw)
            for ((_, qty) in decoded) {
                assertTrue("Decoded qty must be positive for '$raw'", qty.signum() > 0)
            }
            val (minor, pieces) = CountCodec.computeTotalsMinor(decoded)
            assertTrue(minor.signum() >= 0)
            assertTrue(pieces.signum() >= 0)
        }
    }

    @Test
    fun calculator_adversarialStressExpressions() {
        val adversarial = listOf(
            "",
            "   ",
            "1/0",
            "(((())))",
            "1+++++2",
            ".....",
            "1e999999",
            "(".repeat(220) + "1" + ")".repeat(220),
            "1+".repeat(400) + "1",
            "99999999999999999999999999999*99999999999999999999999999999",
            "1000+18%+5%-12%",
            "500*0.00000001",
            "100%-",
            "abc+def",
        )
        for (expr in adversarial) {
            val res = CalculatorEngine.evaluate(expr)
            assertNotNull(res)
        }

        // Exact smart percentage & reverse GST invariants across common tax slabs
        val gstSlabs = listOf(5, 12, 18, 28)
        for (rate in gstSlabs) {
            val base = BigDecimal("10000.00")
            val addRes = CalculatorEngine.evaluate("10000+$rate%")
            assertTrue(addRes is CalculatorEngine.EvalResult.Value)
            val gross = (addRes as CalculatorEngine.EvalResult.Value).number
            val reversed = CalculatorEngine.computeReverseGst(gross, rate)
            assertNotNull(reversed)
            val diff = reversed!!.baseAmount.subtract(base).abs()
            assertTrue("Reverse GST drift $diff for rate $rate%", diff <= BigDecimal("0.02"))
        }

        // Discount clamping safety
        assertEquals(BigDecimal.ZERO.compareTo(CalculatorEngine.computeDiscount(BigDecimal("100"), 150)), 0)
        assertEquals(BigDecimal("100").compareTo(CalculatorEngine.computeDiscount(BigDecimal("100"), -25)), 0)
    }

    @Test
    fun analytics_volumeStress_5000SlipsExactAggregates() {
        val now = 1_767_225_600_000L // 2026-01-01T00:00:00Z
        val dayMs = 86_400_000L
        var expectedIn = BigInteger.ZERO
        var expectedOut = BigInteger.ZERO
        var expectedUpi = BigInteger.ZERO
        var expectedCard = BigInteger.ZERO
        var expectedBank = BigInteger.ZERO

        val records = ArrayList<CashCountRecord>(5_000)
        for (i in 0 until 5_000) {
            val flow = when (i % 5) {
                0 -> CashFlowType.CASH_OUT
                4 -> CashFlowType.COUNT_ONLY
                else -> CashFlowType.CASH_IN
            }
            val amt = BigInteger.valueOf((i % 20 + 1) * 500L)
            val upi = BigInteger.valueOf((i % 7) * 100L)
            val card = BigInteger.valueOf((i % 3) * 50L)
            val bank = BigInteger.valueOf((i % 4) * 200L)
            when (flow) {
                CashFlowType.CASH_IN -> expectedIn = expectedIn.add(amt)
                CashFlowType.CASH_OUT -> expectedOut = expectedOut.add(amt)
                CashFlowType.COUNT_ONLY -> Unit
            }
            expectedUpi = expectedUpi.add(upi)
            expectedCard = expectedCard.add(card)
            expectedBank = expectedBank.add(bank)

            records.add(
                CashCountRecord(
                    id = i.toLong() + 1L,
                    currencyCode = "INR",
                    counts = mapOf("N500" to BigInteger.valueOf((i % 20 + 1).toLong())),
                    cashTotal = amt,
                    grandTotal = amt.add(upi).add(card).add(bank),
                    totalPieces = BigInteger.valueOf((i % 20 + 1).toLong()),
                    flowType = flow,
                    timestamp = now - (i % 730) * dayMs,
                    upiAmount = upi,
                    cardAmount = card,
                    bankAmount = bank,
                ),
            )
        }

        val startNs = System.nanoTime()
        for (range in AnalyticsRange.entries) {
            val snapshot = HistoryAnalyticsEngine.analyzeForRange(range, records, nowMillis = now)
            assertTrue(snapshot.trendBuckets.isNotEmpty() || range == AnalyticsRange.ALL_TIME)
        }
        val allSnap = HistoryAnalyticsEngine.analyze(records)
        val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs)

        assertEquals(expectedIn, allSnap.totalCashIn)
        assertEquals(expectedOut, allSnap.totalCashOut)
        assertEquals(expectedIn.subtract(expectedOut), allSnap.netCashFlow)
        assertEquals(expectedUpi, allSnap.totalUpi)
        assertEquals(expectedCard, allSnap.totalCard)
        assertEquals(expectedBank, allSnap.totalBank)
        assertTrue("5,000-slip multi-range analytics took too long: ${elapsedMs}ms", elapsedMs < 10_000L)
    }

    @Test
    fun backupCodec_tamperTruncationAndSchemaV1Rejected() {
        val sample = CashCountRecord(
            id = 1L,
            counts = mapOf("N500" to BigInteger.valueOf(4L)),
            cashTotal = BigInteger.valueOf(2_000L),
            grandTotal = BigInteger.valueOf(2_000L),
            totalPieces = BigInteger.valueOf(4L),
            flowType = CashFlowType.CASH_IN,
            timestamp = 1_760_000_000_000L,
        )
        val passphrase = "strong-test-passphrase!".toCharArray()
        val encoded = BackupCodec.encodeEncryptedChecked(
            cashCounts = listOf(sample),
            calculations = emptyList(),
            portableSettings = PortableSettings.fromUserSettings(UserSettings()),
            passphrase = passphrase,
        )
        assertTrue(encoded is BackupEncodeResult.Success)
        val json = (encoded as BackupEncodeResult.Success).jsonContent
        val jsonBytes = json.toByteArray(Charsets.UTF_8)

        // Valid decode succeeds
        val ok = BackupCodec.decode(jsonBytes, "strong-test-passphrase!".toCharArray())
        assertTrue(ok is BackupImportResult.Success)

        // Wrong passphrase fails closed
        val wrong = BackupCodec.decode(jsonBytes, "wrong-passphrase-123".toCharArray())
        assertTrue(wrong is BackupImportResult.Error)

        // Missing passphrase prompts safely
        val missing = BackupCodec.decode(jsonBytes, null)
        assertTrue(missing is BackupImportResult.PassphraseRequired)

        // Truncated payload rejected
        val truncated = BackupCodec.decode(
            json.take(json.length / 2).toByteArray(Charsets.UTF_8),
            "strong-test-passphrase!".toCharArray(),
        )
        assertTrue(truncated is BackupImportResult.Error)

        // Oversized payload rejected before JSON parsing
        val oversized = ByteArray(BackupCodec.MAX_BACKUP_BYTES + 128) { 'x'.code.toByte() }
        val bomb = BackupCodec.decode(oversized, null)
        assertTrue(bomb is BackupImportResult.Error)

        // Retired schema v1 rejected
        val v1 = """{"format":"caisse-backup","schemaVersion":1,"records":[],"calcHistory":[]}"""
        val v1Res = BackupCodec.decode(v1.toByteArray(Charsets.UTF_8), null)
        assertTrue(v1Res is BackupImportResult.Error)

        // Tampered JSON byte fails closed
        val mutated = json.replace("\"schemaVersion\":3", "\"schemaVersion\":3 ")
        assertFalse(mutated.isEmpty())
        val tampered = if (json.contains("a")) json.replaceFirst("a", "b") else json.replaceFirst("b", "a")
        val tamperRes = BackupCodec.decode(
            tampered.toByteArray(Charsets.UTF_8),
            "strong-test-passphrase!".toCharArray(),
        )
        assertTrue("Tampered encrypted backup must fail closed", tamperRes is BackupImportResult.Error)
    }

    @Test
    fun currencyFormatter_multithreadedLruBoundHolds() {
        CurrencyFormatter.clearCacheForTest()
        val threads = 8
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val tasks = (0 until threads).map { t ->
                Callable {
                    for (i in 0 until 2_000) {
                        val value = (t * 100_000L) + i + 1_000L
                        val outIn = CurrencyFormatter.formatDigits(value, indianGrouping = true)
                        val outIntl = CurrencyFormatter.formatDigits(value, indianGrouping = false)
                        assertTrue(outIn.isNotEmpty() && outIntl.isNotEmpty())
                    }
                    true
                }
            }
            val results = pool.invokeAll(tasks)
            for (f in results) {
                assertTrue(f.get(15, TimeUnit.SECONDS))
            }
            val size = CurrencyFormatter.cacheSizeForTest()
            assertTrue("LRU cache exceeded 128 entries: $size", size <= 128)
        } finally {
            pool.shutdownNow()
        }
    }
}
