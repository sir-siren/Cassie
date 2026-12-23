/**
 * Pure Kotlin domain models and currency denomination tables for Caisse.
 *
 * Defines `INR`, `USD`, `GBP`, and `EUR` banknotes and coins (excluding discontinued
 * `€500`) without Android or Compose imports; Compose stability is declared in
 * `compose_compiler_config.conf`.
 *
 * @module core/model/DomainModels
 * @fileoverview Define domain models and currency tables
 * @version 3.4.0
 * @since 1.0.0
 * @license MIT
 */
package com.cashcounter.ledger.core.model

import java.math.BigInteger

data class DenominationSpec(
    val id: String,
    val value: Long,
    val isCoin: Boolean = false,
    val label: String = value.toString(),
    val minorUnitValue: Long = value * 100L,
    val isRare: Boolean = false,
    val displayText: String = "",
) {
    val displayKind: String get() = if (isCoin) "Coin" else "Note"
    val isSubUnit: Boolean get() = minorUnitValue % 100L != 0L

    fun formattedBadgeLabel(currencySymbol: String): String =
        if (displayText.isNotEmpty()) displayText else "$currencySymbol$label${if (isRare) "*" else ""}"

    fun subtotalMinor(qty: BigInteger): BigInteger =
        if (qty.signum() <= 0) BigInteger.ZERO else BigInteger.valueOf(minorUnitValue).multiply(qty)
}

data class CurrencyConfig(
    val code: String,
    val symbol: String,
    val unitName: String,
    val useIndianGrouping: Boolean,
    val denominations: List<DenominationSpec>,
    val displayName: String = unitName,
    val singularUnitName: String = unitName.removeSuffix("s"),
    val subUnitSingularName: String = "Cent",
    val subUnitPluralName: String = "Cents",
    val coinsSubtitle: String = "",
    val rareNoteFootnote: String = "",
) {
    val notes: List<DenominationSpec> = denominations.filterNot { it.isCoin }
    val coins: List<DenominationSpec> = denominations.filter { it.isCoin }
    val hasRareDenominations: Boolean = denominations.any { it.isRare }
    private val byId: Map<String, DenominationSpec> = denominations.associateBy { it.id }

    fun specById(id: String): DenominationSpec? = byId[id]
}

object Currencies {
    private const val RARE_TENDER_NOTE = "*Valid legal tender, but rarely seen in everyday circulation."

    /**
     * India: Indian Rupee (₹ INR) banknotes and coins.
     * Banknotes: ₹10, ₹20, ₹50, ₹100, ₹200, ₹500
     * Coins: ₹1, ₹2, ₹5, ₹10, ₹20
     */
    val INR = CurrencyConfig(
        code = "INR",
        symbol = "₹",
        displayName = "Indian Rupee",
        singularUnitName = "Rupee",
        unitName = "Rupees",
        subUnitSingularName = "Paisa",
        subUnitPluralName = "Paise",
        useIndianGrouping = true,
        coinsSubtitle = "₹1 to ₹20",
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

    /**
     * United States: US Dollar ($ USD) banknotes and coins.
     * Banknotes: $1, $2*, $5, $10, $20, $50, $100
     * Coins: 1¢, 5¢, 10¢, 25¢, 50¢*, $1*
     */
    val USD = CurrencyConfig(
        code = "USD",
        symbol = "$",
        displayName = "US Dollar",
        singularUnitName = "Dollar",
        unitName = "Dollars",
        subUnitSingularName = "Cent",
        subUnitPluralName = "Cents",
        useIndianGrouping = false,
        coinsSubtitle = "1¢ to $1*",
        rareNoteFootnote = RARE_TENDER_NOTE,
        denominations = listOf(
            DenominationSpec(id = "N100", value = 100L, isCoin = false),
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "N2", value = 2L, isCoin = false, isRare = true),
            DenominationSpec(id = "N1", value = 1L, isCoin = false),
            DenominationSpec(id = "C1", value = 1L, isCoin = true, isRare = true),
            DenominationSpec(id = "P50", value = 0L, isCoin = true, label = "50¢", minorUnitValue = 50L, isRare = true, displayText = "50¢*"),
            DenominationSpec(id = "P25", value = 0L, isCoin = true, label = "25¢", minorUnitValue = 25L, displayText = "25¢"),
            DenominationSpec(id = "P10", value = 0L, isCoin = true, label = "10¢", minorUnitValue = 10L, displayText = "10¢"),
            DenominationSpec(id = "P5", value = 0L, isCoin = true, label = "5¢", minorUnitValue = 5L, displayText = "5¢"),
            DenominationSpec(id = "P1", value = 0L, isCoin = true, label = "1¢", minorUnitValue = 1L, displayText = "1¢"),
        ),
    )

    /**
     * United Kingdom: British Pound (£ GBP) banknotes and coins.
     * Banknotes: £5, £10, £20, £50
     * Coins: 1p, 2p, 5p, 10p, 20p, 50p, £1, £2
     */
    val GBP = CurrencyConfig(
        code = "GBP",
        symbol = "£",
        displayName = "British Pound",
        singularUnitName = "Pound",
        unitName = "Pounds",
        subUnitSingularName = "Penny",
        subUnitPluralName = "Pence",
        useIndianGrouping = false,
        coinsSubtitle = "1p to £2",
        denominations = listOf(
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "C2", value = 2L, isCoin = true),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
            DenominationSpec(id = "P50", value = 0L, isCoin = true, label = "50p", minorUnitValue = 50L, displayText = "50p"),
            DenominationSpec(id = "P20", value = 0L, isCoin = true, label = "20p", minorUnitValue = 20L, displayText = "20p"),
            DenominationSpec(id = "P10", value = 0L, isCoin = true, label = "10p", minorUnitValue = 10L, displayText = "10p"),
            DenominationSpec(id = "P5", value = 0L, isCoin = true, label = "5p", minorUnitValue = 5L, displayText = "5p"),
            DenominationSpec(id = "P2", value = 0L, isCoin = true, label = "2p", minorUnitValue = 2L, displayText = "2p"),
            DenominationSpec(id = "P1", value = 0L, isCoin = true, label = "1p", minorUnitValue = 1L, displayText = "1p"),
        ),
    )

    /**
     * Eurozone: Euro (€ EUR) banknotes and coins.
     * Banknotes: €5, €10, €20, €50, €100, €200 (€500 discontinued)
     * Coins: 1c, 2c, 5c, 10c, 20c, 50c, €1, €2
     */
    val EUR = CurrencyConfig(
        code = "EUR",
        symbol = "€",
        displayName = "Euro",
        singularUnitName = "Euro",
        unitName = "Euros",
        subUnitSingularName = "Cent",
        subUnitPluralName = "Cents",
        useIndianGrouping = false,
        coinsSubtitle = "1c to €2",
        denominations = listOf(
            DenominationSpec(id = "N200", value = 200L, isCoin = false),
            DenominationSpec(id = "N100", value = 100L, isCoin = false),
            DenominationSpec(id = "N50", value = 50L, isCoin = false),
            DenominationSpec(id = "N20", value = 20L, isCoin = false),
            DenominationSpec(id = "N10", value = 10L, isCoin = false),
            DenominationSpec(id = "N5", value = 5L, isCoin = false),
            DenominationSpec(id = "C2", value = 2L, isCoin = true),
            DenominationSpec(id = "C1", value = 1L, isCoin = true),
            DenominationSpec(id = "P50", value = 0L, isCoin = true, label = "50c", minorUnitValue = 50L, displayText = "50c"),
            DenominationSpec(id = "P20", value = 0L, isCoin = true, label = "20c", minorUnitValue = 20L, displayText = "20c"),
            DenominationSpec(id = "P10", value = 0L, isCoin = true, label = "10c", minorUnitValue = 10L, displayText = "10c"),
            DenominationSpec(id = "P5", value = 0L, isCoin = true, label = "5c", minorUnitValue = 5L, displayText = "5c"),
            DenominationSpec(id = "P2", value = 0L, isCoin = true, label = "2c", minorUnitValue = 2L, displayText = "2c"),
            DenominationSpec(id = "P1", value = 0L, isCoin = true, label = "1c", minorUnitValue = 1L, displayText = "1c"),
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

    /** Maps legacy numeric denomination keys ("500", "20", "5") or modern IDs ("N500", "N5", "C1", "P25") to stable IDs. */
    fun resolveDenominationId(rawKey: String, currency: CurrencyConfig? = null): String? {
        if (currency?.specById(rawKey) != null) return rawKey
        if (allSpecsById.containsKey(rawKey)) return rawKey
        val legacyValue = rawKey.toLongOrNull() ?: return null
        if (currency != null) {
            currency.denominations.firstOrNull { !it.isSubUnit && it.value == legacyValue }?.let { return it.id }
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
    val expectedAmount: BigInteger? = null,
) {
    val digitalTotal: BigInteger
        get() = upiAmount.add(cardAmount).add(bankAmount)

    val shiftGrandTotal: BigInteger
        get() = cashTotal.add(digitalTotal)

    val hasDigitalSettlement: Boolean
        get() = digitalTotal.signum() > 0

    val hasExpectedAmount: Boolean
        get() = expectedAmount != null

    val hasSubUnitCounts: Boolean
        get() = counts.entries.any { (id, qty) -> qty.signum() > 0 && id.startsWith("P") }

    /** Exact physical cash total in minor units (cents/pence/paise), preserving existing whole DB rows cleanly. */
    fun exactCashTotalMinor(): BigInteger {
        if (!hasSubUnitCounts) return cashTotal.multiply(BIG_HUNDRED)
        var sum = BigInteger.ZERO
        val cur = Currencies.byCode(currencyCode)
        for ((id, qty) in counts) {
            if (qty.signum() <= 0) continue
            val spec = cur.specById(id) ?: Currencies.specByIdAny(id) ?: continue
            sum = sum.add(spec.subtotalMinor(qty))
        }
        return sum
    }

    /** Exact shift grand total (physical cash + digital settlements) in minor units. */
    fun exactGrandTotalMinor(): BigInteger =
        if (!hasSubUnitCounts) {
            grandTotal.multiply(BIG_HUNDRED)
        } else {
            exactCashTotalMinor().add(digitalTotal.multiply(BIG_HUNDRED))
        }

    /** Exact expected cash target in minor units, or null when no target was set. */
    fun exactExpectedAmountMinor(): BigInteger? =
        expectedAmount?.coerceAtLeast(BigInteger.ZERO)?.multiply(BIG_HUNDRED)

    /** Signed variance (shift grand total minus expected cash) in minor units, or null when no target was set. */
    fun varianceMinor(): BigInteger? =
        exactExpectedAmountMinor()?.let { exactGrandTotalMinor().subtract(it) }

    /** Reconciliation status comparing shift grand total against the saved expected cash target. */
    fun varianceStatus(): TillVarianceStatus {
        val diff = varianceMinor() ?: return TillVarianceStatus.NONE
        return when {
            diff.signum() == 0 -> TillVarianceStatus.EXACT_MATCH
            diff.signum() > 0 -> TillVarianceStatus.EXCESS
            else -> TillVarianceStatus.SHORTAGE
        }
    }

    companion object {
        const val DEFAULT_DRAWER_NAME = "Main Counter"
        private val BIG_HUNDRED: BigInteger = BigInteger.valueOf(100L)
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
