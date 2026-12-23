/**
 * Native Android [PdfDocument] exporter for cash count slips and register reports.
 *
 * Renders paginated A4 (595 x 842 pt) documents in the light print palette across
 * Android 7 to 16 via SAF CreateDocument, falling back to a minimal PDF 1.4 writer
 * when SkPDF is unavailable (for example, in JVM unit tests).
 *
 * @module core/export/CashSlipPdfExporter
 * @fileoverview Export cash slips and ledger PDFs
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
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
import com.cashcounter.ledger.core.model.DenominationSpec
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.math.BigInteger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CashSlipPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val HEADER_HEIGHT = 88f
    private const val TABLE_HEADER_HEIGHT = 28f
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
        val currency = Currencies.byCode(record.currencyCode)
        val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping
        val activeRows = currency.denominations.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) {
                val subMinor = spec.subtotalMinor(qty)
                SlipLine(
                    spec = spec,
                    denomLabel = spec.formattedBadgeLabel(currency.symbol),
                    kindLabel = spec.displayKind,
                    qtyLabel = CurrencyFormatter.formatDigits(qty, useIndianGrouping),
                    subtotalLabel = CurrencyFormatter.formatMinorUnits(subMinor, currency, useIndianGrouping),
                )
            } else {
                null
            }
        }
        val words = NumberToWordsConverter.convertMinorUnits(record.exactGrandTotalMinor(), currency, wordsLanguage)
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
        val currency = records.firstOrNull()?.let { Currencies.byCode(it.currencyCode) } ?: Currencies.INR
        val useIndian = currency.useIndianGrouping
        val generatedLabel = DateFormatter.formatDateTime(generatedAtMillis)
        var totalInMinor = BigInteger.ZERO
        var totalOutMinor = BigInteger.ZERO
        var totalDigital = BigInteger.ZERO
        var matchCount = 0
        var excessCount = 0
        var shortageCount = 0
        for (rec in records) {
            val recGrandMinor = rec.exactGrandTotalMinor()
            when (rec.flowType) {
                CashFlowType.CASH_IN -> totalInMinor = totalInMinor.add(recGrandMinor)
                CashFlowType.CASH_OUT -> totalOutMinor = totalOutMinor.add(recGrandMinor)
                CashFlowType.COUNT_ONLY -> Unit
            }
            totalDigital = totalDigital.add(rec.digitalTotal)
            when (rec.varianceStatus()) {
                TillVarianceStatus.EXACT_MATCH -> matchCount++
                TillVarianceStatus.EXCESS -> excessCount++
                TillVarianceStatus.SHORTAGE -> shortageCount++
                TillVarianceStatus.NONE -> Unit
            }
        }
        val reconciledCount = matchCount + excessCount + shortageCount
        val summaryLine = buildString {
            append("Cash In: ${CurrencyFormatter.formatMinorUnits(totalInMinor, currency, useIndian)}")
            append("  •  Cash Out: ${CurrencyFormatter.formatMinorUnits(totalOutMinor, currency, useIndian)}")
            append("  •  Net: ${CurrencyFormatter.formatMinorUnits(totalInMinor.subtract(totalOutMinor), currency, useIndian)}")
            if (totalDigital.signum() > 0) {
                append("  •  Digital: ${CurrencyFormatter.formatWhole(totalDigital, currency, useIndian)}")
            }
            if (reconciledCount > 0) {
                append("  •  Targets: $reconciledCount ($matchCount OK, $excessCount +, $shortageCount -)")
            }
        }

        val rowsPerPage = 22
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
        val spec: DenominationSpec,
        val denomLabel: String,
        val kindLabel: String,
        val qtyLabel: String,
        val subtotalLabel: String,
    )

    private data class PillPalette(
        val fill: Int,
        val stroke: Int,
        val text: Int,
    )

    private data class FallbackReconPalette(
        val fillR: Float,
        val fillG: Float,
        val fillB: Float,
        val textR: Float,
        val textG: Float,
        val textB: Float,
    )

    private data class FallbackVarianceStyle(
        val label: String,
        val r: Float,
        val g: Float,
        val b: Float,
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
        val currency = Currencies.byCode(record.currencyCode)
        val document = PdfDocument()
        var activePage: PdfDocument.Page? = null
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            val page = document.startPage(pageInfo)
            activePage = page
            val canvas = page.canvas

            // Clean white page background
            canvas.drawColor(Color.WHITE)

            val headerTitle = if (shopName.isNotBlank()) {
                "${shopName.trim().take(26)} - Cash Slip"
            } else {
                "Caisse - Cash Count Slip"
            }
            val metaLine = buildString {
                if (record.drawerName.isNotBlank() && record.drawerName != CashCountRecord.DEFAULT_DRAWER_NAME) {
                    append("${record.drawerName}  •  ")
                }
                if (record.shiftTag.isNotBlank()) append("Shift: ${record.shiftTag}  •  ")
                append("${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)} Pieces")
            }
            drawHeader(
                canvas = canvas,
                paints = paints,
                title = headerTitle,
                subtitle = recordDateLabel,
                meta = metaLine,
                pillText = record.flowType.label.uppercase(),
            )

            var y = MARGIN_X + HEADER_HEIGHT + 18f

            // Optional Party / Remark warm cream box with ink border
            if (record.partyName.isNotBlank() || record.remark.isNotBlank()) {
                val hasBoth = record.partyName.isNotBlank() && record.remark.isNotBlank()
                val metaH = if (hasBoth) 46f else 28f
                val metaRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + metaH)
                canvas.drawRoundRect(metaRect, 10f, 10f, paints.zebraFill)
                canvas.drawRoundRect(metaRect, 10f, 10f, paints.thinInkStroke)
                var textY = y + 18f
                if (record.partyName.isNotBlank()) {
                    canvas.drawText("Party: ${record.partyName.take(64)}", MARGIN_X + 14f, textY, paints.boldBody)
                    textY += 16f
                }
                if (record.remark.isNotBlank()) {
                    canvas.drawText("Note: ${record.remark.take(72)}", MARGIN_X + 14f, textY, paints.mutedBody)
                }
                y += metaH + 16f
            }

            // Table Header (warm sand #F2EDDE + crisp ink border)
            val thRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + TABLE_HEADER_HEIGHT)
            canvas.drawRoundRect(thRect, 8f, 8f, paints.tableHeaderBg)
            canvas.drawRoundRect(thRect, 8f, 8f, paints.thinInkStroke)
            canvas.drawText("DENOMINATION", MARGIN_X + 12f, y + 18f, paints.tableHeader)
            canvas.drawText("TYPE", MARGIN_X + 145f, y + 18f, paints.tableHeader)
            canvas.drawText("QTY", MARGIN_X + 270f, y + 18f, paints.tableHeader)
            canvas.drawText("SUBTOTAL", MARGIN_X + CONTENT_WIDTH - 12f, y + 18f, paints.tableHeaderRight)
            y += TABLE_HEADER_HEIGHT + 4f

            if (lines.isEmpty()) {
                canvas.drawText("No active denominations recorded.", MARGIN_X + 12f, y + 24f, paints.mutedBody)
                y += 36f
            } else {
                val pillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
                val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 0.9f
                }
                val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }

                lines.forEachIndexed { idx, line ->
                    val rowH = 28f
                    if (idx % 2 == 1) {
                        canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, paints.zebraFill)
                    }
                    // Pastel denomination pill badge
                    val pillStyle = denominationPill(line.spec)
                    pillFill.color = pillStyle.fill
                    pillStroke.color = pillStyle.stroke
                    pillText.color = pillStyle.text
                    val pillRect = RectF(MARGIN_X + 10f, y + 5f, MARGIN_X + 78f, y + rowH - 5f)
                    canvas.drawRoundRect(pillRect, 6f, 6f, pillFill)
                    canvas.drawRoundRect(pillRect, 6f, 6f, pillStroke)
                    canvas.drawText(line.denomLabel, pillRect.centerX(), pillRect.centerY() + 3.5f, pillText)

                    val baseY = y + 18f
                    canvas.drawText(line.kindLabel, MARGIN_X + 145f, baseY, paints.mutedBody)
                    canvas.drawText("× ${line.qtyLabel}", MARGIN_X + 270f, baseY, paints.boldBody)
                    canvas.drawText(line.subtotalLabel, MARGIN_X + CONTENT_WIDTH - 12f, baseY, paints.amountRight)
                    y += rowH
                    canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.divider)
                }
            }

            // Signature Lime Grand Total Summary Card (#CAED6F + #141414 border)
            y += 18f
            val wordLines = CalculationHistoryPdfExporter.wrapText(words, paints.summaryWords, CONTENT_WIDTH - 36f)
            val baseBoxHeight = if (wordLines.size > 1) 82f else 68f
            val boxHeight = if (record.hasDigitalSettlement) baseBoxHeight + 28f else baseBoxHeight
            val totalBox = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + boxHeight)
            canvas.drawRoundRect(totalBox, 12f, 12f, paints.summaryBoxBg)
            canvas.drawRoundRect(totalBox, 12f, 12f, paints.inkStroke)

            canvas.drawText(
                if (record.hasDigitalSettlement) "PHYSICAL CASH TOTAL" else "GRAND TOTAL",
                MARGIN_X + 18f,
                y + 24f,
                paints.summaryLabel,
            )

            // Auto-scale right-aligned grand total to prevent clipping on arbitrarily large BigInteger totals
            val totalStr = CurrencyFormatter.formatMinorUnits(record.exactCashTotalMinor(), currency, useIndianGrouping)
            val scaledTotalPaint = Paint(paints.grandTotalRight)
            while (scaledTotalPaint.textSize > 11f && scaledTotalPaint.measureText(totalStr) > 280f) {
                scaledTotalPaint.textSize -= 0.75f
            }
            canvas.drawText(
                totalStr,
                MARGIN_X + CONTENT_WIDTH - 18f,
                y + 29f,
                scaledTotalPaint,
            )
            wordLines.take(2).forEachIndexed { idx, wLine ->
                canvas.drawText(wLine, MARGIN_X + 18f, y + 48f + (idx * 14f), paints.summaryWords)
            }
            if (record.hasDigitalSettlement) {
                val digitalSummary = buildList {
                    if (record.upiAmount.signum() > 0) add("UPI ${CurrencyFormatter.formatWhole(record.upiAmount, currency, useIndianGrouping)}")
                    if (record.cardAmount.signum() > 0) add("Card ${CurrencyFormatter.formatWhole(record.cardAmount, currency, useIndianGrouping)}")
                    if (record.bankAmount.signum() > 0) add("Bank ${CurrencyFormatter.formatWhole(record.bankAmount, currency, useIndianGrouping)}")
                }.joinToString("  •  ")
                canvas.drawText(
                    "Digital: $digitalSummary  •  Shift Total: ${CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)}",
                    MARGIN_X + 18f,
                    y + boxHeight - 14f,
                    paints.boldBody,
                )
            }

            // Optional Expected Cash Reconciliation Card
            val expectedMinor = record.exactExpectedAmountMinor()
            val varianceMinor = record.varianceMinor()
            val varianceStatus = record.varianceStatus()
            if (expectedMinor != null && varianceMinor != null && varianceStatus != TillVarianceStatus.NONE) {
                val reconY = y + boxHeight + 12f
                val reconH = 44f
                val (fillRgb, strokeRgb) = when (varianceStatus) {
                    TillVarianceStatus.EXACT_MATCH -> Color.rgb(235, 246, 200) to Color.rgb(62, 80, 4)
                    TillVarianceStatus.EXCESS -> Color.rgb(220, 252, 231) to Color.rgb(22, 101, 52)
                    TillVarianceStatus.SHORTAGE -> Color.rgb(254, 226, 226) to Color.rgb(153, 27, 27)
                    TillVarianceStatus.NONE -> Color.WHITE to Color.BLACK
                }
                val reconFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fillRgb
                    style = Paint.Style.FILL
                }
                val reconStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = strokeRgb
                    style = Paint.Style.STROKE
                    strokeWidth = 1.1f
                }
                val reconTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = strokeRgb
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val reconRight = Paint(reconTitle).apply {
                    textSize = 11f
                    textAlign = Paint.Align.RIGHT
                }
                val reconRect = RectF(MARGIN_X, reconY, MARGIN_X + CONTENT_WIDTH, reconY + reconH)
                canvas.drawRoundRect(reconRect, 10f, 10f, reconFill)
                canvas.drawRoundRect(reconRect, 10f, 10f, reconStroke)

                val varianceText = when (varianceStatus) {
                    TillVarianceStatus.EXACT_MATCH -> CurrencyFormatter.formatMinorUnits(BigInteger.ZERO, currency, useIndianGrouping)
                    TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(varianceMinor, currency, useIndianGrouping)}"
                    TillVarianceStatus.SHORTAGE -> "−${CurrencyFormatter.formatMinorUnits(varianceMinor.abs(), currency, useIndianGrouping)}"
                    TillVarianceStatus.NONE -> ""
                }
                val expectedText = CurrencyFormatter.formatMinorUnits(expectedMinor, currency, useIndianGrouping)
                val countedLabel = if (record.hasDigitalSettlement) "Shift Total" else "Counted"
                val countedText = CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)
                canvas.drawText("RECONCILIATION  •  ${varianceStatus.label.uppercase()}", MARGIN_X + 16f, reconY + 18f, reconTitle)
                canvas.drawText(varianceText, MARGIN_X + CONTENT_WIDTH - 16f, reconY + 19f, reconRight)
                canvas.drawText("Expected: $expectedText  •  $countedLabel: $countedText", MARGIN_X + 16f, reconY + 34f, paints.boldBody)
            }

            drawFooter(canvas, paints, "Caisse  •  Generated $generatedLabel", 1, 1)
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
        val document = PdfDocument()
        var activePage: PdfDocument.Page? = null
        val totalPages = pages.size.coerceAtLeast(1)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(28)} - Cash Register"
        } else {
            "Caisse - Cash Register History"
        }
        val headerSubtitle = buildString {
            if (periodLabel.isNotBlank()) append("Period: $periodLabel  •  ")
            append("Generated $generatedLabel")
        }
        try {
            pages.forEachIndexed { pageIndex, pageRecords ->
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                activePage = page
                val canvas = page.canvas

                // Clean white page background
                canvas.drawColor(Color.WHITE)

                drawHeader(
                    canvas = canvas,
                    paints = paints,
                    title = headerTitle,
                    subtitle = headerSubtitle,
                    meta = summaryLine,
                    pillText = "$totalRecords SLIPS",
                )

                var y = MARGIN_X + HEADER_HEIGHT + 18f
                val thRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + TABLE_HEADER_HEIGHT)
                canvas.drawRoundRect(thRect, 8f, 8f, paints.tableHeaderBg)
                canvas.drawRoundRect(thRect, 8f, 8f, paints.thinInkStroke)
                canvas.drawText("DATE", MARGIN_X + 10f, y + 18f, paints.tableHeader)
                canvas.drawText("TYPE / SHIFT", MARGIN_X + 105f, y + 18f, paints.tableHeader)
                canvas.drawText("PARTY / NOTE", MARGIN_X + 215f, y + 18f, paints.tableHeader)
                canvas.drawText("VARIANCE", MARGIN_X + 348f, y + 18f, paints.tableHeader)
                canvas.drawText("TOTAL", MARGIN_X + CONTENT_WIDTH - 12f, y + 18f, paints.tableHeaderRight)
                y += TABLE_HEADER_HEIGHT + 4f

                if (pageRecords.isEmpty()) {
                    canvas.drawText("No saved cash slips in this period.", MARGIN_X + 12f, y + 24f, paints.mutedBody)
                } else {
                    val reconCellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 8.5f
                        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    }
                    pageRecords.forEachIndexed { idx, rec ->
                        val rowH = 27f
                        if (y + rowH > MAX_CONTENT_Y) return@forEachIndexed
                        if (idx % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowH, paints.zebraFill)
                        }
                        canvas.drawText(DateFormatter.formatDate(rec.timestamp), MARGIN_X + 10f, y + 17f, paints.mutedBody)
                        val typeShift = if (rec.shiftTag.isNotBlank()) {
                            "${rec.flowType.label} (${rec.shiftTag.take(10)})"
                        } else {
                            rec.flowType.label
                        }
                        canvas.drawText(typeShift, MARGIN_X + 105f, y + 17f, paints.body)
                        val desc = rec.partyName.ifBlank { rec.remark.ifBlank { "${rec.totalPieces} pcs" } }.take(20)
                        canvas.drawText(desc, MARGIN_X + 215f, y + 17f, paints.body)
                        val recCurrency = Currencies.byCode(rec.currencyCode)
                        val recStatus = rec.varianceStatus()
                        val recVarMinor = rec.varianceMinor()
                        if (recVarMinor != null && recStatus != TillVarianceStatus.NONE) {
                            val (varLabel, varColor) = when (recStatus) {
                                TillVarianceStatus.EXACT_MATCH -> "Match" to Color.rgb(62, 80, 4)
                                TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(recVarMinor, recCurrency, recCurrency.useIndianGrouping)}" to Color.rgb(22, 101, 52)
                                TillVarianceStatus.SHORTAGE -> "−${CurrencyFormatter.formatMinorUnits(recVarMinor.abs(), recCurrency, recCurrency.useIndianGrouping)}" to Color.rgb(153, 27, 27)
                                TillVarianceStatus.NONE -> "" to Color.DKGRAY
                            }
                            reconCellPaint.color = varColor
                            canvas.drawText(varLabel.take(14), MARGIN_X + 348f, y + 17f, reconCellPaint)
                        }
                        canvas.drawText(
                            CurrencyFormatter.formatMinorUnits(rec.exactGrandTotalMinor(), recCurrency, recCurrency.useIndianGrouping),
                            MARGIN_X + CONTENT_WIDTH - 12f,
                            y + 17f,
                            paints.amountRight,
                        )
                        y += rowH
                        canvas.drawLine(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y, paints.divider)
                    }
                }

                val footerLabel = if (shopName.isNotBlank()) {
                    "${shopName.trim().take(28)}  •  Caisse Audit Report"
                } else {
                    "Caisse  •  Cash Register Report"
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
        val currency = Currencies.byCode(record.currencyCode)
        val sb = StringBuilder(2048)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(34)} - Cash Slip"
        } else {
            "Caisse - Cash Count Slip"
        }
        // Signature Lime Header (#CAED6F) with #141414 ink border
        appendFallbackRect(sb, MARGIN_X, MARGIN_X, CONTENT_WIDTH, HEADER_HEIGHT, 0.792f, 0.929f, 0.435f, strokeInk = true)
        appendFallbackText(sb, headerTitle, MARGIN_X + 18f, MARGIN_X + 30f, "F2", 18f, 0.078f, 0.078f, 0.078f)
        appendFallbackText(sb, "${record.flowType.label} | $recordDateLabel", MARGIN_X + 18f, MARGIN_X + 52f, "F1", 10.5f, 0.243f, 0.314f, 0.016f)
        val meta = buildString {
            if (record.shiftTag.isNotBlank()) append("Shift: ${record.shiftTag} | ")
            if (record.drawerName.isNotBlank() && record.drawerName != CashCountRecord.DEFAULT_DRAWER_NAME) {
                append("Drawer: ${record.drawerName} | ")
            }
            append("Pieces: ${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)}")
        }
        appendFallbackText(sb, meta, MARGIN_X + 18f, MARGIN_X + 70f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)

        var y = MARGIN_X + HEADER_HEIGHT + 22f
        if (record.partyName.isNotBlank()) {
            appendFallbackText(sb, "Party: ${record.partyName}", MARGIN_X, y, "F2", 10.5f, 0.078f, 0.078f, 0.078f)
            y += 16f
        }
        if (record.remark.isNotBlank()) {
            appendFallbackText(sb, "Note: ${record.remark}", MARGIN_X, y, "F1", 10f, 0.349f, 0.349f, 0.349f)
            y += 16f
        }
        y += 6f
        // Warm sand table header (#F2EDDE) with ink border
        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 26f, 0.949f, 0.929f, 0.871f, strokeInk = true)
        appendFallbackText(sb, "DENOMINATION", MARGIN_X + 10f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        appendFallbackText(sb, "TYPE", MARGIN_X + 145f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        appendFallbackText(sb, "QTY", MARGIN_X + 270f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        appendFallbackText(sb, "SUBTOTAL", MARGIN_X + 410f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        y += 28f

        lines.forEachIndexed { idx, line ->
            if (idx % 2 == 1) {
                // Warm cream zebra fill (#FFFBEE)
                appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 24f, 1.000f, 0.984f, 0.933f)
            }
            appendFallbackText(sb, line.denomLabel, MARGIN_X + 10f, y + 16f, "F2", 10f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, line.kindLabel, MARGIN_X + 145f, y + 16f, "F1", 9.5f, 0.349f, 0.349f, 0.349f)
            appendFallbackText(sb, "x ${line.qtyLabel}", MARGIN_X + 270f, y + 16f, "F2", 10f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, line.subtotalLabel, MARGIN_X + 410f, y + 16f, "F2", 10.5f, 0.078f, 0.078f, 0.078f)
            y += 24f
        }

        y += 18f
        val boxHeight = if (record.hasDigitalSettlement) 82f else 62f
        // Signature Lime Summary Card (#CAED6F) with ink border
        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, boxHeight, 0.792f, 0.929f, 0.435f, strokeInk = true)
        appendFallbackText(sb, "GRAND TOTAL: ${CurrencyFormatter.formatMinorUnits(record.exactCashTotalMinor(), currency, useIndianGrouping)}", MARGIN_X + 16f, y + 26f, "F2", 13.5f, 0.078f, 0.078f, 0.078f)
        appendFallbackText(sb, words.take(92), MARGIN_X + 16f, y + 46f, "F1", 9.5f, 0.243f, 0.314f, 0.016f)
        if (record.hasDigitalSettlement) {
            appendFallbackText(
                sb,
                "Digital: ${CurrencyFormatter.formatWhole(record.digitalTotal, currency, useIndianGrouping)} | Shift Total: ${CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)}",
                MARGIN_X + 16f,
                y + 66f,
                "F2",
                9.5f,
                0.078f,
                0.078f,
                0.078f,
            )
        }
        val expectedMinor = record.exactExpectedAmountMinor()
        val varianceMinor = record.varianceMinor()
        val varianceStatus = record.varianceStatus()
        if (expectedMinor != null && varianceMinor != null && varianceStatus != TillVarianceStatus.NONE) {
            val reconY = y + boxHeight + 12f
            val reconH = 44f
            val reconStyle = when (varianceStatus) {
                TillVarianceStatus.EXACT_MATCH -> FallbackReconPalette(0.922f, 0.965f, 0.784f, 0.243f, 0.314f, 0.016f)
                TillVarianceStatus.EXCESS -> FallbackReconPalette(0.863f, 0.988f, 0.906f, 0.086f, 0.396f, 0.204f)
                TillVarianceStatus.SHORTAGE -> FallbackReconPalette(0.996f, 0.886f, 0.886f, 0.600f, 0.106f, 0.106f)
                TillVarianceStatus.NONE -> FallbackReconPalette(1.0f, 1.0f, 1.0f, 0.078f, 0.078f, 0.078f)
            }
            val varianceText = when (varianceStatus) {
                TillVarianceStatus.EXACT_MATCH -> CurrencyFormatter.formatMinorUnits(BigInteger.ZERO, currency, useIndianGrouping)
                TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(varianceMinor, currency, useIndianGrouping)}"
                TillVarianceStatus.SHORTAGE -> "-${CurrencyFormatter.formatMinorUnits(varianceMinor.abs(), currency, useIndianGrouping)}"
                TillVarianceStatus.NONE -> ""
            }
            val expectedText = CurrencyFormatter.formatMinorUnits(expectedMinor, currency, useIndianGrouping)
            val countedLabel = if (record.hasDigitalSettlement) "Shift Total" else "Counted"
            val countedText = CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)
            appendFallbackRect(sb, MARGIN_X, reconY, CONTENT_WIDTH, reconH, reconStyle.fillR, reconStyle.fillG, reconStyle.fillB, strokeInk = true)
            appendFallbackText(sb, "RECONCILIATION (${varianceStatus.label.uppercase()}): $varianceText", MARGIN_X + 16f, reconY + 18f, "F2", 10f, reconStyle.textR, reconStyle.textG, reconStyle.textB)
            appendFallbackText(sb, "Expected: $expectedText | $countedLabel: $countedText", MARGIN_X + 16f, reconY + 34f, "F1", 9.5f, 0.078f, 0.078f, 0.078f)
        }
        appendFallbackText(sb, "Caisse | Generated $generatedLabel", MARGIN_X, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)
        appendFallbackText(sb, "Page 1 / 1", MARGIN_X + CONTENT_WIDTH - 56f, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)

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
        val totalPages = pages.size.coerceAtLeast(1)
        val headerTitle = if (shopName.isNotBlank()) {
            "${shopName.trim().take(34)} - Cash Register"
        } else {
            "Caisse - Cash Register History"
        }
        val subtitle = buildString {
            if (periodLabel.isNotBlank()) append("Period: $periodLabel | ")
            append("Generated $generatedLabel | $totalRecords Slips")
        }
        val streams = pages.mapIndexed { pageIdx, pageRecords ->
            val sb = StringBuilder(2048)
            // Signature Lime Header (#CAED6F) with ink border
            appendFallbackRect(sb, MARGIN_X, MARGIN_X, CONTENT_WIDTH, HEADER_HEIGHT, 0.792f, 0.929f, 0.435f, strokeInk = true)
            appendFallbackText(sb, headerTitle, MARGIN_X + 18f, MARGIN_X + 30f, "F2", 18f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, subtitle.take(92), MARGIN_X + 18f, MARGIN_X + 52f, "F1", 10.5f, 0.243f, 0.314f, 0.016f)
            appendFallbackText(sb, summaryLine.take(95), MARGIN_X + 18f, MARGIN_X + 70f, "F2", 9f, 0.078f, 0.078f, 0.078f)

            var y = MARGIN_X + HEADER_HEIGHT + 18f
            appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 26f, 0.949f, 0.929f, 0.871f, strokeInk = true)
            appendFallbackText(sb, "DATE", MARGIN_X + 8f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, "TYPE / SHIFT", MARGIN_X + 102f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, "PARTY / NOTE", MARGIN_X + 210f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, "VAR", MARGIN_X + 332f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
            appendFallbackText(sb, "TOTAL", MARGIN_X + 414f, y + 17f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
            y += 28f

            if (pageRecords.isEmpty()) {
                appendFallbackText(sb, "No saved cash slips in this period.", MARGIN_X + 10f, y + 20f, "F1", 9.5f, 0.349f, 0.349f, 0.349f)
            } else {
                pageRecords.forEachIndexed { idx, rec ->
                    if (idx % 2 == 1) {
                        appendFallbackRect(sb, MARGIN_X, y, CONTENT_WIDTH, 25f, 1.000f, 0.984f, 0.933f)
                    }
                    appendFallbackText(sb, DateFormatter.formatDate(rec.timestamp), MARGIN_X + 8f, y + 16f, "F1", 9.5f, 0.349f, 0.349f, 0.349f)
                    val typeShift = if (rec.shiftTag.isNotBlank()) "${rec.flowType.label} (${rec.shiftTag.take(8)})" else rec.flowType.label
                    appendFallbackText(sb, typeShift, MARGIN_X + 102f, y + 16f, "F1", 9f, 0.078f, 0.078f, 0.078f)
                    val desc = rec.partyName.ifBlank { rec.remark.ifBlank { "${rec.totalPieces} pcs" } }.take(18)
                    appendFallbackText(sb, desc, MARGIN_X + 210f, y + 16f, "F1", 9f, 0.078f, 0.078f, 0.078f)
                    val recCurrency = Currencies.byCode(rec.currencyCode)
                    val recStatus = rec.varianceStatus()
                    val recVarMinor = rec.varianceMinor()
                    if (recVarMinor != null && recStatus != TillVarianceStatus.NONE) {
                        val varStyle = when (recStatus) {
                            TillVarianceStatus.EXACT_MATCH -> FallbackVarianceStyle("Match", 0.243f, 0.314f, 0.016f)
                            TillVarianceStatus.EXCESS -> FallbackVarianceStyle("+${CurrencyFormatter.formatMinorUnits(recVarMinor, recCurrency, recCurrency.useIndianGrouping)}", 0.086f, 0.396f, 0.204f)
                            TillVarianceStatus.SHORTAGE -> FallbackVarianceStyle("-${CurrencyFormatter.formatMinorUnits(recVarMinor.abs(), recCurrency, recCurrency.useIndianGrouping)}", 0.600f, 0.106f, 0.106f)
                            TillVarianceStatus.NONE -> FallbackVarianceStyle("", 0.349f, 0.349f, 0.349f)
                        }
                        appendFallbackText(sb, varStyle.label.take(13), MARGIN_X + 332f, y + 16f, "F2", 8.5f, varStyle.r, varStyle.g, varStyle.b)
                    }
                    appendFallbackText(sb, CurrencyFormatter.formatMinorUnits(rec.exactGrandTotalMinor(), recCurrency, recCurrency.useIndianGrouping), MARGIN_X + 414f, y + 16f, "F2", 10f, 0.078f, 0.078f, 0.078f)
                    y += 25f
                }
            }

            appendFallbackText(sb, "Caisse - Cash Register Report", MARGIN_X, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)
            appendFallbackText(sb, "Page ${pageIdx + 1} / $totalPages", MARGIN_X + CONTENT_WIDTH - 58f, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)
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

    private fun appendFallbackRect(
        sb: StringBuilder,
        x: Float,
        topY: Float,
        w: Float,
        h: Float,
        r: Float,
        g: Float,
        b: Float,
        strokeInk: Boolean = false,
    ) {
        val pdfBottomY = PAGE_HEIGHT - topY - h
        if (strokeInk) {
            sb.append(
                String.format(
                    Locale.US,
                    "%.3f %.3f %.3f rg 0.078 0.078 0.078 RG 1.0 w %.1f %.1f %.1f %.1f re B\n",
                    r,
                    g,
                    b,
                    x,
                    pdfBottomY,
                    w,
                    h,
                ),
            )
        } else {
            sb.append(
                String.format(
                    Locale.US,
                    "%.3f %.3f %.3f rg %.1f %.1f %.1f %.1f re f\n",
                    r,
                    g,
                    b,
                    x,
                    pdfBottomY,
                    w,
                    h,
                ),
            )
        }
    }

    private fun appendFallbackText(
        sb: StringBuilder,
        raw: String,
        x: Float,
        baselineTopY: Float,
        font: String,
        size: Float,
        r: Float,
        g: Float,
        b: Float,
    ) {
        val safe = escapePdfAscii(raw)
        sb.append(
            String.format(
                Locale.US,
                "BT /%s %.1f Tf %.3f %.3f %.3f rg %.1f %.1f Td (%s) Tj ET\n",
                font,
                size,
                r,
                g,
                b,
                x,
                PAGE_HEIGHT - baselineTopY,
                safe,
            ),
        )
    }

    private fun escapePdfAscii(raw: String): String {
        val normalized = raw
            .replace("₹", "Rs.")
            .replace("£", "GBP ")
            .replace("€", "EUR ")
            .replace("¢", "c")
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
        pillText: String,
    ) {
        val rect = RectF(MARGIN_X, MARGIN_X, MARGIN_X + CONTENT_WIDTH, MARGIN_X + HEADER_HEIGHT)
        canvas.drawRoundRect(rect, 14f, 14f, paints.headerBg)
        canvas.drawRoundRect(rect, 14f, 14f, paints.inkStroke)

        canvas.drawText(title, MARGIN_X + 18f, MARGIN_X + 32f, paints.headerTitle)
        canvas.drawText(subtitle, MARGIN_X + 18f, MARGIN_X + 52f, paints.headerSubtitle)
        canvas.drawText(meta, MARGIN_X + 18f, MARGIN_X + 71f, paints.headerMeta)

        // Signature dark ink pill on top-right
        val pillW = (paints.pillText.measureText(pillText) + 22f).coerceAtLeast(66f)
        val pillH = 22f
        val pillRect = RectF(
            MARGIN_X + CONTENT_WIDTH - 16f - pillW,
            MARGIN_X + 16f,
            MARGIN_X + CONTENT_WIDTH - 16f,
            MARGIN_X + 16f + pillH,
        )
        canvas.drawRoundRect(pillRect, 11f, 11f, paints.pillBg)
        canvas.drawText(pillText, pillRect.centerX(), pillRect.centerY() + 3.2f, paints.pillText)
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

    private fun denominationPill(spec: DenominationSpec): PillPalette {
        if (spec.isCoin) {
            if (spec.isSubUnit) {
                return when (spec.minorUnitValue) {
                    50L -> PillPalette(Color.rgb(219, 234, 254), Color.rgb(30, 64, 175), Color.rgb(30, 64, 175))
                    25L -> PillPalette(Color.rgb(204, 251, 241), Color.rgb(17, 94, 89), Color.rgb(17, 94, 89))
                    20L -> PillPalette(Color.rgb(237, 233, 254), Color.rgb(91, 33, 182), Color.rgb(91, 33, 182))
                    10L -> PillPalette(Color.rgb(226, 232, 240), Color.rgb(51, 65, 85), Color.rgb(51, 65, 85))
                    5L -> PillPalette(Color.rgb(254, 243, 199), Color.rgb(146, 64, 14), Color.rgb(146, 64, 14))
                    2L -> PillPalette(Color.rgb(255, 237, 213), Color.rgb(154, 52, 18), Color.rgb(154, 52, 18))
                    else -> PillPalette(Color.rgb(254, 226, 226), Color.rgb(153, 27, 27), Color.rgb(153, 27, 27))
                }
            }
            return when (spec.value) {
                20L -> PillPalette(Color.rgb(255, 240, 212), Color.rgb(133, 80, 0), Color.rgb(133, 80, 0))
                10L -> PillPalette(Color.rgb(252, 231, 217), Color.rgb(168, 91, 50), Color.rgb(168, 91, 50))
                5L -> PillPalette(Color.rgb(255, 245, 206), Color.rgb(138, 109, 0), Color.rgb(138, 109, 0))
                2L -> PillPalette(Color.rgb(220, 238, 251), Color.rgb(37, 111, 158), Color.rgb(37, 111, 158))
                else -> PillPalette(Color.rgb(253, 227, 238), Color.rgb(169, 58, 107), Color.rgb(169, 58, 107))
            }
        }
        return when (spec.value) {
            500L -> PillPalette(Color.rgb(215, 245, 234), Color.rgb(6, 122, 91), Color.rgb(6, 122, 91))
            200L -> PillPalette(Color.rgb(255, 234, 214), Color.rgb(180, 74, 0), Color.rgb(180, 74, 0))
            100L -> PillPalette(Color.rgb(230, 224, 255), Color.rgb(75, 46, 214), Color.rgb(75, 46, 214))
            50L -> PillPalette(Color.rgb(217, 243, 248), Color.rgb(8, 103, 121), Color.rgb(8, 103, 121))
            20L -> PillPalette(Color.rgb(237, 244, 207), Color.rgb(72, 102, 0), Color.rgb(72, 102, 0))
            10L -> PillPalette(Color.rgb(255, 226, 224), Color.rgb(180, 35, 24), Color.rgb(180, 35, 24))
            5L -> PillPalette(Color.rgb(224, 231, 255), Color.rgb(55, 48, 163), Color.rgb(55, 48, 163))
            2L -> PillPalette(Color.rgb(220, 252, 231), Color.rgb(22, 101, 52), Color.rgb(22, 101, 52))
            else -> PillPalette(Color.rgb(229, 231, 235), Color.rgb(31, 41, 55), Color.rgb(31, 41, 55))
        }
    }

    private class SlipPaints {
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(202, 237, 111) // Signature Lime (#CAED6F)
            style = Paint.Style.FILL
        }
        val inkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)    // Crisp Ink (#141414)
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val thinInkStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            style = Paint.Style.STROKE
            strokeWidth = 0.9f
        }
        val pillBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            style = Paint.Style.FILL
        }
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 251, 238) // Warm Cream (#FFFBEE)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val headerTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val headerSubtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 80, 4)     // Dark Olive (#3E5004)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val headerMeta = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(242, 237, 222) // Warm Sand (#F2EDDE)
            style = Paint.Style.FILL
        }
        val summaryBoxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(202, 237, 111) // Signature Lime (#CAED6F)
            style = Paint.Style.FILL
        }
        val summaryLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 80, 4)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val summaryWords = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 80, 4)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tableHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderRight = Paint(tableHeader).apply { textAlign = Paint.Align.RIGHT }
        val zebraFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 251, 238) // Warm Cream (#FFFBEE)
            style = Paint.Style.FILL
        }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 224, 206) // Soft Sand Divider (#E6E0CE)
            strokeWidth = 0.75f
        }
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val boldBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(89, 89, 89)    // Muted Ink (#595959)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val amountRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val grandTotalRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 17f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(89, 89, 89)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerRight = Paint(footer).apply { textAlign = Paint.Align.RIGHT }
    }
}
