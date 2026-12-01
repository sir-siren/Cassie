package com.cashcounter.ledger.domain.history.format

import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * RFC 4180 compliant CSV exporter for Caisse cash count history.
 * - Prepends UTF-8 BOM so Excel / Sheets render ₹ and Unicode text cleanly.
 * - Neutralizes spreadsheet formula injection (=, +, -, @, tab, CR) on user text fields.
 * - Separately exports all active Notes (₹500..₹10) and Coins (₹20..₹1) with exact arbitrary-precision counts.
 */
object HistoryCsvExporter {

    private val denominations = Currencies.INR.denominations

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_history_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.csv"

    fun exportToCsv(records: List<CashCountRecord>): String {
        val sb = StringBuilder(320 + records.size * 140)
        // UTF-8 BOM for clean spreadsheet compatibility
        sb.append('\uFEFF')
        sb.append("ID,Date,Time,Type,Shift,Party,Remark,Total_Pieces,Grand_Total_INR")
        for (spec in denominations) {
            val suffix = if (spec.isCoin) "Coin" else "Note"
            sb.append(",INR_").append(spec.value).append('_').append(suffix)
        }
        sb.append("\r\n")

        for (record in records) {
            sb.append(record.id).append(',')
            sb.append(escapeCsvField(DateFormatter.formatDate(record.timestamp))).append(',')
            sb.append(escapeCsvField(DateFormatter.formatTime(record.timestamp))).append(',')
            sb.append(escapeCsvField(record.flowType.label)).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.shiftTag))).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.partyName))).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.remark))).append(',')
            sb.append(record.totalPieces.toString()).append(',')
            sb.append(record.grandTotal.toString())
            for (spec in denominations) {
                val qty = record.counts[spec.id] ?: BigInteger.ZERO
                sb.append(',').append(qty.toString())
            }
            sb.append("\r\n")
        }
        return sb.toString()
    }

    internal fun sanitizeSpreadsheetCell(value: String): String {
        if (value.isEmpty()) return ""
        val first = value[0]
        return if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            "'$value"
        } else {
            value
        }
    }

    internal fun escapeCsvField(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuotes) return value
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
