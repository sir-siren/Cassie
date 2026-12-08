package com.cashcounter.ledger.domain.counter.format

import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.math.BigInteger

object ReceiptFormatter {

    fun formatCashSlip(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
    ): String {
        val currency = Currencies.INR
        val useIndianGrouping = wordsLanguage.usesIndianGrouping
        val sb = StringBuilder(300)
        sb.appendLine("CAISSE — CASH COUNT SLIP")
        sb.appendLine("Date: ${DateFormatter.formatDateTime(record.timestamp)}")
        sb.appendLine("Type: ${record.flowType.label}")
        if (record.shiftTag.isNotBlank()) sb.appendLine("Shift: ${record.shiftTag}")
        if (record.partyName.isNotBlank()) sb.appendLine("Party: ${record.partyName}")
        if (record.remark.isNotBlank()) sb.appendLine("Note: ${record.remark}")
        sb.appendLine("-----------------------------")

        val activeNotes = currency.notes.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) spec to qty else null
        }
        val activeCoins = currency.coins.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) spec to qty else null
        }

        if (activeNotes.isNotEmpty()) {
            sb.appendLine("NOTES")
            for ((spec, qty) in activeNotes) {
                val lineTotal = BigInteger.valueOf(spec.value).multiply(qty)
                sb.appendLine(
                    "${currency.symbol}${spec.label} Note x $qty = ${CurrencyFormatter.formatWhole(lineTotal, currency, useIndianGrouping)}",
                )
            }
        }
        if (activeCoins.isNotEmpty()) {
            if (activeNotes.isNotEmpty()) sb.appendLine()
            sb.appendLine("COINS")
            for ((spec, qty) in activeCoins) {
                val lineTotal = BigInteger.valueOf(spec.value).multiply(qty)
                sb.appendLine(
                    "${currency.symbol}${spec.label} Coin x $qty = ${CurrencyFormatter.formatWhole(lineTotal, currency, useIndianGrouping)}",
                )
            }
        }

        sb.appendLine("-----------------------------")
        sb.appendLine("Total Pieces: ${CurrencyFormatter.formatDigits(record.totalPieces, indianGrouping = useIndianGrouping)}")
        sb.appendLine("GRAND TOTAL: ${CurrencyFormatter.formatWhole(record.grandTotal, currency, useIndianGrouping)}")
        sb.appendLine("In Words: ${NumberToWordsConverter.convert(record.grandTotal, currency, wordsLanguage)}")
        return sb.toString().trim()
    }
}
