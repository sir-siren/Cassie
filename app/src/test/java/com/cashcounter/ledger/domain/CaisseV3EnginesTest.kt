package com.cashcounter.ledger.domain

import androidx.test.core.app.ApplicationProvider
import com.cashcounter.ledger.core.datastore.StartupSnapshotCache
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.security.SensitiveBuffer
import com.cashcounter.ledger.domain.calculator.math.CalculatorEngine
import com.cashcounter.ledger.domain.counter.math.BankBundleFormatter
import com.cashcounter.ledger.domain.counter.math.NoteSplitterEngine
import com.cashcounter.ledger.domain.history.AnalyticsRange
import com.cashcounter.ledger.domain.history.HistoryAnalyticsEngine
import com.cashcounter.ledger.domain.history.SlipDiffEngine
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import com.cashcounter.ledger.domain.update.ChangelogCategory
import com.cashcounter.ledger.domain.update.ChangelogParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CaisseV3EnginesTest {

    @Test
    fun noteSplitter_exactChangeAndBankDepositPreserveDrawerInvariant() {
        val exact = NoteSplitterEngine.splitExactChange(BigInteger.valueOf(1_870L))
        assertTrue(exact.isExact)
        assertEquals(BigInteger.valueOf(1_870L), exact.allocatedAmount)
        assertEquals(BigInteger.ZERO, exact.remainder)
        assertEquals(BigInteger.valueOf(3L), exact.breakdown["N500"])
        assertEquals(BigInteger.ONE, exact.breakdown["N200"])
        assertEquals(BigInteger.ONE, exact.breakdown["N100"])
        assertEquals(BigInteger.ONE, exact.breakdown["N50"])
        assertEquals(BigInteger.ONE, exact.breakdown["N20"])

        val drawer = mapOf(
            "N500" to BigInteger.valueOf(10L), // 5,000
            "N100" to BigInteger.valueOf(15L), // 1,500
            "N50" to BigInteger.valueOf(10L),  //   500
            "N10" to BigInteger.valueOf(20L),  //   200
        ) // Total = 7,200
        val plan = NoteSplitterEngine.splitBankDeposit(
            availableCounts = drawer,
            keepInTillTarget = BigInteger.valueOf(2_000L),
        )
        assertEquals(BigInteger.valueOf(2_000L), plan.keepTotal)
        assertEquals(BigInteger.valueOf(5_200L), plan.depositTotal)
        assertEquals(BigInteger.ZERO, plan.keepShortfall)

        // Exact conservation invariant: keep[d] + deposit[d] == available[d] for every denomination
        for ((id, avail) in drawer) {
            val sum = (plan.keepCounts[id] ?: BigInteger.ZERO).add(plan.depositCounts[id] ?: BigInteger.ZERO)
            assertEquals("Conservation violated for $id", avail, sum)
        }
    }

    @Test
    fun noteSplitterBankDeposit_overshootKeepIsNotExactKeep() {
        val drawer = mapOf(
            "N500" to BigInteger.ONE,
            "N200" to BigInteger.valueOf(3L),
        )
        val plan = NoteSplitterEngine.splitBankDeposit(
            availableCounts = drawer,
            keepInTillTarget = BigInteger.valueOf(500L),
        )
        assertEquals(BigInteger.valueOf(500L), plan.keepTarget)
        assertEquals(BigInteger.valueOf(600L), plan.keepTotal)
        assertEquals(BigInteger.valueOf(500L), plan.depositTotal)
        assertEquals(BigInteger.ZERO, plan.keepShortfall)
        assertFalse(plan.isExactKeep)
    }

    @Test
    fun noteSplitterExactChange_negativeTargetIsNotExactAndPreservesTargetAndRemainder() {
        val negative = NoteSplitterEngine.splitExactChange(BigInteger.valueOf(-500L))
        assertFalse(negative.isExact)
        assertEquals(BigInteger.valueOf(-500L), negative.targetAmount)
        assertEquals(BigInteger.valueOf(-500L), negative.remainder)
        assertEquals(BigInteger.ZERO, negative.allocatedAmount)
        assertTrue(negative.breakdown.isEmpty())

        val zero = NoteSplitterEngine.splitExactChange(BigInteger.ZERO)
        assertTrue(zero.isExact)
        assertEquals(BigInteger.ZERO, zero.targetAmount)
        assertEquals(BigInteger.ZERO, zero.remainder)
    }

    @Test
    fun bankBundleFormatter_formatsBundlesAndIgnoresCoins() {
        assertNull(BankBundleFormatter.formatCompactBadge(BigInteger.valueOf(99L), isCoin = false))
        assertNull(BankBundleFormatter.formatCompactBadge(BigInteger.valueOf(250L), isCoin = true))
        assertEquals("1B", BankBundleFormatter.formatCompactBadge(BigInteger.valueOf(100L), isCoin = false))
        assertEquals("2B + 45", BankBundleFormatter.formatCompactBadge(BigInteger.valueOf(245L), isCoin = false))
        val totalBundles = BankBundleFormatter.countTotalBundles(
            mapOf("N500" to BigInteger.valueOf(120L), "N100" to BigInteger.valueOf(200L), "C10" to BigInteger.valueOf(150L)),
        )
        assertEquals(BigInteger.valueOf(3L), totalBundles)
    }

    @Test
    fun calculatorEngine_reverseGstDiscountAndMarginAreExact() {
        val rev18 = CalculatorEngine.computeReverseGst(BigDecimal("1180"), 18)
        assertNotNull(rev18)
        assertEquals(0, rev18?.baseAmount?.compareTo(BigDecimal("1000")))
        assertEquals(0, rev18?.taxAmount?.compareTo(BigDecimal("180")))

        val disc = CalculatorEngine.computeDiscount(BigDecimal("2000"), 10)
        assertEquals(0, disc.compareTo(BigDecimal("1800")))

        val margin = CalculatorEngine.computeMargin(BigDecimal("800"), BigDecimal("1000"))
        assertNotNull(margin)
        assertEquals(0, margin?.profit?.compareTo(BigDecimal("200")))
        assertEquals(0, margin?.marginPercent?.compareTo(BigDecimal("20")))
        assertEquals(0, margin?.markupPercent?.compareTo(BigDecimal("25")))
    }

    @Test
    fun historyAnalyticsEngine_aggregatesTrendsChannelsAndTopDenominations() {
        val now = 1_760_000_000_000L
        val r1 = CashCountRecord(
            id = 1L,
            counts = mapOf("N500" to BigInteger.valueOf(10L), "N100" to BigInteger.valueOf(5L)),
            cashTotal = BigInteger.valueOf(5_500L),
            grandTotal = BigInteger.valueOf(5_500L),
            totalPieces = BigInteger.valueOf(15L),
            flowType = CashFlowType.CASH_IN,
            upiAmount = BigInteger.valueOf(1_200L),
            cardAmount = BigInteger.valueOf(800L),
            timestamp = now,
        )
        val r2 = CashCountRecord(
            id = 2L,
            counts = mapOf("N200" to BigInteger.valueOf(5L)),
            cashTotal = BigInteger.valueOf(1_000L),
            grandTotal = BigInteger.valueOf(1_000L),
            totalPieces = BigInteger.valueOf(5L),
            flowType = CashFlowType.CASH_OUT,
            bankAmount = BigInteger.valueOf(500L),
            timestamp = now + 3_600_000L,
        )

        val snap = HistoryAnalyticsEngine.analyze(listOf(r1, r2))
        assertEquals(2, snap.slipCount)
        assertEquals(BigInteger.valueOf(5_500L), snap.totalCashIn)
        assertEquals(BigInteger.valueOf(1_000L), snap.totalCashOut)
        assertEquals(BigInteger.valueOf(4_500L), snap.netCashFlow)
        assertEquals(BigInteger.valueOf(2_500L), snap.totalDigital)
        assertEquals("N500", snap.topDenominations.first().spec.id)
        // N500 value 5,000 of grand denomination value 6,500 -> 5000 * 10000 / 6500 = 7692 (truncated)
        assertEquals(7_692, snap.topDenominations.first().sharePermille)
        assertTrue(snap.trendBuckets.isNotEmpty())
    }

    @Test
    fun historyAnalyticsEngine_analyzeForRangeCoversTodayDaysMonthsAndYearsWithRealData() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 10, 14, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val oneDay = 86_400_000L

        fun slip(id: Long, ts: Long, cashIn: Long, flow: CashFlowType = CashFlowType.CASH_IN) = CashCountRecord(
            id = id,
            counts = mapOf("N500" to BigInteger.valueOf(cashIn / 500L)),
            cashTotal = BigInteger.valueOf(cashIn),
            grandTotal = BigInteger.valueOf(cashIn),
            totalPieces = BigInteger.valueOf(cashIn / 500L),
            flowType = flow,
            timestamp = ts,
        )

        val todaySnap = HistoryAnalyticsEngine.analyzeForRange(
            range = AnalyticsRange.TODAY,
            records = listOf(slip(1L, now, 2_500L)),
            nowMillis = now,
        )
        assertEquals(6, todaySnap.trendBuckets.size)
        assertEquals(BigInteger.valueOf(2_500L), todaySnap.trendBuckets.fold(BigInteger.ZERO) { acc, b -> acc.add(b.cashIn) })

        val sevenDaySnap = HistoryAnalyticsEngine.analyzeForRange(
            range = AnalyticsRange.SEVEN_DAYS,
            records = listOf(
                slip(1L, now, 1_500L),
                slip(2L, now - 3 * oneDay, 2_000L, CashFlowType.CASH_OUT),
            ),
            nowMillis = now,
        )
        assertEquals(7, sevenDaySnap.trendBuckets.size)
        assertEquals(BigInteger.valueOf(1_500L), sevenDaySnap.totalCashIn)
        assertEquals(BigInteger.valueOf(2_000L), sevenDaySnap.totalCashOut)

        val thirtyDaySnap = HistoryAnalyticsEngine.analyzeForRange(
            range = AnalyticsRange.THIRTY_DAYS,
            records = listOf(slip(1L, now - 12 * oneDay, 4_000L)),
            nowMillis = now,
        )
        assertEquals(6, thirtyDaySnap.trendBuckets.size)
        assertEquals(BigInteger.valueOf(4_000L), thirtyDaySnap.trendBuckets.fold(BigInteger.ZERO) { acc, b -> acc.add(b.cashIn) })

        val monthSnap = HistoryAnalyticsEngine.analyzeForRange(
            range = AnalyticsRange.THIS_MONTH,
            records = listOf(slip(1L, now, 3_000L)),
            nowMillis = now,
        )
        assertTrue(monthSnap.trendBuckets.size in 4..5)
        assertEquals(BigInteger.valueOf(3_000L), monthSnap.trendBuckets.fold(BigInteger.ZERO) { acc, b -> acc.add(b.cashIn) })

        val twoYearsAgo = (cal.clone() as java.util.Calendar).apply {
            add(java.util.Calendar.YEAR, -2)
        }.timeInMillis
        val allTimeMultiYear = HistoryAnalyticsEngine.analyzeForRange(
            range = AnalyticsRange.ALL_TIME,
            records = listOf(
                slip(1L, twoYearsAgo, 5_000L),
                slip(2L, now, 7_000L),
            ),
            nowMillis = now,
        )
        assertEquals(3, allTimeMultiYear.trendBuckets.size)
        assertEquals("2024", allTimeMultiYear.trendBuckets.first().label)
        assertEquals("2026", allTimeMultiYear.trendBuckets.last().label)
        assertEquals(BigInteger.valueOf(12_000L), allTimeMultiYear.totalCashIn)
    }

    @Test
    fun slipDiffEngine_computesExactDenominationAndSettlementDeltas() {
        val base = CashCountRecord(
            id = 1L,
            counts = mapOf("N500" to BigInteger.valueOf(4L), "N100" to BigInteger.valueOf(2L)),
            cashTotal = BigInteger.valueOf(2_200L),
            grandTotal = BigInteger.valueOf(2_200L),
            totalPieces = BigInteger.valueOf(6L),
            upiAmount = BigInteger.valueOf(500L),
            timestamp = 1_760_000_000_000L,
        )
        assertTrue(SlipDiffEngine.compare(base, base).isIdentical)

        val target = base.copy(
            id = 2L,
            counts = mapOf("N500" to BigInteger.valueOf(5L), "N100" to BigInteger.ONE),
            cashTotal = BigInteger.valueOf(2_600L),
            grandTotal = BigInteger.valueOf(2_600L),
            totalPieces = BigInteger.valueOf(6L),
            upiAmount = BigInteger.valueOf(800L),
        )
        val diff = SlipDiffEngine.compare(base, target)
        assertFalse(diff.isIdentical)
        assertEquals(BigInteger.valueOf(400L), diff.cashDelta)
        assertEquals(BigInteger.valueOf(300L), diff.digitalDelta)
        assertEquals(BigInteger.valueOf(700L), diff.grandDelta)
        assertEquals(2, diff.denominationDiffs.size)
    }

    @Test
    fun changelogParser_parsesBundledV3ReleaseWithoutStorageJargon() {
        val rel = ChangelogParser.bundledRelease("3.0.6")
        assertEquals("3.0.6", rel.version)
        assertEquals(4, rel.sections.size)
        assertEquals(ChangelogCategory.NEW_FEATURES, rel.sections[0].category)
        assertEquals(ChangelogCategory.VISUAL_UPGRADES, rel.sections[1].category)
        val allText = rel.sections.flatMap { it.items }.joinToString(" ")
        assertFalse(allText.contains("SQLCipher", ignoreCase = true))
        assertFalse(allText.contains("SQLite", ignoreCase = true))
        assertFalse(allText.contains("AES-256", ignoreCase = true))
        assertFalse(allText.contains("Keystore", ignoreCase = true))
    }

    @Test
    fun sensitiveBufferWipe_zeroesArraysCompletely() {
        val bytes = byteArrayOf(1, 2, 3, 42, -1)
        val chars = "TopSecret#99".toCharArray()
        SensitiveBuffer.wipe(bytes)
        SensitiveBuffer.wipe(chars)
        assertTrue(bytes.all { it == 0.toByte() })
        assertTrue(chars.all { it == '\u0000' })
    }

    @Test
    fun backupCodecV3_roundTripsDigitalSettlementsAndDrawerTemplates() {
        val slip = CashCountRecord(
            id = 1L,
            counts = mapOf("N500" to BigInteger.valueOf(4L)),
            cashTotal = BigInteger.valueOf(2_000L),
            grandTotal = BigInteger.valueOf(2_000L),
            totalPieces = BigInteger.valueOf(4L),
            drawerName = "Counter 2",
            upiAmount = BigInteger.valueOf(750L),
            cardAmount = BigInteger.valueOf(250L),
            bankAmount = BigInteger.valueOf(500L),
            timestamp = 1_760_100_000_000L,
        )
        val tpl = DrawerTemplate(
            id = 1L,
            name = "Morning Float",
            drawerName = "Counter 2",
            counts = mapOf("N100" to BigInteger.valueOf(10L), "N50" to BigInteger.valueOf(20L)),
            totalAmount = BigInteger.valueOf(2_000L),
            totalPieces = BigInteger.valueOf(30L),
            updatedAtMillis = 1_760_100_001_000L,
        )
        val encoded = BackupCodec.encodeChecked(
            cashCounts = listOf(slip),
            calculations = emptyList(),
            portableSettings = PortableSettings(
                compactDensity = true,
                defaultGstPercent = 12,
                shopName = "Metro Cash",
                backupReminderDays = 7,
            ),
            drawerTemplates = listOf(tpl),
        )
        assertTrue(encoded is BackupEncodeResult.Success)
        val decoded = BackupCodec.decode((encoded as BackupEncodeResult.Success).jsonContent.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val bundle = (decoded as BackupImportResult.Success).bundle
        assertEquals(BigInteger.valueOf(750L), bundle.cashCounts.single().upiAmount)
        assertEquals(BigInteger.valueOf(250L), bundle.cashCounts.single().cardAmount)
        assertEquals(BigInteger.valueOf(500L), bundle.cashCounts.single().bankAmount)
        assertEquals("Counter 2", bundle.cashCounts.single().drawerName)
        assertEquals(1, bundle.drawerTemplates.size)
        assertEquals("Morning Float", bundle.drawerTemplates.single().name)
        assertEquals(true, bundle.portableSettings?.compactDensity)
        assertEquals(12, bundle.portableSettings?.defaultGstPercent)
        assertEquals(7, bundle.portableSettings?.backupReminderDays)
    }

    @Test
    fun shiftAutoDetectAndStartupSnapshotCacheWorkReliably() {
        assertEquals(ShiftTag.MORNING, ShiftTag.detectForHour(9))
        assertEquals(ShiftTag.EVENING, ShiftTag.detectForHour(14))
        assertEquals(ShiftTag.EVENING, ShiftTag.detectForHour(20))

        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val cache = StartupSnapshotCache(context, prefsName = "test_startup_snapshot_${System.nanoTime()}")
        val settings = UserSettings(
            themeMode = "DARK",
            compactDensity = true,
            shopName = "Corner Store",
            onboardingCompleted = true,
        )
        cache.write(settings)
        val restored = cache.readOrNull()
        assertNotNull(restored)
        assertEquals("DARK", restored?.themeMode)
        assertEquals(true, restored?.compactDensity)
        assertEquals("Corner Store", restored?.shopName)
    }
}
