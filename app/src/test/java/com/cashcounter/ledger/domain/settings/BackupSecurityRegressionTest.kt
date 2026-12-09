package com.cashcounter.ledger.domain.settings

import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupSecurityRegressionTest {

    @Test
    fun sanitizeSpreadsheetCell_prefixesLeadingSpaceFormula() {
        assertEquals("' =x", HistoryCsvExporter.sanitizeSpreadsheetCell(" =x"))
    }

    @Test
    fun sanitizeSpreadsheetCell_prefixesLeadingControlChar() {
        assertEquals("'\u000Bx", HistoryCsvExporter.sanitizeSpreadsheetCell("\u000Bx"))
    }

    @Test
    fun sanitizeSpreadsheetCell_prefixesPipeFormula() {
        assertEquals("'|x", HistoryCsvExporter.sanitizeSpreadsheetCell("|x"))
    }

    @Test
    fun sanitizeSpreadsheetCell_prefixesPercentFormula() {
        assertEquals("'%x", HistoryCsvExporter.sanitizeSpreadsheetCell("%x"))
    }

    @Test
    fun sanitizeSpreadsheetCell_leavesNormalTextUnchanged() {
        assertEquals("Counter 1", HistoryCsvExporter.sanitizeSpreadsheetCell("Counter 1"))
        assertEquals("Opening float", HistoryCsvExporter.sanitizeSpreadsheetCell("Opening float"))
    }

    @Test
    fun decode_rejectsHundredDigitUpiAmount() {
        val envelope = envelopeWithUpiAmount("9".repeat(100))
        val decoded = BackupCodec.decode(envelope.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Error)
    }

    @Test
    fun decode_rejectsNonDigitBankAmount() {
        val envelope = envelopeWithAmountField("bankAmount", "12a3")
        val decoded = BackupCodec.decode(envelope.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Error)
    }

    @Test
    fun decode_validBackupWithDigitalAmountsStillRoundtrips() {
        val slip = CashCountRecord(
            id = 7L,
            counts = mapOf("N500" to BigInteger.valueOf(4)),
            cashTotal = BigInteger.valueOf(2_000L),
            grandTotal = BigInteger.valueOf(2_600L),
            totalPieces = BigInteger.valueOf(4L),
            flowType = CashFlowType.CASH_IN,
            timestamp = 1_760_000_000_000L,
            upiAmount = BigInteger.valueOf(300L),
            cardAmount = BigInteger.valueOf(200L),
            bankAmount = BigInteger.valueOf(100L),
        )
        val encodeResult = BackupCodec.encodeChecked(
            cashCounts = listOf(slip),
            calculations = emptyList(),
            exportedAtMillis = 1_760_000_100_000L,
        )
        assertTrue(encodeResult is BackupEncodeResult.Success)
        val json = (encodeResult as BackupEncodeResult.Success).jsonContent

        val decoded = BackupCodec.decode(json.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val restored = (decoded as BackupImportResult.Success).bundle.cashCounts.single()
        assertEquals(BigInteger.valueOf(300L), restored.upiAmount)
        assertEquals(BigInteger.valueOf(200L), restored.cardAmount)
        assertEquals(BigInteger.valueOf(100L), restored.bankAmount)
        assertEquals(BigInteger.valueOf(2_600L), restored.grandTotal)
    }

    private fun envelopeWithUpiAmount(upiAmount: String): String =
        envelopeWithAmountField("upiAmount", upiAmount)

    private fun envelopeWithAmountField(field: String, value: String): String {
        val record = JSONObject()
            .put("currencyCode", "INR")
            .put("counts", JSONObject().put("N500", "2"))
            .put("flowType", "CASH_IN")
            .put("timestamp", 1_760_000_000_000L)
            .put("upiAmount", "0")
            .put("cardAmount", "0")
            .put("bankAmount", "0")
            .put(field, value)
        val payload = JSONObject()
            .put("cashCounts", JSONArray().put(record))
            .put("calculations", JSONArray())
            .put("drawerTemplates", JSONArray())
            .toString()
        return JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", BackupCodec.SCHEMA_VERSION)
            .put("exportedAt", 1_760_000_100_000L)
            .put("sha256", sha256Hex(payload.toByteArray(Charsets.UTF_8)))
            .put("payload", payload)
            .toString()
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(Locale.US, it) }
}
