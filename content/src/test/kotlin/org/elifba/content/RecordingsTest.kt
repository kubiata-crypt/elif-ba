package org.elifba.content

import java.io.File
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingsTest {
    private val dir = File("src/main/assets", Recordings.ASSET_DIR)
    private val recordings = Json.decodeFromString<Recordings>(File(dir, "recordings.json").readText())
    private val quran = QuranText.parse(File("src/main/assets", QuranText.ASSET_PATH).inputStream())
    private val curriculum = Json.decodeFromString<Curriculum>(
        File("src/main/assets", "${LearningContent.ASSET_DIR}/curriculum.json").readText(),
    )

    /** Hocanın okuyacağı liste, uygulamanın çalmak isteyeceği kayıtların tamamıdır. */
    @Test
    fun recordingListCoversTheCurriculum() {
        val lessons = curriculum.levels.flatMap { it.lessons }
        val words = curriculum.letters.flatMap { listOfNotNull(it.start, it.middle, it.end) } + lessons.flatMap { it.examples }
        val expected = curriculum.letters.flatMap { letter -> Clips.soundsOf(letter).map { Clips.letter(letter.id, it) } } +
            words.distinct().map(Clips::word) +
            lessons.flatMap { it.passages }.distinct().flatMap { surah ->
                (1..quran.ayahCount(surah.toInt())).map { Clips.ayah(surah, it) }
            }
        assertEquals("tools/kayit_listesi.py çalıştırılmalı", expected.toSet(), listed().toSet())
        assertEquals("Yinelenen kayıt", expected.size, listed().size)
    }

    @Test
    fun everyFileIsListedAndUnchanged() {
        val files = dir.listFiles().orEmpty().filter { it.name != "recordings.json" }
        val hashes = files.associate { file ->
            file.name.removeSuffix(".ogg") to MessageDigest.getInstance("SHA-256").digest(file.readBytes())
                .joinToString("") { "%02x".format(it) }
        }
        assertEquals(recordings.clips, hashes)
        assertTrue(listed().containsAll(recordings.clips.keys))
        if (recordings.clips.isNotEmpty()) assertTrue("Okuyanın adı eksik", recordings.reader.isNotBlank())
    }

    @Test
    fun unreviewedRecordingsStayOutOfRelease() {
        val draft = Recordings("Hoca", reviewer = "", license = "CC BY 4.0", clips = mapOf("letter.ba.name" to ""))
        assertEquals(emptySet<String>(), draft.available(includeDrafts = false))
        assertEquals(setOf("letter.ba.name"), draft.available(includeDrafts = true))
        assertEquals(setOf("letter.ba.name"), draft.copy(reviewer = "Uzman").available(includeDrafts = false))
    }

    private fun listed(): List<String> = Regex("""`((?:letter|word|ayah)\.[^`]+)`""")
        .findAll(File("../docs/kayit-listesi.md").readText()).map { it.groupValues[1] }.toList()
}
