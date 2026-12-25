package org.elifba.feature.quiz

import java.io.File
import org.elifba.content.ContentLibrary
import org.elifba.content.LearningContent
import org.elifba.content.LetterSound
import org.elifba.content.QuranText
import org.elifba.content.TajwidRules
import org.elifba.content.lookalikes
import org.elifba.content.markChar
import org.elifba.content.syllable
import org.elifba.feature.letters.shapesOf
import org.junit.Assert.assertEquals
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

    private fun text(item: Item) = when (item) {
        is Item.Letters -> item.text
        is Item.Arabic -> item.text
        is Item.Name -> item.text
        is Item.Label -> item.id.toString()
    }

    @Test
    fun everyQuestionHasExactlyOneRightAnswer() {
        val asked = mutableSetOf<Ask>()
        for (seed in 0 until 200) {
            for (level in turkish.levelIds) {
                val quiz = makeQuiz(level, turkish, { true }, seed)
                assertEquals(QUESTION_COUNT, quiz.size)
                assertEquals("Konu yinelenmiş", QUESTION_COUNT, quiz.map { it.subject }.toSet().size)
                quiz.forEach(::check)
                asked += quiz.map { it.ask }
            }
        }
        assertEquals(Ask.entries.toSet(), asked)
    }

    /** Doğru cevap, soruyu üreten koddan bağımsız olarak veriden yeniden bulunur. */
    private fun check(question: Question) {
        val options = question.options.map(::text)
        val prompt = question.prompt?.let(::text).orEmpty()
        val letters = turkish.letters
        fun letter(char: String) = letters.single { it.char == char }
        val isRight: (String) -> Boolean = when (question.ask) {
            Ask.LETTER_BY_NAME -> { option -> name(letter(option).id) == question.name }
            Ask.NAME_BY_LETTER -> { option -> option == name(letter(prompt).id) }
            Ask.LETTER_BY_SOUND -> { option -> question.clip == "letter.${letter(option).id}.name" }
            Ask.LETTER_BY_SHAPE -> { option -> shapesOf(letter(option)).any { it.text == prompt } }
            Ask.PLACE_OF_SHAPE -> { option ->
                shapesOf(question.letter!!).filter { it.text == prompt }.map { it.label.toString() } == listOf(option)
            }
            Ask.NAME_OF_SIGN -> { option ->
                val lesson = lessons.single { "lesson.${it.id}".let(turkish::text)?.title == option }
                lesson.marks.any { markChar(it) in lookalikes(prompt.last()) }
            }
            Ask.WORD_WITH_SIGN -> { option -> option.any { it in lookalikes(prompt.last()) } }
            Ask.HEARD -> { option -> option in textsOf(question.clip!!) }
            Ask.LETTERS_OF_WORD -> { option -> option.replace(" ", "") == prompt.filter { it in '\u0621'..'\u064A' } }
            Ask.RULE_OF_EXAMPLE -> { option -> option in rulesIn(prompt) }
            Ask.EXAMPLE_OF_RULE -> { option -> question.name in rulesIn(option) }
            Ask.NEXT_AYAH -> { option -> lessons.flatMap { it.passages }.any { "$prompt $option" in turkish.ayahs(it).joinToString(" ") } }
        }
        assertEquals("$question", listOf(question.correct), options.indices.filter { isRight(options[it]) })
        assertEquals("$question", if (question.clip != null && question.letter != null && question.ask == Ask.HEARD) 3 else 4, options.toSet().size)
        assertTrue("$question", question.letter != null || question.lesson in lessons.map { it.id })
    }

    private val lessons = turkish.levels.flatMap { it.lessons }

    private fun rulesIn(words: String) = TajwidRules.find(words).map { turkish.text("lesson.$it")?.title }

    /** Kayıt kimliğinin okunuşu. */
    private fun textsOf(clip: String): List<String> {
        val parts = clip.split('.')
        return when (parts[0]) {
            "letter" -> listOfNotNull(
                syllable(turkish.letters.single { it.id == parts[1] }, LetterSound.entries.single { it.key == parts[2] }),
            )
            "word" -> listOf(turkish.words(parts.drop(1).joinToString(":")))
            else -> listOf(turkish.ayahs(parts[1])[parts[2].toInt() - 1])
        }
    }

    @Test
    fun sameSeedGivesSameQuiz() {
        for (level in turkish.levelIds) {
            assertEquals(makeQuiz(level, turkish, { true }, 7), makeQuiz(level, turkish, { true }, 7))
        }
    }

    /** Ders metni çevrilmemişse yalnızca yazıya ve doğrulanmış metne dayanan sorular sorulur. */
    @Test
    fun untranslatedLanguageHasNoNameQuestions() {
        val untranslated = library(null, includeDrafts = true)
        assertEquals(listOf("forms", "vowels", "signs", "reading", "quran"), quizLevels(untranslated) { false })
        val named = setOf(Ask.LETTER_BY_NAME, Ask.NAME_BY_LETTER, Ask.NAME_OF_SIGN, Ask.RULE_OF_EXAMPLE, Ask.EXAMPLE_OF_RULE)
        for (level in untranslated.levelIds) {
            assertTrue(makeQuiz(level, untranslated, { true }, 1).none { it.ask in named })
        }
    }

    @Test
    fun everyLanguageHasEveryQuiz() {
        for (language in listOf("tr", "en", "ar", "de", "fr", "es", "ru", "id", "ur")) {
            assertEquals(language, turkish.levelIds, quizLevels(library("text-$language.json", includeDrafts = true)) { false })
        }
    }

    /** Yayın sürümünde onaysız derslerin testi açılmaz. */
    @Test
    fun unapprovedLessonsAreNotTestedInRelease() {
        assertEquals(listOf("forms"), quizLevels(library("text-tr.json", includeDrafts = false)) { false })
    }
}
