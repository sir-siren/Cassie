package com.cashcounter.ledger.data.settings

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.cashcounter.ledger.core.database.AppDatabase
import com.cashcounter.ledger.core.export.CashSlipPdfExporter
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.testing.FakePreferencesRepository
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.data.calculator.RoomCalculatorHistoryRepository
import com.cashcounter.ledger.data.counter.RoomCashCountRepository
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupRestoreExecutor
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import com.cashcounter.ledger.feature.history.HistoryViewModel
import com.cashcounter.ledger.feature.history.SummaryWindow
import com.cashcounter.ledger.feature.settings.BackupRestoreSummary
import com.cashcounter.ledger.feature.settings.SettingsOperation
import com.cashcounter.ledger.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.math.BigInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AtomicRestoreAndSafeExportTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var cashRepo: RoomCashCountRepository
    private lateinit var calcRepo: RoomCalculatorHistoryRepository
    private lateinit var prefsRepo: FakePreferencesRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        cashRepo = RoomCashCountRepository { db }
        calcRepo = RoomCalculatorHistoryRepository { db }
        prefsRepo = FakePreferencesRepository(
            UserSettings(
                showCoins = true,
                wordsLanguage = WordsLanguage.EN_IN,
                themeMode = "SYSTEM",
                hapticsEnabled = true,
            ),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun stageAndCommitPendingRestore_previewsWithoutMutatingThenCommitsAtomically() = runBlocking {
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            wipeAllAction = { cashRepo.clearAll() },
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            defaultDispatcher = Dispatchers.Unconfined,
        )

        val backupJson = BackupCodec.encode(
            cashCounts = listOf(
                CashCountRecord(
                    counts = mapOf("N500" to BigInteger.valueOf(6)),
                    cashTotal = BigInteger.valueOf(3_000L),
                    grandTotal = BigInteger.valueOf(3_000L),
                    totalPieces = BigInteger.valueOf(6),
                    flowType = CashFlowType.CASH_IN,
                    shiftTag = "Morning Shift",
                    partyName = "Metro Mart",
                    remark = "Opening tally",
                    timestamp = 1_760_100_000_000L,
                ),
            ),
            calculations = listOf(
                CalculationRecord(
                    expression = "3000*2",
                    result = "6000",
                    timestamp = 1_760_100_005_000L,
                ),
            ),
            portableSettings = PortableSettings(
                showCoins = false,
                wordsLanguage = WordsLanguage.TA,
                themeMode = "DARK",
                hapticsEnabled = false,
            ),
            draftCounts = mapOf("N200" to BigInteger.valueOf(4)),
        )

        // Stage backup: preview should be ready, database & settings must still be untouched
        val stageErr = settingsVm.stageBackupRestore(backupJson.toByteArray(Charsets.UTF_8))
        assertNull(stageErr)
        assertEquals(0, cashRepo.getAllSnapshot().size)
        assertEquals(0, calcRepo.getAllSnapshot().size)
        assertEquals("SYSTEM", prefsRepo.state.value.themeMode)

        // Commit staged restore
        val summary = settingsVm.commitPendingRestore()
        assertTrue(summary is BackupRestoreSummary.Restored)
        val restored = summary as BackupRestoreSummary.Restored
        assertEquals(1, restored.cashSlipsAdded)
        assertEquals(1, restored.calculationsAdded)
        assertEquals(0, restored.duplicatesSkipped)
        assertTrue(restored.settingsRestored)
        assertTrue(restored.draftRestored)

        assertEquals(1, cashRepo.getAllSnapshot().size)
        assertEquals(1, calcRepo.getAllSnapshot().size)
        assertEquals("DARK", prefsRepo.state.value.themeMode)
        assertEquals(WordsLanguage.TA, prefsRepo.state.value.wordsLanguage)
        assertFalse(prefsRepo.state.value.showCoins)
        assertFalse(prefsRepo.state.value.hapticsEnabled)
        assertEquals(BigInteger.valueOf(4), prefsRepo.loadDraft().counts["N200"])

        // Re-restoring the identical backup skips duplicates cleanly
        val secondRun = settingsVm.restoreBackup(backupJson.toByteArray(Charsets.UTF_8))
        assertTrue(secondRun is BackupRestoreSummary.Restored)
        val secondRestored = secondRun as BackupRestoreSummary.Restored
        assertEquals(0, secondRestored.cashSlipsAdded)
        assertEquals(0, secondRestored.calculationsAdded)
        assertEquals(2, secondRestored.duplicatesSkipped)
    }

    @Test
    fun atomicRestore_rollsBackCompletelyWhenExecutorFailsMidTransaction() = runBlocking {
        val failingExecutor = object : BackupRestoreExecutor {
            override suspend fun insertAtomically(
                cashSlips: List<CashCountRecord>,
                calculations: List<CalculationRecord>,
                drawerTemplates: List<com.cashcounter.ledger.core.model.DrawerTemplate>,
            ) {
                throw IOException("Simulated disk full during Room transaction")
            }
        }
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            wipeAllAction = { cashRepo.clearAll() },
            backupRestoreExecutor = failingExecutor,
            defaultDispatcher = Dispatchers.Unconfined,
        )

        val backupJson = BackupCodec.encode(
            cashCounts = listOf(
                CashCountRecord(
                    counts = mapOf("N500" to BigInteger.TEN),
                    cashTotal = BigInteger.valueOf(5_000L),
                    grandTotal = BigInteger.valueOf(5_000L),
                    totalPieces = BigInteger.TEN,
                    timestamp = 1_760_200_000_000L,
                ),
            ),
            calculations = listOf(
                CalculationRecord(expression = "500*10", result = "5000", timestamp = 1_760_200_001_000L),
            ),
            portableSettings = PortableSettings(themeMode = "DARK", showCoins = false),
            draftCounts = mapOf("N100" to BigInteger.ONE),
        )

        val summary = settingsVm.restoreBackup(backupJson.toByteArray(Charsets.UTF_8))
        assertTrue(summary is BackupRestoreSummary.Failed)
        // Nothing persisted in Room, DataStore preferences, or draft
        assertEquals(0, cashRepo.getAllSnapshot().size)
        assertEquals(0, calcRepo.getAllSnapshot().size)
        assertEquals("SYSTEM", prefsRepo.state.value.themeMode)
        assertTrue(prefsRepo.state.value.showCoins)
        assertTrue(prefsRepo.loadDraft().counts.isEmpty())
    }

    @Test
    fun dedupKey_distinguishesSlipsWithSameTimestampAndTotalButDifferentCountsOrRemarks() = runBlocking {
        val ts = 1_760_300_000_000L
        val slipA = CashCountRecord(
            counts = mapOf("N500" to BigInteger.valueOf(2)),
            cashTotal = BigInteger.valueOf(1_000L),
            grandTotal = BigInteger.valueOf(1_000L),
            totalPieces = BigInteger.valueOf(2),
            flowType = CashFlowType.CASH_IN,
            partyName = "Same Shop",
            remark = "Register A",
            timestamp = ts,
        )
        val slipB = CashCountRecord(
            counts = mapOf("N200" to BigInteger.valueOf(5)),
            cashTotal = BigInteger.valueOf(1_000L),
            grandTotal = BigInteger.valueOf(1_000L),
            totalPieces = BigInteger.valueOf(5),
            flowType = CashFlowType.CASH_IN,
            partyName = "Same Shop",
            remark = "Register B",
            timestamp = ts,
        )
        cashRepo.save(slipA)

        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            wipeAllAction = { cashRepo.clearAll() },
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            defaultDispatcher = Dispatchers.Unconfined,
        )

        val backupJson = BackupCodec.encode(listOf(slipA, slipB), emptyList())
        val summary = settingsVm.restoreBackup(backupJson.toByteArray(Charsets.UTF_8))
        assertTrue(summary is BackupRestoreSummary.Restored)
        val restored = summary as BackupRestoreSummary.Restored
        assertEquals(1, restored.cashSlipsAdded)
        assertEquals(1, restored.duplicatesSkipped)
        assertEquals(2, cashRepo.getAllSnapshot().size)
    }

    @Test
    fun settingsOperationLock_preventsConcurrentOperationsUntilReleased() {
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefsRepo,
            cashCountRepository = cashRepo,
            calculatorHistoryRepository = calcRepo,
            wipeAllAction = {},
            backupRestoreExecutor = RoomBackupRestoreExecutor { db },
            defaultDispatcher = Dispatchers.Unconfined,
        )
        assertTrue(settingsVm.tryBeginOperation(SettingsOperation.EXPORT_CSV))
        assertFalse(settingsVm.tryBeginOperation(SettingsOperation.EXPORT_BACKUP))
        settingsVm.endOperation()
        assertTrue(settingsVm.tryBeginOperation(SettingsOperation.EXPORT_BACKUP))
        settingsVm.endOperation()
    }

    @Test
    fun safeWriteStagedToUri_cleansTempFileOnSuccessAndFailureAndFailsOnUnwritableUri(): Unit = runBlocking {
        val outFile = File(context.cacheDir, "staged_export_target.pdf")
        outFile.delete()
        val fileUri = Uri.fromFile(outFile)

        val record = CashCountRecord(
            counts = mapOf("N500" to BigInteger.valueOf(4)),
            cashTotal = BigInteger.valueOf(2_000L),
            grandTotal = BigInteger.valueOf(2_000L),
            totalPieces = BigInteger.valueOf(4),
            timestamp = 1_760_400_000_000L,
        )

        val writeOk = SafePlatformActions.safeWriteStagedToUri(context, fileUri, ".pdf") { stream ->
            CashSlipPdfExporter.exportSingleSlipToPdf(record, WordsLanguage.EN_IN, stream)
        }
        assertTrue(writeOk.isSuccess)
        assertTrue(writeOk.getOrDefault(false))
        assertTrue(outFile.exists() && outFile.length() > 100L)
        val header = outFile.readBytes().take(5).toByteArray().toString(Charsets.US_ASCII)
        assertEquals("%PDF-", header)
        val stagingDir = File(context.cacheDir, "export_staging")
        assertTrue(stagingDir.listFiles().orEmpty().isEmpty())

        // Writer failure must fail cleanly and delete staging temp file without corrupting output
        val failingResult = SafePlatformActions.safeWriteStagedToUri(context, fileUri, ".pdf") { _ ->
            throw IOException("Synthetic export failure")
        }
        assertTrue(failingResult.isFailure)
        assertTrue(stagingDir.listFiles().orEmpty().isEmpty())

        // Unresolvable content URI returns explicit failure (never silent success)
        val badUri = Uri.parse("content://com.cashcounter.ledger.nonexistent/missing")
        val badUriResult = SafePlatformActions.safeWriteStagedToUri(context, badUri, ".csv") { out ->
            out.write("test".toByteArray())
            true
        }
        assertTrue(badUriResult.isFailure)
        assertTrue(stagingDir.listFiles().orEmpty().isEmpty())
        outFile.delete()
    }

    @Test
    fun measuredPerformanceSanity_500SlipsBackupCsvPdfAndHistoryAggregation() {
        val now = 1_760_500_000_000L
        val slips = (1..500).map { i ->
            CashCountRecord(
                id = i.toLong(),
                counts = mapOf("N500" to BigInteger.valueOf((i % 20 + 1).toLong()), "N100" to BigInteger.TEN),
                cashTotal = BigInteger.valueOf(((i % 20 + 1) * 500L) + 1_000L),
                grandTotal = BigInteger.valueOf(((i % 20 + 1) * 500L) + 1_000L),
                totalPieces = BigInteger.valueOf((i % 20 + 11).toLong()),
                flowType = if (i % 3 == 0) CashFlowType.CASH_OUT else CashFlowType.CASH_IN,
                shiftTag = "Shift ${i % 4}",
                partyName = "Trader $i",
                remark = "Entry $i",
                timestamp = now - (i * 120_000L),
            )
        }
        val calcs = (1..200).map { i ->
            CalculationRecord(
                id = i.toLong(),
                expression = "${i * 100}+18%",
                result = "${i * 118}",
                timestamp = now - (i * 60_000L),
            )
        }

        val t0 = System.nanoTime()
        val encoded = BackupCodec.encode(slips, calcs, now, PortableSettings())
        val encodeMs = (System.nanoTime() - t0) / 1_000_000.0

        val t1 = System.nanoTime()
        val decoded = BackupCodec.decode(encoded.toByteArray(Charsets.UTF_8))
        val decodeMs = (System.nanoTime() - t1) / 1_000_000.0
        assertNotNull(decoded)

        val t2 = System.nanoTime()
        val csv = HistoryCsvExporter.exportToCsv(slips)
        val csvMs = (System.nanoTime() - t2) / 1_000_000.0
        assertTrue(csv.length > 5_000)

        val t3 = System.nanoTime()
        val pdfBytes = ByteArrayOutputStream().use { out ->
            val exported = CashSlipPdfExporter.exportRegisterReportToPdf(slips.take(100), out)
            assertEquals(100, exported)
            out.toByteArray()
        }
        val pdfMs = (System.nanoTime() - t3) / 1_000_000.0
        assertEquals("%PDF-", String(pdfBytes, 0, 5, Charsets.US_ASCII))

        val t4 = System.nanoTime()
        val flowPoints = HistoryViewModel.buildDailyFlowPoints(SummaryWindow.THIRTY_DAYS, slips, now)
        val flowMs = (System.nanoTime() - t4) / 1_000_000.0
        assertEquals(6, flowPoints.size)

        println(
            "PERF_METRICS: backup_encode_500=${"%.2f".format(encodeMs)}ms " +
                "backup_decode_500=${"%.2f".format(decodeMs)}ms " +
                "csv_export_500=${"%.2f".format(csvMs)}ms " +
                "pdf_export_100=${"%.2f".format(pdfMs)}ms " +
                "history_flow_500=${"%.2f".format(flowMs)}ms",
        )

        // Generous upper-bound sanity thresholds for CI/container JVM execution
        assertTrue("Backup encode took ${encodeMs}ms", encodeMs < 5_000.0)
        assertTrue("Backup decode took ${decodeMs}ms", decodeMs < 5_000.0)
        assertTrue("CSV export took ${csvMs}ms", csvMs < 5_000.0)
        assertTrue("PDF export took ${pdfMs}ms", pdfMs < 10_000.0)
        assertTrue("History flow aggregation took ${flowMs}ms", flowMs < 2_000.0)
    }
}
