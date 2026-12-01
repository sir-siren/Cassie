package com.cashcounter.ledger.domain.update.repository

import com.cashcounter.ledger.domain.update.model.ReleaseInfo

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data object NotConfigured : UpdateCheckResult
    data class Failure(val message: String) : UpdateCheckResult
}

sealed interface UpdateDownloadResult {
    data class Success(val apkFilePath: String, val checksumVerified: Boolean) : UpdateDownloadResult
    data class Failure(val message: String) : UpdateDownloadResult
}

/**
 * Pure domain contract for checking and downloading app updates from GitHub Releases.
 */
interface AppUpdateRepository {
    suspend fun checkForUpdate(
        repoSlug: String,
        currentVersion: String,
    ): UpdateCheckResult

    suspend fun downloadUpdate(
        release: ReleaseInfo,
        onProgress: (Int) -> Unit,
    ): UpdateDownloadResult
}
