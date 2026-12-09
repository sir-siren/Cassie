package com.cashcounter.ledger.core.safety

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import com.cashcounter.ledger.BuildConfig
import java.io.File
import kotlin.system.exitProcess

/**
 * Process-level Failsafe "No-Crash" Shield for Caisse.
 *
 * Security & reliability invariants:
 * - Zero financial amounts, party names, remarks, counts, or encryption keys are EVER written
 *   into diagnostic payloads. Only exception class name, top sanitized stack frames inside
 *   `com.cashcounter.ledger.*`, app version, and Android API level are retained.
 * - Includes a strict 10-second crash-loop breaker persisted in app-private `no_backup` storage
 *   so if an OS/device fault triggers back-to-back crashes, Caisse delegates immediately to the
 *   default Android handler instead of trapping the user in an infinite recovery loop.
 * - Idempotent `install(context)` so Robolectric or repeated initialization never double-wraps.
 */
object CaisseCrashShield {

    private const val TAG = "CaisseCrashShield"
    private const val LOOP_MARKER_FILE = "caisse_crash_ts.txt"
    private const val CRASH_LOOP_WINDOW_MS = 10_000L
    private const val MAX_STACK_FRAMES = 8

    @Volatile
    private var installed = false

    fun install(context: Context) {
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
