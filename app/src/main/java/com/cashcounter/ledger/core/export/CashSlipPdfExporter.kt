package com.cashcounter.ledger.core.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android [PdfDocument] exporter for Caisse Cash Count Slips and Cash Register Reports.
 * Renders crisp, paginated A4 (595 x 842 pt) printable documents on Android 7–16 using zero
 * external PDF libraries and zero storage permissions (via SAF CreateDocument), with a clean
 * standards-compliant PDF 1.4 fallback when native SkPDF is unavailable (e.g., JVM unit tests).
 */
object CashSlipPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val HEADER_HEIGHT = 82f
    private const val FOOTER_Y = PAGE_HEIGHT - 28f
    private const val MAX_CONTENT_Y = PAGE_HEIGHT - 56f

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    private fun stamp(nowMillis: Long): String =
        (fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))

    fun suggestedSlipFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_cash_slip_${stamp(nowMillis)}.pdf"

    fun suggestedReportFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_cash_history_${stamp(nowMillis)}.pdf"

    /**
     * Renders a single [CashCountRecord] PDF directly into memory bytes (used for FileProvider fallback).
     */
    fun renderSingleSlipPdfBytes(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
    ): ByteArray {
        val out = ByteArrayOutputStream(8192)
        exportSingleSlipToPdf(record, wordsLanguage, out, generatedAtMillis, shopName)
        return out.toByteArray()
    }

    /**
     * Renders a multi-page register report PDF directly into memory bytes (used for FileProvider fallback).
     */
    fun renderRegisterReportPdfBytes(
        records: List<CashCountRecord>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
        periodLabel: String = "",
    ): ByteArray {
        val out = ByteArrayOutputStream(16384)
        exportRegisterReportToPdf(records, out, generatedAtMillis, shopName, periodLabel)
        return out.toByteArray()
    }

    /**
     * Exports a single [CashCountRecord] as a formatted printable cash slip PDF.
     */
    fun exportSingleSlipToPdf(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        outputStream: OutputStream,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
    ): Boolean {
        val useIndianGrouping = wordsLanguage.usesIndianGrouping
        val currency = Currencies.INR
        val activeRows = currency.denominations.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) {
                val sub = BigInteger.valueOf(spec.value).multiply(qty)
                SlipLine(
                    denomLabel = "${currency.symbol}${spec.label}",
                    kindLabel = spec.displayKind,
                    qtyLabel = CurrencyFormatter.formatDigits(qty, useIndianGrouping),
                    subtotalLabel = CurrencyFormatter.formatWhole(sub, currency, useIndianGrouping),
                )
            } else {
                null
            }
        }
        val words = NumberToWordsConverter.convert(record.grandTotal, currency, wordsLanguage)
        val generatedLabel = DateFormatter.formatDateTime(generatedAtMillis)
        val recordDateLabel = DateFormatter.formatDateTime(record.timestamp)

        val nativeBytes = runCatching {
            val buffer = ByteArrayOutputStream(8192)
            writeSingleSlipNative(
                record = record,
                lines = activeRows,
                words = words,
                useIndianGrouping = useIndianGrouping,
                recordDateLabel = recordDateLabel,
                generatedLabel = generatedLabel,
                shopName = shopName,
                outputStream = buffer,
            )
            buffer.toByteArray()
        }.getOrNull()
        if (nativeBytes != null && nativeBytes.isNotEmpty()) {
            outputStream.write(nativeBytes)
            outputStream.flush()
            return true
        }

        writeSingleSlipFallbackPdf14(
            record = record,
            lines = activeRows,
            words = words,
            useIndianGrouping = useIndianGrouping,
            recordDateLabel = recordDateLabel,
            generatedLabel = generatedLabel,
            shopName = shopName,
            outputStream = outputStream,
        )
        return true
    }

    /**
     * Exports a full list of [CashCountRecord]s as a multi-page A4 Cash Register Report PDF.
     */
    fun exportRegisterReportToPdf(
        records: List<CashCountRecord>,
        outputStream: OutputStream,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
        periodLabel: String = "",
    ): Int {
        val currency = Currencies.INR
        val generatedLabel = DateFormatter.formatDateTime(generatedAtMillis)
        var totalIn = BigInteger.ZERO
        var totalOut = BigInteger.ZERO
        var totalDigital = BigInteger.ZERO
        for (rec in records) {
            when (rec.flowType) {
                CashFlowType.CASH_IN -> totalIn = totalIn.add(rec.grandTotal)
                CashFlowType.CASH_OUT -> totalOut = totalOut.add(rec.grandTotal)
                CashFlowType.COUNT_ONLY -> Unit
            }
            totalDigital = totalDigital.add(rec.digitalTotal)
        }
        val summaryLine = buildString {
            append("Cash In: ${CurrencyFormatter.formatWhole(totalIn, currency)}")
            append("  |  Cash Out: ${CurrencyFormatter.formatWhole(totalOut, currency)}")
            append("  |  Net: ${CurrencyFormatter.formatWhole(totalIn.subtract(totalOut), currency)}")
            if (totalDigital.signum() > 0) {
                append("  |  Digital: ${CurrencyFormatter.formatWhole(totalDigital, currency)}")
            }
        }

        val rowsPerPage = 24
        val pages = if (records.isEmpty()) listOf(emptyList()) else records.chunked(rowsPerPage)

        val nativeBytes = runCatching {
            val buffer = ByteArrayOutputStream(16384)
            writeReportNative(
                pages = pages,
                totalRecords = records.size,
                summaryLine = summaryLine,
                generatedLabel = generatedLabel,
                shopName = shopName,
                periodLabel = periodLabel,
                outputStream = buffer,
            )
            buffer.toByteArray()
        }.getOrNull()
        if (nativeBytes != null && nativeBytes.isNotEmpty()) {
            outputStream.write(nativeBytes)
            outputStream.flush()
            return records.size
        }

        writeReportFallbackPdf14(
            pages = pages,
            totalRecords = records.size,
            summaryLine = summaryLine,
            generatedLabel = generatedLabel,
            shopName = shopName,
            periodLabel = periodLabel,
            outputStream = outputStream,
        )
        return records.size
    }

    private data class SlipLine(
        val denomLabel: String,
        val kindLabel: String,
        val qtyLabel: String,
        val subtotalLabel: String,
    )

    private fun writeSingleSlipNative(
        record: CashCountRecord,
        lines: List<SlipLine>,
        words: String,
        useIndianGrouping: Boolean,
        recordDateLabel: String,
        generatedLabel: String,
        shopName: String,
        outputStream: OutputStream,
    ) {
        val paints = SlipPaints()
        val currency = Currencies.INR
        val document = PdfDocument()
        var activePage: PdfDocument.Page? = null
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            activePage = page
            val canvas = page.canvas

            val headerTitle = if (shopName.isNotBlank()) {
                "${shopName.trim().take(28)} — Cash Slip"
            } else {
                "Caisse — Cash Count Slip"
            }
            drawHeader(
                canvas = canvas,
                paints = paints,
                title = headerTitle,
                subtitle = "${record.flowType.label}  •  $recordDateLabel",
                meta = buildString {
                    if (record.drawerName.isNotBlank() && record.drawerName != CashCountRecord.DEFAULT_DRAWER_NAME) {
                        append("${record.drawerName}  •  ")
                    }
                    if (record.shiftTag.isNotBlank()) append("Shift: ${record.shiftTag}  •  ")
                    append("Pieces: ${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)}")
                },
            )

            var y = MARGIN_X + HEADER_HEIGHT + 18f
            if (record.partyName.isNotBlank() || record.remark.isNotBlank()) {
                if (record.partyName.isNotBlank()) {
                    canvas.drawText("Party: ${record.partyName}", MARGIN_X, y, paints.boldBody)
                    y += 16f
                }
                if (record.remark.isNotBlank()) {
                    canvas.drawText("Note: ${record.remark}", MARGIN_X, y, paints.mutedBody)
                    y += 16f
                }
                y += 6f
            }

            // Table Header
            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 26f, paints.tableHeaderBg)
            canvas.drawText("DENOMINATION", MARGIN_X + 10f, y + 17f, paints.tableHeader)
            canvas.drawText("TYPE", MARGIN_X + 145f, y + 17f, paints.tableHeader)
            canvas.drawText("QTY", MARGIN_X + 270f, y + 17f, paints.tableHeader)
            canvas.drawText("SUBTOTAL", MARGIN_X + CONTENT_WIDTH - 10f, y + 17f, paints.tableHeaderRight)
            y += 26f

            if (lines.isEmpty()) {
                canvas.drawText("No active denominations recorded.", MARGIN_X + 10f, y + 22f, paints.mutedBody)
                y += 32f
            } else {
                lines.forEachIndexed { idx, line ->
                    val rowH = 24f
                    if (idx % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, paints.zebraFill)
                    }
                    canvas.drawText(line.denomLabel, MARGIN_X + 10f, y + 16f, paints.boldBody)
                    canvas.drawText(line.kindLabel, MARGIN_X + 145f, y + 16f, paints.mutedBody)
                    canvas.drawText("x ${line.qtyLabel}", MARGIN_X + 270f, y + 16f, paints.body)
                    canvas.drawText(line.subtotalLabel, MARGIN_X + CONTENT_WIDTH - 10f, y + 16f, paints.amountRight)
                    y += rowH
                    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.divider)
                }
            }

            y += 14f
            val boxHeight = if (record.hasDigitalSettlement) 98f else 66f
            val totalBox = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + boxHeight)
            canvas.drawRoundRect(totalBox, 12f, 12f, paints.summaryBoxBg)
            canvas.drawText(
                if (record.hasDigitalSettlement) "PHYSICAL CASH TOTAL" else "GRAND TOTAL",
                MARGIN_X + 16f,
                y + 24f,
                paints.tableHeader,
            )
            canvas.drawText(
                CurrencyFormatter.formatWhole(record.grandTotal, currency, useIndianGrouping),
                MARGIN_X + CONTENT_WIDTH - 16f,
                y + 28f,
                paints.grandTotalRight,
            )
            val wordLines = CalculationHistoryPdfExporter.wrapText(words, paints.mutedBody, CONTENT_WIDTH - 32f)
            wordLines.take(2).forEachIndexed { idx, wLine ->
                canvas.drawText(wLine, MARGIN_X + 16f, y + 44f + (idx * 13f), paints.mutedBody)
            }
            if (record.hasDigitalSettlement) {
                val digitalSummary = buildList {
                    if (record.upiAmount.signum() > 0) add("UPI ${CurrencyFormatter.formatWhole(record.upiAmount, currency, useIndianGrouping)}")
                    if (record.cardAmount.signum() > 0) add("Card ${CurrencyFormatter.formatWhole(record.cardAmount, currency, useIndianGrouping)}")
                    if (record.bankAmount.signum() > 0) add("Bank ${CurrencyFormatter.formatWhole(record.bankAmount, currency, useIndianGrouping)}")
                }.joinToString("  •  ")
                canvas.drawText(
                    "Digital: $digitalSummary  |  Shift Total: ${CurrencyFormatter.formatWhole(record.shiftGrandTotal, currency, useIndianGrouping)}",
                    MARGIN_X + 16f,
                    y + 84f,
                    paints.boldBody,
                )
            }

            drawFooter(canvas, paints, "Generated $generatedLabel", 1, 1)
            document.finishPage(page)
            activePage = null
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            activePage?.let { runCatching { document.finishPage(it) } }
            runCatching { document.close() }
        }
    }

    private fun writeReportNative(
        pages: List<List<CashCountRecord>>,
        totalRecords: Int,
        summaryLine: String,
        generatedLabel: String,
        shopName: String,
        periodLabel: String,
        outputStream: OutputStream,
    ) {
        val paints = SlipPaints()
        val currency = Currencies.INR
        val document = PdfDocument()
        var activePage: PdfDocument.Page? = null
        val totalPages = pages.size.coerceAtLeast(1)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(36)} — Cash Register"
        } else {
            "Caisse — Cash Register History"
        }
        val headerSubtitle = buildString {
            if (periodLabel.isNotBlank()) append("Period: $periodLabel  •  ")
            append("Generated $generatedLabel  •  $totalRecords Slips")
        }
        try {
            pages.forEachIndexed { pageIndex, pageRecords ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                activePage = page
                val canvas = page.canvas

                drawHeader(
                    canvas = canvas,
                    paints = paints,
                    title = headerTitle,
                    subtitle = headerSubtitle,
                    meta = summaryLine,
                )

                var y = MARGIN_X + HEADER_HEIGHT + 16f
                canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 26f, paints.tableHeaderBg)
                canvas.drawText("DATE", MARGIN_X + 8f, y + 17f, paints.tableHeader)
                canvas.drawText("TYPE / SHIFT", MARGIN_X + 115f, y + 17f, paints.tableHeader)
                canvas.drawText("PARTY / NOTE", MARGIN_X + 235f, y + 17f, paints.tableHeader)
                canvas.drawText("TOTAL", MARGIN_X + CONTENT_WIDTH - 10f, y + 17f, paints.tableHeaderRight)
                y += 26f

                if (pageRecords.isEmpty()) {
                    canvas.drawText("No saved cash slips in this period.", MARGIN_X + 10f, y + 22f, paints.mutedBody)
                } else {
                    pageRecords.forEachIndexed { idx, rec ->
                        val rowH = 26f
                        if (y + rowH > MAX_CONTENT_Y) return@forEachIndexed
                        if (idx % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, paints.zebraFill)
                        }
                        canvas.drawText(DateFormatter.formatDate(rec.timestamp), MARGIN_X + 8f, y + 16f, paints.mutedBody)
                        val typeShift = if (rec.shiftTag.isNotBlank()) {
                            "${rec.flowType.label} (${rec.shiftTag.take(12)})"
                        } else {
                            rec.flowType.label
                        }
                        canvas.drawText(typeShift, MARGIN_X + 115f, y + 16f, paints.body)
                        val desc = rec.partyName.ifBlank { rec.remark.ifBlank { "${rec.totalPieces} pcs" } }.take(28)
                        canvas.drawText(desc, MARGIN_X + 235f, y + 16f, paints.body)
                        canvas.drawText(
                            CurrencyFormatter.formatWhole(rec.grandTotal, currency),
                            MARGIN_X + CONTENT_WIDTH - 10f,
                            y + 16f,
                            paints.amountRight,
                        )
                        y += rowH
                        canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.divider)
                    }
                }

                val footerLabel = if (shopName.isNotBlank()) {
                    "${shopName.trim().take(28)} • Caisse Audit Report"
                } else {
                    "Caisse • Cash Register Report"
                }
                drawFooter(canvas, paints, footerLabel, pageIndex + 1, totalPages)
                document.finishPage(page)
                activePage = null
            }
            document.writeTo(outputStream)
            outputStream.flush()
        } finally {
            activePage?.let { runCatching { document.finishPage(it) } }
            runCatching { document.close() }
        }
    }

    private fun writeSingleSlipFallbackPdf14(
        record: CashCountRecord,
        lines: List<SlipLine>,
        words: String,
        useIndianGrouping: Boolean,
        recordDateLabel: String,
        generatedLabel: String,
        shopName: String,
        outputStream: OutputStream,
    ) {
        val currency = Currencies.INR
        val sb = StringBuilder(2048)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(36)} - Cash Slip"
        } else {
            "Caisse - Cash Count Slip"
        }
        appendFallbackRect(sb, MARGIN_X, MARGIN_X, CONTENT_WIDTH, HEADER_HEIGHT, 0f, 0.427f, 0.239f)
        appendFallbackText(sb, headerTitle, MARGIN_X + 18f, MARGIN_X + 30f, "F2", 18f, 1f, 1f, 1f)
        appendFallbackText(sb, "${record.flowType.label} | $recordDateLabel", MARGIN_X + 18f, MARGIN_X + 50f, "F1", 10.5f, 0.86f, 0.97f, 0.91f)
        val meta = buildString {
            if (record.shiftTag.isNotBlank()) append("Shift: ${record.shiftTag} | ")
            if (record.drawerName.isNotBlank() && record.drawerName != "Main Register") {
                append("Drawer: ${record.drawerName} | ")
            }
            append("Pieces: ${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)}")
        }
        appendFallbackText(sb, meta, MARGIN_X + 18f, MARGIN_X + 67f, "F2", 9.5f, 0.70f, 0.96f, 0.77f)

        var y = MARGIN_X + HEADER_HEIGHT + 22f
        if (record.partyName.isNotBlank()) {
            appendFallbackText(sb, "Party: ${record.partyName}", MARGIN_X, y, "F2", 10.5f, 0.08f, 0.11f, 0.09f)
            y += 16f
        }
        if (record.remark.isNotBlank()) {
            appendFallbackText(sb, "Note: ${record.remark}", MARGIN_X, y, "F1", 10f, 0.24f, 0.29f, 0.25f)
            y += 16f
        }
        y += 6f
        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 24f, 0.906f, 0.941f, 0.902f)
        appendFallbackText(sb, "DENOMINATION", MARGIN_X + 10f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
        appendFallbackText(sb, "TYPE", MARGIN_X + 145f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
        appendFallbackText(sb, "QTY", MARGIN_X + 270f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
        appendFallbackText(sb, "SUBTOTAL", MARGIN_X + 410f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
        y += 24f

        lines.forEachIndexed { idx, line ->
            if (idx % 2 == 1) {
                appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 22f, 0.953f, 0.988f, 0.945f)
            }
            appendFallbackText(sb, line.denomLabel, MARGIN_X + 10f, y + 15f, "F2", 10f, 0.08f, 0.11f, 0.09f)
            appendFallbackText(sb, line.kindLabel, MARGIN_X + 145f, y + 15f, "F1", 9.5f, 0.24f, 0.29f, 0.25f)
            appendFallbackText(sb, "x ${line.qtyLabel}", MARGIN_X + 270f, y + 15f, "F1", 10f, 0.08f, 0.11f, 0.09f)
            appendFallbackText(sb, line.subtotalLabel, MARGIN_X + 410f, y + 15f, "F2", 10.5f, 0f, 0.427f, 0.239f)
            y += 22f
        }

        y += 18f
        val boxHeight = if (record.hasDigitalSettlement) 76f else 56f
        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, boxHeight, 0.906f, 0.941f, 0.902f)
        appendFallbackText(sb, "GRAND TOTAL: ${CurrencyFormatter.formatWhole(record.grandTotal, currency, useIndianGrouping)}", MARGIN_X + 14f, y + 24f, "F2", 13f, 0f, 0.427f, 0.239f)
        appendFallbackText(sb, words.take(92), MARGIN_X + 14f, y + 42f, "F1", 9.5f, 0.24f, 0.29f, 0.25f)
        if (record.hasDigitalSettlement) {
            appendFallbackText(
                sb,
                "Digital: ${CurrencyFormatter.formatWhole(record.digitalTotal, currency, useIndianGrouping)} | Shift Total: ${CurrencyFormatter.formatWhole(record.shiftGrandTotal, currency, useIndianGrouping)}",
                MARGIN_X + 14f,
                y + 62f,
                "F2",
                9.5f,
                0.08f,
                0.11f,
                0.09f,
            )
        }
        appendFallbackText(sb, "Generated $generatedLabel", MARGIN_X, FOOTER_Y, "F1", 8.5f, 0.42f, 0.48f, 0.43f)
        appendFallbackText(sb, "Page 1 / 1", MARGIN_X + CONTENT_WIDTH - 56f, FOOTER_Y, "F1", 8.5f, 0.42f, 0.48f, 0.43f)

        writePdf14Pages(listOf(sb.toString()), outputStream)
    }

    private fun writeReportFallbackPdf14(
        pages: List<List<CashCountRecord>>,
        totalRecords: Int,
        summaryLine: String,
        generatedLabel: String,
        shopName: String,
        periodLabel: String,
        outputStream: OutputStream,
    ) {
        val currency = Currencies.INR
        val totalPages = pages.size.coerceAtLeast(1)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(36)} - Cash Register"
        } else {
            "Caisse - Cash Register History"
        }
        val subtitle = buildString {
            if (periodLabel.isNotBlank()) append("Period: $periodLabel | ")
            append("Generated $generatedLabel | $totalRecords Slips")
        }
        val streams = pages.mapIndexed { pageIdx, pageRecords ->
            val sb = StringBuilder(2048)
            appendFallbackRect(sb, MARGIN_X, MARGIN_X, CONTENT_WIDTH, HEADER_HEIGHT, 0f, 0.427f, 0.239f)
            appendFallbackText(sb, headerTitle, MARGIN_X + 18f, MARGIN_X + 30f, "F2", 18f, 1f, 1f, 1f)
            appendFallbackText(sb, subtitle.take(92), MARGIN_X + 18f, MARGIN_X + 50f, "F1", 10.5f, 0.86f, 0.97f, 0.91f)
            appendFallbackText(sb, summaryLine.take(95), MARGIN_X + 18f, MARGIN_X + 67f, "F2", 9f, 0.70f, 0.96f, 0.77f)

            var y = MARGIN_X + HEADER_HEIGHT + 16f
            appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 24f, 0.906f, 0.941f, 0.902f)
            appendFallbackText(sb, "DATE", MARGIN_X + 8f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
            appendFallbackText(sb, "TYPE / SHIFT", MARGIN_X + 115f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
            appendFallbackText(sb, "PARTY / NOTE", MARGIN_X + 235f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
            appendFallbackText(sb, "TOTAL", MARGIN_X + 410f, y + 16f, "F2", 9.5f, 0.08f, 0.11f, 0.09f)
            y += 24f

            if (pageRecords.isEmpty()) {
                appendFallbackText(sb, "No saved cash slips in this period.", MARGIN_X + 10f, y + 20f, "F1", 9.5f, 0.24f, 0.29f, 0.25f)
            } else {
                pageRecords.forEachIndexed { idx, rec ->
                    if (idx % 2 == 1) {
                        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 24f, 0.953f, 0.988f, 0.945f)
                    }
                    appendFallbackText(sb, DateFormatter.formatDate(rec.timestamp), MARGIN_X + 8f, y + 16f, "F1", 9.5f, 0.24f, 0.29f, 0.25f)
                    val typeShift = if (rec.shiftTag.isNotBlank()) "${rec.flowType.label} (${rec.shiftTag.take(10)})" else rec.flowType.label
                    appendFallbackText(sb, typeShift, MARGIN_X + 115f, y + 16f, "F1", 9.5f, 0.08f, 0.11f, 0.09f)
                    val desc = rec.partyName.ifBlank { rec.remark.ifBlank { "${rec.totalPieces} pcs" } }.take(26)
                    appendFallbackText(sb, desc, MARGIN_X + 235f, y + 16f, "F1", 9.5f, 0.08f, 0.11f, 0.09f)
                    appendFallbackText(sb, CurrencyFormatter.formatWhole(rec.grandTotal, currency), MARGIN_X + 410f, y + 16f, "F2", 10.5f, 0f, 0.427f, 0.239f)
                    y += 24f
                }
            }

            appendFallbackText(sb, "Caisse - Cash Register Report", MARGIN_X, FOOTER_Y, "F1", 8.5f, 0.42f, 0.48f, 0.43f)
            appendFallbackText(sb, "Page ${pageIdx + 1} / $totalPages", MARGIN_X + CONTENT_WIDTH - 58f, FOOTER_Y, "F1", 8.5f, 0.42f, 0.48f, 0.43f)
            sb.toString()
        }
        writePdf14Pages(streams, outputStream)
    }

    private fun writePdf14Pages(pageStreams: List<String>, outputStream: OutputStream) {
        val totalPages = pageStreams.size.coerceAtLeast(1)
        val objects = mutableListOf<ByteArray>()
        val pageObjIds = (0 until totalPages).map { 5 + (it * 2) }

        objects.add("<< /Type /Catalog /Pages 2 0 R >>".toByteArray(Charsets.US_ASCII))
        val kidsRef = pageObjIds.joinToString(" ") { "$it 0 R" }
        objects.add("<< /Type /Pages /Kids [$kidsRef] /Count $totalPages >>".toByteArray(Charsets.US_ASCII))
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".toByteArray(Charsets.US_ASCII))
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>".toByteArray(Charsets.US_ASCII))

        for (i in 0 until totalPages) {
            val contentObjId = 6 + (i * 2)
            val pageDict = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentObjId 0 R >>"
            objects.add(pageDict.toByteArray(Charsets.US_ASCII))

            val body = pageStreams[i].toByteArray(Charsets.US_ASCII)
            val head = "<< /Length ${body.size} >>\nstream\n".toByteArray(Charsets.US_ASCII)
            val tail = "\nendstream".toByteArray(Charsets.US_ASCII)
            objects.add(head + body + tail)
        }

        val out = ByteArrayOutputStream(4096)
        val offsets = IntArray(objects.size + 1)
        out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))
        objects.forEachIndexed { idx, obj ->
            val objId = idx + 1
            offsets[objId] = out.size()
            out.write("$objId 0 obj\n".toByteArray(Charsets.US_ASCII))
            out.write(obj)
            out.write("\nendobj\n".toByteArray(Charsets.US_ASCII))
        }
        val xrefOffset = out.size()
        out.write("xref\n0 ${objects.size + 1}\n".toByteArray(Charsets.US_ASCII))
        out.write("0000000000 65535 f \n".toByteArray(Charsets.US_ASCII))
        for (i in 1..objects.size) {
            out.write(String.format(Locale.US, "%010d 00000 n \n", offsets[i]).toByteArray(Charsets.US_ASCII))
        }
        out.write("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n".toByteArray(Charsets.US_ASCII))
        outputStream.write(out.toByteArray())
        outputStream.flush()
    }

    private fun appendFallbackRect(sb: StringBuilder, x: Float, topY: Float, w: Float, h: Float, r: Float, g: Float, b: Float) {
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg %.1f %.1f %.1f %.1f re f\n", r, g, b, x, PAGE_HEIGHT - topY - h, w, h))
    }

    private fun appendFallbackText(sb: StringBuilder, raw: String, x: Float, baselineTopY: Float, font: String, size: Float, r: Float, g: Float, b: Float) {
        val safe = escapePdfAscii(raw)
        sb.append(String.format(Locale.US, "BT /%s %.1f Tf %.3f %.3f %.3f rg %.1f %.1f Td (%s) Tj ET\n", font, size, r, g, b, x, PAGE_HEIGHT - baselineTopY, safe))
    }

    private fun escapePdfAscii(raw: String): String {
        val normalized = raw
            .replace("₹", "Rs.")
            .replace("×", "x")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("—", "-")
            .replace("•", "|")
        val sb = StringBuilder(normalized.length + 8)
        for (ch in normalized) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '(' -> sb.append("\\(")
                ')' -> sb.append("\\)")
                in ' '..'~' -> sb.append(ch)
                else -> sb.append(' ')
            }
        }
        return sb.toString()
    }

    private fun drawHeader(
        canvas: Canvas,
        paints: SlipPaints,
        title: String,
        subtitle: String,
        meta: String,
    ) {
        val rect = RectF(MARGIN_X, MARGIN_X, MARGIN_X + CONTENT_WIDTH, MARGIN_X + HEADER_HEIGHT)
        canvas.drawRoundRect(rect, 14f, 14f, paints.headerBg)
        canvas.drawText(title, MARGIN_X + 18f, MARGIN_X + 30f, paints.headerTitle)
        canvas.drawText(subtitle, MARGIN_X + 18f, MARGIN_X + 50f, paints.headerSubtitle)
        canvas.drawText(meta, MARGIN_X + 18f, MARGIN_X + 67f, paints.headerMeta)
    }

    private fun drawFooter(
        canvas: Canvas,
        paints: SlipPaints,
        leftText: String,
        pageNumber: Int,
        totalPages: Int,
    ) {
        canvas.drawLine(MARGIN_X, FOOTER_Y - 14f, MARGIN_X + CONTENT_WIDTH, FOOTER_Y - 14f, paints.divider)
        canvas.drawText(leftText, MARGIN_X, FOOTER_Y, paints.footer)
        canvas.drawText("Page $pageNumber / $totalPages", MARGIN_X + CONTENT_WIDTH, FOOTER_Y, paints.footerRight)
    }

    private class SlipPaints {
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 109, 61)
            style = Paint.Style.FILL
        }
        val headerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 248, 232)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val headerMeta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(178, 244, 196)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(231, 240, 230)
            style = Paint.Style.FILL
        }
        val summaryBoxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(234, 247, 237)
            style = Paint.Style.FILL
        }
        val tableHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 29, 23)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderRight = Paint(tableHeader).apply { textAlign = Paint.Align.RIGHT }
        val zebraFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(243, 252, 241)
            style = Paint.Style.FILL
        }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(198, 214, 199)
            strokeWidth = 0.75f
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 29, 23)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(21, 29, 23)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(60, 74, 63)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val amountRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 109, 61)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val grandTotalRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(0, 109, 61)
            textSize = 16f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(108, 123, 110)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerRight = Paint(footer).apply { textAlign = Paint.Align.RIGHT }
    }
}
