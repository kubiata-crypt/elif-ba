package org.elifba.content

/**
 * Kur'an'daki bir veya birkaç kelimenin adresi: `sure:ayet:kelime` ya da `sure:ayet:ilk-son`.
 *
 * Ders içeriği Kur'an kelimesini yazmaz, adresini verir; kelime doğrulanmış metinden alınır.
 */
data class WordRef(val surah: Int, val ayah: Int, val first: Int, val last: Int) {
    companion object {
        private val PATTERN = Regex("""(\d+):(\d+):(\d+)(?:-(\d+))?""")

        fun parse(text: String): WordRef {
            val match = requireNotNull(PATTERN.matchEntire(text)) { "Geçersiz kelime adresi: $text" }
            val (surah, ayah, first, last) = match.destructured
            val ref = WordRef(surah.toInt(), ayah.toInt(), first.toInt(), last.ifEmpty { first }.toInt())
            require(ref.first in 1..ref.last) { "Geçersiz kelime aralığı: $text" }
            return ref
        }
    }
}
