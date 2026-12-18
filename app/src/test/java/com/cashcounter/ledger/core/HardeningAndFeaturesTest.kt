package com.cashcounter.ledger.core

import android.content.Context
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.cashcounter.ledger.core.datastore.StartupSnapshotCache
import com.cashcounter.ledger.core.designsystem.BatterySaverExpressiveMotion
import com.cashcounter.ledger.core.designsystem.DefaultExpressiveMotion
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.DraftSnapshot
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.safety.CaisseCrashShield
import com.cashcounter.ledger.core.safety.FailsafeEventBus
import com.cashcounter.ledger.core.testing.FakePreferencesRepository
import com.cashcounter.ledger.core.ui.HapticAction
import com.cashcounter.ledger.core.ui.HapticDispatchMode
import com.cashcounter.ledger.core.ui.HapticFeedbackPolicy
import com.cashcounter.ledger.core.ui.HapticHardwareTier
import com.cashcounter.ledger.core.ui.SafePlatformActions
import com.cashcounter.ledger.core.ui.WindowPosture
import com.cashcounter.ledger.core.update.ApkInstallLaunchResult
import com.cashcounter.ledger.core.update.ApkInstaller
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import com.cashcounter.ledger.feature.counter.CashCounterViewModel
import com.cashcounter.ledger.feature.settings.SettingsViewModel
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardeningAndFeaturesTest {

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------------------
    // 1. 4-Tier Hardware Haptics Policy & Intensity Scaling
    // -------------------------------------------------------------------------

    @Test
    fun hapticsPolicySelectsCorrectHardwareTierAcrossAndroid7To18() {
        assertEquals(
            HapticHardwareTier.NONE,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = false,
                apiLevel = 36,
                supportsEnvelopes = true,
                supportsPrimitives = true,
                hasAmplitudeControl = true,
            ),
        )
        assertEquals(
            HapticHardwareTier.ENVELOPE_API36,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = true,
                apiLevel = 36,
                supportsEnvelopes = true,
                supportsPrimitives = true,
                hasAmplitudeControl = true,
            ),
        )
        assertEquals(
            HapticHardwareTier.LRA_PRIMITIVES,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = true,
                apiLevel = 34,
                supportsEnvelopes = false,
                supportsPrimitives = true,
                hasAmplitudeControl = true,
            ),
        )
        assertEquals(
            HapticHardwareTier.AMPLITUDE_WAVEFORM,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = true,
                apiLevel = 28,
                supportsEnvelopes = false,
                supportsPrimitives = false,
                hasAmplitudeControl = true,
            ),
        )
        assertEquals(
            HapticHardwareTier.CALIBRATED_ERM,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = true,
                apiLevel = 28,
                supportsEnvelopes = false,
                supportsPrimitives = false,
                hasAmplitudeControl = false,
            ),
        )
        assertEquals(
            HapticHardwareTier.CLASSIC_LEGACY,
            HapticFeedbackPolicy.selectHardwareTier(
                hasVibrator = true,
                apiLevel = 24,
                supportsEnvelopes = false,
                supportsPrimitives = false,
                hasAmplitudeControl = false,
            ),
        )
    }

    @Test
    fun hapticsPolicyUsesCalibratedMediumProfileAndRespectsOffToggle() {
        val offDecision = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_KEY,
            inAppEnabled = false,
            apiLevel = 36,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.NONE, offDecision.mode)

        val onDecision = HapticFeedbackPolicy.evaluate(
            action = HapticAction.WAVE_KEY,
            inAppEnabled = true,
            apiLevel = 36,
            nowElapsedMs = 500L,
            lastRepeatMs = -1L,
        )
        assertEquals(HapticDispatchMode.WAVEFORM, onDecision.mode)
        assertTrue(onDecision.amplitudes.isNotEmpty())
        assertTrue(onDecision.amplitudes.all { it in 0..255 })
    }

    // -------------------------------------------------------------------------
    // 2. .caisse v3 AES-256-GCM + PBKDF2-HMAC-SHA512 Encrypted Backups
    // -------------------------------------------------------------------------

    @Test
    fun encryptedV3BackupRoundTripWrongPassphraseAndTamperRejection() {
        val slip = CashCountRecord(
            id = 1L,
            counts = mapOf("N500" to BigInteger.valueOf(10L), "C20" to BigInteger.valueOf(5L)),
            cashTotal = BigInteger.valueOf(5_100L),
            grandTotal = BigInteger.valueOf(5_100L),
            totalPieces = BigInteger.valueOf(15L),
            flowType = CashFlowType.CASH_IN,
            shiftTag = "Morning",
            partyName = "Counter A",
            remark = "Opening cash",
            timestamp = 1_760_000_000_000L,
        )
        val calc = CalculationRecord(
            id = 1L,
            expression = "500×10+100",
            result = "5100",
            timestamp = 1_760_000_005_000L,
        )
        val portable = PortableSettings(
            showCoins = true,
            themeMode = "DARK",
            hapticsEnabled = true,
            shopName = "Sunrise Mart",
        )

        // Short passphrase rejected
        val tooShort = BackupCodec.encodeEncryptedChecked(
            cashCounts = listOf(slip),
            calculations = listOf(calc),
            passphrase = "123".toCharArray(),
            iterations = 10_000,
        )
        assertTrue(tooShort is BackupEncodeResult.Error)

        // Valid encrypted v3 encode (10,000 iterations for fast unit test)
        val encoded = BackupCodec.encodeEncryptedChecked(
            cashCounts = listOf(slip),
            calculations = listOf(calc),
            passphrase = "CaisseVault#2026".toCharArray(),
            exportedAtMillis = 1_760_000_010_000L,
            portableSettings = portable,
            draftCounts = mapOf("N200" to BigInteger.valueOf(3L)),
            iterations = 10_000,
        )
        assertTrue(encoded is BackupEncodeResult.Success)
        val json = (encoded as BackupEncodeResult.Success).jsonContent
        assertTrue(encoded.isEncrypted)

        // Ciphertext must never leak plaintext amounts, party names, or remarks
        assertFalse(json.contains("Counter A"))
        assertFalse(json.contains("Opening cash"))
        assertFalse(json.contains("5100"))

        val bytes = json.toByteArray(Charsets.UTF_8)

        // Decoding without passphrase returns PassphraseRequired
        assertEquals(BackupImportResult.PassphraseRequired, BackupCodec.decode(bytes))

        // Decoding with wrong passphrase returns Error
        val wrong = BackupCodec.decode(bytes, "WrongPassphrase99".toCharArray())
        assertTrue(wrong is BackupImportResult.Error)

        // Decoding with correct passphrase succeeds and preserves all data + v3 portable preferences
        val ok = BackupCodec.decode(bytes, "CaisseVault#2026".toCharArray())
        assertTrue(ok is BackupImportResult.Success)
        val bundle = (ok as BackupImportResult.Success).bundle
        assertTrue(bundle.isEncrypted)
        assertEquals(BackupCodec.ENCRYPTED_SCHEMA_VERSION, bundle.schemaVersion)
        assertEquals(1, bundle.cashCounts.size)
        assertEquals(BigInteger.valueOf(5_100L), bundle.cashCounts.single().grandTotal)
        assertEquals("Counter A", bundle.cashCounts.single().partyName)
        assertEquals("DARK", bundle.portableSettings?.themeMode)
        assertEquals("Sunrise Mart", bundle.portableSettings?.shopName)
        assertEquals(BigInteger.valueOf(3L), bundle.draftCounts?.get("N200"))

        // Tampering with AAD-bound iterations parameter fails AEAD verification
        val tamperedRoot = JSONObject(json).put("iterations", 10_001).toString()
        val tamperedRes = BackupCodec.decode(
            tamperedRoot.toByteArray(Charsets.UTF_8),
            "CaisseVault#2026".toCharArray(),
        )
        assertTrue(tamperedRes is BackupImportResult.Error)
    }

    // -------------------------------------------------------------------------
    // 3. Independent Coins Step Size + Count-Only Draft Persistence
    // -------------------------------------------------------------------------

    @Test
    fun coinsStepSizeIsIndependentFromNotesStepSize() = runBlocking {
        val prefs = FakePreferencesRepository(UserSettings(onboardingCompleted = true))
        val vm = CashCounterViewModel(NoOpCashCountRepository(), prefs)
        val collector = launch(Dispatchers.Unconfined) { vm.uiState.collect {} }

        vm.setNoteStepSize(10)
        vm.setCoinStepSize(50)
        val stepped = vm.uiState.first { it.noteStepSize == 10 && it.coinStepSize == 50 }
        assertEquals(10, stepped.noteStepSize)
        assertEquals(50, stepped.coinStepSize)

        // Stepping a note uses noteStepSize (10); stepping a coin uses coinStepSize (50)
        vm.stepCount("N500", +10)
        vm.stepCount("C10", +50)

        val counted = vm.uiState.first {
            it.notesTotal == BigInteger.valueOf(5_000L) && it.coinsTotal == BigInteger.valueOf(500L)
        }
        val noteCount = counted.noteRows.first { it.spec.id == "N500" }.count
        val coinCount = counted.coinRows.first { it.spec.id == "C10" }.count
        assertEquals(BigInteger.valueOf(10L), noteCount)
        assertEquals(BigInteger.valueOf(50L), coinCount)
        assertEquals(BigInteger.valueOf(5_000L), counted.notesTotal)
        assertEquals(BigInteger.valueOf(500L), counted.coinsTotal)

        // Clearing counts preserves both step sizes for fast repeated counting
        vm.clearAll()
        val cleared = vm.uiState.first { it.grandTotal == BigInteger.ZERO }
        assertEquals(10, cleared.noteStepSize)
        assertEquals(50, cleared.coinStepSize)
        collector.cancel()
    }

    @Test
    fun flushPendingDraftPersistsCountsImmediately() = runBlocking {
        val prefs = FakePreferencesRepository(UserSettings(onboardingCompleted = true))
        val vm = CashCounterViewModel(NoOpCashCountRepository(), prefs)

        vm.setCoinStepSize(10)
        vm.stepCount("C20", +10)
        vm.flushPendingDraft()

        // Allow fire-and-forget IO flush coroutine to settle
        val deadline = System.currentTimeMillis() + 2_000L
        while (prefs.loadDraft().counts["C20"] != BigInteger.valueOf(10L) && System.currentTimeMillis() < deadline) {
            Thread.sleep(20L)
        }
        assertEquals(BigInteger.valueOf(10L), prefs.loadDraft().counts["C20"])
    }

    // -------------------------------------------------------------------------
    // 4. Crash Shield Sanitization, WindowPosture & Battery Saver Motion
    // -------------------------------------------------------------------------

    @Test
    fun crashShieldSanitizesExceptionMessageAndDetectsCrashLoop() {
        val sensitiveThrowable = IllegalStateException(
            "Party=Ramesh Traders Amount=₹4,50,000 Key=SUPER_SECRET_HEX",
        )
        val diagnostic = CaisseCrashShield.buildSanitizedDiagnostic(
            throwable = sensitiveThrowable,
            threadName = "main",
            versionName = "2.10.0",
            sdkInt = 36,
        )

        assertTrue(diagnostic.contains("IllegalStateException"))
        assertTrue(diagnostic.contains("Caisse v2.10.0"))
        assertFalse("Diagnostic must never leak party names", diagnostic.contains("Ramesh"))
        assertFalse("Diagnostic must never leak amounts", diagnostic.contains("4,50,000"))
        assertFalse("Diagnostic must never leak keys", diagnostic.contains("SUPER_SECRET_HEX"))

        assertTrue(CaisseCrashShield.isWithinCrashLoopWindow(previousTimestampMs = 10_000L, nowMs = 15_000L))
        assertFalse(CaisseCrashShield.isWithinCrashLoopWindow(previousTimestampMs = 10_000L, nowMs = 25_000L))
        assertFalse(CaisseCrashShield.isWithinCrashLoopWindow(previousTimestampMs = 0L, nowMs = 5_000L))
    }

    @Test
    fun windowPostureResolvesPhoneFoldablesAndDesktopFreeform() {
        assertEquals(WindowPosture.STANDARD, WindowPosture.resolve(411.dp, 915.dp))
        assertEquals(WindowPosture.BOOK_FOLD, WindowPosture.resolve(700.dp, 820.dp))
        assertEquals(WindowPosture.TABLETOP_FOLD, WindowPosture.resolve(720.dp, 420.dp))
        assertEquals(WindowPosture.DESKTOP_FREEFORM, WindowPosture.resolve(1280.dp, 800.dp))
    }

    @Test
    fun batterySaverMotionSchemeUsesCriticallyDampedFlag() {
        assertFalse(DefaultExpressiveMotion.batterySaverMode)
        assertTrue(BatterySaverExpressiveMotion.batterySaverMode)
        assertNotEquals(DefaultExpressiveMotion, BatterySaverExpressiveMotion)
    }

    // -------------------------------------------------------------------------
    // 5. Security, Cache Hygiene, ApkInstaller & Failsafe Recovery
    // -------------------------------------------------------------------------

    @Test
    fun safePlatformActionsSanitizesTempPrefixFilenamesAndWipesExportCaches() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Short/dotfile/empty temp prefixes always normalize to safe >= 7 char non-dot prefixes
        listOf("", ".", ".pdf", ".csv", "a", "../../evil").forEach { raw ->
            val sanitized = SafePlatformActions.sanitizeTempPrefix(raw)
            assertTrue("Prefix must be >= 3 chars for File.createTempFile: $sanitized", sanitized.length >= 3)
            assertFalse("Prefix must not start with dot: $sanitized", sanitized.startsWith('.'))
            assertTrue("Prefix must start with caisse_: $sanitized", sanitized.startsWith("caisse_"))
        }

        // Export filenames strip path traversal, dotfiles, and dangerous chars
        val traversal = SafePlatformActions.sanitizeExportFileName("../../secret/.env")
        assertFalse(traversal.contains(".."))
        assertFalse(traversal.contains("/"))
        assertFalse(traversal.startsWith('.'))

        val dotOnly = SafePlatformActions.sanitizeExportFileName("....")
        assertEquals("caisse_export.dat", dotOnly)

        val dotFile = SafePlatformActions.sanitizeExportFileName(".hidden_slip.pdf")
        assertFalse(dotFile.startsWith('.'))
        assertTrue(dotFile.endsWith(".pdf"))

        // clearAllExportCaches removes files from exports, export_staging, and updates
        val exportsFile = File(File(context.cacheDir, "exports").apply { mkdirs() }, "slip.pdf").apply { writeText("x") }
        val stagingFile = File(File(context.cacheDir, "export_staging").apply { mkdirs() }, "stage.tmp").apply { writeText("y") }
        val updateFile = File(File(context.cacheDir, "updates").apply { mkdirs() }, "caisse-update.apk").apply { writeText("z") }
        assertTrue(exportsFile.exists() && stagingFile.exists() && updateFile.exists())

        SafePlatformActions.clearAllExportCaches(context)
        assertFalse(exportsFile.exists())
        assertFalse(stagingFile.exists())
        assertFalse(updateFile.exists())
    }

    @Test
    fun apkInstallerRejectsTraversalDirectoriesAndEmptyFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outsideFile = File(context.cacheDir, "outside.apk").apply { writeText("fake") }
        val emptyApk = File(updatesDir, "empty.apk").apply { writeBytes(ByteArray(0)) }

        try {
            assertTrue(ApkInstaller.installApk(context, outsideFile.absolutePath) is ApkInstallLaunchResult.Error)
            assertTrue(ApkInstaller.installApk(context, updatesDir.absolutePath) is ApkInstallLaunchResult.Error)
            assertTrue(ApkInstaller.installApk(context, emptyApk.absolutePath) is ApkInstallLaunchResult.Error)
            assertTrue(
                ApkInstaller.installApk(context, "${updatesDir.absolutePath}/../outside.apk") is ApkInstallLaunchResult.Error,
            )
        } finally {
            outsideFile.delete()
            emptyApk.delete()
        }
    }

    @Test
    fun startupSnapshotCacheValidatesCorruptedPreferencesSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val testPrefsName = "test_startup_snapshot_security"
        val rawPrefs = context.getSharedPreferences(testPrefsName, Context.MODE_PRIVATE)
        rawPrefs.edit()
            .putBoolean("init", true)
            .putString("theme", "INVALID_INJECTED_THEME")
            .putString("lang", "UNKNOWN_LANG")
            .putInt("gst", 999)
            .putInt("backup_remind", 999)
            .putLong("last_backup_ts", -5000L)
            .putString("shop_name", "A".repeat(200))
            .commit()

        val cache = StartupSnapshotCache(context, prefsName = testPrefsName)
        val snapshot = cache.readOrNull()
        assertTrue(snapshot != null)
        assertEquals("SYSTEM", snapshot?.themeMode)
        assertEquals(18, snapshot?.defaultGstPercent)
        assertEquals(0, snapshot?.backupReminderDays)
        assertEquals(0L, snapshot?.lastBackupTimestampMillis)
        assertEquals(60, snapshot?.shopName?.length)

        rawPrefs.edit().clear().commit()
    }

    @Test
    fun viewModelWriteFailuresReportSanitizedFailsafeNoticeWithoutCrashing() = runBlocking {
        FailsafeEventBus.dismiss()
        val prefs = FakePreferencesRepository(UserSettings(onboardingCompleted = true))
        val failingCashRepo = object : CashCountRepository by NoOpCashCountRepository() {
            override suspend fun save(record: CashCountRecord): Long {
                throw IOException("Disk full while writing Ramesh Traders ₹5,00,000")
            }
        }
        val counterVm = CashCounterViewModel(failingCashRepo, prefs)
        val collector = launch(Dispatchers.Unconfined) { counterVm.uiState.collect {} }

        counterVm.setCount("N500", "2")
        counterVm.uiState.first { it.grandTotal == BigInteger.valueOf(1_000L) }
        var onSavedCalled = false
        counterVm.saveCurrentCount { onSavedCalled = true }

        val deadline = System.currentTimeMillis() + 2_000L
        while (FailsafeEventBus.notice.value == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(20L)
        }
        val notice = FailsafeEventBus.notice.value
        assertFalse(onSavedCalled)
        assertTrue(notice != null)
        assertEquals("Recovered Safely", notice?.title)
        assertTrue(notice?.detail?.contains("Could not save cash slip") == true)
        assertFalse("Failsafe detail must never leak raw party name", notice?.detail?.contains("Ramesh") == true)
        assertFalse("Failsafe detail must never leak raw amounts", notice?.detail?.contains("5,00,000") == true)
        FailsafeEventBus.dismiss()
        collector.cancel()

        // Settings wipe failure also reports sanitized notice cleanly
        val settingsVm = SettingsViewModel(
            preferencesRepository = prefs,
            cashCountRepository = NoOpCashCountRepository(),
            calculatorHistoryRepository = NoOpCalcHistoryRepository(),
            wipeAllAction = { throw IOException("Storage busy") },
        )
        var wipeCompleted = false
        settingsVm.wipeAllData { wipeCompleted = true }

        val wipeDeadline = System.currentTimeMillis() + 2_000L
        while (FailsafeEventBus.notice.value == null && System.currentTimeMillis() < wipeDeadline) {
            Thread.sleep(20L)
        }
        assertFalse(wipeCompleted)
        assertEquals("Recovered Safely", FailsafeEventBus.notice.value?.title)
        assertTrue(FailsafeEventBus.notice.value?.detail?.contains("Could not clear saved data") == true)
        FailsafeEventBus.dismiss()
    }

    @Test
    fun safePlatformLogFormatterStripsUrisPathsAndSensitiveMessages() {
        val leak = IOException(
            "Permission denial: content://com.android.externalstorage.documents/document/primary%3ADownload%2FRamesh_Ledger.json path=/data/user/0/secret.key",
        )
        val formatted = SafePlatformActions.formatSanitizedLogMessage("Bounded SAF read failed", leak)
        assertEquals("Bounded SAF read failed [IOException]", formatted)
        assertFalse(formatted.contains("content://"))
        assertFalse(formatted.contains("Ramesh_Ledger"))
        assertFalse(formatted.contains("secret.key"))

        val anon = object : RuntimeException("TOP_SECRET_PASSPHRASE") {}
        val anonFormatted = SafePlatformActions.formatSanitizedLogMessage("Operation failed", anon)
        assertEquals("Operation failed [Throwable]", anonFormatted)
        assertFalse(anonFormatted.contains("TOP_SECRET_PASSPHRASE"))
    }

    @Test
    fun startupSnapshotCacheHasSavedDraftHintIsTriStateAndCounterSkipsEmptyLoad() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_draft_hint_tristate"
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()

        val cache = StartupSnapshotCache(context, prefsName = prefsName)
        // Missing key defaults to true (upgrade safety: never drop pre-existing user drafts)
        assertTrue(cache.hasSavedDraftHint())

        cache.writeHasSavedDraftHint(false)
        assertFalse(cache.hasSavedDraftHint())

        cache.writeHasSavedDraftHint(true)
        assertTrue(cache.hasSavedDraftHint())

        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit().clear().commit()

        // When hint is false, CashCounterViewModel skips initial DataStore loadDraft() wakeup
        var loadDraftCallsWithFalseHint = 0
        val skippedRepo = object : PreferencesRepository {
            override val settings: Flow<UserSettings> = MutableStateFlow(UserSettings())
            override fun hasCachedDraftHint(): Boolean = false
            override suspend fun loadDraft(): DraftSnapshot {
                loadDraftCallsWithFalseHint++
                return DraftSnapshot()
            }
            override suspend fun saveDraft(counts: Map<String, BigInteger>) = Unit
            override suspend fun clearDraft() = Unit
            override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) = Unit
        }
        CashCounterViewModel(NoOpCashCountRepository(), skippedRepo)
        assertEquals(0, loadDraftCallsWithFalseHint)

        // When hint is true, CashCounterViewModel restores draft as expected
        var loadDraftCallsWithTrueHint = 0
        val loadRepo = object : PreferencesRepository {
            override val settings: Flow<UserSettings> = MutableStateFlow(UserSettings())
            override fun hasCachedDraftHint(): Boolean = true
            override suspend fun loadDraft(): DraftSnapshot {
                loadDraftCallsWithTrueHint++
                return DraftSnapshot(counts = mapOf("N500" to BigInteger.valueOf(2L)))
            }
            override suspend fun saveDraft(counts: Map<String, BigInteger>) = Unit
            override suspend fun clearDraft() = Unit
            override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) = Unit
        }
        val restoredVm = CashCounterViewModel(NoOpCashCountRepository(), loadRepo)
        val restoredCollector = launch(Dispatchers.Unconfined) { restoredVm.uiState.collect {} }
        val state = restoredVm.uiState.first { it.grandTotal == BigInteger.valueOf(1_000L) }
        assertEquals(1, loadDraftCallsWithTrueHint)
        assertEquals(BigInteger.valueOf(1_000L), state.grandTotal)
        restoredCollector.cancel()
    }

    private class NoOpCashCountRepository : CashCountRepository {
        private val listFlow = MutableStateFlow<List<CashCountRecord>>(emptyList())
        override fun observeAll(): Flow<List<CashCountRecord>> = listFlow
        override fun observeRecent(limit: Int): Flow<List<CashCountRecord>> = listFlow
        override fun observeSince(sinceMillis: Long): Flow<List<CashCountRecord>> = listFlow
        override fun observeCount(): Flow<Int> = MutableStateFlow(0)
        override suspend fun getAllSnapshot(): List<CashCountRecord> = emptyList()
        override suspend fun save(record: CashCountRecord): Long = 1L
        override suspend fun saveAll(records: List<CashCountRecord>) = Unit
        override suspend fun delete(id: Long) = Unit
        override suspend fun clearAll() = Unit
    }

    private class NoOpCalcHistoryRepository : CalculatorHistoryRepository {
        private val listFlow = MutableStateFlow<List<CalculationRecord>>(emptyList())
        override fun observeRecent(limit: Int): Flow<List<CalculationRecord>> = listFlow
        override fun observeCount(): Flow<Int> = MutableStateFlow(0)
        override suspend fun getAllSnapshot(): List<CalculationRecord> = emptyList()
        override suspend fun save(record: CalculationRecord): Long = 1L
        override suspend fun saveAll(records: List<CalculationRecord>) = Unit
        override suspend fun delete(id: Long) = Unit
        override suspend fun clearAll() = Unit
    }
}
