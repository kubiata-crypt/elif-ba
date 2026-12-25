package org.elifba.feature.letters

import java.io.File
import org.elifba.content.LearningContent
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterShapesTest {
    private val letters = File("../content/src/main/assets/curriculum").let { dir ->
        LearningContent.parse(File(dir, "curriculum.json").readText(), null, "[]").curriculum.letters
    }

    @Test
    fun everyLetterButHamzaHasFourPlaces() {
        assertEquals(29, letters.size)
        for (letter in letters) assertEquals(letter.id, if (letter.id == "hamza") 0 else 4, shapesOf(letter).size)
    }

    @Test
    fun onlyConnectingLettersReachForward() {
        fun shapes(id: String) = shapesOf(letters.single { it.id == id }).map { it.text }
        assertEquals(listOf("ب", "ب\u200D", "\u200Dب\u200D", "\u200Dب"), shapes("ba"))
        assertEquals(listOf("د", "د", "\u200Dد", "\u200Dد"), shapes("dal"))
    }

    /** Kendinden sonrakine bağlanmayan altı harf ve hemze. */
    @Test
    fun nonConnectingLettersAreCorrect() {
        assertEquals("ادذرزوء", letters.filterNot { it.connects }.joinToString("") { it.char })
    }
}
