package org.elifba.feature.quiz

import kotlin.random.Random
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.Letter
import org.elifba.content.LetterSound
import org.elifba.feature.letters.LetterShape
import org.elifba.feature.letters.shapesOf

const val QUESTION_COUNT = 10
private const val OPTION_COUNT = 4

/** Seçenekler harf kimliğidir; [PlaceOfShape] sorusunda ise yerin metin kaynağıdır. */
internal sealed interface Question {
    val letter: Letter
    val correct: Int

    /** Adı verilen harfi bulma. */
    data class LetterByName(
        override val letter: Letter,
        val name: String,
        val options: List<Letter>,
        override val correct: Int,
    ) : Question

    /** Harfin adını bulma. */
    data class NameByLetter(
        override val letter: Letter,
        val names: List<String>,
        override val correct: Int,
    ) : Question

    /** Duyulan harfi bulma. */
    data class LetterBySound(
        override val letter: Letter,
        val clip: String,
        val options: List<Letter>,
        override val correct: Int,
    ) : Question

    /** Kelime içindeki şeklinden harfi tanıma. */
    data class LetterByShape(
        override val letter: Letter,
        val shape: LetterShape,
        val options: List<Letter>,
        override val correct: Int,
    ) : Question

    /** Şeklin kelimenin neresinde kullanıldığını bulma. */
    data class PlaceOfShape(
        override val letter: Letter,
        val shape: LetterShape,
        val places: List<Int>,
        override val correct: Int,
    ) : Question
}

/**
 * Bir seviyenin soruları. Aynı [seed] aynı soruları verir; ekran dönünce test değişmez.
 *
 * Sorular yalnızca harf verisinden üretilir. Harf adı ve kayıt yoksa (çevrilmemiş dil gibi)
 * o sorular sorulmaz; hiç soru çıkmıyorsa liste boştur.
 */
internal fun makeQuiz(level: String, content: ContentLibrary, hasClip: (String) -> Boolean, seed: Int): List<Question> {
    val random = Random(seed)
    val makers: List<(Letter) -> Question?> = when (level) {
        "letters" -> listOf(
            { letterByName(it, content, random) },
            { nameByLetter(it, content, random) },
            { letterBySound(it, content, hasClip, random) },
        )
        "forms" -> listOf({ letterByShape(it, content, random) }, { placeOfShape(it, random) })
        else -> emptyList()
    }
    val letters = content.letters.shuffled(random)
    val possible = makers.map { make -> letters.mapNotNull(make) }.filter { it.isNotEmpty() }
    if (possible.isEmpty()) return emptyList()

    // Soru türleri sırayla gelir, her harf bir kez sorulur.
    val asked = mutableSetOf<String>()
    return List(QUESTION_COUNT) { i -> possible[i % possible.size].first { it.letter.id !in asked }.also { asked += it.letter.id } }
}

private fun name(letter: Letter, content: ContentLibrary) = content.text("letter.${letter.id}")?.title

private fun letterByName(letter: Letter, content: ContentLibrary, random: Random): Question? {
    val name = name(letter, content) ?: return null
    val options = options(letter, content, random)
    return Question.LetterByName(letter, name, options, options.indexOf(letter))
}

private fun nameByLetter(letter: Letter, content: ContentLibrary, random: Random): Question? {
    val options = options(letter, content, random)
    val names = options.map { name(it, content) ?: return null }
    return Question.NameByLetter(letter, names, options.indexOf(letter))
}

private fun letterBySound(
    letter: Letter,
    content: ContentLibrary,
    hasClip: (String) -> Boolean,
    random: Random,
): Question? {
    val clip = Clips.letter(letter.id, LetterSound.NAME).takeIf(hasClip) ?: return null
    val options = options(letter, content, random)
    return Question.LetterBySound(letter, clip, options, options.indexOf(letter))
}

private fun letterByShape(letter: Letter, content: ContentLibrary, random: Random): Question? {
    // Tek başına yazılışı seçeneklerin aynısı olurdu.
    val shape = shapesOf(letter).filter { it.text != letter.char }.randomOrNull(random) ?: return null
    val options = options(letter, content, random)
    return Question.LetterByShape(letter, shape, options, options.indexOf(letter))
}

private fun placeOfShape(letter: Letter, random: Random): Question? {
    // Bağlanmayan harflerin iki yazılışı aynıdır; tı ve zı da her yerde aynı görünür.
    if (!letter.connects || letter.id in SAME_EVERYWHERE) return null
    val shapes = shapesOf(letter)
    val correct = random.nextInt(shapes.size)
    return Question.PlaceOfShape(letter, shapes[correct], shapes.map { it.label }, correct)
}

private val SAME_EVERYWHERE = setOf("tah", "zah")

/** Doğru harf ile üç yanlış; yanlışlar önce aynı derste geçen, karıştırılabilecek harflerdir. */
private fun options(letter: Letter, content: ContentLibrary, random: Random): List<Letter> {
    val similarIds = content.levels.flatMap { it.lessons }.map { it.letters }.filter { letter.id in it && it.size <= 5 }
        .flatten().toSet()
    val (similar, others) = (content.letters - letter).shuffled(random).partition { it.id in similarIds }
    return ((similar + others).take(OPTION_COUNT - 1) + letter).shuffled(random)
}
