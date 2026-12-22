/**
 * Emergency JSON snapshot store flushed during uncaught process crashes.
 *
 * Closes the 400 ms DataStore debounce window without touching Room or SQLCipher.
 * Writes atomically to app-private `no_backup` storage, caps payloads at 32 KB,
 * expires stale snapshots after 7 days, and never copies drafts into crash reports.
 *
 * @module core/safety/EmergencyDraftStore
 * @fileoverview Persist unsaved drafts during crashes
 * @version 3.3.0
 * @since 3.2.1
 * @license MIT
 */
package com.cashcounter.ledger.core.safety

import android.content.Context
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.ShiftTag
import com.cashcounter.ledger.domain.counter.math.CountCodec
import java.io.File
import java.math.BigInteger
import org.json.JSONObject

object EmergencyDraftStore {

    data class CounterEmergencyDraft(
        val counts: Map<String, BigInteger>,
        val flowType: CashFlowType,
        val shiftTag: ShiftTag,
        val partyName: String,
        val remark: String,
        val expectedAmountText: String,
    )

    private const val FILE_NAME = "caisse_emergency_draft.json"
    private const val TEMP_FILE_NAME = "caisse_emergency_draft.tmp"
    private const val MAX_BYTES = 32 * 1024
    private const val MAX_AGE_MS = 7L * 24L * 60L * 60L * 1_000L

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var counterSupplier: (() -> CounterEmergencyDraft?)? = null

    @Volatile
    private var calculatorSupplier: (() -> String?)? = null

    private val lock = Any()

    fun attachContext(context: Context) {
        appContext = context.applicationContext
    }

    fun registerCounterSupplier(supplier: () -> CounterEmergencyDraft?) {
        counterSupplier = supplier
    }

    fun registerCalculatorSupplier(supplier: () -> String?) {
        calculatorSupplier = supplier
    }

    /** Called synchronously inside [CaisseCrashShield] during a fatal uncaught exception. */
    fun flushFromSuppliers(context: Context? = appContext) {
        val ctx = context ?: return
        runCatching {
            val counter = counterSupplier?.invoke()
            val calcExpr = calculatorSupplier?.invoke()?.trim()?.take(500).orEmpty()
            val hasCounter = counter != null && (
                counter.counts.isNotEmpty() ||
                    counter.partyName.isNotBlank() ||
                    counter.remark.isNotBlank() ||
                    counter.expectedAmountText.isNotBlank()
                )
            if (!hasCounter && calcExpr.isEmpty()) return

            val json = encodeSnapshot(counter = counter, calculatorExpression = calcExpr)
            writeRaw(ctx.noBackupFilesDir, json)
        }
    }

    fun consumeCounterDraft(context: Context? = appContext): CounterEmergencyDraft? {
        val ctx = context ?: return null
        return synchronized(lock) {
            val obj = readAndValidateLocked(ctx.noBackupFilesDir) ?: return null
            val hasCounter = obj.optBoolean("hasCounter", false)
            val result = if (hasCounter) {
                parseCounterLocked(obj)
            } else {
                null
            }
            obj.put("hasCounter", false)
            obj.remove("counts")
            obj.remove("partyName")
            obj.remove("remark")
            obj.remove("expectedAmountText")
            persistOrDeleteLocked(ctx.noBackupFilesDir, obj)
            result
        }
    }

    fun consumeCalculatorExpression(context: Context? = appContext): String? {
        val ctx = context ?: return null
        return synchronized(lock) {
            val obj = readAndValidateLocked(ctx.noBackupFilesDir) ?: return null
            val expr = obj.optString("calcExpr", "").trim().take(500).takeIf { it.isNotEmpty() }
            obj.remove("calcExpr")
            persistOrDeleteLocked(ctx.noBackupFilesDir, obj)
            expr
        }
    }

    internal fun encodeSnapshot(
        counter: CounterEmergencyDraft?,
        calculatorExpression: String,
        savedAtMillis: Long = System.currentTimeMillis(),
    ): String {
        val obj = JSONObject()
        obj.put("ts", savedAtMillis)
        if (counter != null) {
            obj.put("hasCounter", true)
            obj.put("counts", CountCodec.encodeCounts(counter.counts))
            obj.put("flowType", counter.flowType.name)
            obj.put("shiftTag", counter.shiftTag.name)
            obj.put("partyName", counter.partyName.take(120))
            obj.put("remark", counter.remark.take(240))
            obj.put("expectedAmountText", counter.expectedAmountText.take(40))
        } else {
            obj.put("hasCounter", false)
        }
        val cleanCalc = calculatorExpression.trim().take(500)
        if (cleanCalc.isNotEmpty()) {
            obj.put("calcExpr", cleanCalc)
        }
        return obj.toString()
    }

    internal fun writeRaw(dir: File, rawJson: String): Boolean {
        val bytes = rawJson.toByteArray(Charsets.UTF_8)
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) return false
        return synchronized(lock) {
            runCatching {
                if (!dir.exists()) dir.mkdirs()
                val tmp = File(dir, TEMP_FILE_NAME)
                val target = File(dir, FILE_NAME)
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(target)) {
                    target.writeBytes(bytes)
                    tmp.delete()
                }
                true
            }.getOrDefault(false)
        }
    }

    internal fun readCounterFromDirForTest(dir: File, nowMillis: Long = System.currentTimeMillis()): CounterEmergencyDraft? =
        synchronized(lock) {
            val obj = readAndValidateLocked(dir, nowMillis) ?: return null
            if (!obj.optBoolean("hasCounter", false)) return null
            parseCounterLocked(obj)
        }

    internal fun readCalcFromDirForTest(dir: File, nowMillis: Long = System.currentTimeMillis()): String? =
        synchronized(lock) {
            val obj = readAndValidateLocked(dir, nowMillis) ?: return null
            obj.optString("calcExpr", "").trim().take(500).takeIf { it.isNotEmpty() }
        }

    private fun readAndValidateLocked(dir: File, nowMillis: Long = System.currentTimeMillis()): JSONObject? {
        val file = File(dir, FILE_NAME)
        if (!file.exists()) return null
        if (file.length() <= 0L || file.length() > MAX_BYTES.toLong()) {
            runCatching { file.delete() }
            return null
        }
        val obj = runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrNull()
        if (obj == null) {
            runCatching { file.delete() }
            return null
        }
        val savedAt = obj.optLong("ts", 0L)
        if (savedAt <= 0L || (nowMillis - savedAt) > MAX_AGE_MS || (savedAt - nowMillis) > 86_400_000L) {
            runCatching { file.delete() }
            return null
        }
        return obj
    }

    private fun parseCounterLocked(obj: JSONObject): CounterEmergencyDraft {
        val rawCounts = obj.optString("counts", "")
        val counts = CountCodec.decodeCounts(rawCounts)
        val flowType = runCatching { CashFlowType.valueOf(obj.optString("flowType")) }
            .getOrDefault(CashFlowType.CASH_IN)
        val shiftTag = runCatching { ShiftTag.valueOf(obj.optString("shiftTag")) }
            .getOrDefault(ShiftTag.NONE)
        return CounterEmergencyDraft(
            counts = counts,
            flowType = flowType,
            shiftTag = shiftTag,
            partyName = obj.optString("partyName", "").take(120),
            remark = obj.optString("remark", "").take(240),
            expectedAmountText = obj.optString("expectedAmountText", "").take(40),
        )
    }

    private fun persistOrDeleteLocked(dir: File, obj: JSONObject) {
        val file = File(dir, FILE_NAME)
        val keepCounter = obj.optBoolean("hasCounter", false)
        val keepCalc = obj.optString("calcExpr", "").isNotBlank()
        if (!keepCounter && !keepCalc) {
            runCatching { file.delete() }
        } else {
            runCatching {
                val bytes = obj.toString().toByteArray(Charsets.UTF_8)
                if (bytes.size <= MAX_BYTES) file.writeBytes(bytes) else file.delete()
            }
        }
    }
}
