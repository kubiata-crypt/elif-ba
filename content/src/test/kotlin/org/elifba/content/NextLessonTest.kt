package org.elifba.content

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class NextLessonTest {
    private val dir = File("src/main/assets", LearningContent.ASSET_DIR)
    private val content = ContentLibrary(
        LearningContent.parse(File(dir, "curriculum.json").readText(), File(dir, "text-tr.json").readText(), "[]"),
        QuranText.parse(File("src/main/assets", QuranText.ASSET_PATH).inputStream()),
        includeDrafts = true,
    )
    private val all = content.readyLevels.flatMap { it.lessons }.map { it.id }

    private fun next(finished: Set<String>, lastOpened: String?) = content.nextLesson(finished, lastOpened)?.id

    @Test
    fun continuesWhereTheStudentLeft() {
        assertEquals("letters-intro", next(emptySet(), null))
        assertEquals("Yarım kalan ders", "letters-3", next(setOf("letters-1"), "letters-3"))
        assertEquals("Bitenden sonraki", "letters-4", next(setOf("letters-3"), "letters-3"))
        assertEquals("Atlanan derse döner", "letters-2", next(all.toSet() - "letters-2", "forms-special"))
        assertEquals(null, next(all.toSet(), "forms-special"))
    }

    @Test
    fun testIsFinishedOnlyWhenPassed() {
        assertEquals(emptySet<String>(), content.finished(emptySet(), mapOf("letters" to 79)))
        assertEquals(setOf("letters-test"), content.finished(emptySet(), mapOf("letters" to 80)))
    }
}
