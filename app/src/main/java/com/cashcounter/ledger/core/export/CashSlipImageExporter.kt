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
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DenominationSpec
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.counter.math.NumberToWordsConverter
import java.io.File
import java.io.FileOutputStream
import java.math.BigInteger

/**
 * Generates a crisp New White Theme PNG cash slip receipt card (warm cream canvas, pure white
 * ink-bordered card, signature lime hero, authentic pastel denomination pills) and shares it
 * through a strictly scoped [FileProvider] cache path (`cacheDir/exports/`).
 *
 * Always renders in the New White Theme regardless of whether the app is in Light or Dark mode.
 */
object CashSlipImageExporter {

    private const val EXPORTS_DIR = "exports"
    private const val SLIP_FILE_NAME = "caisse-slip.png"
    private const val CARD_WIDTH = 1080
    private const val OUTER_PAD = 44f
    private const val INNER_PAD = 44f
    private const val CARD_CORNER = 28f
    private const val HERO_CORNER = 24f

    // New White Theme Export Palette (used in both Light and Dark app modes)
    private val COLOR_CANVAS_CREAM = Color.rgb(255, 251, 238)      // #FFFBEE
    private val COLOR_SURFACE_WHITE = Color.rgb(255, 255, 255)     // #FFFFFF
    private val COLOR_TABLE_HEADER = Color.rgb(242, 237, 222)      // #F2EDDE
    private val COLOR_DIVIDER = Color.rgb(230, 224, 206)           // #E6E0CE
    private val COLOR_INK = Color.rgb(20, 20, 20)                  // #141414
    private val COLOR_MUTED_INK = Color.rgb(89, 89, 89)            // #595959
    private val COLOR_LIME_HERO = Color.rgb(202, 237, 111)         // #CAED6F
    private val COLOR_LIME_SUBTEXT = Color.rgb(62, 80, 4)          // #3E5004

    private data class ExportRow(
        val spec: DenominationSpec,
        val denomText: String,
        val kindText: String,
        val qtyText: String,
        val subtotalText: String,
    )

    private data class BadgeStyle(
        val fill: Int,
        val stroke: Int,
        val text: Int,
    )

    fun renderBitmap(
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        shopName: String = "",
    ): Bitmap {
        val currency = Currencies.byCode(record.currencyCode)
        val useIndianGrouping = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping
        val activeRows = currency.denominations.mapNotNull { spec ->
            val qty = record.counts[spec.id] ?: BigInteger.ZERO
            if (qty.signum() > 0) {
                ExportRow(
                    spec = spec,
                    denomText = spec.formattedBadgeLabel(currency.symbol),
                    kindText = spec.displayKind,
                    qtyText = "× ${CurrencyFormatter.formatDigits(qty, useIndianGrouping)}",
                    subtotalText = CurrencyFormatter.formatMinorUnits(
                        spec.subtotalMinor(qty),
                        currency,
                        useIndianGrouping,
                    ),
                )
            } else {
                null
            }
        }

        val words = NumberToWordsConverter.convertMinorUnits(record.exactCashTotalMinor(), currency, wordsLanguage)
        val metaPrimary = buildList {
            if (record.drawerName.isNotBlank() && record.drawerName != CashCountRecord.DEFAULT_DRAWER_NAME) {
                add(record.drawerName)
            }
            if (record.shiftTag.isNotBlank()) add(record.shiftTag)
            if (record.partyName.isNotBlank()) add("Party: ${record.partyName}")
        }.joinToString("  •  ")
        val hasMeta = metaPrimary.isNotEmpty() || record.remark.isNotBlank()

        val cardLeft = OUTER_PAD
        val cardRight = CARD_WIDTH - OUTER_PAD
        val left = cardLeft + INNER_PAD
        val right = cardRight - INNER_PAD
        val contentWidth = right - left

        // Prepare typography paints before measuring wrapped lines
        val wordsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LIME_SUBTEXT
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val wrappedWords = wrapText(words, wordsPaint, contentWidth - 64f).take(2)

        val headerSectionHeight = 112f
        val heroHeight = if (wrappedWords.size > 1) 232f else 204f
        val heroBottomGap = 28f
        val metaCardHeight = when {
            !hasMeta -> 0f
            metaPrimary.isNotEmpty() && record.remark.isNotBlank() -> 114f
            else -> 74f
        }
        val metaBottomGap = if (hasMeta) 28f else 0f
        val expectedMinor = record.exactExpectedAmountMinor()
        val varianceMinor = record.varianceMinor()
        val varianceStatus = record.varianceStatus()
        val hasReconciliation = expectedMinor != null && varianceMinor != null && varianceStatus != TillVarianceStatus.NONE

        val digitalCardHeight = if (record.hasDigitalSettlement) 104f else 0f
        val digitalBottomGap = if (record.hasDigitalSettlement) 28f else 0f
        val reconciliationCardHeight = if (hasReconciliation) 104f else 0f
        val reconciliationBottomGap = if (hasReconciliation) 28f else 0f

        val tableHeaderHeight = 62f
        val rowHeight = 82f
        val rowsHeight = activeRows.size.coerceAtLeast(1) * rowHeight
        val footerSectionHeight = 76f

        val totalHeight = (
            OUTER_PAD * 2f +
                INNER_PAD * 2f +
                headerSectionHeight +
                heroHeight +
                heroBottomGap +
                metaCardHeight +
                metaBottomGap +
                digitalCardHeight +
                digitalBottomGap +
                reconciliationCardHeight +
                reconciliationBottomGap +
                tableHeaderHeight +
                rowsHeight +
                footerSectionHeight
            ).toInt().coerceIn(760, 3800)

        val bitmap = createBitmap(CARD_WIDTH, totalHeight)
        val canvas = Canvas(bitmap)

        // 1. Warm cream outer canvas (#FFFBEE)
        canvas.drawColor(COLOR_CANVAS_CREAM)

        // Shared paints
        val whiteFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_SURFACE_WHITE
            style = Paint.Style.FILL
        }
        val creamFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CANVAS_CREAM
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        val mediumStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val lightStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        val heroFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LIME_HERO
            style = Paint.Style.FILL
        }
        val inkPillFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            style = Paint.Style.FILL
        }
        val tableHeaderFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TABLE_HEADER
            style = Paint.Style.FILL
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DIVIDER
            strokeWidth = 2f
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 46f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_INK
            textSize = 25f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LIME_SUBTEXT
            textSize = 22f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val inkPillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CANVAS_CREAM
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val tableHeaderText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 21f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderRightText = Paint(tableHeaderText).apply {
            textAlign = Paint.Align.RIGHT
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_INK
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val qtyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_INK
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val footerRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_INK
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = Paint.Align.RIGHT
        }

        // 2. Pure White Main Card with crisp #141414 ink border
        val cardRect = RectF(cardLeft, OUTER_PAD, cardRight, totalHeight - OUTER_PAD)
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, whiteFill)
        canvas.drawRoundRect(cardRect, CARD_CORNER, CARD_CORNER, cardStroke)

        var y = OUTER_PAD + INNER_PAD

        // 3. Header: Shop/Brand title + Flow-type pill badge + Timestamp
        val headerText = if (shopName.isNotBlank()) shopName.trim().take(22) else "Caisse"
        canvas.drawText(headerText, left, y + 44f, brandPaint)

        // Flow type colored pill badge on top right
        val flowBadge = flowBadgeStyle(record.flowType)
        val flowText = record.flowType.label.uppercase()
        val flowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = flowBadge.text
            textSize = 22f
            letterSpacing = 0.05f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val flowPillW = (flowTextPaint.measureText(flowText) + 44f).coerceAtLeast(144f)
        val flowPillH = 48f
        val flowPillRect = RectF(right - flowPillW, y + 4f, right, y + 4f + flowPillH)
        val flowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = flowBadge.fill
            style = Paint.Style.FILL
        }
        val flowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = flowBadge.stroke
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(flowPillRect, 24f, 24f, flowFillPaint)
        canvas.drawRoundRect(flowPillRect, 24f, 24f, flowStrokePaint)
        canvas.drawText(
            flowText,
            flowPillRect.centerX(),
            flowPillRect.centerY() + 8f,
            flowTextPaint,
        )

        val dateStamp = DateFormatter.formatDateTime(record.timestamp)
        canvas.drawText("Cash Count Slip  •  $dateStamp", left, y + 86f, datePaint)
        y += headerSectionHeight

        // 4. Signature Lime Grand Total Hero Card (#CAED6F + #141414 ink border)
        val heroRect = RectF(left, y, right, y + heroHeight)
        canvas.drawRoundRect(heroRect, HERO_CORNER, HERO_CORNER, heroFill)
        canvas.drawRoundRect(heroRect, HERO_CORNER, HERO_CORNER, mediumStroke)

        canvas.drawText("PHYSICAL CASH TOTAL", left + 32f, y + 48f, heroLabelPaint)

        // Signature dark ink pieces badge ("N PCS") on top right of Hero Card
        val piecesLabel = "${CurrencyFormatter.formatDigits(record.totalPieces, useIndianGrouping)} PCS"
        val pcsPillW = (inkPillTextPaint.measureText(piecesLabel) + 40f).coerceAtLeast(124f)
        val pcsPillH = 44f
        val pcsPillRect = RectF(right - 28f - pcsPillW, y + 20f, right - 28f, y + 20f + pcsPillH)
        canvas.drawRoundRect(pcsPillRect, 22f, 22f, inkPillFill)
        canvas.drawText(piecesLabel, pcsPillRect.centerX(), pcsPillRect.centerY() + 8f, inkPillTextPaint)

        // Auto-scaled bold grand total so arbitrarily large BigInteger totals never clip
        val grandTotalText = CurrencyFormatter.formatMinorUnits(record.exactCashTotalMinor(), currency, useIndianGrouping)
        val heroTotalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_INK
            textSize = 66f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val maxTotalWidth = contentWidth - 64f
        while (heroTotalPaint.textSize > 34f && heroTotalPaint.measureText(grandTotalText) > maxTotalWidth) {
            heroTotalPaint.textSize -= 2f
        }
        canvas.drawText(grandTotalText, left + 32f, y + 128f, heroTotalPaint)

        wrappedWords.forEachIndexed { idx, line ->
            canvas.drawText(line, left + 32f, y + 172f + (idx * 32f), wordsPaint)
        }
        y += heroHeight + heroBottomGap

        // 5. Optional Metadata Card (warm cream fill + crisp ink border)
        if (hasMeta) {
            val metaRect = RectF(left, y, right, y + metaCardHeight)
            canvas.drawRoundRect(metaRect, 18f, 18f, creamFill)
            canvas.drawRoundRect(metaRect, 18f, 18f, lightStroke)
            var metaY = y + 46f
            if (metaPrimary.isNotEmpty()) {
                canvas.drawText(metaPrimary.take(54), left + 26f, metaY, bodyBoldPaint)
                metaY += 40f
            }
            if (record.remark.isNotBlank()) {
                canvas.drawText("Note: ${record.remark.take(62)}", left + 26f, metaY, mutedBodyPaint)
            }
            y += metaCardHeight + metaBottomGap
        }

        // 6. Optional legacy digital settlement summary (only if present on older saved slips)
        if (record.hasDigitalSettlement) {
            val digitalRect = RectF(left, y, right, y + digitalCardHeight)
            canvas.drawRoundRect(digitalRect, 18f, 18f, creamFill)
            canvas.drawRoundRect(digitalRect, 18f, 18f, lightStroke)
            val digitalParts = buildList {
                if (record.upiAmount.signum() > 0) add("UPI ${CurrencyFormatter.formatWhole(record.upiAmount, currency, useIndianGrouping)}")
                if (record.cardAmount.signum() > 0) add("Card ${CurrencyFormatter.formatWhole(record.cardAmount, currency, useIndianGrouping)}")
                if (record.bankAmount.signum() > 0) add("Bank ${CurrencyFormatter.formatWhole(record.bankAmount, currency, useIndianGrouping)}")
            }.joinToString("  •  ")
            canvas.drawText("Digital: ${digitalParts.take(56)}", left + 26f, y + 40f, mutedBodyPaint)
            canvas.drawText(
                "Shift Total: ${CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)}",
                left + 26f,
                y + 80f,
                bodyBoldPaint,
            )
            y += digitalCardHeight + digitalBottomGap
        }

        // 6b. Optional Expected Cash Reconciliation Card
        if (hasReconciliation && expectedMinor != null && varianceMinor != null) {
            val reconStyle = reconciliationBadgeStyle(varianceStatus)
            val reconFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = reconStyle.fill
                style = Paint.Style.FILL
            }
            val reconStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = reconStyle.stroke
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val reconLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = reconStyle.text
                textSize = 22f
                letterSpacing = 0.05f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val reconDeltaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = reconStyle.text
                textSize = 30f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }
            val reconRect = RectF(left, y, right, y + reconciliationCardHeight)
            canvas.drawRoundRect(reconRect, 18f, 18f, reconFill)
            canvas.drawRoundRect(reconRect, 18f, 18f, reconStroke)

            val varianceText = when (varianceStatus) {
                TillVarianceStatus.EXACT_MATCH -> CurrencyFormatter.formatMinorUnits(BigInteger.ZERO, currency, useIndianGrouping)
                TillVarianceStatus.EXCESS -> "+${CurrencyFormatter.formatMinorUnits(varianceMinor, currency, useIndianGrouping)}"
                TillVarianceStatus.SHORTAGE -> "−${CurrencyFormatter.formatMinorUnits(varianceMinor.abs(), currency, useIndianGrouping)}"
                TillVarianceStatus.NONE -> ""
            }
            val expectedText = CurrencyFormatter.formatMinorUnits(expectedMinor, currency, useIndianGrouping)
            val countedLabel = if (record.hasDigitalSettlement) "Shift Total" else "Counted"
            val countedText = CurrencyFormatter.formatMinorUnits(record.exactGrandTotalMinor(), currency, useIndianGrouping)
            canvas.drawText("RECONCILIATION  •  ${varianceStatus.label.uppercase()}", left + 26f, y + 40f, reconLabelPaint)
            canvas.drawText(varianceText, right - 26f, y + 44f, reconDeltaPaint)
            canvas.drawText("Expected: $expectedText  •  $countedLabel: $countedText".take(64), left + 26f, y + 80f, bodyBoldPaint)
            y += reconciliationCardHeight + reconciliationBottomGap
        }

        // 7. Denomination Table Header (warm sand #F2EDDE + crisp ink border)
        val tableHeaderRect = RectF(left, y, right, y + tableHeaderHeight)
        canvas.drawRoundRect(tableHeaderRect, 16f, 16f, tableHeaderFill)
        canvas.drawRoundRect(tableHeaderRect, 16f, 16f, lightStroke)
        val headerBaseY = y + 39f
        canvas.drawText("DENOMINATION", left + 24f, headerBaseY, tableHeaderText)
        canvas.drawText("QTY", left + 470f, headerBaseY, tableHeaderText)
        canvas.drawText("SUBTOTAL", right - 24f, headerBaseY, tableHeaderRightText)
        y += tableHeaderHeight

        // 8. Denomination Rows with authentic pastel banknote/coin pill badges
        if (activeRows.isEmpty()) {
            canvas.drawText("No active denominations recorded.", left + 24f, y + 50f, mutedBodyPaint)
            y += rowHeight
        } else {
            val pillFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
            val pillStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = 27f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            activeRows.forEachIndexed { idx, row ->
                if (idx % 2 == 1) {
                    canvas.drawRect(left + 2f, y + 2f, right - 2f, y + rowHeight, creamFill)
                }

                // Authentic Light-theme pastel denomination pill
                val style = denominationBadgeStyle(row.spec)
                pillFillPaint.color = style.fill
                pillStrokePaint.color = style.stroke
                pillTextPaint.color = style.text

                val pillW = 148f
                val pillH = 48f
                val pillTop = y + (rowHeight - pillH) / 2f
                val pillRect = RectF(left + 16f, pillTop, left + 16f + pillW, pillTop + pillH)
                canvas.drawRoundRect(pillRect, 14f, 14f, pillFillPaint)
                canvas.drawRoundRect(pillRect, 14f, 14f, pillStrokePaint)
                canvas.drawText(
                    row.denomText,
                    pillRect.centerX(),
                    pillRect.centerY() + 10f,
                    pillTextPaint,
                )

                val rowMidBaseline = y + (rowHeight / 2f) + 10f
                canvas.drawText(row.kindText, left + 184f, rowMidBaseline, mutedBodyPaint)
                canvas.drawText(row.qtyText, left + 470f, rowMidBaseline, qtyPaint)
                canvas.drawText(row.subtotalText, right - 24f, rowMidBaseline, subtotalPaint)

                y += rowHeight
                canvas.drawLine(left + 8f, y, right - 8f, y, dividerPaint)
            }
        }

        // 9. Clean Footer
        val footerY = y + 52f
        canvas.drawText("Generated by Caisse", left + 8f, footerY, footerLeftPaint)
        canvas.drawText(dateStamp, right - 8f, footerY, footerRightPaint)

        return bitmap
    }

    private fun flowBadgeStyle(flowType: CashFlowType): BadgeStyle = when (flowType) {
        CashFlowType.CASH_IN -> BadgeStyle(
            fill = Color.rgb(198, 232, 107),   // #C6E86B
            stroke = Color.rgb(62, 80, 4),     // #3E5004
            text = Color.rgb(20, 20, 20),      // #141414
        )
        CashFlowType.CASH_OUT -> BadgeStyle(
            fill = Color.rgb(255, 154, 152),   // #FF9A98
            stroke = Color.rgb(87, 9, 15),     // #57090F
            text = Color.rgb(87, 9, 15),       // #57090F
        )
        CashFlowType.COUNT_ONLY -> BadgeStyle(
            fill = Color.rgb(186, 154, 255),   // #BA9AFF
            stroke = Color.rgb(41, 1, 102),    // #290166
            text = Color.rgb(41, 1, 102),      // #290166
        )
    }

    private fun reconciliationBadgeStyle(status: TillVarianceStatus): BadgeStyle = when (status) {
        TillVarianceStatus.EXACT_MATCH -> BadgeStyle(
            fill = Color.rgb(235, 246, 200),   // #EBF6C8
            stroke = Color.rgb(62, 80, 4),     // #3E5004
            text = Color.rgb(62, 80, 4),       // #3E5004
        )
        TillVarianceStatus.EXCESS -> BadgeStyle(
            fill = Color.rgb(220, 252, 231),   // #DCFCE7
            stroke = Color.rgb(22, 101, 52),   // #166534
            text = Color.rgb(22, 101, 52),     // #166534
        )
        TillVarianceStatus.SHORTAGE -> BadgeStyle(
            fill = Color.rgb(254, 226, 226),   // #FEE2E2
            stroke = Color.rgb(153, 27, 27),   // #991B1B
            text = Color.rgb(153, 27, 27),     // #991B1B
        )
        TillVarianceStatus.NONE -> BadgeStyle(
            fill = COLOR_CANVAS_CREAM,
            stroke = COLOR_INK,
            text = COLOR_INK,
        )
    }

    private fun denominationBadgeStyle(spec: DenominationSpec): BadgeStyle {
        if (spec.isCoin) {
            if (spec.isSubUnit) {
                return when (spec.minorUnitValue) {
                    50L -> BadgeStyle(Color.rgb(219, 234, 254), Color.rgb(30, 64, 175), Color.rgb(30, 64, 175))
                    25L -> BadgeStyle(Color.rgb(204, 251, 241), Color.rgb(17, 94, 89), Color.rgb(17, 94, 89))
                    20L -> BadgeStyle(Color.rgb(237, 233, 254), Color.rgb(91, 33, 182), Color.rgb(91, 33, 182))
                    10L -> BadgeStyle(Color.rgb(226, 232, 240), Color.rgb(51, 65, 85), Color.rgb(51, 65, 85))
                    5L -> BadgeStyle(Color.rgb(254, 243, 199), Color.rgb(146, 64, 14), Color.rgb(146, 64, 14))
                    2L -> BadgeStyle(Color.rgb(255, 237, 213), Color.rgb(154, 52, 18), Color.rgb(154, 52, 18))
                    else -> BadgeStyle(Color.rgb(254, 226, 226), Color.rgb(153, 27, 27), Color.rgb(153, 27, 27))
                }
            }
            return when (spec.value) {
                20L -> BadgeStyle(Color.rgb(255, 240, 212), Color.rgb(133, 80, 0), Color.rgb(133, 80, 0))
                10L -> BadgeStyle(Color.rgb(252, 231, 217), Color.rgb(168, 91, 50), Color.rgb(168, 91, 50))
                5L -> BadgeStyle(Color.rgb(255, 245, 206), Color.rgb(138, 109, 0), Color.rgb(138, 109, 0))
                2L -> BadgeStyle(Color.rgb(220, 238, 251), Color.rgb(37, 111, 158), Color.rgb(37, 111, 158))
                else -> BadgeStyle(Color.rgb(253, 227, 238), Color.rgb(169, 58, 107), Color.rgb(169, 58, 107))
            }
        }
        return when (spec.value) {
            500L -> BadgeStyle(Color.rgb(215, 245, 234), Color.rgb(6, 122, 91), Color.rgb(6, 122, 91))
            200L -> BadgeStyle(Color.rgb(255, 234, 214), Color.rgb(180, 74, 0), Color.rgb(180, 74, 0))
            100L -> BadgeStyle(Color.rgb(230, 224, 255), Color.rgb(75, 46, 214), Color.rgb(75, 46, 214))
            50L -> BadgeStyle(Color.rgb(217, 243, 248), Color.rgb(8, 103, 121), Color.rgb(8, 103, 121))
            20L -> BadgeStyle(Color.rgb(237, 244, 207), Color.rgb(72, 102, 0), Color.rgb(72, 102, 0))
            10L -> BadgeStyle(Color.rgb(255, 226, 224), Color.rgb(180, 35, 24), Color.rgb(180, 35, 24))
            5L -> BadgeStyle(Color.rgb(224, 231, 255), Color.rgb(55, 48, 163), Color.rgb(55, 48, 163))
            2L -> BadgeStyle(Color.rgb(220, 252, 231), Color.rgb(22, 101, 52), Color.rgb(22, 101, 52))
            else -> BadgeStyle(Color.rgb(229, 231, 235), Color.rgb(31, 41, 55), Color.rgb(31, 41, 55))
        }
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    /**
     * Renders and writes the slip PNG to a strictly confined cache path (`cacheDir/exports/caisse-slip.png`)
     * and launches Android's share sheet with read-only URI grant.
     */
    fun shareSlipImage(
        context: Context,
        record: CashCountRecord,
        wordsLanguage: WordsLanguage,
        shopName: String = "",
    ): Boolean {
        var bitmap: Bitmap? = null
        return try {
            val exportsDir = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }
            val targetFile = File(exportsDir, SLIP_FILE_NAME)
            val canonicalDir = exportsDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(canonicalDir)) return false

            bitmap = renderBitmap(record, wordsLanguage, shopName)
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.flush()
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", targetFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, if (shopName.isNotBlank()) "${shopName.trim()} Cash Slip" else "Caisse Cash Slip")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Cash Slip Image").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { bitmap?.recycle() }
        }
    }
}
