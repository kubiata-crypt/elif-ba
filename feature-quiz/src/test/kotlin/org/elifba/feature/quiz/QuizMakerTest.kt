package org.elifba.feature.quiz

import java.io.File
import org.elifba.content.ContentLibrary
import org.elifba.content.LearningContent
import org.elifba.content.QuranText
import org.elifba.feature.letters.shapesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizMakerTest {
    private val assets = File("../content/src/main/assets")
    private val turkish = library("text-tr.json", includeDrafts = true)

    private fun library(textFile: String?, includeDrafts: Boolean): ContentLibrary {
        val dir = File(assets, "curriculum")
        val learning = LearningContent.parse(
            File(dir, "curriculum.json").readText(),
            textFile?.let { File(dir, it).readText() },
            "[]",
        )
        return ContentLibrary(learning, QuranText.parse(File(assets, QuranText.ASSET_PATH).inputStream()), includeDrafts)
    }

    private fun name(id: String) = turkish.text("letter.$id")?.title

    @Test
    fun everyQuestionHasExactlyOneRightAnswer() {
        val kinds = mutableSetOf<String>()
        for (seed in 0 until 300) {
            for (level in ContentLibrary.READY_LEVELS) {
                val quiz = makeQuiz(level, turkish, { true }, seed)
                assertEquals(QUESTION_COUNT, quiz.size)
                assertEquals("Harf yinelenmiş", QUESTION_COUNT, quiz.map { it.letter.id }.toSet().size)
                quiz.forEach { kinds += it::class.java.simpleName }
                quiz.forEach(::check)
            }
        }
        assertEquals(setOf("LetterByName", "NameByLetter", "LetterBySound", "LetterByShape", "PlaceOfShape"), kinds)
    }

    private fun check(question: Question) {
        val id = question.letter.id
        val options: List<Any> = when (question) {
            is Question.LetterByName -> question.options.also {
                assertEquals(name(id), question.name)
                assertEquals(listOf(question.correct), it.indices.filter { i -> name(it[i].id) == question.name })
            }
            is Question.NameByLetter -> question.names.also { assertEquals(name(id), it[question.correct]) }
            is Question.LetterBySound -> question.options.also {
                assertEquals("letter.${it[question.correct].id}.name", question.clip)
            }
            is Question.LetterByShape -> question.options.also {
                assertNotEquals("Şekil seçeneğin aynısı", question.letter.char, question.shape.text)
                val matching = it.indices.filter { i -> shapesOf(it[i]).any { s -> s.text == question.shape.text } }
                assertEquals(listOf(question.correct), matching)
            }
            is Question.PlaceOfShape -> question.places.also {
                val matching = shapesOf(question.letter).filter { s -> s.text == question.shape.text }.map { s -> s.label }
                assertEquals(listOf(it[question.correct]), matching)
            }
        }
        assertEquals(id, 4, options.toSet().size)
    }

    @Test
    fun sameSeedGivesSameQuiz() {
        assertEquals(makeQuiz("letters", turkish, { true }, 7), makeQuiz("letters", turkish, { true }, 7))
    }

    /** Harf adları çevrilmemiş veya onaylanmamışsa yalnızca şekil soruları sorulur. */
    @Test
    fun withoutNamesOnlyShapesAreAsked() {
        for (content in listOf(library(null, includeDrafts = true), library("text-tr.json", includeDrafts = false))) {
            assertEquals(emptyList<Question>(), makeQuiz("letters", content, { false }, 1))
            assertEquals(QUESTION_COUNT, makeQuiz("forms", content, { false }, 1).size)
            assertTrue(makeQuiz("letters", content, { true }, 1).all { it is Question.LetterBySound })
        }
    }
}
