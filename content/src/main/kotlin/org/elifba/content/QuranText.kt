package org.elifba.content

import java.io.InputStream

/**
 * Tanzil'in Osmanî hatlı Kur'an metni; [ASSET_PATH] dosyasından değiştirilmeden okunur.
 *
 * Tanzil, Fatiha ve Tevbe dışındaki surelerin ilk ayetinin başına besmeleyi de yazar.
 */
class QuranText private constructor(private val verses: Map<Pair<Int, Int>, String>) {
    val verseCount: Int get() = verses.size

    fun verse(surah: Int, ayah: Int): String =
        requireNotNull(verses[surah to ayah]) { "Ayet bulunamadı: $surah:$ayah" }

    /**
     * Ayetin okunan kelimeleri: durak, hizb ve secde işaretleri ile sure başındaki besmele hariç.
     */
    fun words(surah: Int, ayah: Int): List<String> {
        val words = verse(surah, ayah).split(' ').filter { word -> word.any(::isArabicLetter) }
        val startsWithBasmala = ayah == 1 && surah != 1 && surah != 9
        return if (startsWithBasmala) words.drop(BASMALA_WORDS) else words
    }

    /** Durak işaretleriyle birlikte ayet; sure başındaki besmele hariç. */
    fun ayah(surah: Int, ayah: Int): String {
        val text = verse(surah, ayah)
        val startsWithBasmala = ayah == 1 && surah != 1 && surah != 9
        return if (startsWithBasmala) text.split(' ').drop(BASMALA_WORDS).joinToString(" ") else text
    }

    fun words(ref: WordRef): List<String> {
        val words = words(ref.surah, ref.ayah)
        require(ref.last <= words.size) { "Kelime bulunamadı: $ref" }
        return words.subList(ref.first - 1, ref.last)
    }

    fun ayahCount(surah: Int): Int = verses.keys.count { it.first == surah }

    companion object {
        private const val BASMALA_WORDS = 4

        private fun isArabicLetter(c: Char) = c in '\u0621'..'\u064A' || c == '\u0671'

        const val ASSET_PATH = "quran/tanzil-uthmani-1.1.txt"

        fun parse(input: InputStream): QuranText {
            val verses = LinkedHashMap<Pair<Int, Int>, String>()
            input.bufferedReader(Charsets.UTF_8).useLines { lines ->
                for (line in lines) {
                    if (line.isEmpty() || line.startsWith("#")) continue
                    val (surah, ayah, text) = line.split('|', limit = 3)
                    val previous = verses.put(surah.toInt() to ayah.toInt(), text)
                    check(previous == null) { "Yinelenen ayet: $surah:$ayah" }
                }
            }
            return QuranText(verses)
        }
    }
}
