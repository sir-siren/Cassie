package com.cashcounter.ledger.domain.counter.math

import com.cashcounter.ledger.core.model.Currencies
import com.cashcounter.ledger.core.model.CurrencyConfig
import com.cashcounter.ledger.core.model.WordsLanguage
import java.math.BigInteger
import kotlin.math.abs

/**
 * Pure, allocation-light Number-to-Words converter supporting 5 languages/formats
 * and arbitrary-precision [BigInteger] amounts without overflow:
 * - English (Indian numbering: Thousand, Lakh, Crore)
 * - English (International numbering: Thousand, Million, Billion, Trillion)
 * - Hindi (हिन्दी — authentic 0..99 table + सौ, हज़ार, लाख, करोड़)
 * - Malayalam (മലയാളം — authentic നൂറ്, ആയിരം, ലക്ഷം, കോടി)
 * - Tamil (தமிழ் — authentic நூறு, ஆயிரம், லட்சம், கோடி)
 */
object NumberToWordsConverter {

    private val BIG_LONG_MAX = BigInteger.valueOf(Long.MAX_VALUE)
    private val BIG_CRORE = BigInteger.valueOf(10_000_000L)
    private val BIG_THOUSAND = BigInteger.valueOf(1_000L)
    private val BIG_ONE = BigInteger.ONE

    // American short-scale group names (10^0, 10^3, 10^6, ..., 10^39)
    private val usShortScales = arrayOf(
        "",
        "Thousand",
        "Million",
        "Billion",
        "Trillion",
        "Quadrillion",
        "Quintillion",
        "Sextillion",
        "Septillion",
        "Octillion",
        "Nonillion",
        "Decillion",
        "Undecillion",
        "Duodecillion",
    )
    private val BIG_TOP_US_SCALE = BigInteger.TEN.pow((usShortScales.size - 1) * 3)

    private val enUnits = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen",
    )

    private val enTens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety",
    )

    // Authentic Hindi 0..99 (Hindi numerals 1..99 have unique irregular forms)
    private val hiZeroToNinetyNine = arrayOf(
        "शून्य", "एक", "दो", "तीन", "चार", "पाँच", "छह", "सात", "आठ", "नौ",
        "दस", "ग्यारह", "बारह", "तेरह", "चौदह", "पंद्रह", "सोलह", "सत्रह", "अठारह", "उन्नीस",
        "बीस", "इक्कीस", "बाईस", "तेईस", "चौबीस", "पच्चीस", "छब्बीस", "सत्ताईस", "अट्ठाईस", "उनतीस",
        "तीस", "इकतीस", "बत्तीस", "तैंतीस", "चौंतीस", "पैंतीस", "छत्तीस", "सैंतीस", "अड़तीस", "उनतालीस",
        "चालीस", "इकतालीस", "बयालीस", "तैंतालीस", "चौवालीस", "पैंतालीस", "छियालीस", "सैंतालीस", "अड़तालीस", "उनचास",
        "पचास", "इक्यावन", "बावन", "तिरपन", "चौवन", "पचपन", "छप्पन", "सत्तावन", "अट्ठावन", "उनसठ",
        "साठ", "इकसठ", "बासठ", "तिरसठ", "चौंसठ", "पैंसठ", "छियासठ", "सड़सठ", "अड़सठ", "उनहत्तर",
        "सत्तर", "इकहत्तर", "बहत्तर", "तिहत्तर", "चौहत्तर", "पचहत्तर", "छिहत्तर", "सतहत्तर", "अठहत्तर", "उनासी",
        "अस्सी", "इक्यासी", "बयासी", "तिरासी", "चौरासी", "पचासी", "छियासी", "सत्तासी", "अट्ठासी", "नवासी",
        "नब्बे", "इक्यानवे", "बानवे", "तिरानवे", "चौरानवे", "पचानवे", "छियानवे", "सत्तानवे", "अट्ठानवे", "निन्यानवे",
    )

    // Malayalam standalone numbers 0..19
    private val mlUnits = arrayOf(
        "പൂജ്യം", "ഒന്ന്", "രണ്ട്", "മൂന്ന്", "നാല്", "അഞ്ച്", "ആറ്", "ഏഴ്", "എട്ട്", "ഒമ്പത്",
        "പത്ത്", "പതിനൊന്ന്", "പന്ത്രണ്ട്", "പതിമൂന്ന്", "പതിനാല്", "പതിനഞ്ച്", "പതിനാറ്",
        "പതിനേഴ്", "പതിനെട്ട്", "പത്തൊമ്പത്",
    )

    private val mlExactTens = arrayOf(
        "", "", "ഇരുപത്", "മുപ്പത്", "നാല്പത്", "അമ്പത്", "അറുപത്", "എഴുപത്", "എൺപത്", "തൊണ്ണൂറ്",
    )

    private val mlCombiningTens = arrayOf(
        "", "", "ഇരുപത്തി", "മുപ്പത്തി", "നാല്പത്തി", "അമ്പത്തി", "അറുപത്തി", "എഴുപത്തി", "എൺപത്തി", "തൊണ്ണൂറ്റി",
    )

    private val mlExactHundreds = arrayOf(
        "", "നൂറ്", "ഇരുന്നൂറ്", "മുന്നൂറ്", "നാനൂറ്", "അഞ്ഞൂറ്", "അറുനൂറ്", "എഴുന്നൂറ്", "എണ്ണൂറ്", "തൊള്ളായിരം",
    )

    private val mlCombiningHundreds = arrayOf(
        "", "നൂറ്റി", "ഇരുന്നൂറ്റി", "മുന്നൂറ്റി", "നാനൂറ്റി", "അഞ്ഞൂറ്റി", "അറുനൂറ്റി", "എഴുന്നൂറ്റി", "എണ്ണൂറ്റി", "തൊള്ളായിരത്തി",
    )

    // Tamil standalone numbers 0..19
    private val taUnits = arrayOf(
        "பூஜ்ஜியம்", "ஒன்று", "இரண்டு", "மூன்று", "நான்கு", "ஐந்து", "ஆறு", "ஏழு", "எட்டு", "ஒன்பது",
        "பத்து", "பதினொன்று", "பன்னிரண்டு", "பதின்மூன்று", "பதினான்கு", "பதினைந்து", "பதினாறு",
        "பதினேழு", "பதினெட்டு", "பத்தொன்பது",
    )

    private val taExactTens = arrayOf(
        "", "", "இருபது", "முப்பது", "நாற்பது", "ஐம்பது", "அறுபது", "எழுபது", "எண்பது", "தொண்ணூறு",
    )

    private val taCombiningTens = arrayOf(
        "", "", "இருபத்து", "முப்பத்து", "நாற்பத்து", "ஐம்பத்து", "அறுபத்து", "எழுபத்து", "எண்பத்து", "தொண்ணூற்று",
    )

    private val taExactHundreds = arrayOf(
        "", "நூறு", "இருநூறு", "முன்னூறு", "நானூறு", "ஐந்நூறு", "அறுநூறு", "எழுநூறு", "எண்ணூறு", "தொள்ளாயிரம்",
    )

    private val taCombiningHundreds = arrayOf(
        "", "நூற்று", "இருநூற்று", "முன்னூற்று", "நானூற்று", "ஐந்நூற்று", "அறுநூற்று", "எழுநூற்று", "எண்ணூற்று", "தொள்ளாயிரத்து",
    )

    fun convert(
        amount: Long,
        currency: CurrencyConfig = Currencies.INR,
        language: WordsLanguage = WordsLanguage.EN_IN,
    ): String {
        val effectiveLang = effectiveLanguageFor(currency, language)
        if (amount == 0L) return zeroPhrase(currency, effectiveLang)
        if (amount == Long.MIN_VALUE) return convert(BigInteger.valueOf(amount), currency, effectiveLang)
        val isNegative = amount < 0L
        val n = abs(amount)
        return formatPositiveLong(n, isNegative, currency, effectiveLang)
    }

    fun convert(
        amount: BigInteger,
        currency: CurrencyConfig = Currencies.INR,
        language: WordsLanguage = WordsLanguage.EN_IN,
    ): String {
        val effectiveLang = effectiveLanguageFor(currency, language)
        if (amount.signum() == 0) return zeroPhrase(currency, effectiveLang)
        val isNegative = amount.signum() < 0
        val absVal = amount.abs()
        if (absVal <= BIG_LONG_MAX) {
            return formatPositiveLong(absVal.toLong(), isNegative, currency, effectiveLang)
        }
        // Arbitrary-precision path for huge numbers beyond 64-bit Long.MAX_VALUE
        val body = when (effectiveLang) {
            WordsLanguage.EN_IN -> toBigIndian(absVal, "Crore") { toIndianEnglish(it) }
            WordsLanguage.EN_INTL -> toBigInternational(absVal)
            WordsLanguage.HI -> toBigIndian(absVal, "करोड़") { toHindi(it) }
            WordsLanguage.ML -> toBigIndian(absVal, "കോടി") { toMalayalam(it) }
            WordsLanguage.TA -> toBigIndian(absVal, "கோடி") { toTamil(it) }
        }
        return wrapWithCurrency(body, isNegative, isOne = absVal == BIG_ONE, currency = currency, language = effectiveLang)
    }

    /**
     * Converts an exact minor-unit amount (cents/pence/paise) to words.
     * When the fractional remainder is 0, output matches [convert] identically.
     */
    fun convertMinorUnits(
        amountMinor: BigInteger,
        currency: CurrencyConfig = Currencies.INR,
        language: WordsLanguage = WordsLanguage.EN_IN,
    ): String {
        val effectiveLang = effectiveLanguageFor(currency, language)
        if (amountMinor.signum() == 0) return zeroPhrase(currency, effectiveLang)
        val isNegative = amountMinor.signum() < 0
        val (whole, rem) = amountMinor.abs().divideAndRemainder(BigInteger.valueOf(100L))
        val minor = rem.toInt()
        if (minor == 0) {
            return convert(if (isNegative) whole.negate() else whole, currency, effectiveLang)
        }
        val prefix = if (isNegative) "Minus " else ""
        val minorUnit = if (minor == 1) currency.subUnitSingularName else currency.subUnitPluralName
        val minorWords = twoDigitsEnglish(minor)
        if (whole.signum() == 0) {
            return "$prefix$minorWords $minorUnit Only"
        }
        val wholeWords = toBigInternational(whole)
        val wholeUnit = if (whole == BIG_ONE) currency.singularUnitName else currency.unitName
        return "$prefix$wholeWords $wholeUnit and $minorWords $minorUnit Only"
    }

    /**
     * Non-INR currencies (USD, GBP, EUR) always use international short-scale English words
     * with their own currency unit (Dollar/Pound/Euro), never Indian Lakh/Crore or Rupee wording.
     */
    private fun effectiveLanguageFor(currency: CurrencyConfig, requested: WordsLanguage): WordsLanguage =
        if (currency.code == Currencies.INR.code) requested else WordsLanguage.EN_INTL

    private fun zeroPhrase(currency: CurrencyConfig, language: WordsLanguage): String = when {
        currency.code != Currencies.INR.code -> "Zero ${currency.unitName}"
        language == WordsLanguage.EN_IN -> "Zero ${currency.unitName}"
        language == WordsLanguage.EN_INTL -> "Zero"
        language == WordsLanguage.HI -> "शून्य रुपये"
        language == WordsLanguage.ML -> "പൂജ്യം രൂപ"
        language == WordsLanguage.TA -> "பூஜ்ஜியம் ரூபாய்"
        else -> "Zero"
    }

    private fun formatPositiveLong(
        n: Long,
        isNegative: Boolean,
        currency: CurrencyConfig,
        language: WordsLanguage,
    ): String {
        val effectiveLang = effectiveLanguageFor(currency, language)
        val body = when (effectiveLang) {
            WordsLanguage.EN_IN -> toIndianEnglish(n)
            WordsLanguage.EN_INTL -> toInternationalEnglish(n)
            WordsLanguage.HI -> toHindi(n)
            WordsLanguage.ML -> if (n == 1L) "ഒരു" else toMalayalam(n)
            WordsLanguage.TA -> if (n == 1L) "ஒரு" else toTamil(n)
        }
        return wrapWithCurrency(body, isNegative, isOne = n == 1L, currency = currency, language = effectiveLang)
    }

    private fun wrapWithCurrency(
        body: String,
        isNegative: Boolean,
        isOne: Boolean,
        currency: CurrencyConfig,
        language: WordsLanguage,
    ): String = when {
        currency.code != Currencies.INR.code -> {
            val prefix = if (isNegative) "Minus " else ""
            val unit = if (isOne) currency.singularUnitName else currency.unitName
            "$prefix$body $unit Only"
        }
        language == WordsLanguage.EN_IN -> {
            val prefix = if (isNegative) "Minus " else ""
            val unit = if (isOne) currency.singularUnitName else currency.unitName
            "$prefix$body $unit Only"
        }
        language == WordsLanguage.EN_INTL -> {
            // Rupee wording is reserved strictly for Indian English (and Indian regional scripts);
            // International English on INR outputs clean short-scale words without "Rupee(s)".
            val prefix = if (isNegative) "Minus " else ""
            "$prefix$body Only"
        }
        language == WordsLanguage.HI -> {
            val prefix = if (isNegative) "माइनस " else ""
            val unit = if (isOne) "रुपया" else "रुपये"
            "$prefix$body $unit मात्र"
        }
        language == WordsLanguage.ML -> {
            val prefix = if (isNegative) "മൈനസ് " else ""
            "$prefix$body രൂപ മാത്രം"
        }
        language == WordsLanguage.TA -> {
            val prefix = if (isNegative) "மைனஸ் " else ""
            "$prefix$body ரூபாய் மட்டும்"
        }
        else -> {
            val prefix = if (isNegative) "Minus " else ""
            "$prefix$body Only"
        }
    }

    private fun toBigIndian(
        n: BigInteger,
        croreWord: String,
        longFormatter: (Long) -> String,
    ): String {
        if (n <= BIG_LONG_MAX) return longFormatter(n.toLong())
        val (crores, rem) = n.divideAndRemainder(BIG_CRORE)
        val sb = StringBuilder(96)
        sb.append(toBigIndian(crores, croreWord, longFormatter)).append(' ').append(croreWord)
        val remLong = rem.toLong()
        if (remLong > 0L) {
            sb.append(' ').append(longFormatter(remLong))
        }
        return sb.toString().trim()
    }

    private fun toBigInternational(n: BigInteger): String {
        if (n.signum() == 0) return "Zero"
        if (n <= BIG_LONG_MAX) return toInternationalEnglish(n.toLong())
        if (n >= BIG_TOP_US_SCALE.multiply(BIG_THOUSAND)) {
            val (high, rem) = n.divideAndRemainder(BIG_TOP_US_SCALE)
            val sb = StringBuilder(128)
            sb.append(toBigInternational(high)).append(' ').append(usShortScales.last())
            if (rem.signum() > 0) {
                sb.append(' ').append(toBigInternational(rem))
            }
            return sb.toString().trim()
        }
        val groups = ArrayList<String>(usShortScales.size)
        var current = n
        var scaleIndex = 0
        while (current.signum() > 0 && scaleIndex < usShortScales.size) {
            val (quot, rem) = current.divideAndRemainder(BIG_THOUSAND)
            val chunk = rem.toInt()
            if (chunk > 0) {
                val scale = usShortScales[scaleIndex]
                val words = threeDigitsEnglish(chunk)
                groups.add(if (scale.isEmpty()) words else "$words $scale")
            }
            current = quot
            scaleIndex++
        }
        val sb = StringBuilder(128)
        for (i in groups.lastIndex downTo 0) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(groups[i])
        }
        return sb.toString()
    }

    private fun toIndianEnglish(n: Long): String {
        if (n == 0L) return "Zero"
        val sb = StringBuilder(64)
        var rem = n

        val crore = rem / 10_000_000L
        if (crore > 0L) {
            if (crore >= 100L) {
                sb.append(toIndianEnglish(crore)).append(" Crore ")
            } else {
                sb.append(twoDigitsEnglish(crore.toInt())).append(" Crore ")
            }
            rem %= 10_000_000L
        }

        val lakh = rem / 100_000L
        if (lakh > 0L) {
            sb.append(twoDigitsEnglish(lakh.toInt())).append(" Lakh ")
            rem %= 100_000L
        }

        val thousand = rem / 1_000L
        if (thousand > 0L) {
            sb.append(twoDigitsEnglish(thousand.toInt())).append(" Thousand ")
            rem %= 1_000L
        }

        if (rem > 0L) {
            sb.append(threeDigitsEnglish(rem.toInt()))
        }

        return sb.toString().trim()
    }

    private fun toInternationalEnglish(n: Long): String {
        if (n == 0L) return "Zero"
        // American short-scale counting: Thousand, Million, Billion, Trillion, Quadrillion, Quintillion
        val groups = ArrayList<String>(7)
        var rem = n
        var scaleIndex = 0
        while (rem > 0L && scaleIndex < usShortScales.size) {
            val chunk = (rem % 1_000L).toInt()
            if (chunk > 0) {
                val scale = usShortScales[scaleIndex]
                val words = threeDigitsEnglish(chunk)
                groups.add(if (scale.isEmpty()) words else "$words $scale")
            }
            rem /= 1_000L
            scaleIndex++
        }
        val sb = StringBuilder(84)
        for (i in groups.lastIndex downTo 0) {
            if (sb.isNotEmpty()) sb.append(' ')
            sb.append(groups[i])
        }
        return sb.toString()
    }

    private fun toHindi(n: Long): String {
        if (n == 0L) return hiZeroToNinetyNine[0]
        val sb = StringBuilder(72)
        var rem = n

        val crore = rem / 10_000_000L
        if (crore > 0L) {
            val crorePart = if (crore >= 100L) toHindi(crore) else hiZeroToNinetyNine[crore.toInt()]
            sb.append(crorePart).append(" करोड़ ")
            rem %= 10_000_000L
        }

        val lakh = rem / 100_000L
        if (lakh > 0L) {
            sb.append(hiZeroToNinetyNine[lakh.toInt()]).append(" लाख ")
            rem %= 100_000L
        }

        val thousand = rem / 1_000L
        if (thousand > 0L) {
            sb.append(hiZeroToNinetyNine[thousand.toInt()]).append(" हज़ार ")
            rem %= 1_000L
        }

        val hundred = (rem / 100L).toInt()
        if (hundred > 0) {
            sb.append(hiZeroToNinetyNine[hundred]).append(" सौ ")
            rem %= 100L
        }

        if (rem > 0L) {
            sb.append(hiZeroToNinetyNine[rem.toInt()])
        }

        return sb.toString().trim()
    }

    private fun toMalayalam(n: Long): String {
        if (n == 0L) return mlUnits[0]
        val sb = StringBuilder(96)
        var rem = n

        val crore = rem / 10_000_000L
        if (crore > 0L) {
            val crorePrefix = when {
                crore == 1L -> "ഒരു"
                crore >= 100L -> toMalayalam(crore)
                else -> twoDigitsMalayalam(crore.toInt())
            }
            sb.append(crorePrefix).append(" കോടി ")
            rem %= 10_000_000L
        }

        val lakh = rem / 100_000L
        if (lakh > 0L) {
            val lakhPrefix = if (lakh == 1L) "ഒരു" else twoDigitsMalayalam(lakh.toInt())
            sb.append(lakhPrefix).append(" ലക്ഷം ")
            rem %= 100_000L
        }

        val thousand = rem / 1_000L
        if (thousand > 0L) {
            if (thousand == 1L) {
                sb.append(if (rem % 1_000L > 0L) "ആയിരത്തി " else "ഒരു ആയിരം ")
            } else {
                sb.append(twoDigitsMalayalam(thousand.toInt())).append(" ആയിരം ")
            }
            rem %= 1_000L
        }

        if (rem > 0L) {
            sb.append(threeDigitsMalayalam(rem.toInt()))
        }

        return sb.toString().trim()
    }

    private fun toTamil(n: Long): String {
        if (n == 0L) return taUnits[0]
        val sb = StringBuilder(96)
        var rem = n

        val crore = rem / 10_000_000L
        if (crore > 0L) {
            val crorePrefix = when {
                crore == 1L -> "ஒரு"
                crore >= 100L -> toTamil(crore)
                else -> twoDigitsTamil(crore.toInt())
            }
            sb.append(crorePrefix).append(" கோடி ")
            rem %= 10_000_000L
        }

        val lakh = rem / 100_000L
        if (lakh > 0L) {
            val lakhPrefix = if (lakh == 1L) "ஒரு" else twoDigitsTamil(lakh.toInt())
            sb.append(lakhPrefix).append(" லட்சம் ")
            rem %= 100_000L
        }

        val thousand = rem / 1_000L
        if (thousand > 0L) {
            val hasRemainder = rem % 1_000L > 0L
            if (thousand == 1L) {
                sb.append(if (hasRemainder) "ஆயிரத்து " else "ஓர் ஆயிரம் ")
            } else {
                val suffix = if (hasRemainder) " ஆயிரத்து " else " ஆயிரம் "
                sb.append(twoDigitsTamil(thousand.toInt())).append(suffix)
            }
            rem %= 1_000L
        }

        if (rem > 0L) {
            sb.append(threeDigitsTamil(rem.toInt()))
        }

        return sb.toString().trim()
    }

    private fun twoDigitsEnglish(n: Int): String {
        val v = n.coerceIn(0, 99)
        if (v < 20) return enUnits[v]
        val ten = enTens[v / 10]
        val unit = enUnits[v % 10]
        return if (unit.isEmpty()) ten else "$ten $unit"
    }

    private fun threeDigitsEnglish(n: Int): String {
        val v = n.coerceIn(0, 999)
        val hundred = v / 100
        val rest = v % 100
        return when {
            hundred > 0 && rest > 0 -> "${enUnits[hundred]} Hundred ${twoDigitsEnglish(rest)}"
            hundred > 0 -> "${enUnits[hundred]} Hundred"
            else -> twoDigitsEnglish(rest)
        }
    }

    private fun twoDigitsMalayalam(n: Int): String {
        val v = n.coerceIn(0, 99)
        if (v < 20) return mlUnits[v]
        val ten = v / 10
        val unit = v % 10
        if (unit == 0) return mlExactTens[ten]
        val prefix = mlCombiningTens[ten]
        val unitWord = mlUnits[unit]
        val needsGlide = unit in setOf(1, 5, 6, 7, 8, 9)
        return if (needsGlide) "${prefix}യ${vowelCombiningMalayalamUnit(unit)}" else "$prefix$unitWord"
    }

    private fun vowelCombiningMalayalamUnit(unit: Int): String = when (unit) {
        1 -> "ൊന്ന്"
        5 -> "ഞ്ച്"
        6 -> "ാറ്"
        7 -> "േഴ്"
        8 -> "െട്ട്"
        9 -> "ൊമ്പത്"
        else -> mlUnits[unit]
    }

    private fun threeDigitsMalayalam(n: Int): String {
        val v = n.coerceIn(0, 999)
        val hundred = v / 100
        val rest = v % 100
        if (hundred == 0) return twoDigitsMalayalam(rest)
        if (rest == 0) return mlExactHundreds[hundred]
        return "${mlCombiningHundreds[hundred]} ${twoDigitsMalayalam(rest)}"
    }

    private fun twoDigitsTamil(n: Int): String {
        val v = n.coerceIn(0, 99)
        if (v < 20) return taUnits[v]
        val ten = v / 10
        val unit = v % 10
        if (unit == 0) return taExactTens[ten]
        return "${taCombiningTens[ten]} ${taUnits[unit]}"
    }

    private fun threeDigitsTamil(n: Int): String {
        val v = n.coerceIn(0, 999)
        val hundred = v / 100
        val rest = v % 100
        if (hundred == 0) return twoDigitsTamil(rest)
        if (rest == 0) return taExactHundreds[hundred]
        return "${taCombiningHundreds[hundred]} ${twoDigitsTamil(rest)}"
    }
}
