package org.elifba.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Dilden bağımsız ders planı (`curriculum.json`). */
@Serializable
data class Curriculum(
    val passPercent: Int,
    val levels: List<Level>,
    val letters: List<Letter>,
    val makharij: List<String>,
)

@Serializable
data class Level(val id: String, val lessons: List<Lesson>)

@Serializable
data class Lesson(
    val id: String,
    val kind: LessonKind = LessonKind.LESSON,
    val letters: List<String> = emptyList(),
    /** Derste ilk kez öğretilen işaretler, `U+064E` biçiminde. */
    val marks: List<String> = emptyList(),
    /** [WordRef] adresleri. */
    val examples: List<String> = emptyList(),
    /** Baştan sona okunacak sure numaraları. */
    val passages: List<String> = emptyList(),
)

@Serializable
enum class LessonKind {
    @SerialName("lesson")
    LESSON,

    @SerialName("test")
    TEST,
}

@Serializable
data class Letter(
    val id: String,
    val char: String,
    /** Kendinden sonraki harfe bağlanır mı? */
    val connects: Boolean,
    val heavy: Heaviness,
    val makhraj: String,
    /** Harfin başta, ortada ve sonda geçtiği örnekler ([WordRef]). */
    val start: String? = null,
    val middle: String? = null,
    val end: String? = null,
)

@Serializable
enum class Heaviness {
    @SerialName("always")
    ALWAYS,

    @SerialName("never")
    NEVER,

    @SerialName("depends")
    DEPENDS,
}

/** Bir dildeki ders metinleri (`text-<dil>.json`). */
@Serializable
data class CurriculumText(
    val language: String,
    val sources: Map<String, String>,
    val levels: Map<String, String>,
    val items: Map<String, ItemText>,
)

@Serializable
data class ItemText(val title: String, val body: List<String>, val sources: List<String>)

/**
 * Bir uzmanın tek bir metne verdiği onay (`approvals.json`).
 *
 * [hash] metnin onaylandığı andaki özetidir; metin veya örnekleri değişirse onay düşer.
 */
@Serializable
data class Approval(
    val language: String,
    val item: String,
    val hash: String,
    val reviewer: String,
    val date: String,
)
