package org.elifba.content

private const val DOTTED_CIRCLE = "\u25CC"

private const val HAMZAT_WASL = '\u0671'

/** `U+064E` biçimindeki işaret. */
fun markChar(mark: String): Char = mark.removePrefix("U+").toInt(16).toChar()

/** İşaretin tek başına gösterilişi: harfin yerini noktalı daire tutar. */
fun signText(mark: String): String = markChar(mark).let { if (it == HAMZAT_WASL) "$it" else "$DOTTED_CIRCLE$it" }

/**
 * [mark] ile karıştırılabilecek karakterler. Yazı tipi cezmi ve okunmayan harf işaretini aynı
 * çizer; küçük vav ile ye de büyüklerine benzer. Testte bunlar yanlış seçenek olmaz.
 */
fun lookalikes(mark: Char): String = when (mark) {
    '\u0652', '\u06DF' -> "\u0652\u06DF"
    '\u06E5', '\u06E6' -> "\u06E5\u06E6وؤيىئ"
    else -> "$mark"
}

/** Harfin üstün, esre veya ötre ile yazılışı; uzatma elifi hareke almaz. */
fun syllable(letter: Letter, sound: LetterSound): String? {
    val mark = when (sound) {
        LetterSound.FATHA -> '\u064E'
        LetterSound.KASRA -> '\u0650'
        LetterSound.DAMMA -> '\u064F'
        else -> return null
    }
    return when (letter.id) {
        "alif" -> null
        // Hemze kelime başında elif üzerinde, esreliyse altında yazılır.
        "hamza" -> (if (sound == LetterSound.KASRA) "إ" else "أ") + mark
        else -> letter.char + mark
    }
}
