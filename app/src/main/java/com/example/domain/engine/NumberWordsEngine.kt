package com.example.domain.engine

import com.example.domain.util.DigitFormatter
import java.math.BigInteger

enum class NumberSystemStandard {
    SOUTH_ASIAN,
    INTERNATIONAL
}

data class NumberWordsResult(
    val normalizedDigits: String,
    val southAsianGrouped: String,
    val internationalGrouped: String,
    val englishWords: String,
    val banglaWords: String
)

/**
 * Pure Kotlin Number-to-Words converter supporting South Asian (Crore / Lakh / Hajar)
 * and International (Billion / Million / Thousand) scales in English & Bangla,
 * including Currency (Taka & Poisha / Dollar & Cents) formatting.
 */
class NumberWordsEngine {

    private val enUnits = arrayOf(
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    )
    private val enTens = arrayOf(
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    )

    private val bn0to99 = arrayOf(
        "শূন্য", "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়",
        "দশ", "এগারো", "বারো", "তেরো", "চৌদ্দ", "পনেরো", "ষোলো", "সতেরো", "আঠারো", "উনিশ",
        "বিশ", "একুশ", "বাইশ", "তেইশ", "চব্বিশ", "পঁচিশ", "ছাব্বিশ", "সাতাশ", "আঠাশ", "ঊনত্রিশ",
        "ত্রিশ", "একত্রিশ", "বত্রিশ", "তেত্রিশ", "চৌত্রিশ", "পঁয়ত্রিশ", "ছত্রিশ", "সাঁইত্রিশ", "আটত্রিশ", "ঊনচল্লিশ",
        "চল্লিশ", "একচল্লিশ", "বিয়াল্লিশ", "তেতাল্লিশ", "চুয়াল্লিশ", "পঁয়তাল্লিশ", "ছেচল্লিশ", "সাতচল্লিশ", "আটচল্লিশ", "ঊনপঞ্চাশ",
        "পঞ্চাশ", "একান্ন", "বায়ান্ন", "তিপ্পান্ন", "চুয়ান্ন", "পঞ্চান্ন", "ছাপ্পান্ন", "সাতান্ন", "আটান্ন", "ঊনষাট",
        "ষাট", "একষট্টি", "বাষট্টি", "তেষট্টি", "চৌষট্টি", "পঁয়ষট্টি", "ছেষট্টি", "সাতষট্টি", "আটষট্টি", "ঊনসত্তর",
        "সত্তর", "একাত্তর", "বাহাত্তর", "তিয়াত্তর", "চুয়াত্তর", "পঁচাত্তর", "ছিয়াত্তর", "সাতাত্তর", "আটাত্তর", "ঊনআশি",
        "আশি", "একাশি", "বিরাশি", "তিরাশি", "চুয়াশি", "পঁচাশি", "ছিয়াশি", "সাতাশি", "আটাশি", "ঊননব্বই",
        "নব্বই", "একানব্বই", "বিরানব্বই", "তিরানব্বই", "চুরানব্বই", "পঁচানব্বই", "ছিয়ানব্বই", "সাতানব্বই", "আটানব্বই", "নিরানব্বই"
    )

    fun convert(
        rawInput: String,
        standard: NumberSystemStandard,
        currencyMode: Boolean
    ): NumberWordsResult? {
        val cleaned = DigitFormatter.fromBanglaDigits(rawInput).trim().replace(",", "")
        if (cleaned.isEmpty() || cleaned == ".") return null

        val parts = cleaned.split('.', limit = 2)
        val intStrRaw = parts[0].ifEmpty { "0" }
        val decStrRaw = parts.getOrNull(1) ?: ""
        if (intStrRaw.any { !it.isDigit() } || decStrRaw.any { !it.isDigit() }) return null
        if (intStrRaw.length > 15) return null

        val intBig = intStrRaw.toBigIntegerOrNull() ?: return null
        val intNormalized = intBig.toString()

        val bdGrouped = groupSouthAsian(intNormalized) + if (decStrRaw.isNotEmpty()) ".$decStrRaw" else ""
        val intlGrouped = DigitFormatter.addThousandsSeparators(intNormalized) + if (decStrRaw.isNotEmpty()) ".$decStrRaw" else ""

        val enWords = buildEnglish(intBig, decStrRaw, standard, currencyMode)
        val bnWords = buildBangla(intBig, decStrRaw, standard, currencyMode)

        return NumberWordsResult(
            normalizedDigits = if (decStrRaw.isEmpty()) intNormalized else "$intNormalized.$decStrRaw",
            southAsianGrouped = bdGrouped,
            internationalGrouped = intlGrouped,
            englishWords = enWords,
            banglaWords = bnWords
        )
    }

    private fun buildEnglish(
        intPart: BigInteger,
        decRaw: String,
        standard: NumberSystemStandard,
        currencyMode: Boolean
    ): String {
        val mainWords = if (intPart == BigInteger.ZERO) "Zero" else when (standard) {
            NumberSystemStandard.SOUTH_ASIAN -> englishSouthAsian(intPart)
            NumberSystemStandard.INTERNATIONAL -> englishInternational(intPart)
        }

        if (!currencyMode) {
            if (decRaw.isEmpty()) return mainWords
            val fracDigits = decRaw.map { d ->
                val n = d - '0'
                if (n == 0) "Zero" else enUnits[n]
            }.joinToString(" ")
            return "$mainWords Point $fracDigits"
        }

        val unitName = if (standard == NumberSystemStandard.SOUTH_ASIAN) "Taka" else "Dollar"
        val subUnitName = if (standard == NumberSystemStandard.SOUTH_ASIAN) "Poisha" else "Cent"
        val cents = parseTwoDigitFraction(decRaw)
        return if (cents > 0) {
            "$mainWords $unitName and ${englishUnder1000(cents)} $subUnitName Only"
        } else {
            "$mainWords $unitName Only"
        }
    }

    private fun buildBangla(
        intPart: BigInteger,
        decRaw: String,
        standard: NumberSystemStandard,
        currencyMode: Boolean
    ): String {
        val mainWords = if (intPart == BigInteger.ZERO) bn0to99[0] else when (standard) {
            NumberSystemStandard.SOUTH_ASIAN -> banglaSouthAsian(intPart)
            NumberSystemStandard.INTERNATIONAL -> banglaInternational(intPart)
        }

        if (!currencyMode) {
            if (decRaw.isEmpty()) return mainWords
            val fracDigits = decRaw.map { d -> bn0to99[d - '0'] }.joinToString(" ")
            return "$mainWords দশমিক $fracDigits"
        }

        val unitName = if (standard == NumberSystemStandard.SOUTH_ASIAN) "টাকা" else "ডলার"
        val subUnitName = if (standard == NumberSystemStandard.SOUTH_ASIAN) "পয়সা" else "সেন্ট"
        val cents = parseTwoDigitFraction(decRaw)
        return if (cents > 0) {
            "$mainWords $unitName এবং ${banglaUnder1000(cents)} $subUnitName"
        } else {
            "$mainWords $unitName মাত্র"
        }
    }

    private fun parseTwoDigitFraction(decRaw: String): Int {
        if (decRaw.isEmpty()) return 0
        val padded = (decRaw + "00").take(2)
        return padded.toIntOrNull() ?: 0
    }

    private fun englishSouthAsian(n: BigInteger): String {
        val croreDiv = BigInteger.valueOf(10_000_000L)
        val parts = mutableListOf<String>()
        val crores = n.divide(croreDiv)
        var rem = n.remainder(croreDiv).toInt()
        if (crores > BigInteger.ZERO) {
            parts.add("${englishSouthAsianUnder1000Cr(crores)} Crore")
        }
        val lakh = rem / 100_000
        rem %= 100_000
        if (lakh > 0) parts.add("${englishUnder1000(lakh)} Lakh")

        val thousand = rem / 1_000
        rem %= 1_000
        if (thousand > 0) parts.add("${englishUnder1000(thousand)} Thousand")

        if (rem > 0) parts.add(englishUnder1000(rem))
        return parts.joinToString(" ")
    }

    private fun englishSouthAsianUnder1000Cr(n: BigInteger): String =
        if (n >= BigInteger.valueOf(1000)) englishSouthAsian(n) else englishUnder1000(n.toInt())

    private fun englishInternational(n: BigInteger): String {
        val scales = arrayOf("", "Thousand", "Million", "Billion", "Trillion")
        var cur = n
        var idx = 0
        val parts = mutableListOf<String>()
        val thousand = BigInteger.valueOf(1000)
        while (cur > BigInteger.ZERO && idx < scales.size) {
            val chunk = cur.remainder(thousand).toInt()
            if (chunk > 0) {
                val words = englishUnder1000(chunk)
                parts.add(0, if (scales[idx].isNotEmpty()) "$words ${scales[idx]}" else words)
            }
            cur = cur.divide(thousand)
            idx++
        }
        return parts.joinToString(" ")
    }

    private fun englishUnder1000(num: Int): String {
        val parts = mutableListOf<String>()
        val h = num / 100
        val rem = num % 100
        if (h > 0) parts.add("${enUnits[h]} Hundred")
        if (rem in 1..19) {
            parts.add(enUnits[rem])
        } else if (rem >= 20) {
            val t = enTens[rem / 10]
            val u = rem % 10
            parts.add(if (u > 0) "$t-${enUnits[u]}" else t)
        }
        return parts.joinToString(" ")
    }

    private fun banglaSouthAsian(n: BigInteger): String {
        val croreDiv = BigInteger.valueOf(10_000_000L)
        val parts = mutableListOf<String>()
        val crores = n.divide(croreDiv)
        var rem = n.remainder(croreDiv).toInt()
        if (crores > BigInteger.ZERO) {
            val cWords = if (crores >= BigInteger.valueOf(1000)) {
                banglaSouthAsian(crores)
            } else {
                banglaUnder1000(crores.toInt())
            }
            parts.add("$cWords কোটি")
        }
        val lakh = rem / 100_000
        rem %= 100_000
        if (lakh > 0) parts.add("${bn0to99[lakh]} লক্ষ")

        val thousand = rem / 1_000
        rem %= 1_000
        if (thousand > 0) parts.add("${bn0to99[thousand]} হাজার")

        if (rem > 0) parts.add(banglaUnder1000(rem))
        return parts.joinToString(" ")
    }

    private fun banglaInternational(n: BigInteger): String {
        val scales = arrayOf("", "হাজার", "মিলিয়ন", "বিলিয়ন", "ট্রিলিয়ন")
        var cur = n
        var idx = 0
        val parts = mutableListOf<String>()
        val thousand = BigInteger.valueOf(1000)
        while (cur > BigInteger.ZERO && idx < scales.size) {
            val chunk = cur.remainder(thousand).toInt()
            if (chunk > 0) {
                val words = banglaUnder1000(chunk)
                parts.add(0, if (scales[idx].isNotEmpty()) "$words ${scales[idx]}" else words)
            }
            cur = cur.divide(thousand)
            idx++
        }
        return parts.joinToString(" ")
    }

    private fun banglaUnder1000(num: Int): String {
        val parts = mutableListOf<String>()
        val h = num / 100
        val rem = num % 100
        if (h > 0) parts.add("${bn0to99[h]} শত")
        if (rem > 0) parts.add(bn0to99[rem])
        return parts.joinToString(" ")
    }

    private fun groupSouthAsian(intDigits: String): String {
        if (intDigits.length <= 3) return intDigits
        val last3 = intDigits.takeLast(3)
        val rest = intDigits.dropLast(3)
        val pairs = mutableListOf<String>()
        var i = rest.length
        while (i > 0) {
            val start = (i - 2).coerceAtLeast(0)
            pairs.add(0, rest.substring(start, i))
            i -= 2
        }
        return pairs.joinToString(",") + "," + last3
    }
}
