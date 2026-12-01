package com.cashcounter.ledger.domain.settings.backup

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Portable user preferences included in schema v2 `.caisse` backups.
 * Device-bound security toggles (`appLockEnabled`, `privacyScreenEnabled`, `onboardingCompleted`)
 * and encryption keys are intentionally excluded so restoring onto a new device never locks the
 * user out or transfers device keystore state.
 */
data class PortableSettings(
    val showCoins: Boolean = true,
    val wordsLanguage: WordsLanguage = WordsLanguage.EN_IN,
    val themeMode: String = "SYSTEM",
    val hapticsEnabled: Boolean = true,
) {
    companion object {
        fun fromUserSettings(settings: UserSettings): PortableSettings = PortableSettings(
            showCoins = settings.showCoins,
            wordsLanguage = settings.wordsLanguage,
            themeMode = settings.themeMode,
            hapticsEnabled = settings.hapticsEnabled,
        )
    }
}

data class BackupBundle(
    val cashCounts: List<CashCountRecord>,
    val calculations: List<CalculationRecord>,
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val exportedAtMillis: Long = 0L,
    val portableSettings: PortableSettings? = null,
    val draftCounts: Map<String, BigInteger>? = null,
)

sealed interface BackupEncodeResult {
    data class Success(
        val jsonContent: String,
        val byteSize: Int,
    ) : BackupEncodeResult

    data class Error(val message: String) : BackupEncodeResult
}

sealed interface BackupImportResult {
    data class Success(val bundle: BackupBundle) : BackupImportResult
    data class Error(val message: String) : BackupImportResult
}

/**
 * Versioned `.caisse` backup codec with symmetric encode/decode limits and SHA-256 integrity
 * verification.
 *
 * Compatibility & safety invariants:
 * - Schema v2 writes cash slips, calculator history, portable display/haptic preferences, and any
 *   non-empty unsaved counter draft.
 * - Schema v1 files (slips + calculator history only) remain 100% importable.
 * - Both encode and decode enforce the exact same 10 MB file size cap and 10,000-row per-table
 *   limit so Caisse never creates a backup file that its own importer would refuse.
 * - SHA-256 guards against accidental file corruption or partial writes; it is an integrity check,
 *   not encryption. Totals are recomputed from validated denomination counts on import.
 */
object BackupCodec {

    const val FORMAT_ID = "caisse-backup"
    const val MIN_SUPPORTED_SCHEMA_VERSION = 1
    const val SCHEMA_VERSION = 2
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    const val MAX_RECORDS_PER_TABLE = 10_000
    private val VALID_THEME_MODES = setOf("SYSTEM", "LIGHT", "DARK")

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(nowMillis: Long = System.currentTimeMillis()): String =
        "caisse_backup_${(fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)).format(Date(nowMillis))}.caisse"

    fun encodeChecked(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        portableSettings: PortableSettings? = null,
        draftCounts: Map<String, BigInteger>? = null,
    ): BackupEncodeResult {
        if (cashCounts.size > MAX_RECORDS_PER_TABLE || calculations.size > MAX_RECORDS_PER_TABLE) {
            return BackupEncodeResult.Error(
                "Backup exceeds maximum record limit ($MAX_RECORDS_PER_TABLE per table).",
            )
        }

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

        val payloadObj = JSONObject()
            .put("cashCounts", countsArray)
            .put("calculations", calcsArray)

        if (portableSettings != null) {
            val normalizedTheme = if (portableSettings.themeMode in VALID_THEME_MODES) {
                portableSettings.themeMode
            } else {
                "SYSTEM"
            }
            payloadObj.put(
                "settings",
                JSONObject()
                    .put("showCoins", portableSettings.showCoins)
                    .put("wordsLanguage", portableSettings.wordsLanguage.name)
                    .put("themeMode", normalizedTheme)
                    .put("hapticsEnabled", portableSettings.hapticsEnabled),
            )
        }

        if (!draftCounts.isNullOrEmpty()) {
            val draftObj = JSONObject()
            draftCounts.entries.sortedBy { it.key }.forEach { (denomId, qty) ->
                if (qty.signum() > 0 && Currencies.resolveDenominationId(denomId) != null) {
                    draftObj.put(denomId, qty.toString())
                }
            }
            if (draftObj.length() > 0) {
                payloadObj.put("draftCounts", draftObj)
            }
        }

        val payloadJson = payloadObj.toString()
        val digestHex = sha256Hex(payloadJson.toByteArray(Charsets.UTF_8))

        val envelope = JSONObject()
            .put("format", FORMAT_ID)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAt", exportedAtMillis)
            .put("sha256", digestHex)
            .put("payload", payloadJson)
            .toString(2)

        val byteSize = envelope.toByteArray(Charsets.UTF_8).size
        if (byteSize > MAX_BACKUP_BYTES) {
            return BackupEncodeResult.Error("Backup exceeds the 10 MB safety limit.")
        }
        return BackupEncodeResult.Success(jsonContent = envelope, byteSize = byteSize)
    }

    fun encode(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        portableSettings: PortableSettings? = null,
        draftCounts: Map<String, BigInteger>? = null,
    ): String = when (
        val res = encodeChecked(
            cashCounts = cashCounts,
            calculations = calculations,
            exportedAtMillis = exportedAtMillis,
            portableSettings = portableSettings,
            draftCounts = draftCounts,
        )
    ) {
        is BackupEncodeResult.Success -> res.jsonContent
        is BackupEncodeResult.Error -> throw IllegalArgumentException(res.message)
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
        if (schemaVersion !in MIN_SUPPORTED_SCHEMA_VERSION..SCHEMA_VERSION) {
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
            val countsMap = parseDenominationCounts(countsObj, currency)
            if (countsMap.isEmpty()) continue

            var totalValue = BigInteger.ZERO
            var totalPieces = BigInteger.ZERO
            for ((denomId, qty) in countsMap) {
                val spec = currency.specById(denomId) ?: continue
                totalValue = totalValue.add(BigInteger.valueOf(spec.value).multiply(qty))
                totalPieces = totalPieces.add(qty)
            }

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

        val parsedSettings = payloadObj.optJSONObject("settings")?.let { s ->
            val rawLang = s.optString("wordsLanguage", WordsLanguage.EN_IN.name)
            val lang = runCatching { WordsLanguage.valueOf(rawLang) }.getOrDefault(WordsLanguage.EN_IN)
            val rawTheme = s.optString("themeMode", "SYSTEM")
            val theme = if (rawTheme in VALID_THEME_MODES) rawTheme else "SYSTEM"
            PortableSettings(
                showCoins = s.optBoolean("showCoins", true),
                wordsLanguage = lang,
                themeMode = theme,
                hapticsEnabled = s.optBoolean("hapticsEnabled", true),
            )
        }

        val parsedDraft = payloadObj.optJSONObject("draftCounts")
            ?.let { parseDenominationCounts(it, currency) }
            ?.takeIf { it.isNotEmpty() }

        val exportedAt = root.optLong("exportedAt", 0L).coerceAtLeast(0L)

        return BackupImportResult.Success(
            BackupBundle(
                cashCounts = parsedCounts,
                calculations = parsedCalcs,
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAt,
                portableSettings = parsedSettings,
                draftCounts = parsedDraft,
            ),
        )
    }

    private fun parseDenominationCounts(
        countsObj: JSONObject,
        currency: com.cashcounter.ledger.core.model.CurrencyConfig,
    ): Map<String, BigInteger> {
        val countsMap = LinkedHashMap<String, BigInteger>()
        val keys = countsObj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val denomId = Currencies.resolveDenominationId(rawKey) ?: continue
            if (currency.specById(denomId) == null) continue
            val qtyStr = countsObj.optString(rawKey, "").trim()
            if (qtyStr.isEmpty() || qtyStr.length > 24 || !qtyStr.all { it in '0'..'9' }) continue
            val qty = runCatching { BigInteger(qtyStr) }.getOrNull() ?: continue
            if (qty.signum() <= 0) continue
            countsMap[denomId] = qty
        }
        return countsMap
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
