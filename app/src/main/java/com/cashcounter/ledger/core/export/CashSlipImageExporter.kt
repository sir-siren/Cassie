package com.cashcounter.ledger.core.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import com.cashcounter.ledger.core.common.CurrencyFormatter
import com.cashcounter.ledger.core.common.DateFormatter
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger

/**
 * Generates a crisp, solid-pastel PNG cash slip receipt card (zero gradients, 8px-style corners)
 * and shares it through a strictly scoped [FileProvider] cache path (`cacheDir/exports/`).
 */
object CashSlipImageExporter {

    private const val EXPORTS_DIR = "exports"
    private const val SLIP_FILE_NAME = "caisse-slip.png"
    private const val CARD_WIDTH = 1080
    private const val OUTER_PAD = 48f
    private const val INNER_PAD = 40f
    private const val CORNER = 20f

    fun renderBitmap(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        openingFloat: BigInteger? = null,
    ): Bitmap {
        val currency = Currencies.INR
        val activeRows = currency.denominations.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) {
                Triple(
                    "${currency.symbol}${spec.label} (${spec.displayKind})",
                    "× ${CurrencyFormatter.formatDigits(qty, true)}",
                    CurrencyFormatter.formatWhole(BigInteger.valueOf(spec.value).multiply(qty), currency),
                )
            } else {
                null
            }
        }

        val words = NumberToWordsConverter.convert(record.grandTotal, currency, wordsLanguage)
        val hasMeta = record.partyName.isNotBlank() || record.remark.isNotBlank() || record.shiftTag.isNotBlank()
        val hasFloat = openingFloat != null && openingFloat.signum() > 0

        val rowHeight = 64f
        val tableHeight = 64f + (activeRows.size.coerceAtLeast(1) * rowHeight)
        val metaHeight = if (hasMeta) 92f else 0f
        val floatHeight = if (hasFloat) 96f else 0f
        val totalHeight = (OUTER_PAD * 2f + 220f + metaHeight + tableHeight + 210f + floatHeight + 90f)
            .toInt()
            .coerceIn(720, 3200)

        val bitmap = createBitmap(CARD_WIDTH, totalHeight)
        val canvas = Canvas(bitmap)

        // Solid pastel porcelain background
        canvas.drawColor(Color.rgb(246, 247, 249))

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 232)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val heroBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 238, 230) // Solid pastel sage hero
            style = Paint.Style.FILL
        }
        val heroBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(176, 212, 198)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(241, 244, 247)
            style = Paint.Style.FILL
        }
        val floatBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(242, 243, 252) // Solid pastel lavender
            style = Paint.Style.FILL
        }
        val divider = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(227, 232, 239)
            strokeWidth = 2f
        }
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 44, 34)
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 124, 102)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(86, 96, 109)
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(86, 96, 109)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val labelRightPaint = Paint(labelPaint).apply { textAlign = Paint.Align.RIGHT }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 32, 38)
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(26, 32, 38)
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val amountRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(47, 115, 88)
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val heroTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 44, 34)
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(122, 134, 148)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val cardRect = RectF(OUTER_PAD, OUTER_PAD, CARD_WIDTH - OUTER_PAD, totalHeight - OUTER_PAD)
        canvas.drawRoundRect(cardRect, CORNER, CORNER, cardBg)
        canvas.drawRoundRect(cardRect, CORNER, CORNER, cardBorder)

        val left = OUTER_PAD + INNER_PAD
        val right = CARD_WIDTH - OUTER_PAD - INNER_PAD
        var y = OUTER_PAD + INNER_PAD

        // Header
        canvas.drawText("Caisse Cash Slip", left, y + 42f, brandPaint)
        canvas.drawText(record.flowType.label.uppercase(), right, y + 38f, badgePaint)
        y += 62f
        val dateStamp = DateFormatter.formatDateTime(record.timestamp)
        val piecesLabel = "${CurrencyFormatter.formatDigits(record.totalPieces, true)} pcs"
        canvas.drawText("$dateStamp  •  $piecesLabel", left, y + 24f, mutedPaint)
        y += 56f

        if (hasMeta) {
            val metaLine = buildList {
                if (record.shiftTag.isNotBlank()) add(record.shiftTag)
                if (record.partyName.isNotBlank()) add("Party: ${record.partyName}")
            }.joinToString("  •  ")
            if (metaLine.isNotEmpty()) {
                canvas.drawText(metaLine.take(58), left, y + 26f, bodyBoldPaint)
                y += 40f
            }
            if (record.remark.isNotBlank()) {
                canvas.drawText("Note: ${record.remark.take(64)}", left, y + 24f, mutedPaint)
                y += 38f
            }
            y += 14f
        }

        // Solid pastel Grand Total hero card
        val heroRect = RectF(left, y, right, y + 178f)
        canvas.drawRoundRect(heroRect, CORNER, CORNER, heroBg)
        canvas.drawRoundRect(heroRect, CORNER, CORNER, heroBorder)
        canvas.drawText("PHYSICAL CASH TOTAL", left + 28f, y + 40f, labelPaint)
        canvas.drawText(CurrencyFormatter.formatWhole(record.grandTotal, currency), left + 28f, y + 110f, heroTotalPaint)
        canvas.drawText(words.take(68), left + 28f, y + 152f, mutedPaint)
        y += 200f

        if (openingFloat != null && openingFloat.signum() > 0) {
            val netSales = record.grandTotal.subtract(openingFloat)
            val floatRect = RectF(left, y, right, y + 76f)
            canvas.drawRoundRect(floatRect, CORNER, CORNER, floatBg)
            canvas.drawText(
                "Float: ${CurrencyFormatter.formatWhole(openingFloat, currency)}",
                left + 24f,
                y + 47f,
                bodyPaint,
            )
            val netPrefix = if (netSales.signum() < 0) "−" else ""
            canvas.drawText(
                "Net Sales: $netPrefix${CurrencyFormatter.formatWhole(netSales.abs(), currency)}",
                right - 24f,
                y + 47f,
                amountRightPaint,
            )
            y += 98f
        }

        // Denomination table
        val tableHeaderRect = RectF(left, y, right, y + 54f)
        canvas.drawRoundRect(tableHeaderRect, 12f, 12f, tableHeaderBg)
        canvas.drawText("DENOMINATION", left + 20f, y + 35f, labelPaint)
        canvas.drawText("QTY", left + 460f, y + 35f, labelPaint)
        canvas.drawText("SUBTOTAL", right - 20f, y + 35f, labelRightPaint)
        y += 60f

        if (activeRows.isEmpty()) {
            canvas.drawText("No active denominations recorded.", left + 20f, y + 42f, mutedPaint)
            y += rowHeight
        } else {
            for ((denom, qty, subtotal) in activeRows) {
                canvas.drawText(denom, left + 20f, y + 42f, bodyBoldPaint)
                canvas.drawText(qty, left + 460f, y + 42f, bodyPaint)
                canvas.drawText(subtotal, right - 20f, y + 42f, amountRightPaint)
                y += rowHeight
                canvas.drawLine(left, y, right, y, divider)
            }
        }

        y += 42f
        canvas.drawText("Generated by Caisse", left, y, footerPaint)
        return bitmap
    }

    /**
     * Renders and writes the slip PNG to a strictly confined cache path (`cacheDir/exports/caisse-slip.png`)
     * and launches Android's share sheet with read-only URI grant.
     */
    fun shareSlipImage(
        context: Context,
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        openingFloat: BigInteger? = null,
    ): Boolean {
        val exportsDir = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }
        val targetFile = File(exportsDir, SLIP_FILE_NAME)
        val canonicalDir = exportsDir.canonicalPath + File.separator
        if (!targetFile.canonicalPath.startsWith(canonicalDir)) return false

        val bitmap = renderBitmap(record, wordsLanguage, openingFloat)
        return try {
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Caisse Cash Slip")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Cash Slip Image").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        } finally {
            bitmap.recycle()
        }
    }
}
