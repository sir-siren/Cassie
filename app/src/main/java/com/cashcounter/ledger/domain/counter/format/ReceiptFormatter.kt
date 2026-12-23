/**
 * Plain-text receipt formatter for shareable cash count slips.
 *
 * Formats denomination counts, totals, bank bundles, and spoken amounts for SMS,
 * chat, or clipboard sharing without allocating intermediate lists unnecessarily.
 *
 * @module domain/counter/format/ReceiptFormatter
 * @fileoverview Format shareable plain-text cash slips
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.domain.counter.format

import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.BankBundleFormatter
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.math.BigInteger

object ReceiptFormatter {

    fun formatCashSlip(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        shopName: String = "",
    ): String {
        val currency = Currencies.byCode(record.currencyCode)
        val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping
        val sb = StringBuilder(380)
        if (shopName.isNotBlank()) {
            sb.appendLine(shopName.trim().uppercase())
        }
        sb.appendLine("CAISSE - CASH COUNT SLIP")
        sb.appendLine("Date: ${DateFormatter.formatDateTime(record.timestamp)}")
        sb.appendLine("Type: ${record.flowType.label}")
        if (record.drawerName.isNotBlank() && record.drawerName != CashCountRecord.DEFAULT_DRAWER_NAME) {
            sb.appendLine("Drawer: ${record.drawerName}")
        }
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
                val lineTotalMinor = spec.subtotalMinor(qty)
                val bundle = BankBundleFormatter.formatCompactBadge(qty, isCoin = false)
                val bundleNote = if (bundle != null) " ($bundle)" else ""
                sb.appendLine(
                    "${spec.formattedBadgeLabel(currency.symbol)} Note x $qty$bundleNote = ${CurrencyFormatter.formatMinorUnits(lineTotalMinor, currency, useIndianGrouping)}",
                )
            }
        }
        if (activeCoins.isNotEmpty()) {
            if (activeNotes.isNotEmpty()) sb.appendLine()
            sb.appendLine("COINS")
            for ((spec, qty) in activeCoins) {
                val lineTotalMinor = spec.subtotalMinor(qty)
                sb.appendLine(
                    "${spec.formattedBadgeLabel(currency.symbol)} Coin x $qty = ${CurrencyFormatter.formatMinorUnits(lineTotalMinor, currency, useIndianGrouping)}",
                )
            }
        }

        val cashTotalMinor = record.exactCashTotalMinor()
        val grandTotalMinor = record.exactGrandTotalMinor()
        sb.appendLine("-----------------------------")
        sb.appendLine("Total Pieces: ${CurrencyFormatter.formatDigits(record.totalPieces, indianGrouping = useIndianGrouping)}")
        if (record.hasDigitalSettlement) {
            sb.appendLine("Physical Cash: ${CurrencyFormatter.formatMinorUnits(cashTotalMinor, currency, useIndianGrouping)}")
            if (record.upiAmount.signum() > 0) {
                sb.appendLine("UPI: ${CurrencyFormatter.formatWhole(record.upiAmount, currency, useIndianGrouping)}")
            }
            if (record.cardAmount.signum() > 0) {
                sb.appendLine("Card: ${CurrencyFormatter.formatWhole(record.cardAmount, currency, useIndianGrouping)}")
            }
            if (record.bankAmount.signum() > 0) {
                sb.appendLine("Bank Transfer: ${CurrencyFormatter.formatWhole(record.bankAmount, currency, useIndianGrouping)}")
            }
            sb.appendLine("SHIFT GRAND TOTAL: ${CurrencyFormatter.formatMinorUnits(grandTotalMinor, currency, useIndianGrouping)}")
            sb.appendLine("In Words: ${NumberToWordsConverter.convertMinorUnits(grandTotalMinor, currency, wordsLanguage)}")
        } else {
            sb.appendLine("GRAND TOTAL: ${CurrencyFormatter.formatMinorUnits(cashTotalMinor, currency, useIndianGrouping)}")
            sb.appendLine("In Words: ${NumberToWordsConverter.convertMinorUnits(cashTotalMinor, currency, wordsLanguage)}")
        }
        val expectedMinor = record.exactExpectedAmountMinor()
        val varianceMinor = record.varianceMinor()
        val varianceStatus = record.varianceStatus()
        if (expectedMinor != null && varianceMinor != null && varianceStatus != TillVarianceStatus.NONE) {
            val varianceText = when (varianceStatus) {
                TillVarianceStatus.EXACT_MATCH -> CurrencyFormatter.formatMinorUnits(BigInteger.ZERO, currency, useIndianGrouping)
                TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(varianceMinor, currency, useIndianGrouping)}"
                TillVarianceStatus.SHORTAGE -> "-${CurrencyFormatter.formatMinorUnits(varianceMinor.abs(), currency, useIndianGrouping)}"
                TillVarianceStatus.NONE -> ""
            }
            sb.appendLine("Expected Cash: ${CurrencyFormatter.formatMinorUnits(expectedMinor, currency, useIndianGrouping)}")
            sb.appendLine("Reconciliation: ${varianceStatus.label} ($varianceText)")
        }
        return sb.toString().trim()
    }
}
