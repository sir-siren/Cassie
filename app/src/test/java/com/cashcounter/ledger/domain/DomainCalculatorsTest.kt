package com.cashcounter.ledger.domain

import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.database.EntityMappers
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.calculator.math.CalculatorEngine
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.math.BigDecimal
import java.math.BigInteger

class DomainCalculatorsTest {

    @Test
    fun inrDenominations_separateNotesAndCoinsIncluding10And20CoinsAndExclude2000() {
        assertEquals(
            listOf(Currencies.INR, Currencies.USD, Currencies.GBP, Currencies.EUR),
            Currencies.all,
        )
        assertEquals(Currencies.INR, Currencies.byCode("INR"))
        assertEquals(Currencies.USD, Currencies.byCode("USD"))
        assertEquals(Currencies.GBP, Currencies.byCode("GBP"))
        assertEquals(Currencies.EUR, Currencies.byCode("EUR"))
        assertEquals(Currencies.INR, Currencies.byCode("UNKNOWN"))

        for (currency in Currencies.all) {
            val allIds = currency.denominations.map { it.id }
            assertEquals("Duplicate denom IDs in ${currency.code}", allIds.size, allIds.distinct().size)
        }
        assertFalse("₹2000 note must be removed", Currencies.INR.denominations.any { it.value == 2000L })

        val noteValues = Currencies.INR.notes.map { it.value }
        assertEquals(listOf(500L, 200L, 100L, 50L, 20L, 10L), noteValues)

        val coinValues = Currencies.INR.coins.map { it.value }
        assertEquals(listOf(20L, 10L, 5L, 2L, 1L), coinValues)

        assertEquals(listOf(100L, 50L, 20L, 10L, 5L, 2L, 1L), Currencies.USD.notes.map { it.value })
        assertEquals(listOf(100L, 50L, 25L, 10L, 5L, 1L), Currencies.USD.coins.map { it.minorUnitValue })
        assertEquals(listOf("N2", "C1", "P50"), Currencies.USD.denominations.filter { it.isRare }.map { it.id })
        assertTrue(Currencies.USD.rareNoteFootnote.contains("rarely seen"))

        assertEquals(listOf(50L, 20L, 10L, 5L), Currencies.GBP.notes.map { it.value })
        assertEquals(listOf(200L, 100L, 50L, 20L, 10L, 5L, 2L, 1L), Currencies.GBP.coins.map { it.minorUnitValue })

        assertFalse("Discontinued €500 note must be removed", Currencies.EUR.notes.any { it.value == 500L })
        assertEquals(listOf(200L, 100L, 50L, 20L, 10L, 5L), Currencies.EUR.notes.map { it.value })
        assertEquals(listOf(200L, 100L, 50L, 20L, 10L, 5L, 2L, 1L), Currencies.EUR.coins.map { it.minorUnitValue })

        // Minor-unit formatting & words checks
        assertEquals("$0.75", com.cashcounter.ledger.core.common.CurrencyFormatter.formatMinorUnits(BigInteger.valueOf(75L), Currencies.USD, false))
        assertEquals("£2.01", com.cashcounter.ledger.core.common.CurrencyFormatter.formatMinorUnits(BigInteger.valueOf(201L), Currencies.GBP, false))
        assertEquals("€5", com.cashcounter.ledger.core.common.CurrencyFormatter.formatMinorUnits(BigInteger.valueOf(500L), Currencies.EUR, false))
        assertEquals("Seventy Five Cents Only", NumberToWordsConverter.convertMinorUnits(BigInteger.valueOf(75L), Currencies.USD, WordsLanguage.EN_INTL))
        assertEquals("Two Pounds and One Penny Only", NumberToWordsConverter.convertMinorUnits(BigInteger.valueOf(201L), Currencies.GBP, WordsLanguage.EN_INTL))
        assertEquals("One Euro and Fifty Cents Only", NumberToWordsConverter.convertMinorUnits(BigInteger.valueOf(150L), Currencies.EUR, WordsLanguage.EN_INTL))
    }

    @Test
    fun indianCurrencyFormatting_groupsLargeLakhsCroresAndArbitraryBigIntegersAccurately() {
        assertEquals("₹0", CurrencyFormatter.formatWhole(0L, Currencies.INR))
        assertEquals("₹1,25,450", CurrencyFormatter.formatWhole(125_450L, Currencies.INR))
        assertEquals("₹1,00,00,000", CurrencyFormatter.formatWhole(10_000_000L, Currencies.INR))
        assertEquals("₹2,50,00,000", CurrencyFormatter.formatWhole(50_000L * 500L, Currencies.INR))
        assertEquals("₹49,99,99,500", CurrencyFormatter.formatWhole(999_999L * 500L, Currencies.INR))
        assertEquals("-₹5,000", CurrencyFormatter.formatWhole(-5_000L, Currencies.INR))
        assertEquals("50,000", CurrencyFormatter.formatDigits(50_000L, indianGrouping = true))
        assertEquals("9,99,999", CurrencyFormatter.formatDigits(999_999L, indianGrouping = true))

        // Arbitrary-precision values far exceeding 100,000 notes and Long.MAX_VALUE
        val hugeNotes = BigInteger("100000000000000000000") // 10^20
        val hugeAmount = hugeNotes.multiply(BigInteger.valueOf(500L))
        assertTrue(CurrencyFormatter.formatWhole(hugeAmount, Currencies.INR).startsWith("₹"))
        assertEquals("1,25,00,000", CurrencyFormatter.formatDigits(BigInteger("12500000"), indianGrouping = true))
    }

    @Test
    fun wordsLanguage_includesAllFiveSupportedFormats() {
        assertEquals(
            listOf(
                WordsLanguage.EN_IN,
                WordsLanguage.EN_INTL,
                WordsLanguage.HI,
                WordsLanguage.ML,
                WordsLanguage.TA,
            ),
            WordsLanguage.entries,
        )
        assertTrue(WordsLanguage.HI.displayName.contains("हिन्दी"))
        assertTrue(WordsLanguage.ML.displayName.contains("മലയാളം"))
        assertTrue(WordsLanguage.TA.displayName.contains("தமிழ்"))
        assertTrue(WordsLanguage.EN_INTL.displayName.contains("International"))
    }

    @Test
    fun numberToWords_handlesIndianEnglishInternationalHindiMalayalamTamilAndUnlimitedBigInteger() {
        // 1. Indian English (INR: Rupee / Rupees for English India)
        assertEquals("Zero Rupees", NumberToWordsConverter.convert(0L, Currencies.INR, WordsLanguage.EN_IN))
        assertEquals("One Rupee Only", NumberToWordsConverter.convert(1L, Currencies.INR, WordsLanguage.EN_IN))
        assertEquals(
            "One Lakh Twenty Five Thousand Four Hundred Fifty Rupees Only",
            NumberToWordsConverter.convert(125_450L, Currencies.INR, WordsLanguage.EN_IN),
        )
        assertEquals(
            "Two Crore Fifty Lakh Rupees Only",
            NumberToWordsConverter.convert(25_000_000L, Currencies.INR, WordsLanguage.EN_IN),
        )

        // 2. International English with INR omits "Rupee"/"Rupees" (Rupee is for English India only)
        assertEquals("Zero", NumberToWordsConverter.convert(0L, Currencies.INR, WordsLanguage.EN_INTL))
        assertEquals("One Only", NumberToWordsConverter.convert(1L, Currencies.INR, WordsLanguage.EN_INTL))
        assertEquals(
            "One Hundred Twenty Five Thousand Four Hundred Fifty Only",
            NumberToWordsConverter.convert(125_450L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Million Only",
            NumberToWordsConverter.convert(1_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "Twenty Five Million Only",
            NumberToWordsConverter.convert(25_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Billion Two Hundred Fifty Million Only",
            NumberToWordsConverter.convert(1_250_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Billion Two Hundred Thirty Four Million Five Hundred Sixty Seven Thousand Eight Hundred Ninety Only",
            NumberToWordsConverter.convert(1_234_567_890L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Trillion Only",
            NumberToWordsConverter.convert(1_000_000_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Quadrillion Only",
            NumberToWordsConverter.convert(1_000_000_000_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Quintillion Only",
            NumberToWordsConverter.convert(1_000_000_000_000_000_000L, Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertEquals(
            "One Sextillion Only",
            NumberToWordsConverter.convert(BigInteger("1000000000000000000000"), Currencies.INR, WordsLanguage.EN_INTL),
        )
        assertFalse(WordsLanguage.EN_INTL.usesIndianGrouping)
        assertTrue(WordsLanguage.EN_IN.usesIndianGrouping)
        assertEquals(
            "₹25,000,000",
            CurrencyFormatter.formatWhole(25_000_000L, Currencies.INR, useIndianGrouping = WordsLanguage.EN_INTL.usesIndianGrouping),
        )
        assertEquals(
            "₹1,250,000,000",
            CurrencyFormatter.formatWhole(1_250_000_000L, Currencies.INR, useIndianGrouping = WordsLanguage.EN_INTL.usesIndianGrouping),
        )

        // 2b. US Dollar ($), British Pound (£), and Euro (€) always use International English + their own unit names (never Rupee)
        assertEquals("Zero Dollars", NumberToWordsConverter.convert(0L, Currencies.USD, WordsLanguage.EN_INTL))
        assertEquals("One Dollar Only", NumberToWordsConverter.convert(1L, Currencies.USD, WordsLanguage.EN_INTL))
        assertEquals("Twenty Five Million Dollars Only", NumberToWordsConverter.convert(25_000_000L, Currencies.USD, WordsLanguage.EN_IN))
        assertEquals("Minus Five Hundred Dollars Only", NumberToWordsConverter.convert(-500L, Currencies.USD, WordsLanguage.HI))
        assertEquals("$25,000,000", CurrencyFormatter.formatWhole(25_000_000L, Currencies.USD, useIndianGrouping = false))

        assertEquals("Zero Pounds", NumberToWordsConverter.convert(0L, Currencies.GBP, WordsLanguage.EN_INTL))
        assertEquals("One Pound Only", NumberToWordsConverter.convert(1L, Currencies.GBP, WordsLanguage.EN_IN))
        assertEquals(
            "One Hundred Twenty Five Thousand Four Hundred Fifty Pounds Only",
            NumberToWordsConverter.convert(125_450L, Currencies.GBP, WordsLanguage.ML),
        )
        assertEquals("£1,250,000", CurrencyFormatter.formatWhole(1_250_000L, Currencies.GBP, useIndianGrouping = false))

        assertEquals("Zero Euros", NumberToWordsConverter.convert(0L, Currencies.EUR, WordsLanguage.EN_INTL))
        assertEquals("One Euro Only", NumberToWordsConverter.convert(1L, Currencies.EUR, WordsLanguage.EN_IN))
        assertEquals("One Million Euros Only", NumberToWordsConverter.convert(1_000_000L, Currencies.EUR, WordsLanguage.TA))
        assertEquals("€500,000", CurrencyFormatter.formatWhole(500_000L, Currencies.EUR, useIndianGrouping = false))

        // 3. Hindi
        assertEquals("शून्य रुपये", NumberToWordsConverter.convert(0L, Currencies.INR, WordsLanguage.HI))
        assertEquals(
            "एक हज़ार दो सौ पचास रुपये मात्र",
            NumberToWordsConverter.convert(1_250L, Currencies.INR, WordsLanguage.HI),
        )
        assertEquals(
            "दो करोड़ पचास लाख रुपये मात्र",
            NumberToWordsConverter.convert(25_000_000L, Currencies.INR, WordsLanguage.HI),
        )
        assertTrue(NumberToWordsConverter.convert(-500L, Currencies.INR, WordsLanguage.HI).startsWith("माइनस "))

        // 4. Malayalam
        assertEquals("പൂജ്യം രൂപ", NumberToWordsConverter.convert(0L, Currencies.INR, WordsLanguage.ML))
        val ml1000 = NumberToWordsConverter.convert(1_000L, Currencies.INR, WordsLanguage.ML)
        assertTrue("Expected ആയിരം in '$ml1000'", ml1000.contains("ആയിരം"))
        assertTrue("Expected രൂപ മാത്രം in '$ml1000'", ml1000.endsWith("രൂപ മാത്രം"))

        val ml1250 = NumberToWordsConverter.convert(1_250L, Currencies.INR, WordsLanguage.ML)
        assertTrue("Expected ആയിരത്തി in '$ml1250'", ml1250.contains("ആയിരത്തി"))
        assertTrue("Expected ഇരുന്നൂറ്റി in '$ml1250'", ml1250.contains("ഇരുന്നൂറ്റി"))
        assertTrue("Expected രൂപ മാത്രം in '$ml1250'", ml1250.endsWith("രൂപ മാത്രം"))

        val mlCrore = NumberToWordsConverter.convert(25_000_000L, Currencies.INR, WordsLanguage.ML)
        assertTrue("Expected കോടി in '$mlCrore'", mlCrore.contains("കോടി"))
        assertTrue("Expected ലക്ഷം in '$mlCrore'", mlCrore.contains("ലക്ഷം"))
        assertTrue("Expected മൈനസ് prefix", NumberToWordsConverter.convert(-500L, Currencies.INR, WordsLanguage.ML).startsWith("മൈനസ് "))

        // 5. Tamil
        assertEquals("பூஜ்ஜியம் ரூபாய்", NumberToWordsConverter.convert(0L, Currencies.INR, WordsLanguage.TA))
        val ta1000 = NumberToWordsConverter.convert(1_000L, Currencies.INR, WordsLanguage.TA)
        assertTrue("Expected ஆயிரம் in '$ta1000'", ta1000.contains("ஆயிரம்"))
        assertTrue("Expected ரூபாய் மட்டும் in '$ta1000'", ta1000.endsWith("ரூபாய் மட்டும்"))

        val ta1250 = NumberToWordsConverter.convert(1_250L, Currencies.INR, WordsLanguage.TA)
        assertTrue("Expected ஆயிரத்து in '$ta1250'", ta1250.contains("ஆயிரத்து"))
        assertTrue("Expected இருநூற்று in '$ta1250'", ta1250.contains("இருநூற்று"))
        assertTrue("Expected ரூபாய் மட்டும் in '$ta1250'", ta1250.endsWith("ரூபாய் மட்டும்"))

        val taCrore = NumberToWordsConverter.convert(25_000_000L, Currencies.INR, WordsLanguage.TA)
        assertTrue("Expected கோடி in '$taCrore'", taCrore.contains("கோடி"))
        assertTrue("Expected லட்சம் in '$taCrore'", taCrore.contains("லட்சம்"))
        assertTrue("Expected மைனஸ் prefix", NumberToWordsConverter.convert(-500L, Currencies.INR, WordsLanguage.TA).startsWith("மைனஸ் "))

        // 6. Unlimited BigInteger exceeding Long.MAX_VALUE never throws
        val giant = BigInteger("999999999999999999999999")
        val giantWords = NumberToWordsConverter.convert(giant, Currencies.INR, WordsLanguage.EN_IN)
        assertTrue(giantWords.isNotBlank())
    }

    @Test
    fun calculatorEngine_evaluatesExactBigDecimalAndSmartPercent() {
        val decimalExact = CalculatorEngine.evaluate("0.1+0.2") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("0.3").compareTo(decimalExact.number))

        val precedence = CalculatorEngine.evaluate("10+20×3−4÷2") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("68").compareTo(precedence.number))

        val gstAdd = CalculatorEngine.evaluate("1000+18%") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("1180").compareTo(gstAdd.number))

        val discountSub = CalculatorEngine.evaluate("1000−10%") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("900").compareTo(discountSub.number))

        val percentMul = CalculatorEngine.evaluate("1000×18%") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("180").compareTo(percentMul.number))

        assertEquals(CalculatorEngine.EvalResult.Error, CalculatorEngine.evaluate("10÷0"))
        assertEquals("1,25,450.5", CalculatorEngine.formatResult(BigDecimal("125450.5000"), useIndianGrouping = true))
    }

    @Test
    fun calculatorEngine_deeplyNestedInputReturnsErrorInsteadOfStackOverflow() {
        assertEquals(CalculatorEngine.EvalResult.Error, CalculatorEngine.evaluate("(".repeat(10_000)))
        // Within the 512-char cap but beyond the nesting-depth cap.
        assertEquals(
            CalculatorEngine.EvalResult.Error,
            CalculatorEngine.evaluate("(".repeat(100) + "1" + ")".repeat(100)),
        )
        assertEquals(
            CalculatorEngine.EvalResult.Error,
            CalculatorEngine.evaluate("-".repeat(100) + "1"),
        )
        // Normal and at-cap expressions still evaluate.
        val normal = CalculatorEngine.evaluate("(1+2)×3") as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("9").compareTo(normal.number))
        val atCap = CalculatorEngine.evaluate("(".repeat(64) + "1" + ")".repeat(64)) as CalculatorEngine.EvalResult.Value
        assertEquals(0, BigDecimal("1").compareTo(atCap.number))
    }

    @Test
    fun numberToWords_longMinValueRoutesThroughBigIntegerInsteadOfLongMaxValue() {
        val minViaLong = NumberToWordsConverter.convert(Long.MIN_VALUE, Currencies.INR, WordsLanguage.EN_IN)
        val maxViaLong = NumberToWordsConverter.convert(Long.MAX_VALUE, Currencies.INR, WordsLanguage.EN_IN)
        assertTrue(minViaLong.startsWith("Minus "))
        assertFalse(minViaLong.removePrefix("Minus ") == maxViaLong)
        for (language in WordsLanguage.entries) {
            assertEquals(
                NumberToWordsConverter.convert(BigInteger.valueOf(Long.MIN_VALUE), Currencies.INR, language),
                NumberToWordsConverter.convert(Long.MIN_VALUE, Currencies.INR, language),
            )
        }
    }

    @Test
    fun countsEncodingAndReceiptFormatter_distinguishNotesAndCoinsAndSupportLegacyKeys() {
        val counts = mapOf(
            "N500" to BigInteger.valueOf(12),
            "N20" to BigInteger.valueOf(5),
            "C20" to BigInteger.valueOf(3),
            "C10" to BigInteger.valueOf(4),
            "N10" to BigInteger.ZERO,
        )
        val encoded = EntityMappers.encodeCounts(counts)
        val decoded = EntityMappers.decodeCounts(encoded)
        assertEquals(
            mapOf(
                "N500" to BigInteger.valueOf(12),
                "N20" to BigInteger.valueOf(5),
                "C20" to BigInteger.valueOf(3),
                "C10" to BigInteger.valueOf(4),
            ),
            decoded,
        )

        // Legacy numeric format backward compatibility
        val legacyDecoded = EntityMappers.decodeCounts("500:4,20:2,5:3")
        assertEquals(
            mapOf(
                "N500" to BigInteger.valueOf(4),
                "N20" to BigInteger.valueOf(2),
                "C5" to BigInteger.valueOf(3),
            ),
            legacyDecoded,
        )

        val record = CashCountRecord(
            id = 7L,
            timestamp = 1_700_000_000_000L,
            currencyCode = "INR",
            counts = mapOf(
                "N500" to BigInteger.TEN,
                "C20" to BigInteger.valueOf(5),
                "C10" to BigInteger.valueOf(2),
            ),
            cashTotal = BigInteger.valueOf(5_120L),
            grandTotal = BigInteger.valueOf(5_120L),
            totalPieces = BigInteger.valueOf(17L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Kochi Mart",
            remark = "Morning Opening",
        )
        val slipMl = ReceiptFormatter.formatCashSlip(record, WordsLanguage.ML)
        assertFalse("Slip must not contain Online/UPI", slipMl.contains("Online", ignoreCase = true))
        assertTrue(slipMl.contains("₹5,120"))
        assertTrue(slipMl.contains("₹20 Coin"))
        assertTrue(slipMl.contains("₹10 Coin"))
        assertTrue(slipMl.contains("രൂപ മാത്രം"))

        val slipTa = ReceiptFormatter.formatCashSlip(record, WordsLanguage.TA)
        assertTrue(slipTa.contains("ரூபாய் மட்டும்"))

        val slipHi = ReceiptFormatter.formatCashSlip(record, WordsLanguage.HI)
        assertTrue(slipHi.contains("रुपये मात्र"))
    }

    @Test
    fun historyCsvExporter_outputsRfc4180WithSeparateNoteAndCoinColumnsAndSanitizesFormulas() {
        val record = CashCountRecord(
            id = 42L,
            timestamp = 1_700_000_000_000L,
            currencyCode = "INR",
            counts = mapOf(
                "N500" to BigInteger.valueOf(50_000),
                "N100" to BigInteger.valueOf(2),
                "C20" to BigInteger.valueOf(5),
                "C10" to BigInteger.valueOf(3),
            ),
            cashTotal = BigInteger.valueOf(25_000_330L),
            grandTotal = BigInteger.valueOf(25_000_330L),
            totalPieces = BigInteger.valueOf(50_010L),
            flowType = CashFlowType.CASH_IN,
            partyName = "=CMD|'/C calc'!A0",
            remark = "Counter, \"Main\" Desk",
        )
        val csv = HistoryCsvExporter.exportToCsv(listOf(record))
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        val lines = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }
        assertEquals(2, lines.size)
        assertTrue(lines[0].contains("INR_20_Note"))
        assertTrue(lines[0].contains("INR_20_Coin"))
        assertTrue(lines[0].contains("INR_10_Coin"))
        assertFalse("Header must not include 2000 note", lines[0].contains("INR_2000"))
        assertTrue(lines[0].contains(",Drawer,Shift,Party,Remark,Total_Pieces,Cash_Total_INR,UPI_INR,Card_INR,Bank_INR,Grand_Total_INR,Expected_INR,Variance_INR,Reconciliation_Status,"))
        assertTrue("Formula injection must be prefixed with apostrophe", lines[1].contains("'=CMD|'/C calc'!A0"))
        assertTrue("Quotes and commas must be RFC 4180 escaped", lines[1].contains("\"Counter, \"\"Main\"\" Desk\""))
        assertTrue("Grand total, digital, and reconciliation columns must be exact", lines[1].contains(",50010,25000330,0,0,0,25000330,,,,50000,"))
    }

    @Test
    fun receiptAndCsv_includeShiftTagWhenPresent() {
        val record = CashCountRecord(
            id = 88L,
            timestamp = 1_700_000_000_000L,
            currencyCode = "INR",
            counts = mapOf("N500" to BigInteger.valueOf(4)),
            cashTotal = BigInteger.valueOf(2_000L),
            grandTotal = BigInteger.valueOf(2_000L),
            totalPieces = BigInteger.valueOf(4L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Counter 1",
            remark = "Opening float",
            shiftTag = "Morning Shift",
        )
        val slip = ReceiptFormatter.formatCashSlip(record, WordsLanguage.EN_IN)
        assertTrue("Receipt should display Shift tag", slip.contains("Shift: Morning Shift"))

        val csv = HistoryCsvExporter.exportToCsv(listOf(record))
        val lines = csv.removePrefix("\uFEFF").split("\r\n").filter { it.isNotEmpty() }
        assertTrue("CSV header should include Shift column", lines[0].contains(",Shift,"))
        assertTrue("CSV row should include Morning Shift", lines[1].contains(",Morning Shift,"))
    }

    @Test
    fun currencyFormatter_boundedLruCacheHandlesOver250DistinctValuesAccurately() {
        // Exercise well over the 128-entry LRU cap to verify eviction does not corrupt results
        for (i in 1..300) {
            val value = BigInteger.valueOf(i.toLong() * 12_345L)
            val formatted = CurrencyFormatter.formatWhole(value, Currencies.INR)
            assertTrue("Expected rupee prefix for $value", formatted.startsWith("₹"))
            assertEquals(value.toString(), formatted.filter { it.isDigit() })
        }
        assertEquals("₹2,50,00,000", CurrencyFormatter.formatWhole(25_000_000L, Currencies.INR))
        val sevenDaysAgo = DateFormatter.startOfDaysAgo(6)
        val todayStart = DateFormatter.startOfDaysAgo(0)
        assertTrue("7-day window start must precede today start", sevenDaysAgo < todayStart)
    }

    @Test
    fun cashSlipPdfExporter_generatesValidSingleSlipAndMultiPageReportWithoutTechnicalJargon() {
        val slipRecord = CashCountRecord(
            id = 101L,
            timestamp = 1_700_000_000_000L,
            currencyCode = "INR",
            counts = mapOf(
                "N500" to BigInteger.valueOf(20),
                "N100" to BigInteger.valueOf(5),
                "C20" to BigInteger.valueOf(10),
                "C10" to BigInteger.valueOf(5),
            ),
            cashTotal = BigInteger.valueOf(10_750L),
            grandTotal = BigInteger.valueOf(10_750L),
            totalPieces = BigInteger.valueOf(40L),
            flowType = CashFlowType.CASH_IN,
            partyName = "Spice Market",
            remark = "Verified cash drawer",
            shiftTag = "Evening Shift",
        )

        val singleBytes = ByteArrayOutputStream().use { out ->
            val ok = CashSlipPdfExporter.exportSingleSlipToPdf(
                record = slipRecord,
                wordsLanguage = WordsLanguage.EN_IN,
                outputStream = out,
            )
            assertTrue("Single slip PDF export must succeed", ok)
            out.toByteArray()
        }
        assertTrue("Single slip PDF must be non-empty", singleBytes.size > 300)
        assertEquals("%PDF-", String(singleBytes, 0, 5, Charsets.US_ASCII))
        val singleAscii = String(singleBytes, Charsets.US_ASCII)
        assertFalse(singleAscii.contains("SQLite", ignoreCase = true))
        assertFalse(singleAscii.contains("SQLCipher", ignoreCase = true))
        assertFalse(singleAscii.contains("Encrypted", ignoreCase = true))

        val records = (1..36).map { idx ->
            slipRecord.copy(
                id = idx.toLong(),
                timestamp = 1_700_000_000_000L + idx * 120_000L,
                partyName = "Merchant #$idx",
            )
        }
        val reportBytes = ByteArrayOutputStream().use { out ->
            val exported = CashSlipPdfExporter.exportRegisterReportToPdf(
                records = records,
                outputStream = out,
            )
            assertEquals(36, exported)
            out.toByteArray()
        }
        assertTrue("Multi-page cash report PDF must exceed single-slip PDF size", reportBytes.size > singleBytes.size)
        assertEquals("%PDF-", String(reportBytes, 0, 5, Charsets.US_ASCII))
    }
}
