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

    fun ayahCount(surah: Int): Int = verses.keys.count { it.first == surah }

    companion object {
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
