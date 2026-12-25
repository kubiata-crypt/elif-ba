package org.elifba.content

import android.content.res.AssetManager
import kotlinx.serialization.json.Json

/** Ekranların kullandığı içerik. [includeDrafts] yayın sürümünde `false` olmalıdır. */
class ContentLibrary(
    private val learning: LearningContent,
    private val quran: QuranText,
    private val includeDrafts: Boolean,
) {
    /** Harflerin şekilleri onay gerektirmez, her zaman gösterilir. */
    val letters: List<Letter> get() = learning.curriculum.letters

    val levels: List<Level> = learning.levels(includeDrafts)

    val passPercent: Int get() = learning.curriculum.passPercent

    /** Ekranları hazır seviyeler ve bu dilde gösterilebilen dersleri. */
    val readyLevels: List<Level> = levels.filter { it.id in READY_LEVELS }
        .map { level -> level.copy(lessons = level.lessons.filter { text("lesson.${it.id}") != null }) }
        .filter { it.lessons.isNotEmpty() }

    /** Bitirilen dersler ile geçilen testlerin kimlikleri. [bestResults], seviyeden yüzdeye. */
    fun finished(completedLessons: Set<String>, bestResults: Map<String, Int>): Set<String> =
        completedLessons + readyLevels.filter { (bestResults[it.id] ?: 0) >= passPercent }
            .flatMap { it.lessons }.filter { it.kind == LessonKind.TEST }.map { it.id }

    /** Yarım kalan ders, yoksa ondan sonraki ilk bitmemiş ders; hepsi bittiyse `null`. */
    fun nextLesson(finished: Set<String>, lastOpened: String?): Lesson? {
        val lessons = readyLevels.flatMap { it.lessons }
        val start = lessons.indexOfFirst { it.id == lastOpened }.coerceAtLeast(0)
        return (lessons.drop(start) + lessons.take(start)).find { it.id !in finished }
    }

    fun levelTitle(level: Level): String? = learning.text.levels[level.id]

    fun text(item: String): ItemText? = learning.visibleText(item, includeDrafts)

    fun isDraft(item: String): Boolean = !learning.isApproved(item)

    /** [WordRef] adresindeki kelimeler, doğrulanmış metinden. */
    fun words(ref: String): String = quran.words(WordRef.parse(ref)).joinToString(" ")

    companion object {
        /** Sonraki seviyeler kendi aşamalarında eklenir. */
        val READY_LEVELS = listOf("letters", "forms")
    }
}

/** Dosyaları okur; ana iş parçacığında çağrılmamalıdır. */
class ContentRepository(private val assets: AssetManager, val includeDrafts: Boolean) {
    private val quran by lazy { assets.open(QuranText.ASSET_PATH).use(QuranText::parse) }

    fun load(language: String): ContentLibrary {
        val textFile = "text-$language.json"
        val hasText = textFile in assets.list(LearningContent.ASSET_DIR).orEmpty()
        val learning = LearningContent.parse(
            curriculumJson = read("curriculum.json"),
            textJson = if (hasText) read(textFile) else null,
            approvalsJson = read("approvals.json"),
        )
        return ContentLibrary(learning, quran, includeDrafts)
    }

    fun recordings(): Recordings = Json.decodeFromString(readAsset("${Recordings.ASSET_DIR}/recordings.json"))

    private fun read(name: String): String = readAsset("${LearningContent.ASSET_DIR}/$name")

    private fun readAsset(path: String): String = assets.open(path).bufferedReader().use { it.readText() }
}
