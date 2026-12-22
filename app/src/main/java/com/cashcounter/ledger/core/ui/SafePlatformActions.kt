/**
 * Android platform helpers for SAF pickers, staged URI writes, and Toasts.
 *
 * Centralizes bounded reads, FileProvider fallback sharing, and export cache cleanup.
 * Logging records only operation tags and exception types: never financial contents,
 * backup JSON, passphrases, or user remarks.
 *
 * @module core/ui/SafePlatformActions
 * @fileoverview Isolate platform file IO and toasts
 * @version 3.3.0
 * @since 2.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.runtime.compositionLocalOf
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.cashcounter.ledger.core.common.runSuspendCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/**
 * Suppresses one `ON_STOP` App Lock transition when Caisse intentionally opens a
 * system file picker or share sheet.
 */
val LocalExternalPickerGuard = compositionLocalOf<() -> Unit> { {} }

object SafePlatformActions {

    private const val TAG = "CaissePlatformIO"
    private const val EXPORTS_DIR = "exports"
    private const val TEMP_EXPORT_DIR = "export_staging"
    private const val UPDATES_DIR = "updates"
    private const val EXPORT_CACHE_TTL_MS = 30L * 60L * 1000L
    private val mainHandler = Handler(Looper.getMainLooper())

    internal fun formatSanitizedLogMessage(message: String, err: Throwable): String {
        val kind = err::class.java.simpleName.ifBlank { "Throwable" }
        return "$message [$kind]"
    }

    fun logSafeWarning(tag: String, message: String, err: Throwable) {
        Log.w(tag, formatSanitizedLogMessage(message, err))
    }

    fun logSafeError(tag: String, message: String, err: Throwable) {
        Log.e(tag, formatSanitizedLogMessage(message, err))
    }

    fun safeToast(
        context: Context,
        message: String,
        longDuration: Boolean = false,
    ) {
        val appContext = context.applicationContext ?: context
        val duration = if (longDuration) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runCatching { Toast.makeText(appContext, message, duration).show() }
        } else {
            mainHandler.post {
                runCatching { Toast.makeText(appContext, message, duration).show() }
            }
        }
    }

    /**
     * Safely opens an external HTTPS URL in the user's browser, rejecting non-HTTPS schemes
     * and gracefully surfacing a toast if no browser is available.
     */
    fun safeOpenHttpsUrl(
        context: Context,
        url: String,
        onBeforeLaunch: () -> Unit = {},
    ): Boolean {
        val parsed = runCatching { url.trim().toUri() }.getOrNull()
        if (parsed == null || !parsed.scheme.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
            safeToast(context, "Unable to open invalid link")
            return false
        }
        onBeforeLaunch()
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, parsed).apply {
                addCategory(Intent.CATEGORY_BROWSABLE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.onFailure { err ->
            logSafeWarning(TAG, "No browser available to open HTTPS link", err)
            safeToast(context, "No browser found on this device to open this link")
        }.getOrDefault(false)
    }

    /**
     * Launches a SAF `CreateDocument` picker safely.
     * Returns `false` if no document creator can handle the contract (common on stripped OEM ROMs),
     * letting the caller fall back to [shareCacheExportFile].
     */
    fun safeLaunchCreateDocument(
        launcher: ActivityResultLauncher<String>,
        suggestedFileName: String,
        onBeforeLaunch: () -> Unit = {},
    ): Boolean {
        onBeforeLaunch()
        return runCatching {
            launcher.launch(suggestedFileName)
            true
        }.onFailure { err ->
            logSafeWarning(TAG, "CreateDocument picker unavailable; falling back to Share Sheet", err)
        }.getOrDefault(false)
    }

    /**
     * Launches a SAF `OpenDocument` picker safely, falling back to `GetContent` if unavailable.
     */
    fun safeLaunchOpenDocument(
        context: Context,
        openDocumentLauncher: ActivityResultLauncher<Array<String>>,
        getContentFallbackLauncher: ActivityResultLauncher<String>? = null,
        mimeTypes: Array<String> = arrayOf("*/*"),
        onBeforeLaunch: () -> Unit = {},
    ): Boolean {
        onBeforeLaunch()
        val opened = runCatching {
            openDocumentLauncher.launch(mimeTypes)
            true
        }.onFailure { err ->
            logSafeWarning(TAG, "OpenDocument picker unavailable; attempting GetContent fallback", err)
        }.getOrDefault(false)
        if (opened) return true

        if (getContentFallbackLauncher != null) {
            val fallbackOpened = runCatching {
                getContentFallbackLauncher.launch("*/*")
                true
            }.onFailure { err ->
                logSafeWarning(TAG, "GetContent fallback picker unavailable", err)
            }.getOrDefault(false)
            if (fallbackOpened) return true
        }

        safeToast(
            context = context,
            message = "No file picker found on this device to select a backup file",
            longDuration = true,
        )
        return false
    }

    /**
     * Writes export bytes into a confined cache directory (`cacheDir/exports/`) and opens Android's
     * Share Sheet via [FileProvider] with read-only URI permission.
     */
    suspend fun shareCacheExportFile(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        chooserTitle: String,
        onBeforeLaunch: () -> Unit = {},
    ): Boolean = withContext(Dispatchers.IO) {
        runSuspendCatching {
            val safeName = sanitizeExportFileName(fileName)
            val exportsDir = File(context.cacheDir, EXPORTS_DIR).apply { mkdirs() }
            pruneStaleFiles(exportsDir, EXPORT_CACHE_TTL_MS)
            val targetFile = File(exportsDir, safeName)
            val canonicalDir = exportsDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(canonicalDir)) {
                return@runSuspendCatching false
            }

            FileOutputStream(targetFile).use { out ->
                out.write(bytes)
                out.flush()
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile,
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            withContext(Dispatchers.Main) {
                onBeforeLaunch()
                context.startActivity(chooser)
            }
            true
        }.onFailure { err ->
            logSafeError(TAG, "Failed to share fallback export file", err)
        }.getOrDefault(false)
    }

    /**
     * Stages output into a private temp file first, then streams the completed file to the SAF
     * destination URI. This guarantees two things:
     * 1. A failure mid-render (e.g., native SkPDF throwing halfway) never leaves a corrupted or
     *    double-appended file in the user's chosen destination.
     * 2. A null stream from `openOutputStream(uri)` always fails explicitly instead of reporting
     *    a false success.
     * The temporary staging file is always deleted in `finally`.
     */
    suspend fun <T> safeWriteStagedToUri(
        context: Context,
        uri: Uri,
        tempPrefix: String = "caisse_stage",
        writer: (OutputStream) -> T,
    ): Result<T> = withContext(Dispatchers.IO) {
        runSuspendCatching {
            val stagingDir = File(context.cacheDir, TEMP_EXPORT_DIR).apply { mkdirs() }
            val safePrefix = sanitizeTempPrefix(tempPrefix)
            val tempFile = File.createTempFile(safePrefix, ".tmp", stagingDir)
            try {
                val result = FileOutputStream(tempFile).use { tempOut ->
                    val r = writer(tempOut)
                    tempOut.flush()
                    r
                }
                if (!tempFile.exists() || tempFile.length() <= 0L) {
                    throw IOException("Export produced an empty file.")
                }
                val destStream = openDestinationOutputStream(context, uri)
                destStream.use { destOut ->
                    FileInputStream(tempFile).use { srcIn ->
                        srcIn.copyTo(destOut, bufferSize = 16 * 1024)
                    }
                    destOut.flush()
                }
                result
            } finally {
                runCatching { tempFile.delete() }
            }
        }.onFailure { err ->
            logSafeError(TAG, "Staged SAF write failed", err)
        }
    }

    /**
     * Opens a SAF [Uri] output stream safely, failing explicitly if the document provider returns
     * null. Uses `"wt"` truncate mode first and falls back to default mode for strict providers.
     */
    suspend fun <T> safeWriteToUri(
        context: Context,
        uri: Uri,
        writer: (OutputStream) -> T,
    ): Result<T> = withContext(Dispatchers.IO) {
        runSuspendCatching {
            val stream = openDestinationOutputStream(context, uri)
            stream.use { out ->
                val result = writer(out)
                out.flush()
                result
            }
        }.onFailure { err ->
            logSafeError(TAG, "SAF write failed", err)
        }
    }

    /**
     * Reads bounded bytes from a SAF [Uri] input stream, returning `null` if missing, unreadable,
     * or larger than [maxBytes] (stops reading as soon as the limit is exceeded).
     */
    suspend fun safeReadBoundedBytes(
        context: Context,
        uri: Uri,
        maxBytes: Int,
    ): ByteArray? = withContext(Dispatchers.IO) {
        runSuspendCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        return@use null
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.onFailure { err ->
            logSafeError(TAG, "Bounded SAF read failed", err)
        }.getOrNull()
    }

    private fun openDestinationOutputStream(context: Context, uri: Uri): OutputStream {
        return runCatching {
            context.contentResolver.openOutputStream(uri, "wt")
        }.getOrNull()
            ?: context.contentResolver.openOutputStream(uri)
            ?: throw IOException("Document provider returned a null output stream.")
    }

    /**
     * Deletes all temporary financial export files, staged PDF/CSV buffers, and downloaded update
     * packages from private app cache. Invoked during full encrypted data wipe.
     */
    fun clearAllExportCaches(context: Context) {
        val cacheRoot = context.applicationContext?.cacheDir ?: context.cacheDir
        listOf(EXPORTS_DIR, TEMP_EXPORT_DIR, UPDATES_DIR).forEach { dirName ->
            runCatching {
                val dir = File(cacheRoot, dirName)
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.forEach { child ->
                        runCatching { child.deleteRecursively() }
                    }
                }
            }
        }
    }

    private fun pruneStaleFiles(dir: File, maxAgeMs: Long, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            val cutoff = nowMs - maxAgeMs
            dir.listFiles()?.forEach { child ->
                if (child.isFile && child.lastModified() in 1L until cutoff) {
                    runCatching { child.delete() }
                }
            }
        }
    }

    internal fun sanitizeTempPrefix(raw: String): String {
        val cleaned = raw.filter { it.isLetterOrDigit() || it == '_' }.trim('_')
        val normalized = if (cleaned.startsWith("caisse_", ignoreCase = true)) {
            cleaned.lowercase()
        } else if (cleaned.isEmpty()) {
            "caisse_stage"
        } else {
            "caisse_${cleaned.lowercase()}"
        }
        return normalized.take(32)
    }

    internal fun sanitizeExportFileName(raw: String): String {
        var cleaned = raw.trim()
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        while (cleaned.contains("..")) {
            cleaned = cleaned.replace("..", "_")
        }
        cleaned = cleaned.trimStart('.', '_', '-')
        val safe = cleaned.ifBlank { "caisse_export.dat" }.take(96)
        return if (safe.startsWith('.')) "caisse_$safe".take(96) else safe
    }
}
