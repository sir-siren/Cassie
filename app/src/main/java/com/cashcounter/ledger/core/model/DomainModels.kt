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
    val displayName: String = unitName,
    val singularUnitName: String = unitName.removeSuffix("s"),
    val coinsSubtitle: String = "",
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
        displayName = "Indian Rupee",
        singularUnitName = "Rupee",
        unitName = "Rupees",
        useIndianGrouping = true,
        coinsSubtitle = "₹20 down to ₹1",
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

    /** Active United States Dollar ($ USD) banknotes and $1 coin. */
    val USD = CurrencyConfig(
        code = "USD",
        symbol = "$",
        displayName = "US Dollar",
        singularUnitName = "Dollar",
        unitName = "Dollars",
        useIndianGrouping = false,
        coinsSubtitle = "$1 coin",
        denominations = listOf(
            DenominationSpec(id = "N100", value = 100L, isCoin = false),
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "N2", value = 2L, isCoin = false),
            DenominationSpec(id = "N1", value = 1L, isCoin = false),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
        ),
    )

    /** Active British Pound Sterling (£ GBP) banknotes and whole-pound coins. */
    val GBP = CurrencyConfig(
        code = "GBP",
        symbol = "£",
        displayName = "British Pound",
        singularUnitName = "Pound",
        unitName = "Pounds",
        useIndianGrouping = false,
        coinsSubtitle = "£2 & £1 coins",
        denominations = listOf(
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "C2", value = 2L, isCoin = true),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
        ),
    )

    /** Active Euro (€ EUR) banknotes and whole-euro coins. */
    val EUR = CurrencyConfig(
        code = "EUR",
        symbol = "€",
        displayName = "Euro",
        singularUnitName = "Euro",
        unitName = "Euros",
        useIndianGrouping = false,
        coinsSubtitle = "€2 & €1 coins",
        denominations = listOf(
            DenominationSpec(id = "N500", value = 500L, isCoin = false),
            DenominationSpec(id = "N200", value = 200L, isCoin = false),
            DenominationSpec(id = "N100", value = 100L, isCoin = false),
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "C2", value = 2L, isCoin = true),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
        ),
    )

    val all: List<CurrencyConfig> = listOf(INR, USD, GBP, EUR)

    private val byCodeMap: Map<String, CurrencyConfig> = all.associateBy { it.code }

    private val allSpecsById: Map<String, DenominationSpec> = LinkedHashMap<String, DenominationSpec>().apply {
        for (currency in all) {
            for (spec in currency.denominations) {
                putIfAbsent(spec.id, spec)
            }
        }
    }

    fun byCode(code: String = "INR"): CurrencyConfig =
        byCodeMap[code.trim().uppercase()] ?: INR

    /** Resolves any supported note/coin ID across INR, USD, GBP, and EUR. */
    fun specByIdAny(id: String): DenominationSpec? = allSpecsById[id]

    /** Maps legacy numeric denomination keys ("500", "20", "5") or modern IDs ("N500", "N5", "C1") to stable IDs. */
    fun resolveDenominationId(rawKey: String, currency: CurrencyConfig? = null): String? {
        if (currency?.specById(rawKey) != null) return rawKey
        if (allSpecsById.containsKey(rawKey)) return rawKey
        val legacyValue = rawKey.toLongOrNull() ?: return null
        if (currency != null) {
            currency.denominations.firstOrNull { it.value == legacyValue }?.let { return it.id }
        }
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
    EN_INTL("English (International)", "International"),
    HI("हिन्दी (Hindi)", "हिन्दी"),
    ML("മലയാളം (Malayalam)", "മലയാളം"),
    TA("தமிழ் (Tamil)", "தமிழ்");

    /** Indian languages use Lakh/Crore (2,2,3) grouping; International English uses 3-digit Million/Billion grouping. */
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
        val selectable: List<ShiftTag> = listOf(MORNING, EVENING)

        fun fromLabel(raw: String): ShiftTag =
            entries.firstOrNull { it.label.equals(raw.trim(), ignoreCase = true) } ?: NONE

        fun detectForHour(hourOfDay: Int): ShiftTag =
            if (hourOfDay in 5..13) MORNING else EVENING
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
    val upiAmount: BigInteger = BigInteger.ZERO,
    val cardAmount: BigInteger = BigInteger.ZERO,
    val bankAmount: BigInteger = BigInteger.ZERO,
    val drawerName: String = DEFAULT_DRAWER_NAME,
) {
    val digitalTotal: BigInteger
        get() = upiAmount.add(cardAmount).add(bankAmount)

    val shiftGrandTotal: BigInteger
        get() = cashTotal.add(digitalTotal)

    val hasDigitalSettlement: Boolean
        get() = digitalTotal.signum() > 0

    companion object {
        const val DEFAULT_DRAWER_NAME = "Main Counter"
    }
}

data class DrawerTemplate(
    val id: Long = 0L,
    val name: String,
    val drawerName: String = CashCountRecord.DEFAULT_DRAWER_NAME,
    val counts: Map<String, BigInteger> = emptyMap(),
    val totalAmount: BigInteger = BigInteger.ZERO,
    val totalPieces: BigInteger = BigInteger.ZERO,
    val updatedAtMillis: Long = System.currentTimeMillis(),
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
    val upiTotal: BigInteger = BigInteger.ZERO,
    val cardTotal: BigInteger = BigInteger.ZERO,
    val bankTotal: BigInteger = BigInteger.ZERO,
) {
    val net: BigInteger get() = cashIn.subtract(cashOut)
    val digitalTotal: BigInteger get() = upiTotal.add(cardTotal).add(bankTotal)
    val combinedInflow: BigInteger get() = cashIn.add(digitalTotal)
}

data class UserSettings(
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
    val lastBackupTimestampMillis: Long = 0L,
    val privacyScreenEnabled: Boolean = false,
    val appLockEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
) {
    val currency: CurrencyConfig get() = Currencies.byCode(currencyCode)

    /** Indian 2,2,3 digit grouping applies only when INR is active with an Indian numbering language. */
    val effectiveUseIndianGrouping: Boolean
        get() = currency.useIndianGrouping && wordsLanguage.usesIndianGrouping

    companion object {
        val SUPPORTED_GST_RATES: List<Int> = listOf(5, 12, 18, 28)
        val SUPPORTED_REMINDER_DAYS: List<Int> = listOf(0, 7, 30)
    }
}

data class DraftSnapshot(
    val counts: Map<String, BigInteger> = emptyMap(),
)

data class CsvExportPayload(
    val recordCount: Int,
    val csvContent: String,
    val suggestedFileName: String,
)
