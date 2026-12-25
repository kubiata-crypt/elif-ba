package org.elifba.content

import java.io.File
import java.text.Normalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningContentTest {
    private val dir = File("src/main/assets", LearningContent.ASSET_DIR)
    private val quran = QuranText.parse(File("src/main/assets", QuranText.ASSET_PATH).inputStream())
    private val content = LearningContent.parse(
        File(dir, "curriculum.json").readText(),
        File(dir, "text-tr.json").readText(),
        File(dir, "approvals.json").readText(),
    )
    private val curriculum = content.curriculum
    private val lessons = curriculum.levels.flatMap { it.lessons }

    @Test
    fun everyItemHasExactlyOneText() {
        val ids = lessons.map { it.id } + curriculum.levels.map { it.id }
        assertEquals("Yinelenen kimlik", ids.size, ids.toSet().size)
        assertEquals(content.itemIds, content.text.items.keys)
        assertEquals(curriculum.levels.map { it.id }.toSet(), content.text.levels.keys)
        for ((id, item) in content.text.items) {
            assertTrue(id, item.title.isNotBlank() && item.body.isNotEmpty() && item.body.all(String::isNotBlank))
        }
    }

    @Test
    fun referencesExist() {
        val letterIds = curriculum.letters.map { it.id }
        assertEquals(29, letterIds.toSet().size)
        for (lesson in lessons) {
            assertTrue(lesson.id, letterIds.containsAll(lesson.letters))
            lesson.examples.forEach { quran.words(WordRef.parse(it)) }
            lesson.passages.forEach { assertTrue(quran.ayahCount(it.toInt()) > 0) }
        }
        curriculum.letters.forEach { assertTrue(it.id, it.makhraj in curriculum.makharij) }
        content.text.items.values.flatMap { it.sources }.forEach { assertTrue(it, it in content.text.sources) }
    }

    @Test
    fun everyLevelEndsWithItsOnlyTest() {
        for (level in curriculum.levels) {
            assertEquals(level.id, listOf(level.lessons.last()), level.lessons.filter { it.kind == LessonKind.TEST })
        }
    }

    @Test
    fun firstLevelTeachesEveryLetter() {
        val taught = curriculum.levels.first().lessons.flatMap { it.letters }.toSet()
        assertEquals(curriculum.letters.map { it.id }.toSet(), taught)
    }

    @Test
    fun letterExamplesShowTheLetterInItsPlace() {
        for (letter in curriculum.letters) {
            val char = letter.char.single()
            fun word(ref: String) = letters(quran.words(WordRef.parse(ref)).single())
            letter.start?.let { assertEquals("${letter.id} başta", char, word(it).first()) }
            letter.middle?.let { assertTrue("${letter.id} ortada", char in word(it).drop(1).dropLast(1)) }
            letter.end?.let { assertEquals("${letter.id} sonda", char, word(it).last()) }
        }
    }

    /** Harfin yanında gösterilen bitişik şekil, örnek kelimede de görünmeli. */
    @Test
    fun letterExamplesShowTheJoinedShape() {
        val nonConnecting = "\u0621\u0622\u0623\u0624\u0625\u0627\u0629\u062F\u0630\u0631\u0632\u0648\u0671"
        for (letter in curriculum.letters) {
            for (ref in listOfNotNull(letter.middle, letter.end)) {
                val word = quran.words(WordRef.parse(ref)).single()
                    .filter { it in '\u0621'..'\u064A' && it != '\u0640' || it == '\u0671' }
                val joined = word.indices.drop(1).any { i ->
                    letters(word[i].toString()).first() == letter.char.single() &&
                        word[i - 1] !in nonConnecting && (ref != letter.end || i == word.lastIndex)
                }
                assertTrue("${letter.id} $ref $word", joined)
            }
        }
    }

    @Test
    fun draftsAreHiddenUnlessAskedFor() {
        assertEquals("Be", content.visibleText("letter.ba", includeDrafts = true)?.title)
        val unapproved = LearningContent(curriculum, content.text, emptyList())
        assertEquals(null, unapproved.visibleText("letter.ba", includeDrafts = false))
    }

    @Test
    fun languageWithoutTextShowsNoText() {
        val untranslated = LearningContent.parse(File(dir, "curriculum.json").readText(), null, "[]")
        assertEquals(29, untranslated.curriculum.letters.size)
        assertEquals(null, untranslated.visibleText("letter.ba", includeDrafts = true))
        assertEquals(emptyList<Level>(), untranslated.levels(includeDrafts = false))
    }

    /** Kolaydan zora: tecvid öncesindeki örneklerde henüz öğretilmemiş işaret bulunmaz. */
    @Test
    fun examplesUseOnlyMarksAlreadyTaught() {
        // Hemze ilk seviyede öğretilir; ayrı kodlanmış olanı da serbesttir.
        val known = mutableSetOf('\u0654', '\u0655')
        val checked = curriculum.levels.dropWhile { it.id != "vowels" }.takeWhile { it.id != "tajwid" }
        for (lesson in checked.flatMap { it.lessons }) {
            known += lesson.marks.map { it.removePrefix("U+").toInt(16).toChar() }
            for (example in lesson.examples) {
                val marks = quran.words(WordRef.parse(example)).joinToString("").filter(::isMark)
                val unknown = marks.filterNot { it in known }.map { "U+%04X".format(it.code) }
                assertEquals("${lesson.id} $example", emptyList<String>(), unknown)
            }
        }
    }

    @Test
    fun tajwidAndMakharijTextsNameTheirSource() {
        val tajwid = curriculum.levels.single { it.id == "tajwid" }.lessons
            .filter { it.kind == LessonKind.LESSON }.map { "lesson.${it.id}" }
        val required = tajwid + curriculum.makharij.map { "makhraj.$it" } + curriculum.letters.map { "letter.${it.id}" }
        for (id in required) assertTrue(id, content.text.items.getValue(id).sources.isNotEmpty())
    }

    @Test
    fun onlyApprovedTextReachesRelease() {
        val lesson = lessons.first { it.letters.isNotEmpty() && it.kind == LessonKind.LESSON }
        val letters = curriculum.letters.filter { it.id in lesson.letters }
        val needed = letters.flatMap { listOf("letter.${it.id}", "makhraj.${it.makhraj}") } + "lesson.${lesson.id}"
        fun release(items: List<String>, hash: (String) -> String) =
            LearningContent(curriculum, content.text, items.map { Approval("tr", it, hash(it), "Test", "2026-01-01") })
                .levels(includeDrafts = false).flatMap { it.lessons }

        assertEquals(listOf(lesson), release(needed, content::hash))
        assertEquals("Harfi onaysız ders", emptyList<Lesson>(), release(needed.drop(1), content::hash))
        assertEquals("Metni değişmiş ders", emptyList<Lesson>(), release(needed) { "eski" })
        assertEquals(lessons, content.levels(includeDrafts = true).flatMap { it.lessons })
    }

    @Test
    fun approvalsAreCurrentAndSigned() {
        val approvals = kotlinx.serialization.json.Json
            .decodeFromString<List<Approval>>(File(dir, "approvals.json").readText())
        for (approval in approvals) {
            assertFalse(approval.item, approval.reviewer.isBlank())
            assertTrue("${approval.item}: metin onaydan sonra değişmiş", content.isApproved(approval.item))
        }
    }

    /** Uzman, uygulamadaki metnin aynısını incelemeli. */
    @Test
    fun reviewDocumentIsUpToDate() {
        val document = File("../docs/mufredat-inceleme.md").readText()
        val inDocument = Regex("""`([a-z]+\.[a-z0-9-]+)` · `([0-9a-f]{16})`""").findAll(document)
            .associate { it.groupValues[1] to it.groupValues[2] }
        assertEquals("tools/inceleme_belgesi.py çalıştırılmalı", content.itemIds.associateWith(content::hash), inDocument)
    }

    private fun letters(word: String) = Normalizer.normalize(word, Normalizer.Form.NFD)
        .filter { it in '\u0621'..'\u064A' && it != '\u0640' }
        .replace('\u0649', '\u064A')

    private fun isMark(c: Char) = c in '\u064B'..'\u065F' || c in '\u0670'..'\u0671' || c in '\u06D6'..'\u06ED'
}
