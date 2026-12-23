package com.cashcounter.ledger.domain.settings.backup

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.DrawerTemplate
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.core.security.SensitiveBuffer
import com.cashcounter.ledger.domain.counter.math.CountCodec
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable user preferences included in schema v2/v3 `.caisse` backups.
 * Device-bound security toggles (`appLockEnabled`, `privacyScreenEnabled`, `onboardingCompleted`)
 * and encryption keys are intentionally excluded so restoring onto a new device never locks the
 * user out or transfers device keystore state.
 */
data class PortableSettings(
    val currencyCode: String = "INR",
    val showCoins: Boolean = true,
    val wordsLanguage: WordsLanguage = WordsLanguage.EN_IN,
    val themeMode: String = "SYSTEM",
    val compactDensity: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val keepScreenAwake: Boolean = false,
    val confirmBeforeClear: Boolean = true,
    val autoDetectShift: Boolean = true,
    val defaultGstPercent: Int = 18,
    val shopName: String = "",
    val backupReminderDays: Int = 0,
) {
    companion object {
        fun fromUserSettings(settings: UserSettings): PortableSettings = PortableSettings(
            currencyCode = Currencies.byCode(settings.currencyCode).code,
            showCoins = settings.showCoins,
            wordsLanguage = settings.wordsLanguage,
            themeMode = settings.themeMode,
            compactDensity = settings.compactDensity,
            hapticsEnabled = settings.hapticsEnabled,
            keepScreenAwake = settings.keepScreenAwake,
            confirmBeforeClear = settings.confirmBeforeClear,
            autoDetectShift = settings.autoDetectShift,
            defaultGstPercent = settings.defaultGstPercent,
            shopName = settings.shopName,
            backupReminderDays = settings.backupReminderDays,
        )
    }
}

data class BackupBundle(
    val cashCounts: List<CashCountRecord>,
    val calculations: List<CalculationRecord>,
    val drawerTemplates: List<DrawerTemplate> = emptyList(),
    val schemaVersion: Int = BackupCodec.SCHEMA_VERSION,
    val exportedAtMillis: Long = 0L,
    val portableSettings: PortableSettings? = null,
    val draftCounts: Map<String, BigInteger>? = null,
    val isEncrypted: Boolean = false,
)

sealed interface BackupEncodeResult {
    data class Success(
        val jsonContent: String,
        val byteSize: Int,
        val isEncrypted: Boolean = false,
    ) : BackupEncodeResult

    data class Error(val message: String) : BackupEncodeResult
}

sealed interface BackupImportResult {
    data class Success(val bundle: BackupBundle) : BackupImportResult
    data object PassphraseRequired : BackupImportResult
    data class Error(val message: String) : BackupImportResult
}

/**
 * Versioned `.caisse` backup codec (Caisse v3.0.0):
 * - Schema v3: Passphrase-protected AES-256-GCM + PBKDF2-HMAC-SHA512 (120,000 iterations, AAD).
 * - Schema v2: Plain JSON with SHA-256 integrity check (slips + digital settlements, calculator history,
 *   drawer templates, portable preferences, and active draft).
 * - Legacy schema v1 backups are cleanly retired in Caisse v3.0.0 (`MIN_SUPPORTED_SCHEMA_VERSION = 2`).
 * - All sensitive buffers (derived keys, salts, IVs, plaintext bytes) are zeroized in `finally` blocks
 *   via [SensitiveBuffer].
 */
object BackupCodec {

    const val FORMAT_ID = "caisse-backup"
    const val MIN_SUPPORTED_SCHEMA_VERSION = 2
    const val SCHEMA_VERSION = 2
    const val ENCRYPTED_SCHEMA_VERSION = 3
    const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    const val MAX_RECORDS_PER_TABLE = 10_000
    const val MAX_DRAWER_TEMPLATES = 200
    const val PBKDF2_ITERATIONS = 120_000
    const val MIN_PASSPHRASE_LENGTH = 6
    private const val MIN_DECODE_ITERATIONS = 10_000
    private const val MAX_DECODE_ITERATIONS = 1_000_000
    private const val SALT_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val DERIVED_KEY_BYTES = 32
    private const val KDF_NAME = "PBKDF2-HMAC-SHA512"
    private const val CIPHER_NAME = "AES-256-GCM"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private val VALID_THEME_MODES = setOf("SYSTEM", "LIGHT", "DARK")

    private val secureRandom = SecureRandom()

    private val fileStampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
    }

    fun suggestedFileName(
        nowMillis: Long = System.currentTimeMillis(),
        encrypted: Boolean = false,
    ): String {
        val stamp = (fileStampFormat.get() ?: SimpleDateFormat("yyyyMMdd_HHmm", Locale.US))
            .format(Date(nowMillis))
        val suffix = if (encrypted) "_encrypted" else ""
        return "caisse_backup_${stamp}${suffix}.caisse"
    }

    fun encodeChecked(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        portableSettings: PortableSettings? = null,
        draftCounts: Map<String, BigInteger>? = null,
        drawerTemplates: List<DrawerTemplate> = emptyList(),
    ): BackupEncodeResult {
        if (cashCounts.size > MAX_RECORDS_PER_TABLE ||
            calculations.size > MAX_RECORDS_PER_TABLE ||
            drawerTemplates.size > MAX_DRAWER_TEMPLATES
        ) {
            return BackupEncodeResult.Error(
                "Backup exceeds maximum record limit ($MAX_RECORDS_PER_TABLE per table).",
            )
        }

        val payloadJson = buildPayloadJson(
            cashCounts = cashCounts,
            calculations = calculations,
            drawerTemplates = drawerTemplates,
            portableSettings = portableSettings,
            draftCounts = draftCounts,
        )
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
        return BackupEncodeResult.Success(
            jsonContent = envelope,
            byteSize = byteSize,
            isEncrypted = false,
        )
    }

    fun encodeEncryptedChecked(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        passphrase: CharArray,
        exportedAtMillis: Long = System.currentTimeMillis(),
        portableSettings: PortableSettings? = null,
        draftCounts: Map<String, BigInteger>? = null,
        drawerTemplates: List<DrawerTemplate> = emptyList(),
        iterations: Int = PBKDF2_ITERATIONS,
    ): BackupEncodeResult {
        if (passphrase.size < MIN_PASSPHRASE_LENGTH) {
            return BackupEncodeResult.Error(
                "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters.",
            )
        }
        if (cashCounts.size > MAX_RECORDS_PER_TABLE ||
            calculations.size > MAX_RECORDS_PER_TABLE ||
            drawerTemplates.size > MAX_DRAWER_TEMPLATES
        ) {
            return BackupEncodeResult.Error(
                "Backup exceeds maximum record limit ($MAX_RECORDS_PER_TABLE per table).",
            )
        }
        val safeIterations = iterations.coerceIn(MIN_DECODE_ITERATIONS, MAX_DECODE_ITERATIONS)
        val payloadJson = buildPayloadJson(
            cashCounts = cashCounts,
            calculations = calculations,
            drawerTemplates = drawerTemplates,
            portableSettings = portableSettings,
            draftCounts = draftCounts,
        )

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val plainBytes = payloadJson.toByteArray(Charsets.UTF_8)
        val derivedKey = deriveAes256Key(passphrase, salt, safeIterations)

        val ciphertext = try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(derivedKey, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(buildV3Aad(safeIterations))
            cipher.doFinal(plainBytes)
        } catch (_: Exception) {
            return BackupEncodeResult.Error("Could not protect backup payload safely.")
        } finally {
            SensitiveBuffer.wipe(derivedKey)
            SensitiveBuffer.wipe(plainBytes)
        }

        val envelope = try {
            JSONObject()
                .put("format", FORMAT_ID)
                .put("schemaVersion", ENCRYPTED_SCHEMA_VERSION)
                .put("exportedAt", exportedAtMillis)
                .put("cipher", CIPHER_NAME)
                .put("kdf", KDF_NAME)
                .put("iterations", safeIterations)
                .put("salt", bytesToBase64(salt))
                .put("iv", bytesToBase64(iv))
                .put("ciphertext", bytesToBase64(ciphertext))
                .toString(2)
        } finally {
            SensitiveBuffer.wipe(salt)
            SensitiveBuffer.wipe(iv)
            SensitiveBuffer.wipe(ciphertext)
        }

        val byteSize = envelope.toByteArray(Charsets.UTF_8).size
        if (byteSize > MAX_BACKUP_BYTES) {
            return BackupEncodeResult.Error("Backup exceeds the 10 MB safety limit.")
        }
        return BackupEncodeResult.Success(
            jsonContent = envelope,
            byteSize = byteSize,
            isEncrypted = true,
        )
    }

    fun encode(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        exportedAtMillis: Long = System.currentTimeMillis(),
        portableSettings: PortableSettings? = null,
        draftCounts: Map<String, BigInteger>? = null,
        drawerTemplates: List<DrawerTemplate> = emptyList(),
    ): String = when (
        val res = encodeChecked(
            cashCounts = cashCounts,
            calculations = calculations,
            exportedAtMillis = exportedAtMillis,
            portableSettings = portableSettings,
            draftCounts = draftCounts,
            drawerTemplates = drawerTemplates,
        )
    ) {
        is BackupEncodeResult.Success -> res.jsonContent
        is BackupEncodeResult.Error -> throw IllegalArgumentException(res.message)
    }

    fun decode(rawBytes: ByteArray, passphrase: CharArray? = null): BackupImportResult {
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
        if (schemaVersion == 1) {
            return BackupImportResult.Error(
                "Legacy v1 backup files were retired in Caisse v3.0.0. Re-export using v2 or passphrase-protected v3 backup.",
            )
        }
        if (schemaVersion !in MIN_SUPPORTED_SCHEMA_VERSION..ENCRYPTED_SCHEMA_VERSION) {
            return BackupImportResult.Error("Unsupported backup version ($schemaVersion).")
        }

        val exportedAt = root.optLong("exportedAt", 0L).coerceAtLeast(0L)

        if (schemaVersion == ENCRYPTED_SCHEMA_VERSION) {
            return decodeEncryptedV3(root, exportedAt, passphrase)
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

        return parseValidatedPayload(
            payloadRaw = payloadRaw,
            schemaVersion = schemaVersion,
            exportedAt = exportedAt,
            isEncrypted = false,
        )
    }

    private fun decodeEncryptedV3(
        root: JSONObject,
        exportedAt: Long,
        passphrase: CharArray?,
    ): BackupImportResult {
        val cipherName = root.optString("cipher", "")
        val kdfName = root.optString("kdf", "")
        val iterations = root.optInt("iterations", -1)
        val saltB64 = root.optString("salt", "")
        val ivB64 = root.optString("iv", "")
        val ctB64 = root.optString("ciphertext", "")

        if (cipherName != CIPHER_NAME || kdfName != KDF_NAME) {
            return BackupImportResult.Error("Unsupported backup protection algorithm.")
        }
        if (iterations !in MIN_DECODE_ITERATIONS..MAX_DECODE_ITERATIONS) {
            return BackupImportResult.Error("Backup key parameters are invalid.")
        }
        if (saltB64.isEmpty() || ivB64.isEmpty() || ctB64.isEmpty()) {
            return BackupImportResult.Error("Protected backup is missing required fields.")
        }

        if (passphrase == null || passphrase.isEmpty()) {
            return BackupImportResult.PassphraseRequired
        }

        val salt = base64ToBytesOrNull(saltB64)
            ?: return BackupImportResult.Error("Protected backup salt is malformed.")
        val iv = base64ToBytesOrNull(ivB64)
            ?: return BackupImportResult.Error("Protected backup header is malformed.")
        val ciphertext = base64ToBytesOrNull(ctB64)
            ?: return BackupImportResult.Error("Protected backup payload is malformed.")

        if (salt.size != SALT_BYTES || iv.size != GCM_IV_BYTES || ciphertext.size <= (GCM_TAG_BITS / 8)) {
            SensitiveBuffer.wipe(salt)
            SensitiveBuffer.wipe(iv)
            SensitiveBuffer.wipe(ciphertext)
            return BackupImportResult.Error("Protected backup metadata lengths are invalid.")
        }

        val derivedKey = deriveAes256Key(passphrase, salt, iterations)
        val plainBytes = try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(derivedKey, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(buildV3Aad(iterations))
            cipher.doFinal(ciphertext)
        } catch (_: Exception) {
            return BackupImportResult.Error("Incorrect passphrase or tampered backup file.")
        } finally {
            SensitiveBuffer.wipe(derivedKey)
            SensitiveBuffer.wipe(salt)
            SensitiveBuffer.wipe(iv)
            SensitiveBuffer.wipe(ciphertext)
        }

        return try {
            val payloadRaw = String(plainBytes, Charsets.UTF_8)
            parseValidatedPayload(
                payloadRaw = payloadRaw,
                schemaVersion = ENCRYPTED_SCHEMA_VERSION,
                exportedAt = exportedAt,
                isEncrypted = true,
            )
        } finally {
            SensitiveBuffer.wipe(plainBytes)
        }
    }

    private fun buildPayloadJson(
        cashCounts: List<CashCountRecord>,
        calculations: List<CalculationRecord>,
        drawerTemplates: List<DrawerTemplate>,
        portableSettings: PortableSettings?,
        draftCounts: Map<String, BigInteger>?,
    ): String {
        val countsArray = JSONArray()
        for (rec in cashCounts) {
            val countsObj = JSONObject()
            rec.counts.entries.sortedBy { it.key }.forEach { (denomId, qty) ->
                if (qty.signum() > 0) {
                    countsObj.put(denomId, qty.toString())
                }
            }
            val recordJson = JSONObject()
                .put("currencyCode", rec.currencyCode)
                .put("counts", countsObj)
                .put("flowType", rec.flowType.name)
                .put("shiftTag", rec.shiftTag.take(40))
                .put("partyName", rec.partyName.take(60))
                .put("remark", rec.remark.take(120))
                .put("timestamp", rec.timestamp)
                .put("upiAmount", rec.upiAmount.coerceAtLeast(BigInteger.ZERO).toString())
                .put("cardAmount", rec.cardAmount.coerceAtLeast(BigInteger.ZERO).toString())
                .put("bankAmount", rec.bankAmount.coerceAtLeast(BigInteger.ZERO).toString())
                .put("drawerName", rec.drawerName.take(48).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME })
            if (rec.expectedAmount != null) {
                recordJson.put("expectedAmount", rec.expectedAmount.coerceAtLeast(BigInteger.ZERO).toString())
            }
            countsArray.put(recordJson)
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

        val templatesArray = JSONArray()
        for (tpl in drawerTemplates) {
            val countsObj = JSONObject()
            tpl.counts.entries.sortedBy { it.key }.forEach { (denomId, qty) ->
                if (qty.signum() > 0) {
                    countsObj.put(denomId, qty.toString())
                }
            }
            templatesArray.put(
                JSONObject()
                    .put("name", tpl.name.take(64))
                    .put("drawerName", tpl.drawerName.take(48).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME })
                    .put("counts", countsObj)
                    .put("updatedAtMillis", tpl.updatedAtMillis),
            )
        }

        val payloadObj = JSONObject()
            .put("cashCounts", countsArray)
            .put("calculations", calcsArray)
            .put("drawerTemplates", templatesArray)

        if (portableSettings != null) {
            val normalizedTheme = if (portableSettings.themeMode in VALID_THEME_MODES) {
                portableSettings.themeMode
            } else {
                "SYSTEM"
            }
            payloadObj.put(
                "settings",
                JSONObject()
                    .put("currencyCode", Currencies.byCode(portableSettings.currencyCode).code)
                    .put("showCoins", portableSettings.showCoins)
                    .put("wordsLanguage", portableSettings.wordsLanguage.name)
                    .put("themeMode", normalizedTheme)
                    .put("compactDensity", portableSettings.compactDensity)
                    .put("hapticsEnabled", portableSettings.hapticsEnabled)
                    .put("keepScreenAwake", portableSettings.keepScreenAwake)
                    .put("confirmBeforeClear", portableSettings.confirmBeforeClear)
                    .put("autoDetectShift", portableSettings.autoDetectShift)
                    .put("defaultGstPercent", portableSettings.defaultGstPercent)
                    .put("shopName", portableSettings.shopName.take(60))
                    .put("backupReminderDays", portableSettings.backupReminderDays),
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

        return payloadObj.toString()
    }

    private fun parseValidatedPayload(
        payloadRaw: String,
        schemaVersion: Int,
        exportedAt: Long,
        isEncrypted: Boolean,
    ): BackupImportResult {
        val payloadObj = runCatching { JSONObject(payloadRaw) }.getOrElse {
            return BackupImportResult.Error("Backup payload is corrupted.")
        }

        val countsJson = payloadObj.optJSONArray("cashCounts") ?: JSONArray()
        val calcsJson = payloadObj.optJSONArray("calculations") ?: JSONArray()
        val templatesJson = payloadObj.optJSONArray("drawerTemplates") ?: JSONArray()
        if (countsJson.length() > MAX_RECORDS_PER_TABLE ||
            calcsJson.length() > MAX_RECORDS_PER_TABLE ||
            templatesJson.length() > MAX_DRAWER_TEMPLATES
        ) {
            return BackupImportResult.Error("Backup exceeds maximum record limit ($MAX_RECORDS_PER_TABLE).")
        }

        val parsedCounts = ArrayList<CashCountRecord>(countsJson.length())
        for (i in 0 until countsJson.length()) {
            val item = countsJson.optJSONObject(i) ?: continue
            val countsObj = item.optJSONObject("counts") ?: continue
            val recCurrency = Currencies.byCode(item.optString("currencyCode", "INR"))
            val countsMap = parseDenominationCounts(countsObj, recCurrency)
            val upiRaw = item.optString("upiAmount", "0").trim()
            val cardRaw = item.optString("cardAmount", "0").trim()
            val bankRaw = item.optString("bankAmount", "0").trim()
            if (!isValidBackupAmount(upiRaw) || !isValidBackupAmount(cardRaw) || !isValidBackupAmount(bankRaw)) {
                return BackupImportResult.Error("Backup contains an invalid amount value.")
            }
            val upi = CountCodec.parseNonNegativeBigInt(upiRaw)
            val card = CountCodec.parseNonNegativeBigInt(cardRaw)
            val bank = CountCodec.parseNonNegativeBigInt(bankRaw)
            if (countsMap.isEmpty() && upi.signum() == 0 && card.signum() == 0 && bank.signum() == 0) continue

            val (cashTotal, totalPieces) = CountCodec.computeTotals(countsMap)
            val shiftTotal = cashTotal.add(upi).add(card).add(bank)

            val flowType = runCatching {
                CashFlowType.valueOf(item.optString("flowType", CashFlowType.CASH_IN.name))
            }.getOrDefault(CashFlowType.CASH_IN)
            val timestamp = item.optLong("timestamp", System.currentTimeMillis())
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            val drawerName = sanitizeSingleLine(
                item.optString("drawerName", CashCountRecord.DEFAULT_DRAWER_NAME),
                48,
            ).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME }

            val expectedRaw = item.optString("expectedAmount", "").trim()
            if (expectedRaw.isNotEmpty() && !isValidBackupAmount(expectedRaw)) {
                return BackupImportResult.Error("Backup contains an invalid expected cash value.")
            }
            val expectedAmount = if (expectedRaw.isNotEmpty()) {
                CountCodec.parseNonNegativeBigInt(expectedRaw)
            } else {
                null
            }

            parsedCounts.add(
                CashCountRecord(
                    id = 0L,
                    currencyCode = recCurrency.code,
                    counts = countsMap,
                    cashTotal = cashTotal,
                    grandTotal = shiftTotal,
                    totalPieces = totalPieces,
                    flowType = flowType,
                    shiftTag = sanitizeSingleLine(item.optString("shiftTag", ""), 40),
                    partyName = sanitizeSingleLine(item.optString("partyName", ""), 60),
                    remark = sanitizeSingleLine(item.optString("remark", ""), 120),
                    timestamp = timestamp,
                    upiAmount = upi,
                    cardAmount = card,
                    bankAmount = bank,
                    drawerName = drawerName,
                    expectedAmount = expectedAmount,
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

        val parsedTemplates = ArrayList<DrawerTemplate>(templatesJson.length())
        for (i in 0 until templatesJson.length()) {
            val item = templatesJson.optJSONObject(i) ?: continue
            val name = sanitizeSingleLine(item.optString("name", ""), 64)
            val countsObj = item.optJSONObject("counts") ?: continue
            val countsMap = parseDenominationCounts(countsObj, null)
            if (name.isEmpty() || countsMap.isEmpty()) continue
            val (total, pieces) = CountCodec.computeTotals(countsMap)
            val drawerName = sanitizeSingleLine(
                item.optString("drawerName", CashCountRecord.DEFAULT_DRAWER_NAME),
                48,
            ).ifBlank { CashCountRecord.DEFAULT_DRAWER_NAME }
            val updatedAt = item.optLong("updatedAtMillis", System.currentTimeMillis())
                .takeIf { it > 0L } ?: System.currentTimeMillis()
            parsedTemplates.add(
                DrawerTemplate(
                    id = 0L,
                    name = name,
                    drawerName = drawerName,
                    counts = countsMap,
                    totalAmount = total,
                    totalPieces = pieces,
                    updatedAtMillis = updatedAt,
                ),
            )
        }

        val parsedSettings = payloadObj.optJSONObject("settings")?.let { s ->
            val resolvedCurrency = Currencies.byCode(s.optString("currencyCode", "INR")).code
            val rawLang = s.optString("wordsLanguage", WordsLanguage.EN_IN.name)
            val lang = runCatching { WordsLanguage.valueOf(rawLang) }.getOrDefault(WordsLanguage.EN_IN)
            val rawTheme = s.optString("themeMode", "SYSTEM")
            val theme = if (rawTheme in VALID_THEME_MODES) rawTheme else "SYSTEM"
            val rawGst = s.optInt("defaultGstPercent", 18)
            val gst = if (rawGst in UserSettings.SUPPORTED_GST_RATES) rawGst else 18
            val rawReminder = s.optInt("backupReminderDays", 0)
            val reminder = if (rawReminder in UserSettings.SUPPORTED_REMINDER_DAYS) rawReminder else 0
            PortableSettings(
                currencyCode = resolvedCurrency,
                showCoins = s.optBoolean("showCoins", true),
                wordsLanguage = lang,
                themeMode = theme,
                compactDensity = s.optBoolean("compactDensity", false),
                hapticsEnabled = s.optBoolean("hapticsEnabled", true),
                keepScreenAwake = s.optBoolean("keepScreenAwake", false),
                confirmBeforeClear = s.optBoolean("confirmBeforeClear", true),
                autoDetectShift = s.optBoolean("autoDetectShift", true),
                defaultGstPercent = gst,
                shopName = sanitizeSingleLine(s.optString("shopName", ""), 60),
                backupReminderDays = reminder,
            )
        }

        val parsedDraft = payloadObj.optJSONObject("draftCounts")
            ?.let { parseDenominationCounts(it, null) }
            ?.takeIf { it.isNotEmpty() }

        return BackupImportResult.Success(
            BackupBundle(
                cashCounts = parsedCounts,
                calculations = parsedCalcs,
                drawerTemplates = parsedTemplates,
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAt,
                portableSettings = parsedSettings,
                draftCounts = parsedDraft,
                isEncrypted = isEncrypted,
            ),
        )
    }

    internal fun deriveAes256Key(
        passphrase: CharArray,
        salt: ByteArray,
        iterations: Int,
    ): ByteArray {
        val passwordBytes = String(passphrase).toByteArray(Charsets.UTF_8)
        val mac = Mac.getInstance("HmacSHA512")
        val keySpec = SecretKeySpec(passwordBytes, "HmacSHA512")
        val saltPlusIndex = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, saltPlusIndex, 0, salt.size)
        saltPlusIndex[salt.size + 3] = 1
        return try {
            mac.init(keySpec)
            var u = mac.doFinal(saltPlusIndex)
            val t = u.copyOf()
            for (i in 2..iterations) {
                u = mac.doFinal(u)
                for (b in t.indices) {
                    t[b] = (t[b].toInt() xor u[b].toInt()).toByte()
                }
            }
            val derived = t.copyOfRange(0, DERIVED_KEY_BYTES)
            SensitiveBuffer.wipe(u)
            SensitiveBuffer.wipe(t)
            derived
        } finally {
            SensitiveBuffer.wipe(passwordBytes)
            SensitiveBuffer.wipe(saltPlusIndex)
        }
    }

    private fun buildV3Aad(iterations: Int): ByteArray =
        "$FORMAT_ID:v$ENCRYPTED_SCHEMA_VERSION:$CIPHER_NAME:$KDF_NAME:$iterations".toByteArray(Charsets.UTF_8)

    private fun parseDenominationCounts(
        countsObj: JSONObject,
        currency: com.cashcounter.ledger.core.model.CurrencyConfig?,
    ): Map<String, BigInteger> {
        val countsMap = LinkedHashMap<String, BigInteger>()
        val keys = countsObj.keys()
        while (keys.hasNext()) {
            val rawKey = keys.next()
            val denomId = Currencies.resolveDenominationId(rawKey, currency) ?: continue
            if (currency != null && currency.specById(denomId) == null) continue
            if (currency == null && Currencies.specByIdAny(denomId) == null) continue
            val qtyStr = countsObj.optString(rawKey, "").trim()
            if (qtyStr.isEmpty() || qtyStr.length > 24 || !qtyStr.all { it in '0'..'9' }) continue
            val qty = runCatching { BigInteger(qtyStr) }.getOrNull() ?: continue
            if (qty.signum() <= 0) continue
            countsMap[denomId] = qty
        }
        return countsMap
    }

    private fun isValidBackupAmount(raw: String): Boolean =
        raw.isNotEmpty() && raw.length <= 24 && raw.all { it in '0'..'9' }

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

    private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private fun bytesToBase64(bytes: ByteArray): String {
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
            out.append(BASE64_ALPHABET[b0 shr 2])
            out.append(BASE64_ALPHABET[((b0 and 0x03) shl 4) or (b1 shr 4)])
            out.append(if (hasB1) BASE64_ALPHABET[((b1 and 0x0F) shl 2) or (b2 shr 6)] else '=')
            out.append(if (hasB2) BASE64_ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    private fun base64ToBytesOrNull(input: String): ByteArray? {
        val clean = input.filter { !it.isWhitespace() }
        if (clean.isEmpty() || clean.length % 4 != 0) return null
        val padding = when {
            clean.endsWith("==") -> 2
            clean.endsWith("=") -> 1
            else -> 0
        }
        val out = ByteArray((clean.length / 4) * 3 - padding)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeBase64Char(clean[i])
            val c1 = decodeBase64Char(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') -2 else decodeBase64Char(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') -2 else decodeBase64Char(clean[i + 3])
            if (c0 < 0 || c1 < 0 || c2 == -1 || c3 == -1) return null
            val triple = (c0 shl 18) or (c1 shl 12) or
                ((if (c2 >= 0) c2 else 0) shl 6) or (if (c3 >= 0) c3 else 0)
            out[outIdx++] = ((triple shr 16) and 0xFF).toByte()
            if (c2 >= 0 && outIdx < out.size) out[outIdx++] = ((triple shr 8) and 0xFF).toByte()
            if (c3 >= 0 && outIdx < out.size) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }

    private fun decodeBase64Char(ch: Char): Int = when (ch) {
        in 'A'..'Z' -> ch.code - 'A'.code
        in 'a'..'z' -> ch.code - 'a'.code + 26
        in '0'..'9' -> ch.code - '0'.code + 52
        '+' -> 62
        '/' -> 63
        else -> -1
    }
}
