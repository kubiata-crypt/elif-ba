package org.elifba.content

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranTextTest {
    private val file = File("src/main/assets", QuranText.ASSET_PATH)
    private val quran = QuranText.parse(file.inputStream())

    @Test
    fun everySurahHasItsFullAyahCount() {
        val expected = listOf(
            7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99,
            128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
            34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37,
            35, 38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13,
            14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40,
            31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20,
            15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5,
            4, 7, 3, 6, 3, 5, 4, 5, 6,
        )
        assertEquals(expected, (1..114).map(quran::ayahCount))
        assertEquals(6236, quran.verseCount)
    }

    @Test
    fun readsVersesUnchanged() {
        val lines = file.readLines().filter { it.isNotEmpty() && !it.startsWith("#") }
        val parsed = (1..114).flatMap { surah ->
            (1..quran.ayahCount(surah)).map { ayah -> "$surah|$ayah|${quran.verse(surah, ayah)}" }
        }
        assertEquals(lines, parsed)
    }

    @Test
    fun keepsTanzilCopyrightNotice() {
        val text = file.readText()
        assertTrue("Copyright (C) 2007-2026 Tanzil Project" in text)
        assertTrue("CHANGING IT IS NOT ALLOWED" in text)
    }

    /** Derste gösterilen sure, kaynaktaki ayetin aynısıdır; yalnızca besmele ayrılır. */
    @Test
    fun surahLessonsShowTheExactText() {
        val basmala = quran.verse(1, 1)
        for (surah in listOf(103, 105, 106, 108, 109, 110, 112, 113, 114)) {
            assertEquals(quran.verse(surah, 1), "$basmala ${quran.ayah(surah, 1)}")
            assertEquals(quran.verse(surah, 2), quran.ayah(surah, 2))
        }
        assertEquals(basmala, quran.ayah(1, 1))
    }
}
