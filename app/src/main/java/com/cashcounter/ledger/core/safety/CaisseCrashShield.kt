/**
 * Process-level uncaught exception shield with sanitized crash reporting.
 *
 * Flushes active drafts via [EmergencyDraftStore], persists a 10-second crash-loop breaker
 * in app-private `no_backup` storage, and launches [CrashRecoveryActivity] with only
 * exception class, top stack frames, app version, and API level (never user financial data).
 *
 * @module core/safety/CaisseCrashShield
 * @fileoverview Catch fatal crashes and sanitize reports
 * @version 3.4.0
 * @since 3.2.0
 * @license MIT
 */
package com.cashcounter.ledger.core.safety

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import com.cashcounter.ledger.BuildConfig
import java.io.File
import java.net.URLEncoder
import kotlin.system.exitProcess

object CaisseCrashShield {

    private const val TAG = "CaisseCrashShield"
    private const val LOOP_MARKER_FILE = "caisse_crash_ts.txt"
    private const val CRASH_LOOP_WINDOW_MS = 10_000L
    private const val MAX_STACK_FRAMES = 8
    private const val MAX_ISSUE_URL_LENGTH = 1_800
    private val SAFE_REPO_REGEX = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")

    @Volatile
    private var installed = false

    fun install(context: Context) {
        EmergencyDraftStore.attachContext(context)
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return
        if (installed) return
        synchronized(this) {
            if (installed) return
            val appContext = context.applicationContext
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                val handled = runCatching {
                    handleUncaughtException(appContext, thread, throwable)
                }.getOrDefault(false)

                if (!handled && previousHandler != null) {
                    previousHandler.uncaughtException(thread, throwable)
                } else {
                    Process.killProcess(Process.myPid())
                    exitProcess(10)
                }
            }
            installed = true
        }
    }

    private fun handleUncaughtException(
        appContext: Context,
        thread: Thread,
        throwable: Throwable,
    ): Boolean {
        val now = System.currentTimeMillis()
        if (isCrashLoop(appContext, now)) {
            Log.e(TAG, "Crash loop detected within ${CRASH_LOOP_WINDOW_MS}ms; delegating to OS handler")
            return false
        }
        recordCrashTimestamp(appContext, now)
        // Flush active Counter / Calculator work before process exit so zero input is lost.
        EmergencyDraftStore.flushFromSuppliers(appContext)

        val summary = buildSanitizedDiagnostic(
            throwable = throwable,
            threadName = thread.name,
            versionName = BuildConfig.VERSION_NAME,
            sdkInt = Build.VERSION.SDK_INT,
        )
        Log.e(TAG, "Caught fatal exception; launching CrashRecoveryActivity:\n$summary")

        val recoveryIntent = Intent(appContext, CrashRecoveryActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION,
            )
            putExtra(CrashRecoveryActivity.EXTRA_DIAGNOSTIC_SUMMARY, summary)
        }
        appContext.startActivity(recoveryIntent)
        return true
    }

    /**
     * Produces a strictly sanitized diagnostic code containing ONLY the exception class name,
     * app version, API level, thread label, and top stack frame locations (never exception
     * message text, because messages could theoretically echo user-typed text or SQL values).
     */
    fun buildSanitizedDiagnostic(
        throwable: Throwable,
        threadName: String = "main",
        versionName: String = BuildConfig.VERSION_NAME,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): String {
        val rootCause = generateSequence(throwable) { it.cause }.last()
        val safeThread = threadName
            .filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            .take(32)
            .ifEmpty { "worker" }

        val frames = rootCause.stackTrace
            .take(MAX_STACK_FRAMES)
            .joinToString("\n") { frame ->
                val cls = frame.className.substringAfterLast('.')
                val line = if (frame.lineNumber >= 0) ":${frame.lineNumber}" else ""
                "  at $cls.${frame.methodName}($line)"
            }

        return buildString {
            appendLine("Caisse v$versionName (API $sdkInt) [$safeThread]")
            appendLine("Type: ${rootCause.javaClass.simpleName}")
            if (frames.isNotBlank()) {
                append(frames)
            }
        }.trimEnd()
    }

    /**
     * Builds a strictly validated, length-capped GitHub new-issue URL containing ONLY the
     * sanitized diagnostic summary (never financial amounts, names, remarks, or keys).
     */
    fun buildGitHubIssueUrl(
        diagnosticSummary: String,
        repo: String = BuildConfig.GITHUB_REPO,
        versionName: String = BuildConfig.VERSION_NAME,
    ): String {
        val safeRepo = repo.trim().takeIf { SAFE_REPO_REGEX.matches(it) } ?: "sir-siren/Cassie"
        val safeDiagnostic = diagnosticSummary
            .filter { ch -> ch == '\n' || (!ch.isISOControl() && ch != '\u0000') }
            .trim()
            .take(900)
        val exceptionType = safeDiagnostic
            .lineSequence()
            .firstOrNull { it.startsWith("Type:") }
            ?.removePrefix("Type:")
            ?.trim()
            ?.filter { it.isLetterOrDigit() || it == '_' || it == '$' }
            ?.take(48)
            ?.ifEmpty { "UnexpectedError" }
            ?: "UnexpectedError"

        val title = "Crash: $exceptionType (v$versionName)"
        val body = buildString {
            appendLine("## Crash Report (Sanitized)")
            appendLine()
            appendLine("```text")
            appendLine(safeDiagnostic)
            appendLine("```")
            appendLine()
            appendLine("## What I was doing")
            appendLine("_Please describe the steps right before the crash (do not include real cash amounts or customer names)._")
        }.trimEnd()

        val encodedTitle = URLEncoder.encode(title, "UTF-8")
        val encodedBody = URLEncoder.encode(body, "UTF-8")
        val base = "https://github.com/$safeRepo/issues/new?title=$encodedTitle&body="
        val remaining = (MAX_ISSUE_URL_LENGTH - base.length).coerceAtLeast(0)
        val safeBody = if (encodedBody.length <= remaining) {
            encodedBody
        } else {
            // Avoid slicing inside a `%XX` escape sequence.
            val cut = encodedBody.take(remaining)
            val lastPct = cut.lastIndexOf('%')
            if (lastPct >= 0 && lastPct > cut.length - 3) cut.substring(0, lastPct) else cut
        }
        return base + safeBody
    }

    internal fun isWithinCrashLoopWindow(
        previousTimestampMs: Long,
        nowMs: Long,
        windowMs: Long = CRASH_LOOP_WINDOW_MS,
    ): Boolean {
        if (previousTimestampMs <= 0L) return false
        val delta = nowMs - previousTimestampMs
        return delta in 0L..windowMs
    }

    private fun isCrashLoop(context: Context, nowMs: Long): Boolean {
        val marker = File(context.noBackupFilesDir, LOOP_MARKER_FILE)
        val lastTs = runCatching {
            if (marker.exists()) marker.readText().trim().toLongOrNull() ?: 0L else 0L
        }.getOrDefault(0L)
        return isWithinCrashLoopWindow(lastTs, nowMs)
    }

    private fun recordCrashTimestamp(context: Context, nowMs: Long) {
        runCatching {
            val marker = File(context.noBackupFilesDir, LOOP_MARKER_FILE)
            marker.writeText(nowMs.toString())
        }
    }
}
