package com.cashcounter.ledger.core.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CalculationRecord
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android [PdfDocument] exporter for Caisse saved calculation history.
 * Always renders in the crisp New White Theme (pure white page, signature lime header with
 * `#141414` ink border, warm sand `#F2EDDE` table headers, `#FFFBEE` zebra rows) regardless of
 * whether the app is in Light or Dark mode.
 *
 * Produces clean, paginated A4 (595 x 842 pt) financial reports compatible with Android 7–16
 * using zero external PDF libraries and zero runtime storage permissions (via SAF CreateDocument).
 */
object CalculationHistoryPdfExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val HEADER_HEIGHT = 86f
    private const val TABLE_HEADER_HEIGHT = 28f
    private const val FOOTER_Y = PAGE_HEIGHT - 28f
    private const val MAX_CONTENT_Y = PAGE_HEIGHT - 54f
    private const val ROW_LINE_HEIGHT = 14f
    private const val ROW_VERTICAL_PAD = 12f

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_calculations_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.pdf"

    /**
     * Renders [records] into memory bytes (used for FileProvider fallback when SAF is unavailable).
     */
    fun renderToPdfBytes(
        records: List<CalculationRecord>,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
    ): ByteArray {
        val out = java.io.ByteArrayOutputStream(8192)
        exportToPdf(records, out, generatedAtMillis, shopName)
        return out.toByteArray()
    }

    /**
     * Renders [records] into a formatted multi-page A4 PDF and writes it to [outputStream].
     * Uses Android's native [PdfDocument] on devices for full Unicode typography and falls back
     * to a standards-compliant PDF 1.4 vector writer if native SkPDF initialization is unavailable.
     * Buffers native output first so partial writes never corrupt [outputStream] on fallback.
     */
    fun exportToPdf(
        records: List<CalculationRecord>,
        outputStream: OutputStream,
        generatedAtMillis: Long = System.currentTimeMillis(),
        shopName: String = "",
    ): Int {
        val paints = PdfPaints()
        val generatedLabel = DateFormatter.formatDateTime(generatedAtMillis)
        val pages = paginateRows(records, paints)
        val totalPages = pages.size.coerceAtLeast(1)

        val nativeBytes = runCatching {
            val buffer = java.io.ByteArrayOutputStream(8192)
            writeWithNativePdfDocument(
                pages = pages,
                totalRecords = records.size,
                totalPages = totalPages,
                generatedLabel = generatedLabel,
                shopName = shopName,
                paints = paints,
                outputStream = buffer,
            )
            buffer.toByteArray()
        }.getOrNull()
        if (nativeBytes != null && nativeBytes.isNotEmpty()) {
            outputStream.write(nativeBytes)
            outputStream.flush()
            return records.size
        }

        // Standards-compliant PDF 1.4 fallback (zero external dependencies, valid xref table)
        writeFallbackPdf14(
            pages = pages,
            totalRecords = records.size,
            totalPages = totalPages,
            generatedLabel = generatedLabel,
            shopName = shopName,
            outputStream = outputStream,
        )
        return records.size
    }

    private fun writeWithNativePdfDocument(
        pages: List<List<LayoutRow>>,
        totalRecords: Int,
        totalPages: Int,
        generatedLabel: String,
        shopName: String,
        paints: PdfPaints,
        outputStream: OutputStream,
    ) {
        val document = PdfDocument()
        var activePage: PdfDocument.Page? = null
        try {
            for (pageIndex in 0 until totalPages) {
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                val page = document.startPage(pageInfo)
                activePage = page
                val canvas = page.canvas

                // Pure white page background
                canvas.drawColor(Color.WHITE)

                drawPageHeader(
                    canvas = canvas,
                    paints = paints,
                    generatedLabel = generatedLabel,
                    shopName = shopName,
                    totalRecords = totalRecords,
                    pageNumber = pageIndex + 1,
                    totalPages = totalPages,
                )

                var y = MARGIN_X + HEADER_HEIGHT + 18f
                drawTableHeader(canvas, paints, y)
                y += TABLE_HEADER_HEIGHT + 4f

                val pageRows = pages.getOrElse(pageIndex) { emptyList() }
                if (pageRows.isEmpty()) {
                    canvas.drawText(
                        "No saved calculations recorded yet.",
                        MARGIN_X + 12f,
                        y + 24f,
                        paints.bodyMuted,
                    )
                } else {
                    pageRows.forEachIndexed { rowIdx, row ->
                        if (rowIdx % 2 == 1) {
                            canvas.drawRect(
                                MARGIN_X,
                                y,
                                MARGIN_X + CONTENT_WIDTH,
                                y + row.height,
                                paints.zebraFill,
                            )
                        }
                        drawTableRow(canvas, paints, row, y)
                        y += row.height
                        canvas.drawLine(
                            MARGIN_X,
                            y,
                            MARGIN_X + CONTENT_WIDTH,
                            y,
                            paints.divider,
                        )
                    }
                }

                drawPageFooter(canvas, paints, pageIndex + 1, totalPages)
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

    private fun writeFallbackPdf14(
        pages: List<List<LayoutRow>>,
        totalRecords: Int,
        totalPages: Int,
        generatedLabel: String,
        shopName: String,
        outputStream: OutputStream,
    ) {
        val objects = mutableListOf<ByteArray>()
        val pageObjIds = (0 until totalPages).map { 5 + (it * 2) }

        objects.add("<< /Type /Catalog /Pages 2 0 R >>".toByteArray(Charsets.US_ASCII))
        val kidsRef = pageObjIds.joinToString(" ") { "$it 0 R" }
        objects.add("<< /Type /Pages /Kids [$kidsRef] /Count $totalPages >>".toByteArray(Charsets.US_ASCII))
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".toByteArray(Charsets.US_ASCII))
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>".toByteArray(Charsets.US_ASCII))

        for (pageIndex in 0 until totalPages) {
            val contentObjId = 6 + (pageIndex * 2)
            val pageDict = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH $PAGE_HEIGHT] " +
                "/Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents $contentObjId 0 R >>"
            objects.add(pageDict.toByteArray(Charsets.US_ASCII))

            val streamBody = buildFallbackPageStream(
                pageRows = pages.getOrElse(pageIndex) { emptyList() },
                totalRecords = totalRecords,
                generatedLabel = generatedLabel,
                shopName = shopName,
                pageNumber = pageIndex + 1,
                totalPages = totalPages,
            ).toByteArray(Charsets.US_ASCII)
            val streamHeader = "<< /Length ${streamBody.size} >>\nstream\n".toByteArray(Charsets.US_ASCII)
            val streamFooter = "\nendstream".toByteArray(Charsets.US_ASCII)
            objects.add(streamHeader + streamBody + streamFooter)
        }

        val out = java.io.ByteArrayOutputStream(4096)
        val offsets = IntArray(objects.size + 1)
        out.write("%PDF-1.4\n".toByteArray(Charsets.US_ASCII))

        objects.forEachIndexed { idx, objBytes ->
            val objNumber = idx + 1
            offsets[objNumber] = out.size()
            out.write("$objNumber 0 obj\n".toByteArray(Charsets.US_ASCII))
            out.write(objBytes)
            out.write("\nendobj\n".toByteArray(Charsets.US_ASCII))
        }

        val xrefOffset = out.size()
        out.write("xref\n0 ${objects.size + 1}\n".toByteArray(Charsets.US_ASCII))
        out.write("0000000000 65535 f \n".toByteArray(Charsets.US_ASCII))
        for (i in 1..objects.size) {
            out.write(String.format(Locale.US, "%010d 00000 n \n", offsets[i]).toByteArray(Charsets.US_ASCII))
        }
        val trailer = "trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefOffset\n%%EOF\n"
        out.write(trailer.toByteArray(Charsets.US_ASCII))

        outputStream.write(out.toByteArray())
        outputStream.flush()
    }

    private fun buildFallbackPageStream(
        pageRows: List<LayoutRow>,
        totalRecords: Int,
        generatedLabel: String,
        shopName: String,
        pageNumber: Int,
        totalPages: Int,
    ): String {
        val sb = StringBuilder(2048)
        fun pdfY(topY: Float): Float = PAGE_HEIGHT - topY
        fun rect(x: Float, topY: Float, w: Float, h: Float, r: Float, g: Float, b: Float, strokeInk: Boolean = false) {
            val bottomY = PAGE_HEIGHT - topY - h
            if (strokeInk) {
                sb.append(
                    String.format(
                        Locale.US,
                        "%.3f %.3f %.3f rg 0.078 0.078 0.078 RG 1.0 w %.1f %.1f %.1f %.1f re B\n",
                        r,
                        g,
                        b,
                        x,
                        bottomY,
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
                        bottomY,
                        w,
                        h,
                    ),
                )
            }
        }
        fun text(str: String, x: Float, baselineTopY: Float, font: String, size: Float, r: Float, g: Float, b: Float) {
            val safe = escapePdfAscii(str)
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
                    pdfY(baselineTopY),
                    safe,
                ),
            )
        }

        // Signature Lime Header (#CAED6F) with #141414 ink border
        rect(MARGIN_X, MARGIN_X, CONTENT_WIDTH, HEADER_HEIGHT, 0.792f, 0.929f, 0.435f, strokeInk = true)
        val headerTitle = if (shopName.isNotBlank()) "${shopName.trim().take(28)} - Calculations" else "Caisse - Calculation History"
        text(headerTitle, MARGIN_X + 18f, MARGIN_X + 32f, "F2", 18f, 0.078f, 0.078f, 0.078f)
        text("Generated $generatedLabel", MARGIN_X + 18f, MARGIN_X + 52f, "F1", 10.5f, 0.243f, 0.314f, 0.016f)
        text("Total Entries: $totalRecords  |  Page $pageNumber of $totalPages", MARGIN_X + 18f, MARGIN_X + 70f, "F2", 9.5f, 0.078f, 0.078f, 0.078f)

        var y = MARGIN_X + HEADER_HEIGHT + 18f
        // Warm sand table header (#F2EDDE) with ink border
        rect(MARGIN_X, y, CONTENT_WIDTH, TABLE_HEADER_HEIGHT, 0.949f, 0.929f, 0.871f, strokeInk = true)
        val thY = y + 18f
        text("#", MARGIN_X + 10f, thY, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        text("DATE & TIME", MARGIN_X + 40f, thY, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        text("EXPRESSION", MARGIN_X + 148f, thY, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        text("RESULT", MARGIN_X + 410f, thY, "F2", 9.5f, 0.078f, 0.078f, 0.078f)
        y += TABLE_HEADER_HEIGHT + 4f

        if (pageRows.isEmpty()) {
            text("No saved calculations recorded yet.", MARGIN_X + 12f, y + 24f, "F1", 9.5f, 0.349f, 0.349f, 0.349f)
        } else {
            pageRows.forEachIndexed { idx, row ->
                if (idx % 2 == 1) {
                    rect(MARGIN_X, y, CONTENT_WIDTH, row.height, 1.000f, 0.984f, 0.933f)
                }
                val baseY = y + 16f
                text(row.indexLabel, MARGIN_X + 10f, baseY, "F1", 9.5f, 0.349f, 0.349f, 0.349f)
                row.dateLines.forEachIndexed { i, line ->
                    text(line, MARGIN_X + 40f, baseY + (i * ROW_LINE_HEIGHT), "F1", 9.5f, 0.349f, 0.349f, 0.349f)
                }
                row.exprLines.forEachIndexed { i, line ->
                    text(line, MARGIN_X + 148f, baseY + (i * ROW_LINE_HEIGHT), "F1", 10.5f, 0.078f, 0.078f, 0.078f)
                }
                row.resultLines.forEachIndexed { i, line ->
                    text(line, MARGIN_X + 410f, baseY + (i * ROW_LINE_HEIGHT), "F2", 11f, 0.078f, 0.078f, 0.078f)
                }
                y += row.height
            }
        }

        text("Caisse - Calculation Record", MARGIN_X, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)
        text("Page $pageNumber / $totalPages", MARGIN_X + CONTENT_WIDTH - 64f, FOOTER_Y, "F1", 8.5f, 0.349f, 0.349f, 0.349f)
        return sb.toString()
    }

    private fun escapePdfAscii(raw: String): String {
        val normalized = raw
            .replace("₹", "Rs.")
            .replace("£", "GBP ")
            .replace("€", "EUR ")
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

    private data class LayoutRow(
        val indexLabel: String,
        val dateLines: List<String>,
        val exprLines: List<String>,
        val resultLines: List<String>,
        val height: Float,
    )

    private fun paginateRows(
        records: List<CalculationRecord>,
        paints: PdfPaints,
    ): List<List<LayoutRow>> {
        if (records.isEmpty()) return listOf(emptyList())

        val colExprWidth = 224f
        val colResultWidth = 148f
        val firstRowY = MARGIN_X + HEADER_HEIGHT + 18f + TABLE_HEADER_HEIGHT + 4f

        val pages = mutableListOf<MutableList<LayoutRow>>()
        var currentPage = mutableListOf<LayoutRow>()
        var currentY = firstRowY

        records.forEachIndexed { idx, record ->
            val dateLines = listOf(
                DateFormatter.formatDate(record.timestamp),
                DateFormatter.formatTime(record.timestamp),
            )
            val exprLines = wrapText(record.expression, paints.expression, colExprWidth - 10f)
            val resultLines = wrapText("= ${record.result}", paints.result, colResultWidth - 10f)
            val maxLines = maxOf(dateLines.size, exprLines.size, resultLines.size).coerceAtLeast(1)
            val rowHeight = (maxLines * ROW_LINE_HEIGHT) + ROW_VERTICAL_PAD

            if (currentY + rowHeight > MAX_CONTENT_Y && currentPage.isNotEmpty()) {
                pages.add(currentPage)
                currentPage = mutableListOf()
                currentY = firstRowY
            }

            currentPage.add(
                LayoutRow(
                    indexLabel = (idx + 1).toString(),
                    dateLines = dateLines,
                    exprLines = exprLines,
                    resultLines = resultLines,
                    height = rowHeight,
                ),
            )
            currentY += rowHeight
        }

        if (currentPage.isNotEmpty()) {
            pages.add(currentPage)
        }
        return pages
    }

    private fun drawPageHeader(
        canvas: Canvas,
        paints: PdfPaints,
        generatedLabel: String,
        shopName: String,
        totalRecords: Int,
        pageNumber: Int,
        totalPages: Int,
    ) {
        val headerRect = RectF(
            MARGIN_X,
            MARGIN_X,
            MARGIN_X + CONTENT_WIDTH,
            MARGIN_X + HEADER_HEIGHT,
        )
        canvas.drawRoundRect(headerRect, 14f, 14f, paints.headerBg)
        canvas.drawRoundRect(headerRect, 14f, 14f, paints.inkStroke)

        val title = if (shopName.isNotBlank()) "${shopName.trim().take(28)} — Calculations" else "Caisse — Calculation History"
        canvas.drawText(
            title,
            MARGIN_X + 18f,
            MARGIN_X + 32f,
            paints.headerTitle,
        )
        canvas.drawText(
            "Generated $generatedLabel",
            MARGIN_X + 18f,
            MARGIN_X + 52f,
            paints.headerSubtitle,
        )
        canvas.drawText(
            "Total Entries: $totalRecords  •  Page $pageNumber of $totalPages",
            MARGIN_X + 18f,
            MARGIN_X + 70f,
            paints.headerMeta,
        )
    }

    private fun drawTableHeader(
        canvas: Canvas,
        paints: PdfPaints,
        topY: Float,
    ) {
        val rect = RectF(
            MARGIN_X,
            topY,
            MARGIN_X + CONTENT_WIDTH,
            topY + TABLE_HEADER_HEIGHT,
        )
        canvas.drawRoundRect(rect, 8f, 8f, paints.tableHeaderBg)
        canvas.drawRoundRect(rect, 8f, 8f, paints.thinInkStroke)
        val textY = topY + 18f
        canvas.drawText("#", MARGIN_X + 10f, textY, paints.tableHeader)
        canvas.drawText("DATE & TIME", MARGIN_X + 40f, textY, paints.tableHeader)
        canvas.drawText("EXPRESSION", MARGIN_X + 148f, textY, paints.tableHeader)
        canvas.drawText("RESULT", MARGIN_X + CONTENT_WIDTH - 12f, textY, paints.tableHeaderRight)
    }

    private fun drawTableRow(
        canvas: Canvas,
        paints: PdfPaints,
        row: LayoutRow,
        topY: Float,
    ) {
        val baseLine = topY + 16f
        canvas.drawText(row.indexLabel, MARGIN_X + 10f, baseLine, paints.bodyMuted)
        row.dateLines.forEachIndexed { i, line ->
            canvas.drawText(line, MARGIN_X + 40f, baseLine + (i * ROW_LINE_HEIGHT), paints.bodyMuted)
        }
        row.exprLines.forEachIndexed { i, line ->
            canvas.drawText(line, MARGIN_X + 148f, baseLine + (i * ROW_LINE_HEIGHT), paints.expression)
        }
        row.resultLines.forEachIndexed { i, line ->
            canvas.drawText(
                line,
                MARGIN_X + CONTENT_WIDTH - 12f,
                baseLine + (i * ROW_LINE_HEIGHT),
                paints.result,
            )
        }
    }

    private fun drawPageFooter(
        canvas: Canvas,
        paints: PdfPaints,
        pageNumber: Int,
        totalPages: Int,
    ) {
        canvas.drawLine(
            MARGIN_X,
            FOOTER_Y - 14f,
            MARGIN_X + CONTENT_WIDTH,
            FOOTER_Y - 14f,
            paints.divider,
        )
        canvas.drawText("Caisse  •  Calculation Record", MARGIN_X, FOOTER_Y, paints.footer)
        canvas.drawText(
            "Page $pageNumber / $totalPages",
            MARGIN_X + CONTENT_WIDTH,
            FOOTER_Y,
            paints.footerRight,
        )
    }

    internal fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val lines = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val count = paint.breakText(text, start, text.length, true, maxWidth, null)
            val safeCount = if (count <= 0) 1 else count
            lines.add(text.substring(start, start + safeCount))
            start += safeCount
        }
        return lines
    }

    private class PdfPaints {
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
        val tableHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderRight = Paint(tableHeader).apply {
            textAlign = Paint.Align.RIGHT
        }
        val zebraFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 251, 238) // Warm Cream (#FFFBEE)
            style = Paint.Style.FILL
        }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(230, 224, 206) // Soft Sand Divider (#E6E0CE)
            strokeWidth = 0.75f
        }
        val bodyMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(89, 89, 89)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val expression = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val result = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(20, 20, 20)
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val footer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(89, 89, 89)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerRight = Paint(footer).apply {
            textAlign = Paint.Align.RIGHT
        }
    }
}
