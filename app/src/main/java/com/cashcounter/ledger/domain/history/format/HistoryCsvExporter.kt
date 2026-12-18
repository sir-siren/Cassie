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
 * - Neutralizes spreadsheet formula injection (=, +, -, @, |, %, leading control/whitespace) on user text fields.
 * - Exports Drawer, Shift, Cash Total, UPI/Card/Bank digital totals, Grand Total, and all Notes & Coins.
 */
object HistoryCsvExporter {

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_history_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.csv"

    fun suggestedSlipFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_cash_slip_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.csv"

    fun exportToCsv(records: List<CashCountRecord>): String {
        val currencyCodes = records.map { Currencies.byCode(it.currencyCode).code }.distinct()
        val isMixedCurrency = currencyCodes.size > 1
        val singleCurrency = if (!isMixedCurrency) {
            Currencies.byCode(currencyCodes.firstOrNull() ?: Currencies.INR.code)
        } else {
            null
        }
        val activeDenominations = if (singleCurrency != null) {
            singleCurrency.denominations
        } else {
            val specMap = LinkedHashMap<String, com.cashcounter.ledger.core.model.DenominationSpec>()
            for (code in currencyCodes) {
                for (spec in Currencies.byCode(code).denominations) {
                    specMap.putIfAbsent(spec.id, spec)
                }
            }
            specMap.values.sortedWith(
                compareBy<com.cashcounter.ledger.core.model.DenominationSpec> { it.isCoin }
                    .thenByDescending { it.value },
            )
        }

        val sb = StringBuilder(400 + records.size * 180)
        sb.append('\uFEFF')
        if (singleCurrency != null) {
            val code = singleCurrency.code
            sb.append("ID,Date,Time,Type,Drawer,Shift,Party,Remark,Total_Pieces,Cash_Total_${code},UPI_${code},Card_${code},Bank_${code},Grand_Total_${code}")
            for (spec in activeDenominations) {
                val suffix = if (spec.isCoin) "Coin" else "Note"
                sb.append(',').append(code).append('_').append(spec.value).append('_').append(suffix)
            }
        } else {
            sb.append("ID,Date,Time,Type,Currency,Drawer,Shift,Party,Remark,Total_Pieces,Cash_Total,UPI,Card,Bank,Grand_Total")
            for (spec in activeDenominations) {
                val suffix = if (spec.isCoin) "Coin" else "Note"
                sb.append(',').append(spec.value).append('_').append(suffix)
            }
        }
        sb.append("\r\n")

        for (record in records) {
            sb.append(record.id).append(',')
            sb.append(escapeCsvField(DateFormatter.formatDate(record.timestamp))).append(',')
            sb.append(escapeCsvField(DateFormatter.formatTime(record.timestamp))).append(',')
            sb.append(escapeCsvField(record.flowType.label)).append(',')
            if (isMixedCurrency) {
                sb.append(escapeCsvField(Currencies.byCode(record.currencyCode).code)).append(',')
            }
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.drawerName))).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.shiftTag))).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.partyName))).append(',')
            sb.append(escapeCsvField(sanitizeSpreadsheetCell(record.remark))).append(',')
            sb.append(record.totalPieces.toString()).append(',')
            sb.append(record.cashTotal.toString()).append(',')
            sb.append(record.upiAmount.toString()).append(',')
            sb.append(record.cardAmount.toString()).append(',')
            sb.append(record.bankAmount.toString()).append(',')
            sb.append(record.shiftGrandTotal.toString())
            for (spec in activeDenominations) {
                val qty = record.counts[spec.id] ?: BigInteger.ZERO
                sb.append(',').append(qty.toString())
            }
            sb.append("\r\n")
        }
        return sb.toString()
    }

    internal fun sanitizeSpreadsheetCell(value: String): String {
        if (value.isEmpty()) return ""
        var index = 0
        var hasLeadingControl = false
        while (index < value.length && (value[index].isWhitespace() || value[index].isISOControl())) {
            if (value[index].isISOControl()) hasLeadingControl = true
            index++
        }
        val first = value.getOrNull(index)
        return if (
            hasLeadingControl ||
            first == '=' || first == '+' || first == '-' || first == '@' || first == '|' || first == '%'
        ) {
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
