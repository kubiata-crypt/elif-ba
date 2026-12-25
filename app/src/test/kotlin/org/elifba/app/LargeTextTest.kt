package org.elifba.app

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntSize
import java.io.File
import java.text.NumberFormat
import org.elifba.core.ui.R as CoreUiR
import org.elifba.feature.lessons.R as LessonsR
import org.elifba.feature.letters.R as LettersR
import org.elifba.feature.progress.R as ProgressR
import org.elifba.feature.quiz.R as QuizR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Dar bir telefonda her dilde, normal ve iki kat yazıda hiçbir metin kesilmemeli. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class LargeTextTest(private val language: String, private val fontScale: Float) {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(object : TestWatcher() {
        override fun starting(description: Description) {
            RuntimeEnvironment.setQualifiers("$language-w360dp-h740dp-xhdpi")
            RuntimeEnvironment.setFontScale(fontScale)
        }
    }).around(compose)

    @Test
    fun noTextIsCutOff() {
        screenshot("ana")
        Section.entries.forEach { compose.onNodeWithText(title(it)).performScrollTo().assertIsDisplayed() }
        assertNothingCutOff()

        compose.onNodeWithText(title(Section.SETTINGS)).performClick()
        assertNothingCutOff()
        screenshot("ayarlar")

        compose.onNodeWithText(compose.activity.getString(R.string.sources_title)).performScrollTo().performClick()
        compose.onNodeWithText("tanzil.net", substring = true).assertIsDisplayed()
        assertNothingCutOff()
    }

    /** Harf listesinden başlayıp "sonraki harf" ile alfabenin sonuna kadar gider. */
    @Test
    fun everyLetterPageIsReadable() {
        compose.onNodeWithText(title(Section.LETTERS)).performClick()
        waitFor(LettersR.string.letters_title)
        assertNothingCutOff()
        screenshot("harfler")

        compose.onNodeWithText("ا").performClick()
        val next = compose.activity.getString(LettersR.string.next_letter)
        var pages = 0
        do {
            pages++
            waitFor(LettersR.string.shapes_title)
            assertNothingCutOff()
            if (pages in listOf(2, 14, 29)) screenshot("harf$pages")
            val hasNext = compose.onAllNodesWithText(next).fetchSemanticsNodes().isNotEmpty()
            if (hasNext) compose.onNodeWithText(next).performScrollTo().performClick()
        } while (hasNext)
        assertEquals(29, pages)

        // Tek geri dokunuşu harf listesine döner.
        compose.onNodeWithContentDescription(compose.activity.getString(CoreUiR.string.back)).performScrollTo().performClick()
        compose.onNodeWithText(compose.activity.getString(LettersR.string.letters_title)).assertIsDisplayed()
    }

    @Test
    fun everyLessonIsReadable() {
        compose.onNodeWithText(title(Section.START)).performClick()
        waitFor(LessonsR.string.lessons_title)
        assertNothingCutOff()
        screenshot("dersler")
        if (language != "tr") {
            compose.onNodeWithText(compose.activity.getString(CoreUiR.string.content_preparing)).assertIsDisplayed()
            return
        }

        val lessonCounts = listOf(10, 9, 6, 9, 6, 21, 11)
        val levels = listOf(
            "Harfler", "Harflerin yazılışı", "Harekeler", "Cezm, şedde ve uzatma", "Kelime ve ibare okuma",
            "Tecvid", "Kur'an okuma",
        )
        levels.zip(lessonCounts).forEach { (level, count) ->
            compose.onNodeWithText(level).performScrollTo().performClick()
            assertNothingCutOff()
            // İlk satır geri düğmesidir.
            compose.onAllNodes(hasClickAction() and !hasContentDescription("Geri")).onFirst().performClick()
            assertEquals(level, count, walkLessons())
            // Seviyenin son dersinden sonra testi açılır.
            assertNothingCutOff()
            back()
            compose.waitUntil(timeoutMillis = 10_000) {
                compose.onAllNodesWithContentDescription("Tamamlandı").fetchSemanticsNodes().size == count
            }
            back()
        }
        compose.onNodeWithText("Devam et: Okuma değerlendirmesi").assertExists()
        assertNothingCutOff()
        screenshot("dersler-bitti")
    }

    /** "Bitirdim" düğmesiyle teste kadar gider, ders sayısını döndürür. */
    private fun walkLessons(): Int {
        val next = compose.activity.getString(LessonsR.string.finish_and_continue)
        var pages = 0
        while (compose.onAllNodesWithText(next).fetchSemanticsNodes().isNotEmpty()) {
            pages++
            assertNothingCutOff()
            if (fontScale == 1f) screenshot("ders-${lessonTitle()}")
            compose.onNodeWithText(next).performScrollTo().performClick()
        }
        return pages
    }

    private fun lessonTitle() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).onFirst()
        .fetchSemanticsNode().config[SemanticsProperties.Text].first().text

    /** Her seviyenin testi açılır, baştan sona çözülür. */
    @Test
    fun everyQuizIsReadable() {
        compose.onNodeWithText(title(Section.TESTS)).performScrollTo().performClick()
        val names = listOf(
            CoreUiR.string.level_vowels, CoreUiR.string.level_signs, CoreUiR.string.level_reading,
            CoreUiR.string.level_tajwid, CoreUiR.string.level_quran,
        ).map(compose.activity::getString)
        compose.waitUntil(timeoutMillis = 10_000) { compose.onAllNodesWithText(names.last()).fetchSemanticsNodes().isNotEmpty() }
        // Kural adları yalnızca Türkçede var.
        for (name in names.filter { language == "tr" || it != names[3] }) {
            compose.onNodeWithText(name).performScrollTo().performClick()
            repeat(10) { number ->
                assertNothingCutOff()
                compose.onAllNodes(isOption).onFirst().performScrollTo().performClick()
                if (number < 2) screenshot("test-${names.indexOf(name)}-$number")
                compose.onNodeWithText(compose.activity.getString(QuizR.string.next_question)).performScrollTo().performClick()
            }
            assertNothingCutOff()
            screenshot("test-${names.indexOf(name)}-sonuc")
            back()
        }
    }

    /** Testi baştan sona çözer; puanın ekranda görülen doğrularla ve ilerleme ekranıyla tuttuğuna bakar. */
    @Test
    fun quizResultReachesProgress() {
        compose.onNodeWithText(title(Section.TESTS)).performScrollTo().performClick()
        val forms = compose.activity.getString(CoreUiR.string.level_forms)
        compose.waitUntil(timeoutMillis = 10_000) { compose.onAllNodesWithText(forms).fetchSemanticsNodes().isNotEmpty() }
        assertNothingCutOff()
        val letters = compose.onAllNodesWithText(compose.activity.getString(CoreUiR.string.level_letters))
        assertEquals("Harf adı olmayan dilde harf testi", if (language == "tr") 1 else 0, letters.fetchSemanticsNodes().size)

        compose.onNodeWithText(forms).performClick()
        val right = compose.activity.getString(QuizR.string.right_answer)
        var correct = 0
        repeat(10) { number ->
            assertNothingCutOff()
            val option = compose.onAllNodes(isOption).onFirst().performScrollTo()
            option.performClick()
            assertNothingCutOff()
            if (number < 2) screenshot("soru$number")
            if (option.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription) == right) correct++
            compose.onNodeWithText(compose.activity.getString(QuizR.string.next_question)).performScrollTo().performClick()
        }
        compose.onNodeWithText(compose.activity.getString(QuizR.string.correct_answers, correct, 10)).assertIsDisplayed()
        assertNothingCutOff()
        screenshot("sonuc")
        back()
        back()

        compose.onNodeWithText(title(Section.PROGRESS)).performScrollTo().performClick()
        val steps = compose.activity.getString(ProgressR.string.steps_today, 10, 10)
        val percent = NumberFormat.getPercentInstance().format(correct / 10.0)
        val best = compose.activity.getString(CoreUiR.string.best_result, percent)
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(steps).fetchSemanticsNodes().isNotEmpty() &&
                compose.onAllNodesWithText(best).fetchSemanticsNodes().isNotEmpty()
        }
        assertNothingCutOff()
        screenshot("ilerleme")
    }

    private val isOption = SemanticsMatcher("cevap seçeneği") { node ->
        val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }
        node.config.getOrNull(SemanticsProperties.Role) == Role.Button && text != null &&
            text != compose.activity.getString(QuizR.string.next_question)
    }

    private fun back() =
        compose.onNodeWithContentDescription(compose.activity.getString(CoreUiR.string.back)).performScrollTo().performClick()

    @Test
    fun darkThemeIsReadable() {
        assumeTrue(language == "tr" && fontScale == 1f)
        compose.onNodeWithText(title(Section.SETTINGS)).performClick()
        compose.onNodeWithText(compose.activity.getString(R.string.theme_dark)).performScrollTo().performClick()
        // Seçim önce diske yazılır, ekrana oradan döner.
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodes(hasText(compose.activity.getString(R.string.theme_dark)) and isSelected())
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(compose.activity.getString(CoreUiR.string.back)).performScrollTo().performClick()
        compose.onNodeWithText(title(Section.START)).assertIsDisplayed()
        screenshot("koyu")
    }

    /** İçerik dosyaları arka planda okunur. */
    private fun waitFor(@StringRes text: Int) = compose.waitUntil(timeoutMillis = 10_000) {
        compose.onAllNodesWithText(compose.activity.getString(text)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun title(section: Section) = compose.activity.getString(section.title)

    private fun assertNothingCutOff() {
        val hasText = SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult)
        for (node in compose.onAllNodes(hasText, useUnmergedTree = true).fetchSemanticsNodes()) {
            val layouts = mutableListOf<TextLayoutResult>()
            val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            layouts.forEach { assertReadable(it, node.size) }
        }
    }

    private fun assertReadable(layout: TextLayoutResult, visible: IntSize) {
        val text = layout.layoutInput.text.text
        assertFalse("Satırı eksik: $text", layout.multiParagraph.didExceedMaxLines)
        for (line in 0 until layout.lineCount) {
            assertTrue("Alttan kesik: $text", layout.getLineBottom(line) <= visible.height + 1)
            assertTrue("Yandan kesik: $text", layout.getLineRight(line) - layout.getLineLeft(line) <= visible.width + 1)
        }
        if ('/' in text) return // Web adresi herhangi bir yerinden bölünebilir.
        for (line in 0 until layout.lineCount - 1) {
            val end = layout.getLineEnd(line)
            assertFalse("Kelime ortasından bölünmüş: $text", text[end - 1].isLetter() && text[end].isLetter())
        }
    }

    private fun screenshot(name: String) {
        val file = File("build/screenshots/$name-$language-$fontScale.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    companion object {
        @JvmStatic
        @Parameters(name = "{0} x{1}")
        fun parameters() = AppLanguage.entries.flatMap { language ->
            val qualifier = if (language == AppLanguage.INDONESIAN) "in" else language.tag
            listOf(arrayOf<Any>(qualifier, 1f), arrayOf<Any>(qualifier, 2f))
        }
    }
}
