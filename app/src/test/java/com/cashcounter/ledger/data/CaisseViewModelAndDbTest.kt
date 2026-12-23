package com.cashcounter.ledger.data

import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.export.CalculationHistoryPdfExporter
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.core.model.TillVarianceStatus
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.testing.FakePreferencesRepository
import com.cashcounter.ledger.data.calculator.RoomCalculatorHistoryRepository
import com.cashcounter.ledger.data.counter.RoomCashCountRepository
import com.cashcounter.ledger.data.settings.RoomBackupRestoreExecutor
import com.cashcounter.ledger.feature.calculator.CalculatorViewModel
import com.cashcounter.ledger.feature.counter.CashCounterViewModel
import com.cashcounter.ledger.feature.history.HistoryViewModel
import com.cashcounter.ledger.feature.history.SummaryWindow
import com.cashcounter.ledger.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.math.BigInteger

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CaisseViewModelAndDbTest {

    private lateinit var db: AppDatabase
    private lateinit var cashRepo: RoomCashCountRepository
    private lateinit var calcRepo: RoomCalculatorHistoryRepository
    private lateinit var prefsRepo: FakePreferencesRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cashRepo = RoomCashCountRepository { db }
        calcRepo = RoomCalculatorHistoryRepository { db }
        prefsRepo = FakePreferencesRepository()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    @Test
    fun roomDatabaseAndCounterViewModel_handleUnlimitedCountsSeparateCoinsPerRowClearAndSave() = runBlocking {
        val counterVm = CashCounterViewModel(cashRepo, prefsRepo)
        val collector = launch(Dispatchers.Unconfined) { counterVm.uiState.collect {} }

        // Enter 50,000 notes of ₹500, 10 notes of ₹200, plus ₹20 Coin x 5 and ₹10 Coin x 3
        counterVm.setCount("N500", "50000")
        counterVm.setCount("N200", "10")
        counterVm.setCount("C20", "5")
        counterVm.setCount("C10", "3")

        val expectedMixed = BigInteger.valueOf(25_002_130L)
        val stateLarge = counterVm.uiState.first { it.grandTotal == expectedMixed }
        assertEquals("₹2,50,02,130", stateLarge.formattedGrandTotal)
        assertEquals(BigInteger.valueOf(25_002_000L), stateLarge.notesTotal)
        assertEquals(BigInteger.valueOf(130L), stateLarge.coinsTotal)
        assertEquals("₹2,50,02,000", stateLarge.formattedNotesTotal)
        assertEquals("₹130", stateLarge.formattedCoinsTotal)
        assertEquals(BigInteger.valueOf(50_018L), stateLarge.totalPieces)

        // Per-row clear ₹500 only: ₹200 note and coins must remain intact.
        counterVm.clearDenomination("N500")
        val afterRowClear = counterVm.uiState.first { it.grandTotal == BigInteger.valueOf(2_130L) }
        assertEquals(BigInteger.ZERO, afterRowClear.noteRows.first { it.spec.id == "N500" }.count)
        assertEquals(BigInteger.TEN, afterRowClear.noteRows.first { it.spec.id == "N200" }.count)
        assertEquals(BigInteger.valueOf(5L), afterRowClear.coinRows.first { it.spec.id == "C20" }.count)
        assertEquals(BigInteger.valueOf(3L), afterRowClear.coinRows.first { it.spec.id == "C10" }.count)

        // Verify unlimited input well beyond previous 100,000 cap (e.g. 12,345,678,901 notes)
        val unlimitedCount = "12345678901"
        counterVm.setCount("N500", unlimitedCount)
        val unlimitedTotal = BigInteger(unlimitedCount)
            .multiply(BigInteger.valueOf(500L))
            .add(BigInteger.valueOf(2_130L))
        val extreme = counterVm.uiState.first { it.grandTotal == unlimitedTotal }
        assertEquals(BigInteger(unlimitedCount), extreme.noteRows.first { it.spec.id == "N500" }.count)

        // Save Register Entry to Room and verify lossless BigInteger persistence + HistoryViewModel
        counterVm.setFlowType(CashFlowType.CASH_IN)
        counterVm.setPartyName("Malabar Traders")
        counterVm.setRemark("Evening Closing")
        counterVm.uiState.first { it.partyName == "Malabar Traders" && it.remark == "Evening Closing" }

        var savedOk = false
        counterVm.saveCurrentCount { savedOk = true }

        val historyVm = HistoryViewModel(cashRepo, prefsRepo)
        val histCollector = launch(Dispatchers.Unconfined) { historyVm.uiState.collect {} }

        val histState = historyVm.uiState.first { it.totalCount == 1 }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue(savedOk)
        assertEquals(unlimitedTotal, histState.todayCashIn)
        assertEquals(unlimitedTotal, histState.todayNet)
        assertEquals(1, histState.todaySlipsCount)

        // Verify CSV export payload via SettingsViewModel
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            wipeAllAction = {
                cashRepo.clearAll()
                calcRepo.clearAll()
                prefsRepo.clearDraft()
            },
        )
        val csvPayload = settingsVm.buildCsvExportPayload()
        assertEquals(1, csvPayload.recordCount)
        assertTrue(csvPayload.csvContent.startsWith("\uFEFF"))
        assertTrue(csvPayload.csvContent.contains("Malabar Traders"))
        assertTrue(csvPayload.csvContent.contains(unlimitedTotal.toString()))
        assertFalse(csvPayload.csvContent.contains("Online"))

        // Delete record from Room and confirm count returns to 0
        val recordId = histState.dayGroups.first().items.first().record.id
        historyVm.deleteRecord(recordId)
        val afterDelete = historyVm.uiState.first { it.totalCount == 0 }
        assertEquals(0, afterDelete.totalCount)

        collector.cancel()
        histCollector.cancel()
    }

    @Test
    fun calculatorViewModel_quickActionsGstRoundAndPdfExportWorkAccurately() = runBlocking {
        val calcVm = CalculatorViewModel(calcRepo, prefsRepo)
        val collector = launch(Dispatchers.Unconfined) { calcVm.uiState.collect {} }

        calcVm.onDigit("1")
        calcVm.onDigit("0")
        calcVm.onDigit("0")
        calcVm.onDigit("0")
        calcVm.onQuickAddGst(18)

        val gstState = calcVm.uiState.first { it.expression == "1180" }
        assertEquals("1,180", gstState.displayResult)
        assertNull(gstState.errorText)

        // Test Round ₹ quick action on fractional value
        calcVm.onClearAll()
        calcVm.onDigit("1")
        calcVm.onDigit("2")
        calcVm.onDigit("3")
        calcVm.onDecimal()
        calcVm.onDigit("7")
        calcVm.onQuickRoundWhole()

        val rounded = calcVm.uiState.first { it.expression == "124" }
        assertEquals("124", rounded.displayResult)

        // Verify GST calculation persisted in Room history and exports cleanly to PDF
        val calcCount = calcRepo.observeCount().first { it >= 1 }
        assertTrue(calcCount >= 1)

        val savedHistory = calcVm.getAllHistoryForPdf()
        assertTrue(savedHistory.isNotEmpty())

        val pdfBytes = ByteArrayOutputStream().use { out ->
            val exported = CalculationHistoryPdfExporter.exportToPdf(savedHistory, out)
            assertEquals(savedHistory.size, exported)
            out.toByteArray()
        }
        assertTrue("PDF output must be non-empty", pdfBytes.size > 200)
        val header = String(pdfBytes, 0, minOf(5, pdfBytes.size), Charsets.US_ASCII)
        assertEquals("%PDF-", header)

        // Verify multi-page PDF pagination with 45 records
        val manyRecords = (1..45).map { idx ->
            CalculationRecord(
                id = idx.toLong(),
                expression = "${idx * 1000}+18%",
                result = "${idx * 1180}",
                timestamp = 1_700_000_000_000L + (idx * 60_000L),
            )
        }
        val multiPageBytes = ByteArrayOutputStream().use { out ->
            val exported = CalculationHistoryPdfExporter.exportToPdf(manyRecords, out)
            assertEquals(45, exported)
            out.toByteArray()
        }
        assertTrue("Multi-page PDF should exceed single-page size", multiPageBytes.size > pdfBytes.size)
        assertEquals("%PDF-", String(multiPageBytes, 0, 5, Charsets.US_ASCII))

        Shadows.shadowOf(Looper.getMainLooper()).idle()
        collector.cancel()
    }

    @Test
    fun counterViewModel_switchesWordsToMalayalamAndResetsCountsOnly() = runBlocking {
        prefsRepo.updateSettings { it.copy(wordsLanguage = WordsLanguage.ML) }
        val counterVm = CashCounterViewModel(cashRepo, prefsRepo)
        val collector = launch(Dispatchers.Unconfined) { counterVm.uiState.collect {} }

        counterVm.setPartyName("Keep Party")
        counterVm.setCount("N500", "2")
        val mlState = counterVm.uiState.first {
            it.grandTotal == BigInteger.valueOf(1_000L) && it.amountInWords.contains("ആയിരം")
        }
        assertTrue(mlState.amountInWords.contains("രൂപ"))

        // Reset counts only keeps party name
        counterVm.resetCountsOnly()
        val afterReset = counterVm.uiState.first { it.grandTotal == BigInteger.ZERO }
        assertEquals("Keep Party", afterReset.partyName)

        collector.cancel()
    }

    @Test
    fun roomDatabase_migration2To3_preservesExistingV2RowsAndDefaultsShiftTag() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_v2_to_v3_test_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a raw v2 schema database matching CashCountEntity v2 exactly and insert a real row
        val sqliteDb = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        try {
            sqliteDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `cash_counts` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `currencyCode` TEXT NOT NULL,
                    `countsSerialized` TEXT NOT NULL,
                    `cashTotal` INTEGER NOT NULL,
                    `grandTotal` INTEGER NOT NULL,
                    `totalPieces` INTEGER NOT NULL,
                    `flowType` TEXT NOT NULL,
                    `partyName` TEXT NOT NULL,
                    `remark` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_counts_timestamp` ON `cash_counts` (`timestamp`)")
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_cash_counts_flowType` ON `cash_counts` (`flowType`)")
            sqliteDb.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `calculations` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `expression` TEXT NOT NULL,
                    `result` TEXT NOT NULL,
                    `timestamp` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            sqliteDb.execSQL("CREATE INDEX IF NOT EXISTS `index_calculations_timestamp` ON `calculations` (`timestamp`)")
            sqliteDb.execSQL(
                """
                INSERT INTO `cash_counts`
                (`id`, `currencyCode`, `countsSerialized`, `cashTotal`, `grandTotal`, `totalPieces`, `flowType`, `partyName`, `remark`, `timestamp`)
                VALUES (1, 'INR', 'N500:10', 5000, 5000, 10, 'CASH_IN', 'Legacy Store', 'Before v3 upgrade', 1700000000000)
                """.trimIndent(),
            )
            sqliteDb.version = 2
        } finally {
            sqliteDb.close()
        }

        // Open through Room v5 with MIGRATION_2_3 + MIGRATION_3_4 + MIGRATION_4_5 and verify zero data loss
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
            .allowMainThreadQueries()
            .build()
        try {
            val allRows = runBlocking { migratedDb.cashCountDao().getAllOnce() }
            assertEquals(1, allRows.size)
            val row = allRows.first()
            assertEquals("Legacy Store", row.partyName)
            assertEquals("Before v3 upgrade", row.remark)
            assertEquals(5000L, row.grandTotal)
            assertEquals("", row.shiftTag)
            assertEquals("Main Counter", row.drawerName)
            assertEquals("0", row.upiAmount)
            assertEquals("", row.expectedAmount)
            assertEquals(0, runBlocking { migratedDb.drawerTemplateDao().getAllOnce() }.size)
        } finally {
            migratedDb.close()
            dbFile.delete()
        }
    }

    @Test
    fun counterViewModel_reconciliationBundlePresetsShiftTagAndRowReuseIsolation() = runBlocking {
        val counterVm = CashCounterViewModel(cashRepo, prefsRepo)
        val collector = launch(Dispatchers.Unconfined) { counterVm.uiState.collect {} }

        // Bundle preset +10 notes
        counterVm.setNoteStepSize(10)
        counterVm.stepCount("N500", 10)
        val afterBundle = counterVm.uiState.first { it.grandTotal == BigInteger.valueOf(5_000L) }
        assertEquals(10, afterBundle.noteStepSize)
        val n200RefBefore = afterBundle.noteRows.first { it.spec.id == "N200" }

        // Updating N500 must preserve referential identity of untouched N200 DenominationRowState
        counterVm.stepCount("N500", 10)
        val afterSecondStep = counterVm.uiState.first { it.grandTotal == BigInteger.valueOf(10_000L) }
        val n200RefAfter = afterSecondStep.noteRows.first { it.spec.id == "N200" }
        assertSame(
            "Untouched denomination row should be reused by reference",
            n200RefBefore,
            n200RefAfter,
        )

        // Till reconciliation: Exact Match, Shortage, Excess
        counterVm.setExpectedAmount("10000")
        val exactState = counterVm.uiState.first {
            it.varianceStatus == TillVarianceStatus.EXACT_MATCH
        }
        assertEquals("₹0", exactState.formattedVariance)
        assertEquals("Match", exactState.formattedPillVariance)

        counterVm.setExpectedAmount("12500")
        val shortageState = counterVm.uiState.first {
            it.varianceStatus == TillVarianceStatus.SHORTAGE
        }
        assertEquals("−₹2,500", shortageState.formattedVariance)
        assertEquals("−₹2,500", shortageState.formattedPillVariance)

        counterVm.applyExpectedFromCalculator(BigInteger.valueOf(8_000L))
        val excessState = counterVm.uiState.first {
            it.varianceStatus == TillVarianceStatus.EXCESS
        }
        assertEquals("+₹2,000", excessState.formattedVariance)
        assertEquals("+₹2,000", excessState.formattedPillVariance)
        val builtWithTarget = counterVm.buildCurrentRecord()
        assertEquals(BigInteger.valueOf(8_000L), builtWithTarget.expectedAmount)

        counterVm.clearExpectedAmount()
        val clearedVariance = counterVm.uiState.first {
            it.varianceStatus == TillVarianceStatus.NONE
        }
        assertNull(clearedVariance.expectedAmount)
        assertEquals("", clearedVariance.formattedPillVariance)

        // Shift tag selection & toggle (disable auto-detect so selection is deterministic at any hour)
        prefsRepo.updateSettings { it.copy(autoDetectShift = false) }
        counterVm.uiState.first { it.shiftTag == ShiftTag.NONE }
        counterVm.setShiftTag(ShiftTag.MORNING)
        val tagged = counterVm.uiState.first { it.shiftTag == ShiftTag.MORNING }
        assertEquals("Morning Shift", tagged.shiftTag.label)

        // Save with shift tag and verify persisted
        var saved = false
        counterVm.saveCurrentCount { saved = true }
        cashRepo.observeCount().first { it > 0 }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val stored = cashRepo.getAllSnapshot().firstOrNull()
        assertTrue(saved)
        assertEquals("Morning Shift", stored?.shiftTag)

        // Edit round-trip restores saved expectedAmount and live minimized pill delta
        counterVm.loadRecordForEdit(builtWithTarget)
        val restoredTargetState = counterVm.uiState.first {
            it.expectedAmount == BigInteger.valueOf(8_000L)
        }
        assertEquals("8000", restoredTargetState.expectedAmountText)
        assertEquals("+₹2,000", restoredTargetState.formattedPillVariance)

        collector.cancel()
    }

    @Test
    fun calculatorBridgeHistoryPagingSummaryWindowsAndSettingsAppLockWork() = runBlocking {
        // Calculator bridge from Counter
        val calcVm = CalculatorViewModel(calcRepo, prefsRepo)
        val calcCollector = launch(Dispatchers.Unconfined) { calcVm.uiState.collect {} }
        calcVm.loadAmountFromCounter(BigInteger.valueOf(25_450L))
        val loadedCalc = calcVm.uiState.first { it.expression == "25450" }
        assertEquals("25,450", loadedCalc.displayResult)
        calcCollector.cancel()

        // Seed 55 records in Room to test windowed paging (PAGE_SIZE = 50) and shiftTag search
        val now = System.currentTimeMillis()
        for (i in 1..55) {
            cashRepo.save(
                CashCountRecord(
                    timestamp = now - (i * 60_000L),
                    currencyCode = "INR",
                    counts = mapOf("N500" to BigInteger.ONE),
                    cashTotal = BigInteger.valueOf(500L),
                    grandTotal = BigInteger.valueOf(500L),
                    totalPieces = BigInteger.ONE,
                    flowType = CashFlowType.CASH_IN,
                    partyName = "Shop $i",
                    remark = "",
                    shiftTag = if (i == 1) "Bank Deposit" else "Morning Shift",
                ),
            )
        }

        val historyVm = HistoryViewModel(cashRepo, prefsRepo)
        val histCollector = launch(Dispatchers.Unconfined) { historyVm.uiState.collect {} }

        val pagedInitial = historyVm.uiState.first { it.totalCount == 55 && it.loadedCount == 50 }
        assertTrue("Expected hasMore when 55 records exist and page size is 50", pagedInitial.hasMore)

        historyVm.loadMore()
        val pagedLoadedAll = historyVm.uiState.first { it.loadedCount == 55 }
        assertFalse("hasMore must be false once all 55 records are loaded", pagedLoadedAll.hasMore)

        // Summary window switching (7 Days, 30 Days)
        historyVm.setSummaryWindow(SummaryWindow.SEVEN_DAYS)
        val sevenDayState = historyVm.uiState.first {
            it.filterState.summaryWindow == SummaryWindow.SEVEN_DAYS && it.todaySlipsCount == 55
        }
        assertEquals(BigInteger.valueOf(55L * 500L), sevenDayState.todayCashIn)

        // Search by shiftTag
        historyVm.setSearchQuery("Bank Deposit")
        val filtered = historyVm.uiState.first { it.dayGroups.sumOf { g -> g.items.size } == 1 }
        assertEquals("Shop 1", filtered.dayGroups.first().items.first().record.partyName)

        // Settings app lock toggle & cash counts PDF fetch
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            wipeAllAction = { cashRepo.clearAll() },
        )
        settingsVm.setAppLockEnabled(true)
        assertTrue(prefsRepo.state.first { it.appLockEnabled }.appLockEnabled)
        assertEquals(55, settingsVm.getAllCashCountsForPdf().size)

        histCollector.cancel()
    }
}
