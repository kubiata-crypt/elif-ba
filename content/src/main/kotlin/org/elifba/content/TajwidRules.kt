package org.elifba.content

/**
 * Bir Kur'an ibaresinde harflerinden ve işaretlerinden kesin olarak anlaşılan tecvid kuralları.
 *
 * Test sorularında yanlış seçeneğin aslında doğru olmasını önler ve ders örneklerini denetler.
 * Durmaya bağlı olanlar (arız ve lin med gibi) burada yoktur.
 */
object TajwidRules {
    /** Derslerin kimlikleri. */
    val LESSONS = setOf(
        "ghunnah", "izhar", "ikhfa", "iqlab", "idgham-ghunnah", "idgham-no-ghunnah",
        "mim-izhar", "mim-ikhfa", "mim-idgham", "madd-muttasil", "madd-munfasil", "madd-lazim",
    )

    private const val SHADDA = '\u0651'
    private const val SUKUN = '\u0652'
    private const val MADDA = '\u0653'
    private const val TATWEEL = '\u0640'
    private const val HAMZAT_WASL = '\u0671'
    private const val VOWELS = "\u064E\u064F\u0650"
    private const val TANWIN = "\u064B\u064C\u064D"

    /** Mushafta iklabı gösteren küçük mimler. */
    private const val SMALL_MEEM = "\u06E2\u06ED"
    private const val HAMZA = "ءأؤإئآ"
    private const val THROAT = HAMZA + "هعحغخ"
    private const val IKHFA = "تثجدذزسشصضطظفقك"

    /** Gunne ile okunan diğer kurallar. */
    private val WITH_GHUNNAH = setOf("ikhfa", "iqlab", "idgham-ghunnah", "mim-ikhfa", "mim-idgham")

    private class Sign(val char: Char, val word: Int) {
        var marks = ""

        fun has(any: String) = marks.any { it in any }
        val isSakin get() = !has(VOWELS + TANWIN + SHADDA)
    }

    /** [text], aralarında tek boşluk olan kelimelerdir. */
    fun find(text: String): Set<String> {
        val signs = split(text)
        val rules = mutableSetOf<String>()
        signs.forEachIndexed { i, sign ->
            val next = signs.getOrNull(i + 1)
            // Tenvinin yanındaki elif okunmaz; sonraki ses öbür kelimenin ilk harfidir.
            val nextWord = signs.getOrNull(signs.indexOfFirst { it.word > sign.word })
            if (sign.has(TANWIN)) {
                if (nextWord != null) noon(nextWord, joinsWords = true)?.let { rules += it }
            } else if (sign.char == 'ن' && sign.isSakin && next != null) {
                noon(next, joinsWords = next.word != sign.word)?.let { rules += it }
            } else if (sign.char == 'م' && sign.isSakin && next != null) {
                mim(next)?.let { rules += it }
            }
            if (sign.has(SMALL_MEEM)) rules += "iqlab"
            if (sign.char in "نم" && SHADDA in sign.marks) rules += "ghunnah"
            if (MADDA in sign.marks && next != null) madd(next, sameWord = next.word == sign.word)?.let { rules += it }
        }
        if (rules.any { it in WITH_GHUNNAH }) rules += "ghunnah"
        return rules
    }

    private fun split(text: String): List<Sign> {
        val signs = mutableListOf<Sign>()
        text.split(' ').forEachIndexed { word, chars ->
            for (c in chars) {
                if (c in '\u0621'..'\u064A' || c == HAMZAT_WASL) signs += Sign(c, word) else signs.last().marks += c
            }
        }
        return signs
    }

    /** Vasıl hemzesinden önce nun harekelenir, kural uygulanmaz. */
    private fun noon(next: Sign, joinsWords: Boolean): String? = when (next.char) {
        in THROAT -> "izhar"
        'ب' -> "iqlab"
        // Aynı kelimede (dünya, sınvan) idgam yapılmaz.
        in "ينمو" -> if (joinsWords) "idgham-ghunnah" else "izhar"
        in "لر" -> "idgham-no-ghunnah"
        in IKHFA -> "ikhfa"
        else -> null
    }

    private fun mim(next: Sign): String? = when (next.char) {
        'ب' -> "mim-ikhfa"
        'م' -> "mim-idgham"
        HAMZAT_WASL, 'ا', TATWEEL -> null
        else -> "mim-izhar"
    }

    private fun madd(next: Sign, sameWord: Boolean): String? = when {
        !sameWord -> if (next.char in HAMZA) "madd-munfasil" else null
        next.char in HAMZA -> "madd-muttasil"
        next.has("$SHADDA$SUKUN") -> "madd-lazim"
        else -> null
    }
}
