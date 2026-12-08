package com.cashcounter.ledger.core.model

import java.math.BigInteger

// Compose stability for all types in this package is declared in compose_compiler_config.conf,
// keeping domain models completely free of Jetpack Compose or Android UI dependencies.

data class DenominationSpec(
    val id: String,
    val value: Long,
    val isCoin: Boolean = false,
    val label: String = value.toString(),
) {
    val displayKind: String get() = if (isCoin) "Coin" else "Note"
}

data class CurrencyConfig(
    val code: String,
    val symbol: String,
    val unitName: String,
    val useIndianGrouping: Boolean,
    val denominations: List<DenominationSpec>,
) {
    val notes: List<DenominationSpec> = denominations.filterNot { it.isCoin }
    val coins: List<DenominationSpec> = denominations.filter { it.isCoin }
    private val byId: Map<String, DenominationSpec> = denominations.associateBy { it.id }

    fun specById(id: String): DenominationSpec? = byId[id]
}

object Currencies {
    /**
     * Active Indian Rupee (₹ INR) circulation banknotes and coins.
     * ₹20 and ₹10 exist in both note and coin form, so distinct stable IDs ("N20" vs "C20")
     * keep counts unambiguous across persistence, receipts, and backups.
     */
    val INR = CurrencyConfig(
        code = "INR",
        symbol = "₹",
        unitName = "Rupees",
        useIndianGrouping = true,
        denominations = listOf(
            DenominationSpec(id = "N500", value = 500L, isCoin = false),
            DenominationSpec(id = "N200", value = 200L, isCoin = false),
            DenominationSpec(id = "N100", value = 100L, isCoin = false),
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "C20", value = 20L, isCoin = true),
            DenominationSpec(id = "C10", value = 10L, isCoin = true),
            DenominationSpec(id = "C5", value = 5L, isCoin = true),
            DenominationSpec(id = "C2", value = 2L, isCoin = true),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
        ),
    )

    val all: List<CurrencyConfig> = listOf(INR)

    fun byCode(@Suppress("UNUSED_PARAMETER") code: String = "INR"): CurrencyConfig = INR

    /** Maps legacy numeric denomination keys ("500", "20", "5") to stable IDs ("N500", "N20", "C5"). */
    fun resolveDenominationId(rawKey: String): String? {
        if (INR.specById(rawKey) != null) return rawKey
        val legacyValue = rawKey.toLongOrNull() ?: return null
        return when (legacyValue) {
            500L -> "N500"
            200L -> "N200"
            100L -> "N100"
            50L -> "N50"
            20L -> "N20"
            10L -> "N10"
            5L -> "C5"
            2L -> "C2"
            1L -> "C1"
            else -> null
        }
    }
}

enum class WordsLanguage(val displayName: String, val shortLabel: String) {
    EN_IN("English (Indian)", "English (IN)"),
    EN_INTL("English (International · US)", "International"),
    HI("हिन्दी (Hindi)", "हिन्दी"),
    ML("മലയാളം (Malayalam)", "മലയാളം"),
    TA("தமிழ் (Tamil)", "தமிழ்");

    /** Indian languages use Lakh/Crore (2,2,3) grouping; International English uses American 3-digit Million/Billion grouping. */
    val usesIndianGrouping: Boolean get() = this != EN_INTL
}

enum class CashFlowType(val label: String) {
    CASH_IN("Cash In"),
    CASH_OUT("Cash Out"),
    COUNT_ONLY("Count"),
}

enum class ShiftTag(val label: String) {
    NONE(""),
    MORNING("Morning Shift"),
    EVENING("Evening Shift"),
    BANK_DEPOSIT("Bank Deposit"),
    PETTY_CASH("Petty Cash");

    companion object {
        val selectable: List<ShiftTag> = listOf(MORNING, EVENING, BANK_DEPOSIT, PETTY_CASH)

        fun fromLabel(raw: String): ShiftTag =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: NONE
    }
}

enum class TillVarianceStatus(val label: String) {
    NONE(""),
    EXACT_MATCH("Exact Match"),
    EXCESS("Excess"),
    SHORTAGE("Shortage"),
}

data class CashCountRecord(
    val id: Long = 0L,
    val currencyCode: String = "INR",
    val counts: Map<String, BigInteger> = emptyMap(),
    val cashTotal: BigInteger = BigInteger.ZERO,
    val grandTotal: BigInteger = BigInteger.ZERO,
    val totalPieces: BigInteger = BigInteger.ZERO,
    val flowType: CashFlowType = CashFlowType.CASH_IN,
    val shiftTag: String = "",
    val partyName: String = "",
    val remark: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

data class CalculationRecord(
    val id: Long = 0L,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class FlowPeriodSummary(
    val cashIn: BigInteger = BigInteger.ZERO,
    val cashOut: BigInteger = BigInteger.ZERO,
    val slipCount: Int = 0,
) {
    val net: BigInteger get() = cashIn.subtract(cashOut)
}

enum class HapticIntensity(val label: String, val scale: Float) {
    LIGHT("Light", 0.55f),
    MEDIUM("Medium", 0.85f),
    STRONG("Strong", 1.0f),
}

data class UserSettings(
    val showCoins: Boolean = true,
    val wordsLanguage: WordsLanguage = WordsLanguage.EN_IN,
    val themeMode: String = "SYSTEM",
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: HapticIntensity = HapticIntensity.MEDIUM,
    val privacyScreenEnabled: Boolean = false,
    val appLockEnabled: Boolean = false,
    val autoClearClipboard: Boolean = false,
    val onboardingCompleted: Boolean = false,
)

data class DraftSnapshot(
    val counts: Map<String, BigInteger> = emptyMap(),
)

data class CsvExportPayload(
    val recordCount: Int,
    val csvContent: String,
    val suggestedFileName: String,
)
