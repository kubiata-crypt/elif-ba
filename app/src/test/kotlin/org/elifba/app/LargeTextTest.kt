package org.elifba.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.IntSize
import java.io.File
import kotlinx.coroutines.runBlocking
import org.elifba.core.data.ThemeChoice
import org.junit.After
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

    /** Ayar deposu testler arasında bellekte kalır. */
    @After
    fun resetTheme() = runBlocking {
        (compose.activity.application as ElifBaApp).settings.setTheme(ThemeChoice.SYSTEM)
    }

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
        compose.onNodeWithContentDescription(compose.activity.getString(R.string.back)).performScrollTo().performClick()
        compose.onNodeWithText(title(Section.START)).assertIsDisplayed()
        screenshot("koyu")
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
