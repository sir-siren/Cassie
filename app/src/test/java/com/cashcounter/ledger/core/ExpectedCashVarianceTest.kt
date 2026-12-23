/**
 * Unit and Robolectric tests for expected cash persistence, reconciliation math,
 * backup compatibility, and exports (receipt, CSV, PDF, and PNG).
 *
 * @module test/core/ExpectedCashVarianceTest
 * @fileoverview Test expected cash variance across layers
 * @version 3.4.0
 * @since 3.4.0
 * @license MIT
 */
package com.cashcounter.ledger.core

import com.cashcounter.ledger.core.database.EntityMappers.toDomain
import com.cashcounter.ledger.core.database.EntityMappers.toEntity
import com.cashcounter.ledger.core.export.CashSlipImageExporter
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.format.ReceiptFormatter
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExpectedCashVarianceTest {

    private fun sampleRecord(
        currencyCode: String = "INR",
        counts: Map<String, BigInteger> = mapOf("N500" to BigInteger.valueOf(10)),
        cashTotal: BigInteger = BigInteger.valueOf(5000),
        upiAmount: BigInteger = BigInteger.ZERO,
        expectedAmount: BigInteger? = null,
    ): CashCountRecord = CashCountRecord(
        id = 1L,
        currencyCode = currencyCode,
        counts = counts,
        cashTotal = cashTotal,
        grandTotal = cashTotal.add(upiAmount),
        totalPieces = counts.values.fold(BigInteger.ZERO, BigInteger::add),
        flowType = CashFlowType.CASH_IN,
        shiftTag = "Morning Shift",
        partyName = "Apex Mart",
        remark = "Closing count",
        timestamp = 1_700_000_000_000L,
        upiAmount = upiAmount,
        expectedAmount = expectedAmount,
    )

    @Test
    fun cashCountRecord_derivesVarianceAndStatusIncludingDigital() {
        val noTarget = sampleRecord(expectedAmount = null)
        assertNull(noTarget.exactExpectedAmountMinor())
        assertNull(noTarget.varianceMinor())
        assertEquals(TillVarianceStatus.NONE, noTarget.varianceStatus())

        val exact = sampleRecord(expectedAmount = BigInteger.valueOf(5000))
        assertEquals(BigInteger.ZERO, exact.varianceMinor())
        assertEquals(TillVarianceStatus.EXACT_MATCH, exact.varianceStatus())

        val excessWithDigital = sampleRecord(
            cashTotal = BigInteger.valueOf(5000),
            upiAmount = BigInteger.valueOf(1200),
            expectedAmount = BigInteger.valueOf(6000),
        )
        assertEquals(BigInteger.valueOf(20_000L), excessWithDigital.varianceMinor())
        assertEquals(TillVarianceStatus.EXCESS, excessWithDigital.varianceStatus())

        val shortage = sampleRecord(expectedAmount = BigInteger.valueOf(5250))
        assertEquals(BigInteger.valueOf(-25_000L), shortage.varianceMinor())
        assertEquals(TillVarianceStatus.SHORTAGE, shortage.varianceStatus())

        val huge = sampleRecord(
            counts = mapOf("N500" to BigInteger("1000000000000000000")),
            cashTotal = BigInteger("500000000000000000000"),
            expectedAmount = BigInteger("499999999999999999500"),
        )
        assertEquals(BigInteger.valueOf(50_000L), huge.varianceMinor())
        assertEquals(TillVarianceStatus.EXCESS, huge.varianceStatus())
    }

    @Test
    fun entityMappers_roundTripExpectedAmountAndIgnoreMalformed() {
        val withTarget = sampleRecord(expectedAmount = BigInteger.valueOf(4800))
        val entity = withTarget.toEntity()
        assertEquals("4800", entity.expectedAmount)
        assertEquals(BigInteger.valueOf(4800), entity.toDomain().expectedAmount)

        val withoutTarget = sampleRecord(expectedAmount = null)
        assertEquals("", withoutTarget.toEntity().expectedAmount)
        assertNull(withoutTarget.toEntity().toDomain().expectedAmount)

        val malformed = entity.copy(expectedAmount = "not-a-number")
        assertNull(malformed.toDomain().expectedAmount)
    }

    @Test
    fun backupCodec_roundTripsExpectedAmountAndKeepsLegacyCompatible() {
        val passphrase = "StrongBackupPassphrase!2026".toCharArray()
        val records = listOf(
            sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
            sampleRecord(expectedAmount = null),
        )
        val encoded = BackupCodec.encodeEncryptedChecked(
            cashCounts = records,
            calculations = emptyList(),
            passphrase = passphrase.copyOf(),
            iterations = 10_000,
        )
        assertTrue(encoded is BackupEncodeResult.Success)
        val jsonBytes = (encoded as BackupEncodeResult.Success).jsonContent.toByteArray(Charsets.UTF_8)
        val decoded = BackupCodec.decode(
            rawBytes = jsonBytes,
            passphrase = passphrase.copyOf(),
        )
        assertTrue(decoded is BackupImportResult.Success)
        val restored = (decoded as BackupImportResult.Success).bundle.cashCounts
        assertEquals(2, restored.size)
        assertEquals(BigInteger.valueOf(4800), restored[0].expectedAmount)
        assertNull(restored[1].expectedAmount)

        // Plain v2 backup without expectedAmount key stays valid and decodes as null
        val plainV2 = BackupCodec.encode(
            cashCounts = listOf(sampleRecord(expectedAmount = null)),
            calculations = emptyList(),
        )
        val legacyDecoded = BackupCodec.decode(plainV2.toByteArray(Charsets.UTF_8))
        assertTrue(legacyDecoded is BackupImportResult.Success)
        assertNull((legacyDecoded as BackupImportResult.Success).bundle.cashCounts[0].expectedAmount)
    }

    @Test
    fun receiptFormatter_includesExpectedAndVarianceOnlyWhenSet() {
        val excess = ReceiptFormatter.formatCashSlip(
            record = sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        assertTrue(excess.contains("Expected Cash: ₹4,800"))
        assertTrue(excess.contains("Reconciliation: Excess (+₹200)"))

        val shortage = ReceiptFormatter.formatCashSlip(
            record = sampleRecord(expectedAmount = BigInteger.valueOf(5200)),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        assertTrue(shortage.contains("Expected Cash: ₹5,200"))
        assertTrue(shortage.contains("Reconciliation: Shortage (-₹200)"))

        val exact = ReceiptFormatter.formatCashSlip(
            record = sampleRecord(expectedAmount = BigInteger.valueOf(5000)),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        assertTrue(exact.contains("Reconciliation: Exact Match (₹0)"))

        val omitted = ReceiptFormatter.formatCashSlip(
            record = sampleRecord(expectedAmount = null),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        assertFalse(omitted.contains("Expected Cash:"))
        assertFalse(omitted.contains("Reconciliation:"))
    }

    @Test
    fun historyCsvExporter_outputsReconciliationColumnsForSingleAndMixedCurrency() {
        val singleCsv = HistoryCsvExporter.exportToCsv(
            listOf(
                sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
                sampleRecord(expectedAmount = BigInteger.valueOf(5200)),
                sampleRecord(expectedAmount = null),
            ),
        )
        val singleLines = singleCsv.removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertTrue(singleLines[0].contains("Grand_Total_INR,Expected_INR,Variance_INR,Reconciliation_Status"))
        assertTrue(singleLines[1].contains("5000,4800,200,Excess"))
        assertTrue(singleLines[2].contains("5000,5200,-200,Shortage"))
        assertTrue(singleLines[3].contains("5000,,,,"))

        val mixedCsv = HistoryCsvExporter.exportToCsv(
            listOf(
                sampleRecord(currencyCode = "INR", expectedAmount = BigInteger.valueOf(5000)),
                sampleRecord(
                    currencyCode = "USD",
                    counts = mapOf("N100" to BigInteger.valueOf(5)),
                    cashTotal = BigInteger.valueOf(500),
                    expectedAmount = BigInteger.valueOf(450),
                ),
            ),
        )
        val mixedLines = mixedCsv.removePrefix("\uFEFF").trimEnd().split("\r\n")
        assertTrue(mixedLines[0].contains("Grand_Total,Expected_Amount,Variance,Reconciliation_Status"))
        assertTrue(mixedLines[1].contains("5000,5000,0,Exact Match"))
        assertTrue(mixedLines[2].contains("500,450,50,Excess"))
    }

    @Test
    fun pdfFallback_includesReconciliationLinesInSlipAndReportWhenSet() {
        val slipWithTargetOut = ByteArrayOutputStream()
        assertTrue(
            CashSlipPdfExporter.exportSingleSlipToPdf(
                record = sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
                wordsLanguage = WordsLanguage.EN_IN,
                outputStream = slipWithTargetOut,
            ),
        )
        val slipWithTargetText = slipWithTargetOut.toString(Charsets.US_ASCII.name())
        assertTrue(slipWithTargetText.contains("RECONCILIATION \\(EXCESS\\): +Rs.200") || slipWithTargetText.contains("RECONCILIATION (EXCESS)"))
        assertTrue(slipWithTargetText.contains("Expected: Rs.4,800"))

        val slipNoTargetOut = ByteArrayOutputStream()
        assertTrue(
            CashSlipPdfExporter.exportSingleSlipToPdf(
                record = sampleRecord(expectedAmount = null),
                wordsLanguage = WordsLanguage.EN_IN,
                outputStream = slipNoTargetOut,
            ),
        )
        val slipNoTargetText = slipNoTargetOut.toString(Charsets.US_ASCII.name())
        assertFalse(slipNoTargetText.contains("RECONCILIATION"))

        val reportOut = ByteArrayOutputStream()
        CashSlipPdfExporter.exportRegisterReportToPdf(
            records = listOf(
                sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
                sampleRecord(expectedAmount = BigInteger.valueOf(5200)),
                sampleRecord(expectedAmount = BigInteger.valueOf(5000)),
            ),
            outputStream = reportOut,
        )
        val reportText = reportOut.toString(Charsets.US_ASCII.name())
        assertTrue(reportText.contains("VAR"))
        assertTrue(reportText.contains("Targets: 3"))
        assertTrue(reportText.contains("+Rs.200"))
        assertTrue(reportText.contains("-Rs.200"))
        assertTrue(reportText.contains("Match"))
    }

    @Test
    fun pngSlipExporter_reservesHeightForReconciliationCardWhenSet() {
        val withoutTarget = CashSlipImageExporter.renderBitmap(
            record = sampleRecord(expectedAmount = null),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        val withTarget = CashSlipImageExporter.renderBitmap(
            record = sampleRecord(expectedAmount = BigInteger.valueOf(4800)),
            wordsLanguage = WordsLanguage.EN_IN,
        )
        try {
            assertTrue(
                "PNG slip with expected cash should be taller to fit reconciliation card",
                withTarget.height > withoutTarget.height,
            )
        } finally {
            withoutTarget.recycle()
            withTarget.recycle()
        }
    }
}
