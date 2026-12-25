package org.elifba.content

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TajwidRulesTest {
    private val quran = QuranText.parse(File("src/main/assets", QuranText.ASSET_PATH).inputStream())
    private val lessons = LearningContent.parse(
        File("src/main/assets", LearningContent.ASSET_DIR).resolve("curriculum.json").readText(), null, "[]",
    ).curriculum.levels.single { it.id == "tajwid" }.lessons

    private fun words(ref: String) = quran.words(WordRef.parse(ref)).joinToString(" ")

    @Test
    fun everyLessonExampleContainsItsRule() {
        assertTrue(lessons.map { it.id }.containsAll(TajwidRules.LESSONS))
        for (lesson in lessons.filter { it.id in TajwidRules.LESSONS }) {
            assertTrue(lesson.id, lesson.examples.isNotEmpty())
            for (example in lesson.examples) {
                val found = TajwidRules.find(words(example))
                assertTrue("${lesson.id} $example ${words(example)}: $found", lesson.id in found)
            }
        }
    }

    /**
     * Mushaf iklabı küçük mimle, idgamı (vav ve ye dışında) sonraki kelimenin
     * şeddesiyle gösterir. Harflerden bulunan sonuç bütün Kur'an'da bu işaretlerle aynı olmalıdır.
     */
    @Test
    fun rulesAgreeWithTheMarksOfTheWholeMushaf() {
        val smallMeem = Regex("[\u06E2\u06ED]")
        val wrong = mutableListOf<String>()
        var iqlab = 0
        var idgham = 0
        for (surah in 1..114) for (ayah in 1..quran.ayahCount(surah)) {
            for (pair in quran.words(surah, ayah).zipWithNext()) {
                val (first, second) = pair
                // Yalnızca iki kelimenin birleştiği yer: ilkinin son harfi ve sonrası.
                val end = first.substring(first.dropLastWhile { it !in "\u0646\u0645\u064B\u064C\u064D" }.length.let { maxOf(0, it - 1) })
                val tail = if (end.first() in "\u064B\u064C\u064D") "ت$end" else end
                if (tail.count { it in '\u0621'..'\u064A' && it != 'ا' && it != 'ى' } != 1) continue
                val found = TajwidRules.find("${tail.replace(smallMeem, "")} ${second.replace(smallMeem, "")}") -
                    TajwidRules.find(second.replace(smallMeem, ""))
                val joins = found.any { it.startsWith("idgham") || it == "mim-idgham" }
                if ("iqlab" in found != smallMeem.containsMatchIn(tail)) wrong += "iklab $surah:$ayah $first $second"
                val shadda = second.drop(1).takeWhile { it !in '\u0621'..'\u064A' }.contains('\u0651')
                // Vav ve ye'de nun bütünüyle kaybolmaz; mushaf bu iki harfe şedde koymaz.
                if (joins && second.first() in "\u0648\u064A") continue
                if (joins != shadda) wrong += "idgam $surah:$ayah $first $second"
                if ("iqlab" in found) iqlab++
                if (joins) idgham++
            }
        }
        // Hafs burada sekte yapar, idgam yapmaz; mushaf da şedde yazmaz.
        assertEquals(listOf("idgam 75:27"), wrong.map { it.split(' ').take(2).joinToString(" ") })
        assertTrue("$iqlab iklab, $idgham idgam", iqlab > 200 && idgham > 1000)
    }
}
