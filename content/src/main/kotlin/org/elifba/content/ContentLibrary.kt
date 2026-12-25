package org.elifba.content

import android.content.res.AssetManager

/** Ekranların kullandığı içerik. [includeDrafts] yayın sürümünde `false` olmalıdır. */
class ContentLibrary(
    private val learning: LearningContent,
    private val quran: QuranText,
    private val includeDrafts: Boolean,
) {
    /** Harflerin şekilleri onay gerektirmez, her zaman gösterilir. */
    val letters: List<Letter> get() = learning.curriculum.letters

    val levels: List<Level> = learning.levels(includeDrafts)

    fun levelTitle(level: Level): String? = learning.text.levels[level.id]

    fun text(item: String): ItemText? = learning.visibleText(item, includeDrafts)

    fun isDraft(item: String): Boolean = !learning.isApproved(item)

    /** [WordRef] adresindeki kelimeler, doğrulanmış metinden. */
    fun words(ref: String): String = quran.words(WordRef.parse(ref)).joinToString(" ")
}

/** Dosyaları okur; ana iş parçacığında çağrılmamalıdır. */
class ContentRepository(private val assets: AssetManager, private val includeDrafts: Boolean) {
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

    private fun read(name: String): String =
        assets.open("${LearningContent.ASSET_DIR}/$name").bufferedReader().use { it.readText() }
}
