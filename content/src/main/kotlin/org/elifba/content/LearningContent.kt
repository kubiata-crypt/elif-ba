package org.elifba.content

import java.security.MessageDigest
import kotlinx.serialization.json.Json

/** Ders planını, bir dildeki metinleri ve uzman onaylarını birleştirir. */
class LearningContent(
    val curriculum: Curriculum,
    val text: CurriculumText,
    approvals: List<Approval>,
) {
    private val approvedHashes: Map<String, Set<String>> = approvals
        .filter { it.language == text.language }
        .groupBy({ it.item }, { it.hash })
        .mapValues { it.value.toSet() }

    /** Onay gerektiren bütün öğeler ve onaya konu olan yapısal alanları. */
    private val fields: Map<String, List<Pair<String, String>>> = buildMap {
        for (lesson in curriculum.levels.flatMap { it.lessons }) {
            put(
                "lesson.${lesson.id}",
                listOf(
                    "letters" to lesson.letters.joinToString(" "),
                    "marks" to lesson.marks.joinToString(" "),
                    "examples" to lesson.examples.joinToString(" "),
                    "passages" to lesson.passages.joinToString(" "),
                ),
            )
        }
        for (letter in curriculum.letters) {
            put(
                "letter.${letter.id}",
                listOf(
                    "char" to letter.char,
                    "connects" to letter.connects.toString(),
                    "heavy" to letter.heavy.name.lowercase(),
                    "makhraj" to letter.makhraj,
                    "start" to letter.start.orEmpty(),
                    "middle" to letter.middle.orEmpty(),
                    "end" to letter.end.orEmpty(),
                ),
            )
        }
        for (makhraj in curriculum.makharij) put("makhraj.$makhraj", emptyList())
    }

    val itemIds: Set<String> get() = fields.keys

    /** `tools/inceleme_belgesi.py` ile aynı biçimde hesaplanır. */
    fun hash(item: String): String {
        val itemText = text.items.getValue(item)
        val lines = listOf("title" to itemText.title) +
            itemText.body.map { "body" to it } +
            itemText.sources.map { "source" to it } +
            fields.getValue(item)
        val canonical = lines.joinToString("\n") { (key, value) -> "$key=$value" }
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(HASH_LENGTH)
    }

    fun isApproved(item: String): Boolean = item in text.items && hash(item) in approvedHashes[item].orEmpty()

    /** Gösterilebilecek metin; bu dilde yoksa veya onaysızsa ve taslaklar kapalıysa `null`. */
    fun visibleText(item: String, includeDrafts: Boolean): ItemText? =
        text.items[item]?.takeIf { includeDrafts || isApproved(item) }

    /**
     * Gösterilebilecek dersler. Yayın sürümünde [includeDrafts] `false` olmalıdır: ders metni
     * veya kullandığı harflerden biri onaysızsa ders görünmez. Dersi kalmayan seviye çıkarılır.
     */
    fun levels(includeDrafts: Boolean): List<Level> {
        if (includeDrafts) return curriculum.levels
        return curriculum.levels.mapNotNull { level ->
            val approved = level.lessons.filter { lesson ->
                isApproved("lesson.${lesson.id}") && lesson.letters.all { isLetterApproved(it) }
            }
            if (approved.any { it.kind == LessonKind.LESSON }) level.copy(lessons = approved) else null
        }
    }

    private fun isLetterApproved(id: String): Boolean {
        val letter = curriculum.letters.first { it.id == id }
        return isApproved("letter.$id") && isApproved("makhraj.${letter.makhraj}")
    }

    companion object {
        const val ASSET_DIR = "curriculum"
        private const val HASH_LENGTH = 16

        /** [textJson], bu dilde ders metni yoksa `null`. */
        fun parse(curriculumJson: String, textJson: String?, approvalsJson: String) = LearningContent(
            curriculum = Json.decodeFromString(curriculumJson),
            text = textJson?.let { Json.decodeFromString(it) }
                ?: CurriculumText("", emptyMap(), emptyMap(), emptyMap()),
            approvals = Json.decodeFromString(approvalsJson),
        )
    }
}
