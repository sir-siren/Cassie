package com.cashcounter.ledger.data.update

import android.content.Context
import com.cashcounter.ledger.domain.update.model.ReleaseInfo
import com.cashcounter.ledger.domain.update.model.SemVer
import com.cashcounter.ledger.domain.update.model.UpdateValidator
import com.cashcounter.ledger.domain.update.repository.AppUpdateRepository
import com.cashcounter.ledger.domain.update.repository.UpdateCheckResult
import com.cashcounter.ledger.domain.update.repository.UpdateDownloadResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

/**
 * Zero-dependency GitHub Releases updater backed by HTTPS [HttpURLConnection].
 * - Validates repository slugs and restricts every request & redirect hop to official GitHub HTTPS hosts.
 * - Streams the release APK to a confined cache path (`cacheDir/updates/caisse-update.apk`).
 * - Verifies SHA-256 against `SHA256SUMS.txt` when attached to the release before allowing installation.
 */
class GitHubAppUpdateRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AppUpdateRepository {

    private val appContext = context.applicationContext

    override suspend fun checkForUpdate(
        repoSlug: String,
        currentVersion: String,
    ): UpdateCheckResult = withContext(ioDispatcher) {
        val cleanRepo = repoSlug.trim()
        if (cleanRepo.isEmpty()) return@withContext UpdateCheckResult.NotConfigured
        if (!UpdateValidator.isValidRepoSlug(cleanRepo)) {
            return@withContext UpdateCheckResult.Failure("Invalid update repository configuration.")
        }

        val apiUrl = "https://api.github.com/repos/$cleanRepo/releases/latest"
        runCatching {
            val body = fetchText(apiUrl)
            val json = JSONObject(body)
            val tagName = json.optString("tag_name", "").trim()
            val versionName = tagName.removePrefix("v").removePrefix("V")
            if (tagName.isEmpty() || SemVer.parse(versionName) == null) {
                return@withContext UpdateCheckResult.Failure("Latest release tag is not a valid version.")
            }

            if (!SemVer.isNewer(versionName, currentVersion)) {
                return@withContext UpdateCheckResult.UpToDate(currentVersion)
            }

            val assets = json.optJSONArray("assets")
            var apkName = ""
            var apkUrl = ""
            var apkSize = 0L
            var checksumUrl: String? = null

            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && apkUrl.isEmpty()) {
                        apkName = name
                        apkUrl = downloadUrl
                        apkSize = asset.optLong("size", 0L)
                    } else if (name.equals("SHA256SUMS.txt", ignoreCase = true)) {
                        checksumUrl = downloadUrl
                    }
                }
            }

            if (apkUrl.isEmpty() || !UpdateValidator.isAllowedGitHubUrl(apkUrl)) {
                return@withContext UpdateCheckResult.Failure("Release $tagName does not contain a valid APK download.")
            }
            val safeChecksumUrl = checksumUrl?.takeIf { UpdateValidator.isAllowedGitHubUrl(it) }
            val fallbackHtmlUrl = "https://github.com/$cleanRepo/releases"
            val rawHtmlUrl = json.optString("html_url", fallbackHtmlUrl)
            val htmlUrl = if (UpdateValidator.isAllowedGitHubUrl(rawHtmlUrl)) rawHtmlUrl else fallbackHtmlUrl
            val notes = json.optString("body", "").trim().take(8_192)
            val publishedAt = json.optString("published_at", "").trim().take(32)

            UpdateCheckResult.UpdateAvailable(
                ReleaseInfo(
                    tagName = tagName,
                    versionName = versionName,
                    releaseNotes = notes,
                    apkName = apkName,
                    apkDownloadUrl = apkUrl,
                    apkSizeBytes = apkSize,
                    checksumUrl = safeChecksumUrl,
                    htmlUrl = htmlUrl,
                    publishedAt = publishedAt,
                ),
            )
        }.getOrElse { err ->
            val msg = when {
                err.message?.contains("404") == true -> "No published GitHub release found yet."
                err.message?.contains("403") == true -> "GitHub rate limit reached. Please try again in a few minutes."
                err is IOException -> "Unable to reach GitHub. Check your internet connection."
                else -> "Could not check for updates right now."
            }
            UpdateCheckResult.Failure(msg)
        }
    }

    override suspend fun downloadUpdate(
        release: ReleaseInfo,
        onProgress: (Int) -> Unit,
    ): UpdateDownloadResult = withContext(ioDispatcher) {
        if (!UpdateValidator.isAllowedGitHubUrl(release.apkDownloadUrl)) {
            return@withContext UpdateDownloadResult.Failure("Blocked invalid update download URL.")
        }

        val updatesDir = File(appContext.cacheDir, UPDATES_DIR_NAME).apply { mkdirs() }
        val targetFile = File(updatesDir, FIXED_APK_FILE_NAME)
        val canonicalDir = updatesDir.canonicalPath + File.separator
        if (!targetFile.canonicalPath.startsWith(canonicalDir)) {
            return@withContext UpdateDownloadResult.Failure("Invalid update cache path.")
        }

        runCatching {
            val expectedSha256 = release.checksumUrl?.let { url ->
                if (!UpdateValidator.isAllowedGitHubUrl(url)) {
                    throw IOException("Blocked invalid checksum download URL.")
                }
                val checksumsText = fetchText(url)
                UpdateValidator.parseExpectedSha256(checksumsText, release.apkName)
                    ?: throw IOException("Release checksum file does not list ${release.apkName}.")
            }
            // Fail closed: every official release ships SHA256SUMS.txt (release.yml).
            // An unverified APK must never reach the installer.
            val requiredSha256 = expectedSha256
                ?: throw IOException("Release has no SHA256SUMS.txt checksum; refusing unverified update.")

            if (targetFile.exists()) targetFile.delete()

            val digest = MessageDigest.getInstance("SHA-256")
            val connection = openValidatedGitHubConnection(release.apkDownloadUrl)
            try {
                val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
                if (totalBytes > MAX_APK_BYTES) {
                    throw IOException("Update package exceeds maximum expected size.")
                }
                var downloaded = 0L
                var lastReported = -1
                val buffer = ByteArray(16 * 1024)

                connection.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            if (downloaded > MAX_APK_BYTES) {
                                throw IOException("Update package exceeds maximum expected size.")
                            }
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                throw IOException("Downloaded update file is empty.")
            }

            val actualSha256Bytes = digest.digest()
            val expectedSha256Bytes = hexToBytesOrNull(requiredSha256)
            if (expectedSha256Bytes == null || !MessageDigest.isEqual(actualSha256Bytes, expectedSha256Bytes)) {
                targetFile.delete()
                return@withContext UpdateDownloadResult.Failure(
                    "Downloaded file failed integrity verification and was discarded.",
                )
            }
            val verified = true

            onProgress(100)
            UpdateDownloadResult.Success(
                apkFilePath = targetFile.absolutePath,
                checksumVerified = verified,
            )
        }.getOrElse { err ->
            targetFile.delete()
            UpdateDownloadResult.Failure(
                err.message?.takeIf { it.isNotBlank() } ?: "Update download failed. Please try again.",
            )
        }
    }

    private fun fetchText(rawUrl: String): String {
        val connection = openValidatedGitHubConnection(rawUrl)
        return try {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            connection.inputStream.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_TEXT_BYTES) {
                        throw IOException("Server response exceeded maximum allowed size.")
                    }
                    out.write(buffer, 0, read)
                }
            }
            out.toString(Charsets.UTF_8.name())
        } finally {
            connection.disconnect()
        }
    }

    private fun openValidatedGitHubConnection(initialUrl: String): HttpsURLConnection {
        var currentUrl = initialUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!UpdateValidator.isAllowedGitHubUrl(currentUrl)) {
                throw IOException("Blocked redirect to untrusted host.")
            }
            val parsedUrl = URL(currentUrl)
            val isGitHubApi = parsedUrl.host.equals("api.github.com", ignoreCase = true)
            val rawConn = parsedUrl.openConnection()
            if (rawConn !is HttpsURLConnection) {
                throw IOException("Blocked non-HTTPS update connection.")
            }
            val conn = rawConn.apply {
                instanceFollowRedirects = false
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                if (isGitHubApi) {
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                } else {
                    setRequestProperty("Accept", "*/*")
                }
                setRequestProperty("User-Agent", "Caisse-Android-Updater")
            }
            val code = conn.responseCode
            if (code in 300..399) {
                val location = conn.getHeaderField("Location").orEmpty()
                conn.disconnect()
                if (location.isBlank()) throw IOException("Empty redirect location.")
                currentUrl = URL(parsedUrl, location).toString()
            } else if (code in 200..299) {
                return conn
            } else {
                conn.disconnect()
                throw IOException("HTTP $code")
            }
        }
        throw IOException("Too many redirects while contacting GitHub.")
    }

    private fun hexToBytesOrNull(hex: String): ByteArray? {
        val clean = hex.trim()
        if (clean.length != 64) return null
        val out = ByteArray(32)
        for (i in out.indices) {
            val hi = Character.digit(clean[i * 2], 16)
            val lo = Character.digit(clean[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    companion object {
        private const val UPDATES_DIR_NAME = "updates"
        private const val FIXED_APK_FILE_NAME = "caisse-update.apk"
        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 30_000
        private const val MAX_REDIRECTS = 5
        private const val MAX_TEXT_BYTES = 1024 * 1024
        private const val MAX_APK_BYTES = 120L * 1024L * 1024L
    }
}
