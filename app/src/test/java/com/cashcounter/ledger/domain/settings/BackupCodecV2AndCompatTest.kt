package com.cashcounter.ledger.domain.settings

import com.cashcounter.ledger.core.model.CalculationRecord
import com.cashcounter.ledger.core.model.CashCountRecord
import com.cashcounter.ledger.core.model.CashFlowType
import com.cashcounter.ledger.core.model.UserSettings
import com.cashcounter.ledger.core.model.WordsLanguage
import com.cashcounter.ledger.domain.settings.backup.BackupCodec
import com.cashcounter.ledger.domain.settings.backup.BackupEncodeResult
import com.cashcounter.ledger.domain.settings.backup.BackupImportResult
import com.cashcounter.ledger.domain.settings.backup.PortableSettings
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigInteger
import java.security.MessageDigest
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupCodecV2AndCompatTest {

    @Test
    fun encodeCheckedAndDecode_schemaV2PreservesSlipsCalcsPortableSettingsAndDraft() {
        val slip = CashCountRecord(
            id = 42L,
            counts = mapOf("N500" to BigInteger("123456789012"), "C5" to BigInteger.valueOf(6)),
            cashTotal = BigInteger("61728394506030"),
            grandTotal = BigInteger("61728394506030"),
            totalPieces = BigInteger("123456789018"),
            flowType = CashFlowType.CASH_OUT,
            shiftTag = "Closing Shift",
            partyName = "Apex Wholesale",
            remark = "Evening deposit",
            timestamp = 1_760_000_000_000L,
        )
        val calc = CalculationRecord(
            id = 9L,
            expression = "500*12+18%",
            result = "7080",
            timestamp = 1_760_000_120_000L,
        )
        val userSettings = UserSettings(
            showCoins = false,
            wordsLanguage = WordsLanguage.ML,
            themeMode = "DARK",
            hapticsEnabled = false,
            privacyScreenEnabled = true,
            appLockEnabled = true,
            onboardingCompleted = true,
        )
        val portable = PortableSettings.fromUserSettings(userSettings)
        val draft = mapOf("N200" to BigInteger.valueOf(7), "C10" to BigInteger.valueOf(2))

        val encodeResult = BackupCodec.encodeChecked(
            cashCounts = listOf(slip),
            calculations = listOf(calc),
            exportedAtMillis = 1_760_000_200_000L,
            portableSettings = portable,
            draftCounts = draft,
        )

        assertTrue(encodeResult is BackupEncodeResult.Success)
        val json = (encodeResult as BackupEncodeResult.Success).jsonContent
        // Device-bound security toggles must never appear in backup files
        assertFalse(json.contains("appLockEnabled"))
        assertFalse(json.contains("privacyScreenEnabled"))
        assertFalse(json.contains("onboardingCompleted"))

        val decoded = BackupCodec.decode(json.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val bundle = (decoded as BackupImportResult.Success).bundle

        assertEquals(BackupCodec.SCHEMA_VERSION, bundle.schemaVersion)
        assertEquals(1_760_000_200_000L, bundle.exportedAtMillis)
        assertEquals(1, bundle.cashCounts.size)
        assertEquals(BigInteger("61728394506030"), bundle.cashCounts.first().grandTotal)
        assertEquals(CashFlowType.CASH_OUT, bundle.cashCounts.first().flowType)
        assertEquals("Closing Shift", bundle.cashCounts.first().shiftTag)
        assertEquals(1, bundle.calculations.size)
        assertEquals(portable, bundle.portableSettings)
        assertEquals(draft, bundle.draftCounts)
    }

    @Test
    fun decode_acceptsLegacySchemaV1PayloadWithoutSettingsOrDraft() {
        val v1Payload = JSONObject()
            .put(
                "cashCounts",
                JSONArray().put(
                    JSONObject()
                        .put("currencyCode", "INR")
                        .put("counts", JSONObject().put("N500", "4").put("N100", "3"))
                        .put("flowType", "CASH_IN")
                        .put("shiftTag", "Morning Shift")
                        .put("partyName", "Legacy Shop")
                        .put("remark", "v1 backup")
                        .put("timestamp", 1_740_000_000_000L),
                ),
            )
            .put(
                "calculations",
                JSONArray().put(
                    JSONObject()
                        .put("expression", "250+750")
                        .put("result", "1000")
                        .put("timestamp", 1_740_000_010_000L),
                ),
            )
            .toString()

        val digestHex = sha256Hex(v1Payload.toByteArray(Charsets.UTF_8))
        val v1Envelope = JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", 1)
            .put("exportedAt", 1_740_000_020_000L)
            .put("sha256", digestHex)
            .put("payload", v1Payload)
            .toString()

        val decoded = BackupCodec.decode(v1Envelope.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val bundle = (decoded as BackupImportResult.Success).bundle
        assertEquals(1, bundle.schemaVersion)
        assertEquals(1, bundle.cashCounts.size)
        assertEquals(BigInteger.valueOf(2_300L), bundle.cashCounts.first().grandTotal)
        assertEquals(1, bundle.calculations.size)
        assertNull(bundle.portableSettings)
        assertNull(bundle.draftCounts)
    }

    @Test
    fun encodeChecked_enforcesSameMaxRecordsBoundAsDecoder() {
        val tooManyCalcs = (1..(BackupCodec.MAX_RECORDS_PER_TABLE + 1)).map { idx ->
            CalculationRecord(
                id = idx.toLong(),
                expression = "$idx+1",
                result = "${idx + 1}",
                timestamp = 1_750_000_000_000L + idx,
            )
        }
        val result = BackupCodec.encodeChecked(emptyList(), tooManyCalcs)
        assertTrue(result is BackupEncodeResult.Error)
    }

    @Test
    fun decode_rejectsUnsupportedVersionsMalformedHexAndCorruptJson() {
        assertTrue(BackupCodec.decode(ByteArray(0)) is BackupImportResult.Error)
        assertTrue(BackupCodec.decode("not json".toByteArray()) is BackupImportResult.Error)

        val futureEnvelope = JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", 99)
            .put("sha256", "a".repeat(64))
            .put("payload", "{}")
            .toString()
        assertTrue(BackupCodec.decode(futureEnvelope.toByteArray()) is BackupImportResult.Error)

        val badHexEnvelope = JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", 2)
            .put("sha256", "z".repeat(64))
            .put("payload", "{}")
            .toString()
        assertTrue(BackupCodec.decode(badHexEnvelope.toByteArray()) is BackupImportResult.Error)
    }

    @Test
    fun decode_normalizesUnknownEnumsAndIgnoresUnknownDenominationIdsAndOverlongCounts() {
        val payload = JSONObject()
            .put(
                "cashCounts",
                JSONArray().put(
                    JSONObject()
                        .put("currencyCode", "INR")
                        .put(
                            "counts",
                            JSONObject()
                                .put("N500", "3")
                                .put("UNKNOWN_DENOM", "5")
                                .put("N100", "9".repeat(30)),
                        )
                        .put("flowType", "NOT_A_FLOW")
                        .put("timestamp", -50L),
                ),
            )
            .put("calculations", JSONArray())
            .put(
                "settings",
                JSONObject()
                    .put("showCoins", true)
                    .put("wordsLanguage", "UNKNOWN_LANG")
                    .put("themeMode", "NEON_INVALID")
                    .put("hapticsEnabled", true),
            )
            .toString()

        val envelope = JSONObject()
            .put("format", BackupCodec.FORMAT_ID)
            .put("schemaVersion", 2)
            .put("exportedAt", 1_750_000_000_000L)
            .put("sha256", sha256Hex(payload.toByteArray(Charsets.UTF_8)))
            .put("payload", payload)
            .toString()

        val decoded = BackupCodec.decode(envelope.toByteArray(Charsets.UTF_8))
        assertTrue(decoded is BackupImportResult.Success)
        val bundle = (decoded as BackupImportResult.Success).bundle
        val slip = bundle.cashCounts.single()
        assertEquals(BigInteger.valueOf(1_500L), slip.grandTotal)
        assertEquals(CashFlowType.CASH_IN, slip.flowType)
        assertTrue(slip.timestamp > 0L)

        val settings = bundle.portableSettings
        assertNotNull(settings)
        assertEquals(WordsLanguage.EN_IN, settings?.wordsLanguage)
        assertEquals("SYSTEM", settings?.themeMode)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(Locale.US, it) }
}
