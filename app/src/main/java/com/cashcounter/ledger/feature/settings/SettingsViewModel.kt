package com.cashcounter.ledger.feature.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.core.common.runSuspendCatching
import com.cashcounter.ledger.core.common.safeCoroutineExceptionHandler
import com.cashcounter.ledger.core.model.AccentColor
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CsvExportPayload
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.core.model.StartupTab
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.security.SensitiveBuffer
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.counter.repository.DrawerTemplateRepository
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupBundle
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.BackupRestoreExecutor
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import com.cashcounter.ledger.domain.settings.repository.PreferencesRepository
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.UpdateState
import com.cashcounter.ledger.domain.update.repository.AppUpdateRepository
import com.cashcounter.ledger.domain.update.repository.UpdateCheckResult
import com.cashcounter.ledger.domain.update.repository.UpdateDownloadResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupExportPayload(
    val jsonContent: String,
    val cashSlipCount: Int,
    val calcCount: Int,
    val templateCount: Int = 0,
    val includesSettings: Boolean,
    val includesDraft: Boolean,
    val suggestedFileName: String,
    val isEncrypted: Boolean = false,
)

sealed interface BackupExportPrepResult {
    data class Ready(val payload: BackupExportPayload) : BackupExportPrepResult
    data class Failed(val message: String) : BackupExportPrepResult
}

sealed interface BackupRestoreSummary {
    data class Restored(
        val cashSlipsAdded: Int,
        val calculationsAdded: Int,
        val templatesAdded: Int = 0,
        val duplicatesSkipped: Int,
        val settingsRestored: Boolean = false,
        val draftRestored: Boolean = false,
    ) : BackupRestoreSummary

    data class Failed(val message: String) : BackupRestoreSummary
}

private data class PreparedRestorePlan(
    val bundle: BackupBundle,
    val slipsToInsert: List<CashCountRecord>,
    val calcsToInsert: List<CalculationRecord>,
    val templatesToInsert: List<DrawerTemplate>,
    val duplicatesSkipped: Int,
    val preview: BackupRestorePreview,
)

private data class RestorePassphrasePromptState(
    val awaitingPassphrase: Boolean = false,
    val errorMessage: String? = null,
)

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val cashCountRepository: CashCountRepository,
    private val calculatorHistoryRepository: CalculatorHistoryRepository,
    private val wipeAllAction: suspend () -> Unit,
    private val drawerTemplateRepository: DrawerTemplateRepository? = null,
    private val appUpdateRepository: AppUpdateRepository? = null,
    private val backupRestoreExecutor: BackupRestoreExecutor? = null,
    private val githubRepoSlug: String = BuildConfig.GITHUB_REPO,
    private val currentVersionName: String = BuildConfig.VERSION_NAME,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val safeHandler = safeCoroutineExceptionHandler { err ->
        Log.e(TAG, "Uncaught SettingsViewModel coroutine error", err)
        activeOperationFlow.value = null
    }
    private val updateStateFlow = MutableStateFlow<UpdateState>(UpdateState.Idle)
    private val activeOperationFlow = MutableStateFlow<SettingsOperation?>(null)
    private val pendingRestoreFlow = MutableStateFlow<PreparedRestorePlan?>(null)
    private val passphrasePromptFlow = MutableStateFlow(RestorePassphrasePromptState())
    private var pendingEncryptedBytes: ByteArray? = null
    private var updateJob: Job? = null

    private val templateCountFlow = drawerTemplateRepository
        ?.observeAll()
        ?.map { it.size }
        ?.catch { emit(0) }
        ?: flowOf(0)

    private val countsFlow = combine(
        cashCountRepository.observeCount().catch { emit(0) },
        calculatorHistoryRepository.observeCount().catch { emit(0) },
        templateCountFlow,
    ) { slips, calcs, templates -> Triple(slips, calcs, templates) }

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.settings,
        countsFlow,
        updateStateFlow,
        activeOperationFlow,
        pendingRestoreFlow,
        passphrasePromptFlow,
    ) { values ->
        val settings = values[0] as UserSettings
        @Suppress("UNCHECKED_CAST")
        val counts = values[1] as Triple<Int, Int, Int>
        val updateState = values[2] as UpdateState
        val activeOp = values[3] as SettingsOperation?
        val pendingPlan = values[4] as PreparedRestorePlan?
        val prompt = values[5] as RestorePassphrasePromptState

        val now = System.currentTimeMillis()
        val daysSince = if (settings.lastBackupTimestampMillis > 0L) {
            ((now - settings.lastBackupTimestampMillis).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
        } else {
            null
        }
        val reminderDays = settings.backupReminderDays
        val hasRecords = counts.first > 0 || counts.second > 0
        val overdue = reminderDays > 0 && hasRecords && (daysSince == null || daysSince >= reminderDays)

        SettingsUiState(
            settings = settings,
            currency = Currencies.INR,
            savedCountsTotal = counts.first,
            savedCalculationsTotal = counts.second,
            savedTemplatesTotal = counts.third,
            isBackupOverdue = overdue,
            daysSinceLastBackup = daysSince,
            updateState = updateState,
            activeOperation = activeOp,
            pendingRestorePreview = pendingPlan?.preview,
            awaitingRestorePassphrase = prompt.awaitingPassphrase,
            restorePassphraseError = prompt.errorMessage,
        )
    }.flowOn(defaultDispatcher)
        .catch { emit(SettingsUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = SettingsUiState(),
        )

    fun tryBeginOperation(operation: SettingsOperation): Boolean {
        if (activeOperationFlow.value != null) return false
        activeOperationFlow.value = operation
        return true
    }

    fun endOperation() {
        activeOperationFlow.value = null
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(themeMode = mode) } }
        }
    }

    fun setAccentColor(accent: AccentColor) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(accentColor = accent) } }
        }
    }

    fun setCompactDensity(compact: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(compactDensity = compact) } }
        }
    }

    fun setDefaultStartupTab(tab: StartupTab) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(defaultStartupTab = tab) } }
        }
    }

    fun setShopName(name: String) {
        val clean = name.take(MAX_SHOP_NAME_LENGTH)
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(shopName = clean) } }
        }
    }

    fun setShowCoins(show: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(showCoins = show) } }
        }
    }

    fun setWordsLanguage(language: WordsLanguage) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(wordsLanguage = language) } }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(hapticsEnabled = enabled) } }
        }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(keepScreenAwake = enabled) } }
        }
    }

    fun setConfirmBeforeClear(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(confirmBeforeClear = enabled) } }
        }
    }

    fun setAutoDetectShift(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(autoDetectShift = enabled) } }
        }
    }

    fun setDefaultGstPercent(percent: Int) {
        val valid = if (percent in SUPPORTED_GST_RATES) percent else 18
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(defaultGstPercent = valid) } }
        }
    }

    fun toggleHiddenDenomination(denomId: String) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching {
                preferencesRepository.updateSettings { current ->
                    val next = current.hiddenDenominationIds.toMutableSet()
                    if (denomId in next) {
                        next.remove(denomId)
                    } else {
                        // Never allow hiding every note denomination
                        val remainingNotes = Currencies.INR.notes.count { it.id != denomId && it.id !in next }
                        if (remainingNotes >= 1) {
                            next.add(denomId)
                        }
                    }
                    current.copy(hiddenDenominationIds = next)
                }
            }
        }
    }

    fun setBackupReminderDays(days: Int) {
        val normalized = when (days) {
            7, 30 -> days
            else -> 0
        }
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(backupReminderDays = normalized) } }
        }
    }

    fun markBackupCompleted(nowMillis: Long = System.currentTimeMillis()) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching {
                preferencesRepository.updateSettings { it.copy(lastBackupTimestampMillis = nowMillis) }
            }
        }
    }

    fun setPrivacyScreenEnabled(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(privacyScreenEnabled = enabled) } }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(appLockEnabled = enabled) } }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch(safeHandler) {
            runSuspendCatching { preferencesRepository.updateSettings { it.copy(onboardingCompleted = true) } }
        }
    }

    fun checkForUpdates() {
        val repo = appUpdateRepository
        if (repo == null || githubRepoSlug.isBlank()) {
            updateStateFlow.value = UpdateState.NotConfigured
            return
        }
        updateJob?.cancel()
        updateJob = viewModelScope.launch(safeHandler) {
            updateStateFlow.value = UpdateState.Checking
            val res = runSuspendCatching {
                repo.checkForUpdate(githubRepoSlug, currentVersionName)
            }.getOrElse {
                UpdateCheckResult.Failure("Could not check for updates right now")
            }
            updateStateFlow.value = when (res) {
                is UpdateCheckResult.UpdateAvailable -> UpdateState.UpdateAvailable(res.release)
                is UpdateCheckResult.UpToDate -> UpdateState.UpToDate(res.currentVersion)
                UpdateCheckResult.NotConfigured -> UpdateState.NotConfigured
                is UpdateCheckResult.Failure -> UpdateState.Error(res.message)
            }
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        val repo = appUpdateRepository ?: return
        updateJob?.cancel()
        updateJob = viewModelScope.launch(safeHandler) {
            updateStateFlow.value = UpdateState.Downloading(release = release, progressPercent = 0)
            val result = runSuspendCatching {
                repo.downloadUpdate(release) { pct ->
                    updateStateFlow.value = UpdateState.Downloading(release = release, progressPercent = pct)
                }
            }.getOrElse {
                UpdateDownloadResult.Failure("Update download failed")
            }
            updateStateFlow.value = when (result) {
                is UpdateDownloadResult.Success -> UpdateState.ReadyToInstall(
                    release = release,
                    apkFilePath = result.apkFilePath,
                    checksumVerified = result.checksumVerified,
                )
                is UpdateDownloadResult.Failure -> UpdateState.Error(result.message)
            }
        }
    }

    suspend fun buildCsvExportPayload(): CsvExportPayload = withContext(defaultDispatcher) {
        val records = cashCountRepository.getAllSnapshot()
        CsvExportPayload(
            recordCount = records.size,
            csvContent = HistoryCsvExporter.exportToCsv(records),
            suggestedFileName = HistoryCsvExporter.suggestedFileName(),
        )
    }

    suspend fun buildBackupPayloadChecked(
        passphrase: CharArray? = null,
    ): BackupExportPrepResult = withContext(defaultDispatcher) {
        runSuspendCatching {
            val cashCounts = cashCountRepository.getAllSnapshot()
            val calculations = calculatorHistoryRepository.getAllSnapshot()
            val templates = drawerTemplateRepository?.getAllSnapshot().orEmpty()
            val currentSettings = preferencesRepository.settings.first()
            val portableSettings = PortableSettings.fromUserSettings(currentSettings)
            val draftCounts = runSuspendCatching { preferencesRepository.loadDraft().counts }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }

            val useEncryption = passphrase != null && passphrase.isNotEmpty()
            val encoded = if (useEncryption) {
                BackupCodec.encodeEncryptedChecked(
                    cashCounts = cashCounts,
                    calculations = calculations,
                    passphrase = passphrase,
                    portableSettings = portableSettings,
                    draftCounts = draftCounts,
                    drawerTemplates = templates,
                )
            } else {
                BackupCodec.encodeChecked(
                    cashCounts = cashCounts,
                    calculations = calculations,
                    portableSettings = portableSettings,
                    draftCounts = draftCounts,
                    drawerTemplates = templates,
                )
            }

            when (encoded) {
                is BackupEncodeResult.Success -> BackupExportPrepResult.Ready(
                    BackupExportPayload(
                        jsonContent = encoded.jsonContent,
                        cashSlipCount = cashCounts.size,
                        calcCount = calculations.size,
                        templateCount = templates.size,
                        includesSettings = true,
                        includesDraft = draftCounts != null,
                        suggestedFileName = BackupCodec.suggestedFileName(encrypted = encoded.isEncrypted),
                        isEncrypted = encoded.isEncrypted,
                    ),
                )
                is BackupEncodeResult.Error -> BackupExportPrepResult.Failed(encoded.message)
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed preparing backup payload", err)
        }.getOrElse {
            BackupExportPrepResult.Failed("Could not prepare backup payload")
        }
    }

    suspend fun buildBackupPayload(): BackupExportPayload = when (val res = buildBackupPayloadChecked()) {
        is BackupExportPrepResult.Ready -> res.payload
        is BackupExportPrepResult.Failed -> throw IllegalStateException(res.message)
    }

    suspend fun stageBackupRestore(rawBytes: ByteArray): String? = withContext(defaultDispatcher) {
        runSuspendCatching {
            when (val plan = buildRestorePlan(rawBytes, passphrase = null)) {
                is RestorePlanResult.Error -> plan.message
                RestorePlanResult.PassphraseRequired -> {
                    clearPendingEncryptedBytes()
                    pendingEncryptedBytes = rawBytes.copyOf()
                    passphrasePromptFlow.value = RestorePassphrasePromptState(
                        awaitingPassphrase = true,
                        errorMessage = null,
                    )
                    null
                }
                is RestorePlanResult.Ready -> {
                    clearPendingEncryptedBytes()
                    passphrasePromptFlow.value = RestorePassphrasePromptState()
                    pendingRestoreFlow.value = plan.plan
                    null
                }
            }
        }.onFailure { err ->
            Log.e(TAG, "Failed staging backup restore", err)
        }.getOrElse {
            "Could not inspect backup file safely"
        }
    }

    suspend fun unlockPendingEncryptedRestore(passphrase: CharArray): String? = withContext(defaultDispatcher) {
        val encryptedBytes = pendingEncryptedBytes
            ?: return@withContext "No protected backup is pending."
        try {
            when (val plan = buildRestorePlan(encryptedBytes, passphrase = passphrase)) {
                is RestorePlanResult.Error -> {
                    passphrasePromptFlow.value = RestorePassphrasePromptState(
                        awaitingPassphrase = true,
                        errorMessage = plan.message,
                    )
                    plan.message
                }
                RestorePlanResult.PassphraseRequired -> {
                    val msg = "Enter the backup passphrase to unlock."
                    passphrasePromptFlow.value = RestorePassphrasePromptState(
                        awaitingPassphrase = true,
                        errorMessage = msg,
                    )
                    msg
                }
                is RestorePlanResult.Ready -> {
                    clearPendingEncryptedBytes()
                    passphrasePromptFlow.value = RestorePassphrasePromptState()
                    pendingRestoreFlow.value = plan.plan
                    null
                }
            }
        } catch (err: Exception) {
            Log.e(TAG, "Failed unlocking backup", err)
            val msg = "Could not unlock backup file safely."
            passphrasePromptFlow.value = RestorePassphrasePromptState(
                awaitingPassphrase = true,
                errorMessage = msg,
            )
            msg
        } finally {
            SensitiveBuffer.wipe(passphrase)
        }
    }

    fun dismissPendingEncryptedRestore() {
        clearPendingEncryptedBytes()
        passphrasePromptFlow.value = RestorePassphrasePromptState()
    }

    fun dismissPendingRestore() {
        pendingRestoreFlow.value = null
    }

    suspend fun commitPendingRestore(): BackupRestoreSummary = withContext(defaultDispatcher) {
        val plan = pendingRestoreFlow.value
            ?: return@withContext BackupRestoreSummary.Failed("No pending backup to restore.")
        pendingRestoreFlow.value = null
        applyRestorePlan(plan)
    }

    suspend fun restoreBackup(
        rawBytes: ByteArray,
        passphrase: CharArray? = null,
    ): BackupRestoreSummary = withContext(defaultDispatcher) {
        runSuspendCatching {
            when (val planRes = buildRestorePlan(rawBytes, passphrase = passphrase)) {
                is RestorePlanResult.Error -> BackupRestoreSummary.Failed(planRes.message)
                RestorePlanResult.PassphraseRequired -> BackupRestoreSummary.Failed(
                    "This backup is protected and requires a passphrase.",
                )
                is RestorePlanResult.Ready -> applyRestorePlan(planRes.plan)
            }
        }.onFailure { err ->
            Log.e(TAG, "Backup restore failed", err)
        }.getOrElse {
            BackupRestoreSummary.Failed("Could not restore backup file safely")
        }
    }

    override fun onCleared() {
        clearPendingEncryptedBytes()
        super.onCleared()
    }

    private fun clearPendingEncryptedBytes() {
        SensitiveBuffer.wipe(pendingEncryptedBytes)
        pendingEncryptedBytes = null
    }

    private sealed interface RestorePlanResult {
        data class Ready(val plan: PreparedRestorePlan) : RestorePlanResult
        data object PassphraseRequired : RestorePlanResult
        data class Error(val message: String) : RestorePlanResult
    }

    private suspend fun buildRestorePlan(
        rawBytes: ByteArray,
        passphrase: CharArray?,
    ): RestorePlanResult {
        return when (val decoded = BackupCodec.decode(rawBytes, passphrase = passphrase)) {
            is BackupImportResult.Error -> RestorePlanResult.Error(decoded.message)
            BackupImportResult.PassphraseRequired -> RestorePlanResult.PassphraseRequired
            is BackupImportResult.Success -> {
                val existingSlips = cashCountRepository.getAllSnapshot()
                val existingSlipKeys = HashSet<String>(existingSlips.size * 2)
                for (rec in existingSlips) {
                    existingSlipKeys.add(slipDedupKey(rec))
                }

                val existingCalcs = calculatorHistoryRepository.getAllSnapshot()
                val existingCalcKeys = HashSet<String>(existingCalcs.size * 2)
                for (calc in existingCalcs) {
                    existingCalcKeys.add(calcDedupKey(calc))
                }

                val existingTemplates = drawerTemplateRepository?.getAllSnapshot().orEmpty()
                val existingTemplateKeys = HashSet<String>(existingTemplates.size * 2)
                for (tpl in existingTemplates) {
                    existingTemplateKeys.add(templateDedupKey(tpl))
                }

                val slipsToInsert = ArrayList<CashCountRecord>(decoded.bundle.cashCounts.size)
                val calcsToInsert = ArrayList<CalculationRecord>(decoded.bundle.calculations.size)
                val templatesToInsert = ArrayList<DrawerTemplate>(decoded.bundle.drawerTemplates.size)
                var skipped = 0

                for (rec in decoded.bundle.cashCounts) {
                    if (existingSlipKeys.add(slipDedupKey(rec))) {
                        slipsToInsert.add(rec.copy(id = 0L))
                    } else {
                        skipped++
                    }
                }

                for (calc in decoded.bundle.calculations) {
                    if (existingCalcKeys.add(calcDedupKey(calc))) {
                        calcsToInsert.add(calc.copy(id = 0L))
                    } else {
                        skipped++
                    }
                }

                for (tpl in decoded.bundle.drawerTemplates) {
                    if (existingTemplateKeys.add(templateDedupKey(tpl))) {
                        templatesToInsert.add(tpl.copy(id = 0L))
                    } else {
                        skipped++
                    }
                }

                val preview = BackupRestorePreview(
                    schemaVersion = decoded.bundle.schemaVersion,
                    cashSlipsToAdd = slipsToInsert.size,
                    calculationsToAdd = calcsToInsert.size,
                    drawerTemplatesToAdd = templatesToInsert.size,
                    duplicatesSkipped = skipped,
                    includesPortableSettings = decoded.bundle.portableSettings != null,
                    includesDraft = !decoded.bundle.draftCounts.isNullOrEmpty(),
                    isEncrypted = decoded.bundle.isEncrypted,
                )
                RestorePlanResult.Ready(
                    PreparedRestorePlan(
                        bundle = decoded.bundle,
                        slipsToInsert = slipsToInsert,
                        calcsToInsert = calcsToInsert,
                        templatesToInsert = templatesToInsert,
                        duplicatesSkipped = skipped,
                        preview = preview,
                    ),
                )
            }
        }
    }

    private suspend fun applyRestorePlan(plan: PreparedRestorePlan): BackupRestoreSummary {
        return runSuspendCatching {
            val executor = backupRestoreExecutor
            if (executor != null) {
                executor.insertAtomically(plan.slipsToInsert, plan.calcsToInsert, plan.templatesToInsert)
            } else {
                if (plan.slipsToInsert.isNotEmpty()) {
                    cashCountRepository.saveAll(plan.slipsToInsert)
                }
                if (plan.calcsToInsert.isNotEmpty()) {
                    calculatorHistoryRepository.saveAll(plan.calcsToInsert)
                }
                if (plan.templatesToInsert.isNotEmpty()) {
                    drawerTemplateRepository?.saveAll(plan.templatesToInsert)
                }
            }

            var settingsRestored = false
            plan.bundle.portableSettings?.let { portable ->
                preferencesRepository.updateSettings { current ->
                    current.copy(
                        showCoins = portable.showCoins,
                        wordsLanguage = portable.wordsLanguage,
                        themeMode = portable.themeMode,
                        accentColor = portable.accentColor,
                        compactDensity = portable.compactDensity,
                        defaultStartupTab = portable.defaultStartupTab,
                        hapticsEnabled = portable.hapticsEnabled,
                        keepScreenAwake = portable.keepScreenAwake,
                        confirmBeforeClear = portable.confirmBeforeClear,
                        autoDetectShift = portable.autoDetectShift,
                        defaultGstPercent = portable.defaultGstPercent,
                        hiddenDenominationIds = portable.hiddenDenominationIds,
                        shopName = portable.shopName,
                        backupReminderDays = portable.backupReminderDays,
                    )
                }
                settingsRestored = true
            }

            var draftRestored = false
            val restoredDraft = plan.bundle.draftCounts
            if (!restoredDraft.isNullOrEmpty()) {
                val existingDraft = runSuspendCatching { preferencesRepository.loadDraft().counts }
                    .getOrDefault(emptyMap())
                if (existingDraft.isEmpty()) {
                    preferencesRepository.saveDraft(restoredDraft)
                    draftRestored = true
                }
            }

            BackupRestoreSummary.Restored(
                cashSlipsAdded = plan.slipsToInsert.size,
                calculationsAdded = plan.calcsToInsert.size,
                templatesAdded = plan.templatesToInsert.size,
                duplicatesSkipped = plan.duplicatesSkipped,
                settingsRestored = settingsRestored,
                draftRestored = draftRestored,
            )
        }.onFailure { err ->
            Log.e(TAG, "Atomic restore commit failed", err)
        }.getOrElse {
            BackupRestoreSummary.Failed("Restore failed; your existing data was left unchanged.")
        }
    }

    private fun slipDedupKey(rec: CashCountRecord): String {
        val countsKey = rec.counts.entries
            .filter { it.value.signum() > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}=${it.value}" }
        return "${rec.timestamp}|${rec.grandTotal}|${rec.flowType.name}|${rec.shiftTag}|${rec.partyName}|${rec.remark}|${rec.upiAmount}|${rec.cardAmount}|${rec.bankAmount}|$countsKey"
    }

    private fun calcDedupKey(calc: CalculationRecord): String =
        "${calc.timestamp}|${calc.expression}|${calc.result}"

    private fun templateDedupKey(tpl: DrawerTemplate): String {
        val countsKey = tpl.counts.entries
            .filter { it.value.signum() > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}=${it.value}" }
        return "${tpl.name.trim().lowercase()}|$countsKey"
    }

    suspend fun getAllCashCountsForPdf(): List<CashCountRecord> =
        cashCountRepository.getAllSnapshot()

    suspend fun getAllCalculationsForPdf(): List<CalculationRecord> =
        calculatorHistoryRepository.getAllSnapshot()

    fun wipeAllData(onCompleted: () -> Unit) {
        viewModelScope.launch(safeHandler) {
            val result = runSuspendCatching { wipeAllAction() }
            if (result.isSuccess) {
                onCompleted()
            }
        }
    }

    companion object {
        private const val TAG = "CaisseSettingsVM"
        private const val MAX_SHOP_NAME_LENGTH = 48
        private const val MILLIS_PER_DAY = 86_400_000L
        val SUPPORTED_GST_RATES: List<Int> = listOf(5, 12, 18, 28)
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val cashCountRepository: CashCountRepository,
        private val calculatorHistoryRepository: CalculatorHistoryRepository,
        private val wipeAllAction: suspend () -> Unit,
        private val drawerTemplateRepository: DrawerTemplateRepository? = null,
        private val appUpdateRepository: AppUpdateRepository? = null,
        private val backupRestoreExecutor: BackupRestoreExecutor? = null,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
            preferencesRepository = preferencesRepository,
            cashCountRepository = cashCountRepository,
            calculatorHistoryRepository = calculatorHistoryRepository,
            wipeAllAction = wipeAllAction,
            drawerTemplateRepository = drawerTemplateRepository,
            appUpdateRepository = appUpdateRepository,
            backupRestoreExecutor = backupRestoreExecutor,
            defaultDispatcher = defaultDispatcher,
        ) as T
    }
}
