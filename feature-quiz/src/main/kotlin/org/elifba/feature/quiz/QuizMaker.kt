package org.elifba.feature.quiz

import kotlin.random.Random
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.Lesson
import org.elifba.content.Letter
import org.elifba.content.LetterSound
import org.elifba.content.TajwidRules
import org.elifba.content.lookalikes
import org.elifba.content.markChar
import org.elifba.content.signText
import org.elifba.content.syllable
import org.elifba.feature.letters.shapesOf

internal const val QUESTION_COUNT = 10
private const val OPTION_COUNT = 4

/** Bir seçenek veya sorunun üstünde büyük gösterilen yazı. */
internal sealed interface Item {
    /** Harekesiz harf veya harf dizisi. */
    data class Letters(val text: String) : Item

    /** Harekeli hece, işaret, kelime veya ayet. */
    data class Arabic(val text: String) : Item

    /** Ders metnindeki ad. */
    data class Name(val text: String) : Item

    /** Metin kaynağı. */
    data class Label(val id: Int) : Item
}

internal enum class Ask {
    LETTER_BY_NAME,
    NAME_BY_LETTER,
    LETTER_BY_SOUND,
    LETTER_BY_SHAPE,
    PLACE_OF_SHAPE,
    NAME_OF_SIGN,
    WORD_WITH_SIGN,
    HEARD,
    LETTERS_OF_WORD,
    RULE_OF_EXAMPLE,
    EXAMPLE_OF_RULE,
    NEXT_AYAH,
}

internal data class Question(
    val ask: Ask,
    /** Bir testte aynı konu iki kez sorulmaz. */
    val subject: String,
    val options: List<Item>,
    val correct: Int,
    /** Soru cümlesinin içinde geçen ad. */
    val name: String? = null,
    val prompt: Item? = null,
    val clip: String? = null,
    /** Yanlış cevapta tekrar edilecek harf veya ders. */
    val letter: Letter? = null,
    val lesson: String? = null,
)

/** Testi bu dilde ve bu kayıtlarla çözülebilen seviyeler. Yavaştır, ana iş parçacığında çağrılmamalıdır. */
fun quizLevels(content: ContentLibrary, hasClip: (String) -> Boolean): List<String> =
    content.levelIds.filter { makeQuiz(it, content, hasClip, seed = 0).isNotEmpty() }

/**
 * Bir seviyenin soruları. Aynı [seed] aynı soruları verir; ekran dönünce test değişmez.
 *
 * Sorular yalnızca ders verisinden ve doğrulanmış Kur'an metninden üretilir. Ders metni veya kayıt
 * yoksa (çevrilmemiş dil gibi) ona dayanan sorular sorulmaz; yeterli soru çıkmıyorsa liste boştur.
 */
internal fun makeQuiz(level: String, content: ContentLibrary, hasClip: (String) -> Boolean, seed: Int): List<Question> {
    val random = Random(seed)
    val maker = QuizMaker(content, hasClip, random)
    val kinds = when (level) {
        "letters" -> listOf(maker.letterByName(), maker.nameByLetter(), maker.letterBySound())
        "forms" -> listOf(maker.letterByShape(), maker.placeOfShape())
        "vowels" -> listOf(maker.nameOfSign(level), maker.wordWithSign(level), maker.heardSyllable())
        "signs" -> listOf(maker.nameOfSign(level), maker.wordWithSign(level), maker.heardWord(level))
        "reading" -> listOf(maker.lettersOfWord(), maker.heardWord(level))
        "tajwid" -> listOf(maker.ruleOfExample(), maker.exampleOfRule())
        "quran" -> listOf(maker.nextAyah(), maker.heardAyah())
        else -> emptyList()
    }.map { it.shuffled(random) }.filter { it.isNotEmpty() }

    // Soru türleri sırayla gelir; biri tükenirse yerini öbürleri doldurur.
    val quiz = mutableListOf<Question>()
    while (quiz.size < QUESTION_COUNT) {
        val inTurn = kinds.indices.map { kinds[(quiz.size + it) % kinds.size] }
        val asked = quiz.map { it.subject }
        quiz += inTurn.firstNotNullOfOrNull { kind -> kind.find { it.subject !in asked } } ?: return emptyList()
    }
    return quiz
}

private class QuizMaker(
    private val content: ContentLibrary,
    private val hasClip: (String) -> Boolean,
    private val random: Random,
) {
    private val lessons = content.levels.flatMap { it.lessons }

    private fun lessonsOf(vararg levels: String) = content.levels.filter { it.id in levels }.flatMap { it.lessons }

    private fun name(letter: Letter) = content.text("letter.${letter.id}")?.title

    private fun title(lesson: String) = content.text("lesson.$lesson")?.title

    fun letterByName() = content.letters.mapNotNull { letter ->
        val options = letterOptions(letter)
        name(letter)?.let { letterQuestion(Ask.LETTER_BY_NAME, letter, options).copy(name = it) }
    }

    fun nameByLetter() = content.letters.mapNotNull { letter ->
        val options = letterOptions(letter)
        val names = options.map { name(it) ?: return@mapNotNull null }
        letterQuestion(Ask.NAME_BY_LETTER, letter, options)
            .copy(prompt = Item.Letters(letter.char), options = names.map(Item::Name))
    }

    fun letterBySound() = content.letters.mapNotNull { letter ->
        val clip = Clips.letter(letter.id, LetterSound.NAME).takeIf(hasClip) ?: return@mapNotNull null
        letterQuestion(Ask.LETTER_BY_SOUND, letter, letterOptions(letter)).copy(clip = clip)
    }

    fun letterByShape() = content.letters.mapNotNull { letter ->
        // Tek başına yazılışı seçeneklerin aynısı olurdu.
        val shape = shapesOf(letter).filter { it.text != letter.char }.randomOrNull(random) ?: return@mapNotNull null
        letterQuestion(Ask.LETTER_BY_SHAPE, letter, letterOptions(letter)).copy(prompt = Item.Letters(shape.text))
    }

    /** Bağlanmayan harflerin iki yazılışı aynıdır; tı ve zı da her yerde aynı görünür. */
    fun placeOfShape() = content.letters.filter { it.connects && it.id !in SAME_EVERYWHERE }.map { letter ->
        val shapes = shapesOf(letter)
        val correct = random.nextInt(shapes.size)
        Question(
            ask = Ask.PLACE_OF_SHAPE,
            subject = letter.id,
            options = shapes.map { Item.Label(it.label) },
            correct = correct,
            prompt = Item.Letters(shapes[correct].text),
            letter = letter,
        )
    }

    fun nameOfSign(level: String): List<Question> {
        val signs = lessonsOf(level).filter { it.marks.isNotEmpty() }
        return signs.mapNotNull { lesson ->
            val others = signs.filter { other -> other.marks.none { markChar(it) in confusable(lesson) } }
            val options = pick(lesson.id, others.map { it.id }) ?: return@mapNotNull null
            val names = options.map { Item.Name(title(it) ?: return@mapNotNull null) }
            Question(
                ask = Ask.NAME_OF_SIGN,
                subject = lesson.id,
                options = names,
                correct = options.indexOf(lesson.id),
                prompt = Item.Arabic(signText(lesson.marks.random(random))),
                lesson = lesson.id,
            )
        }
    }

    /** Yanlış kelimelerin hiçbirinde aranan işaret bulunmaz. */
    fun wordWithSign(level: String): List<Question> {
        val signs = lessonsOf(level).filter { it.marks.isNotEmpty() }
        val words = lessonsOf("vowels", level).flatMap { it.examples }.map(content::words)
        return signs.flatMap { lesson ->
            val without = words.filter { word -> word.none { it in confusable(lesson) } }
            lesson.examples.mapNotNull { example ->
                val word = content.words(example)
                val mark = lesson.marks.first { markChar(it) in word }
                arabicQuestion(Ask.WORD_WITH_SIGN, word, without)
                    ?.copy(prompt = Item.Arabic(signText(mark)), lesson = lesson.id)
            }
        }
    }

    private fun confusable(lesson: Lesson) = lesson.marks.joinToString("") { lookalikes(markChar(it)) }

    /** Aynı harfin üstünlü, esreli ve ötreli okunuşundan duyulanı bulma. */
    fun heardSyllable() = content.letters.mapNotNull { letter ->
        val sounds = listOf(LetterSound.FATHA, LetterSound.KASRA, LetterSound.DAMMA)
        val correct = random.nextInt(sounds.size)
        val clip = Clips.letter(letter.id, sounds[correct]).takeIf(hasClip) ?: return@mapNotNull null
        val syllables = sounds.map { Item.Arabic(syllable(letter, it) ?: return@mapNotNull null) }
        Question(Ask.HEARD, letter.id, syllables, correct, clip = clip, letter = letter)
    }

    fun heardWord(level: String): List<Question> {
        val levelLessons = lessonsOf(level)
        val words = levelLessons.flatMap { it.examples }.map(content::words)
        return levelLessons.flatMap { lesson ->
            lesson.examples.mapNotNull { example ->
                val clip = Clips.word(example).takeIf(hasClip) ?: return@mapNotNull null
                arabicQuestion(Ask.HEARD, content.words(example), words)?.copy(clip = clip, lesson = lesson.id)
            }
        }
    }

    /** Bitişik yazılmış kelimeyi harflerine ayırma; yanlışlarda tek harf değişiktir. */
    fun lettersOfWord() = lessonsOf("vowels", "signs", "reading").flatMap { lesson ->
        lesson.examples.map(content::words).mapNotNull { word ->
            val letters = lettersIn(word) ?: return@mapNotNull null
            val changed = letters.indices.flatMap { i ->
                val letter = content.letters.find { it.char == letters[i].toString() }
                if (letter == null) {
                    emptyList()
                } else {
                    similar(letter).map { letters.replaceRange(i, i + 1, it.char) }
                }
            }
            val options = pick(letters, changed) ?: return@mapNotNull null
            Question(
                ask = Ask.LETTERS_OF_WORD,
                subject = word,
                options = options.map { Item.Letters(it.toList().joinToString(" ")) },
                correct = options.indexOf(letters),
                prompt = Item.Arabic(word),
                lesson = lesson.id,
            )
        }
    }

    /** Okunduğu yazımdan farklı harf içermeyen kısa kelimelerin harfleri. */
    private fun lettersIn(word: String): String? = word.filter { it in '\u0621'..'\u064A' }
        .takeIf { it.length in 3..5 && word.none { c -> c == ' ' || c in UNUSUAL_SPELLING } }

    private val rules get() = lessonsOf("tajwid").filter { it.id in TajwidRules.LESSONS && title(it.id) != null }

    /** Seçeneklerdeki öbür kuralların hiçbiri örnekte bulunmaz. */
    fun ruleOfExample() = rules.flatMap { lesson ->
        lesson.examples.mapNotNull { example ->
            val words = content.words(example)
            val present = TajwidRules.find(words)
            val options = pick(lesson.id, rules.map { it.id } - present) ?: return@mapNotNull null
            Question(
                ask = Ask.RULE_OF_EXAMPLE,
                subject = words,
                options = options.map { Item.Name(title(it).orEmpty()) },
                correct = options.indexOf(lesson.id),
                prompt = Item.Arabic(words),
                lesson = lesson.id,
            )
        }
    }

    fun exampleOfRule(): List<Question> {
        val examples = rules.flatMap { it.examples }.map(content::words)
        return rules.flatMap { lesson ->
            val without = examples.filter { lesson.id !in TajwidRules.find(it) }
            lesson.examples.mapNotNull { example ->
                arabicQuestion(Ask.EXAMPLE_OF_RULE, content.words(example), without)
                    ?.copy(name = title(lesson.id), lesson = lesson.id)
            }
        }
    }

    fun nextAyah(): List<Question> {
        val surahs = passages()
        val all = surahs.flatMap { it.ayahs }
        return surahs.flatMap { (_, ayahs, lesson) ->
            ayahs.zipWithNext().mapNotNull { (ayah, next) ->
                // İki kez geçen veya başka bir ayetin sonu olan ayetin devamı tek değildir.
                if (ayahs.count { it.endsWith(ayah) } > 1) return@mapNotNull null
                arabicQuestion(Ask.NEXT_AYAH, next, all - ayah)
                    ?.copy(subject = ayah, prompt = Item.Arabic(ayah), lesson = lesson.id)
            }
        }
    }

    fun heardAyah(): List<Question> {
        val surahs = passages()
        val all = surahs.flatMap { it.ayahs }
        return surahs.flatMap { (surah, ayahs, lesson) ->
            ayahs.mapIndexedNotNull { i, ayah ->
                val clip = Clips.ayah(surah, i + 1).takeIf(hasClip) ?: return@mapIndexedNotNull null
                arabicQuestion(Ask.HEARD, ayah, all)?.copy(clip = clip, lesson = lesson.id)
            }
        }
    }

    private data class Passage(val surah: String, val ayahs: List<String>, val lesson: Lesson)

    private fun passages() = lessonsOf("quran").flatMap { lesson ->
        lesson.passages.map { Passage(it, content.ayahs(it), lesson) }
    }

    private fun letterQuestion(ask: Ask, letter: Letter, options: List<Letter>) = Question(
        ask = ask,
        subject = letter.id,
        options = options.map { Item.Letters(it.char) },
        correct = options.indexOf(letter),
        letter = letter,
    )

    private fun arabicQuestion(ask: Ask, correct: String, others: List<String>): Question? {
        val options = pick(correct, others) ?: return null
        return Question(ask, subject = correct, options.map(Item::Arabic), options.indexOf(correct))
    }

    /** [correct] ile birbirinden farklı üç yanlış; yeterince yanlış yoksa `null`. */
    private fun pick(correct: String, others: List<String>): List<String>? {
        val wrong = (others.distinct() - correct).shuffled(random).take(OPTION_COUNT - 1)
        return if (wrong.size < OPTION_COUNT - 1) null else (wrong + correct).shuffled(random)
    }

    /** Doğru harf ile üç yanlış; yanlışlar önce karıştırılabilecek harflerdir. */
    private fun letterOptions(letter: Letter): List<Letter> {
        val similar = similar(letter)
        val others = (content.letters - letter - similar).shuffled(random)
        return ((similar + others).take(OPTION_COUNT - 1) + letter).shuffled(random)
    }

    /** Aynı derste öğretilen, birbirine benzeyen harfler. */
    private fun similar(letter: Letter): List<Letter> {
        val ids = lessons.map { it.letters }.filter { letter.id in it && it.size <= MAX_SIMILAR }.flatten()
        return content.letters.filter { it != letter && it.id in ids }.shuffled(random)
    }

    private companion object {
        const val MAX_SIMILAR = 5
        val SAME_EVERYWHERE = setOf("tah", "zah")

        /** Uzatma çizgisi, vasıl elifi, küçük elif, vav ve ye. */
        const val UNUSUAL_SPELLING = "\u0640\u0671\u0670\u06E5\u06E6\u06DF"
    }
}
