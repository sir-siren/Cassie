package com.cashcounter.ledger.domain.settings.backup

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupBundle(
    val cashCounts: List<CashCountRecord>,
    val calculations: List<CalculationRecord>,
)

sealed interface BackupImportResult {
    data class Success(val bundle: BackupBundle) : BackupImportResult
    data class Error(val message: String) : BackupImportResult
}

/**
 * Offline `.caisse` Backup & Restore codec with strict input validation and SHA-256 integrity verification.
 *
 * Security invariants:
 * - Enforces hard upper bounds on file size (10 MB) and record counts (10,000 per table) to prevent OOM DoS.
 * - Verifies SHA-256 integrity digest in constant time before accepting any imported records.
 * - Recomputes `cashTotal`, `grandTotal`, and `totalPieces` from validated non-negative denomination counts
 *   so crafted JSON payloads cannot inject fraudulent or negative totals.
 * - Sanitizes and length-bounds all user strings (`partyName`, `remark`, `shiftTag`, `expression`, `result`).
 */
object BackupCodec {

    const val FORMAT_ID = "caisse-backup"
    const val SCHEMA_VERSION = 1
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    private const val MAX_RECORDS_PER_TABLE = 10_000

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_backup_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.caisse"

    fun encode(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        exportedAtMillis: Long = System.currentTimeMillis(),
    ): String {
        val countsArray = JSONArray()
        for (rec in cashCounts) {
            val countsObj = JSONObject()
            rec.counts.entries.sortedBy { it.key }.forEach { (denomId, qty) ->
                if (qty.signum() > 0) {
                    countsObj.put(denomId, qty.toString())
                }
            }
            countsArray.put(
                JSONObject()
                    .put("currencyCode", rec.currencyCode)
                    .put("counts", countsObj)
                    .put("flowType", rec.flowType.name)
                    .put("shiftTag", rec.shiftTag.take(40))
                    .put("partyName", rec.partyName.take(60))
                    .put("remark", rec.remark.take(120))
                    .put("timestamp", rec.timestamp),
            )
        }

        val calcsArray = JSONArray()
        for (calc in calculations) {
            calcsArray.put(
                JSONObject()
                    .put("expression", calc.expression.take(120))
                    .put("result", calc.result.take(64))
                    .put("timestamp", calc.timestamp),
            )
        }

        val payloadJson = JSONObject()
            .put("cashCounts", countsArray)
            .put("calculations", calcsArray)
            .toString()

        val digestHex = sha256Hex(payloadJson.toByteArray(Charsets.UTF_8))

        return JSONObject()
            .put("format", FORMAT_ID)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAt", exportedAtMillis)
            .put("sha256", digestHex)
            .put("payload", payloadJson)
            .toString(2)
    }

    fun decode(rawBytes: ByteArray): BackupImportResult {
        if (rawBytes.isEmpty()) {
            return BackupImportResult.Error("Backup file is empty.")
        }
        if (rawBytes.size > MAX_BACKUP_BYTES) {
            return BackupImportResult.Error("Backup file exceeds the 10 MB safety limit.")
        }
        val rawText = rawBytes.toString(Charsets.UTF_8)
        val root = runCatching { JSONObject(rawText) }.getOrElse {
            return BackupImportResult.Error("Backup file is not valid Caisse backup data.")
        }

        val format = root.optString("format", "")
        if (format != FORMAT_ID) {
            return BackupImportResult.Error("Unsupported backup format.")
        }
        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != SCHEMA_VERSION) {
            return BackupImportResult.Error("Unsupported backup version ($schemaVersion).")
        }

        val expectedHex = root.optString("sha256", "").trim().lowercase(Locale.US)
        val payloadRaw = root.optString("payload", "")
        if (expectedHex.length != 64 || payloadRaw.isEmpty()) {
            return BackupImportResult.Error("Backup file is missing integrity metadata.")
        }

        val actualBytes = sha256Bytes(payloadRaw.toByteArray(Charsets.UTF_8))
        val expectedBytes = hexToBytesOrNull(expectedHex)
            ?: return BackupImportResult.Error("Backup integrity checksum is malformed.")
        if (!MessageDigest.isEqual(actualBytes, expectedBytes)) {
            return BackupImportResult.Error("Backup file failed integrity verification and was rejected.")
        }

        val payloadObj = runCatching { JSONObject(payloadRaw) }.getOrElse {
            return BackupImportResult.Error("Backup payload is corrupted.")
        }

        val countsJson = payloadObj.optJSONArray("cashCounts") ?: JSONArray()
        val calcsJson = payloadObj.optJSONArray("calculations") ?: JSONArray()
        if (countsJson.length() > MAX_RECORDS_PER_TABLE || calcsJson.length() > MAX_RECORDS_PER_TABLE) {
            return BackupImportResult.Error("Backup exceeds maximum record limit ($MAX_RECORDS_PER_TABLE).")
        }

        val currency = Currencies.INR
        val parsedCounts = ArrayList<CashCountRecord>(countsJson.length())
        for (i in 0 until countsJson.length()) {
            val item = countsJson.optJSONObject(i) ?: continue
            val countsObj = item.optJSONObject("counts") ?: continue
            val countsMap = LinkedHashMap<String, BigInteger>()
            var totalValue = BigInteger.ZERO
            var totalPieces = BigInteger.ZERO

            val keys = countsObj.keys()
            while (keys.hasNext()) {
                val rawKey = keys.next()
                val denomId = Currencies.resolveDenominationId(rawKey) ?: continue
                val spec = currency.specById(denomId) ?: continue
                val qtyStr = countsObj.optString(rawKey, "").trim()
                if (qtyStr.isEmpty() || qtyStr.length > 24 || !qtyStr.all { it in '0'..'9' }) continue
                val qty = runCatching { BigInteger(qtyStr) }.getOrNull() ?: continue
                if (qty.signum() <= 0) continue
                countsMap[denomId] = qty
                totalValue = totalValue.add(BigInteger.valueOf(spec.value).multiply(qty))
                totalPieces = totalPieces.add(qty)
            }

            if (countsMap.isEmpty()) continue
            val flowType = runCatching {
                CashFlowType.valueOf(item.optString("flowType", CashFlowType.CASH_IN.name))
            }.getOrDefault(CashFlowType.CASH_IN)
            val timestamp = item.optLong("timestamp", System.currentTimeMillis())
                .takeIf { it > 0L } ?: System.currentTimeMillis()

            parsedCounts.add(
                CashCountRecord(
                    id = 0L,
                    currencyCode = Currencies.INR.code,
                    counts = countsMap,
                    cashTotal = totalValue,
                    grandTotal = totalValue,
                    totalPieces = totalPieces,
                    flowType = flowType,
                    shiftTag = sanitizeSingleLine(item.optString("shiftTag", ""), 40),
                    partyName = sanitizeSingleLine(item.optString("partyName", ""), 60),
                    remark = sanitizeSingleLine(item.optString("remark", ""), 120),
                    timestamp = timestamp,
                ),
            )
        }

        val parsedCalcs = ArrayList<CalculationRecord>(calcsJson.length())
        for (i in 0 until calcsJson.length()) {
            val item = calcsJson.optJSONObject(i) ?: continue
            val expr = sanitizeSingleLine(item.optString("expression", ""), 120)
            val res = sanitizeSingleLine(item.optString("result", ""), 64)
            if (expr.isEmpty() || res.isEmpty()) continue
            val timestamp = item.optLong("timestamp", System.currentTimeMillis())
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            parsedCalcs.add(
                CalculationRecord(
                    id = 0L,
                    expression = expr,
                    result = res,
                    timestamp = timestamp,
                ),
            )
        }

        return BackupImportResult.Success(
            BackupBundle(
                cashCounts = parsedCounts,
                calculations = parsedCalcs,
            ),
        )
    }

    private fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace('\r', ' ')
            .replace('\n', ' ')
            .replace('\u0000', ' ')
            .trim()
            .take(maxLen)

    private fun sha256Bytes(bytes: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(bytes)

    private fun sha256Hex(bytes: ByteArray): String =
        sha256Bytes(bytes).joinToString("") { "%02x".format(Locale.US, it) }

    private fun hexToBytesOrNull(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
