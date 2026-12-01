package com.cashcounter.ledger.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cashcounter.ledger.BuildConfig
import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CsvExportPayload
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.calculator.repository.CalculatorHistoryRepository
import com.cashcounter.ledger.domain.counter.repository.CashCountRepository
import com.cashcounter.ledger.domain.history.format.HistoryCsvExporter
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupExportPayload(
    val jsonContent: String,
    val cashSlipCount: Int,
    val calcCount: Int,
    val suggestedFileName: String,
)

sealed interface BackupRestoreSummary {
    data class Restored(
        val cashSlipsAdded: Int,
        val calculationsAdded: Int,
        val duplicatesSkipped: Int,
    ) : BackupRestoreSummary

    data class Failed(val message: String) : BackupRestoreSummary
}

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val cashCountRepository: CashCountRepository,
    private val calculatorHistoryRepository: CalculatorHistoryRepository,
    private val wipeAllAction: suspend () -> Unit,
    private val appUpdateRepository: AppUpdateRepository? = null,
    private val githubRepoSlug: String = BuildConfig.GITHUB_REPO,
    private val currentVersionName: String = BuildConfig.VERSION_NAME,
    private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val updateStateFlow = MutableStateFlow<UpdateState>(UpdateState.Idle)
    private var updateJob: Job? = null

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.settings,
        cashCountRepository.observeCount(),
        calculatorHistoryRepository.observeCount(),
        updateStateFlow,
    ) { settings, countTotal, calcTotal, updateState ->
        SettingsUiState(
            settings = settings,
            currency = Currencies.INR,
            savedCountsTotal = countTotal,
            savedCalculationsTotal = calcTotal,
            updateState = updateState,
        )
    }.flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(30_000L),
            initialValue = SettingsUiState(),
        )

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setShowCoins(show: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(showCoins = show) }
        }
    }

    fun setWordsLanguage(language: WordsLanguage) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(wordsLanguage = language) }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(hapticsEnabled = enabled) }
        }
    }

    fun setPrivacyScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(privacyScreenEnabled = enabled) }
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(appLockEnabled = enabled) }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.updateSettings { it.copy(onboardingCompleted = true) }
        }
    }

    fun checkForUpdates() {
        val repo = appUpdateRepository
        if (repo == null || githubRepoSlug.isBlank()) {
            updateStateFlow.value = UpdateState.NotConfigured
            return
        }
        updateJob?.cancel()
        updateJob = viewModelScope.launch {
            updateStateFlow.value = UpdateState.Checking
            updateStateFlow.value = when (val res = repo.checkForUpdate(githubRepoSlug, currentVersionName)) {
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
        updateJob = viewModelScope.launch {
            updateStateFlow.value = UpdateState.Downloading(release = release, progressPercent = 0)
            val result = repo.downloadUpdate(release) { pct ->
                updateStateFlow.value = UpdateState.Downloading(release = release, progressPercent = pct)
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

    suspend fun buildBackupPayload(): BackupExportPayload = withContext(defaultDispatcher) {
        val cashCounts = cashCountRepository.getAllSnapshot()
        val calculations = calculatorHistoryRepository.getAllSnapshot()
        BackupExportPayload(
            jsonContent = BackupCodec.encode(cashCounts, calculations),
            cashSlipCount = cashCounts.size,
            calcCount = calculations.size,
            suggestedFileName = BackupCodec.suggestedFileName(),
        )
    }

    suspend fun restoreBackup(rawBytes: ByteArray): BackupRestoreSummary = withContext(defaultDispatcher) {
        when (val decoded = BackupCodec.decode(rawBytes)) {
            is BackupImportResult.Error -> BackupRestoreSummary.Failed(decoded.message)
            is BackupImportResult.Success -> {
                val existingSlips = cashCountRepository.getAllSnapshot()
                val existingSlipKeys = HashSet<String>(existingSlips.size * 2)
                for (rec in existingSlips) {
                    existingSlipKeys.add("${rec.timestamp}|${rec.grandTotal}|${rec.flowType.name}|${rec.partyName}")
                }

                val existingCalcs = calculatorHistoryRepository.getAllSnapshot()
                val existingCalcKeys = HashSet<String>(existingCalcs.size * 2)
                for (calc in existingCalcs) {
                    existingCalcKeys.add("${calc.timestamp}|${calc.expression}|${calc.result}")
                }

                val slipsToInsert = ArrayList<CashCountRecord>(decoded.bundle.cashCounts.size)
                val calcsToInsert = ArrayList<CalculationRecord>(decoded.bundle.calculations.size)
                var skipped = 0

                for (rec in decoded.bundle.cashCounts) {
                    val key = "${rec.timestamp}|${rec.grandTotal}|${rec.flowType.name}|${rec.partyName}"
                    if (existingSlipKeys.add(key)) {
                        slipsToInsert.add(rec.copy(id = 0L))
                    } else {
                        skipped++
                    }
                }

                for (calc in decoded.bundle.calculations) {
                    val key = "${calc.timestamp}|${calc.expression}|${calc.result}"
                    if (existingCalcKeys.add(key)) {
                        calcsToInsert.add(calc.copy(id = 0L))
                    } else {
                        skipped++
                    }
                }

                if (slipsToInsert.isNotEmpty()) {
                    cashCountRepository.saveAll(slipsToInsert)
                }
                if (calcsToInsert.isNotEmpty()) {
                    calculatorHistoryRepository.saveAll(calcsToInsert)
                }

                BackupRestoreSummary.Restored(
                    cashSlipsAdded = slipsToInsert.size,
                    calculationsAdded = calcsToInsert.size,
                    duplicatesSkipped = skipped,
                )
            }
        }
    }

    suspend fun getAllCashCountsForPdf(): List<CashCountRecord> =
        cashCountRepository.getAllSnapshot()

    suspend fun getAllCalculationsForPdf(): List<CalculationRecord> =
        calculatorHistoryRepository.getAllSnapshot()

    fun wipeAllData(onCompleted: () -> Unit) {
        viewModelScope.launch {
            wipeAllAction()
            onCompleted()
        }
    }

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val cashCountRepository: CashCountRepository,
        private val calculatorHistoryRepository: CalculatorHistoryRepository,
        private val wipeAllAction: suspend () -> Unit,
        private val appUpdateRepository: AppUpdateRepository? = null,
        private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(
            preferencesRepository = preferencesRepository,
            cashCountRepository = cashCountRepository,
            calculatorHistoryRepository = calculatorHistoryRepository,
            wipeAllAction = wipeAllAction,
            appUpdateRepository = appUpdateRepository,
            defaultDispatcher = defaultDispatcher,
        ) as T
    }
}
