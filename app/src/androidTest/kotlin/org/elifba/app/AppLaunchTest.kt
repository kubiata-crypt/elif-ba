package org.elifba.app

import android.Manifest
import android.content.pm.PackageManager
import android.view.View
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.elifba.content.QuranText
import org.elifba.core.ui.R as CoreUiR
import org.elifba.feature.letters.R as LettersR
import org.elifba.feature.progress.R as ProgressR
import org.elifba.feature.quiz.R as QuizR
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @After
    fun resetLanguage() {
        compose.runOnUiThread { AppLanguage.select(null) }
    }

    @Test
    fun everySectionOpensAndReturnsHome() {
        for (section in Section.entries) {
            open(section.title)
            compose.onNodeWithContentDescription(text(CoreUiR.string.back)).performClick()
            // Ana ekran kaldığı yerde açılır; başlık yukarıda kalmış olabilir.
            compose.onNodeWithText(text(R.string.app_name)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun choosingArabicSwitchesTextAndDirection() {
        open(R.string.section_language)
        compose.onNodeWithText(AppLanguage.ARABIC.nativeName).performScrollTo().performClick()

        // Dil değişince ekran yeniden kurulur.
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("اللغة").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(AppLanguage.ARABIC.nativeName).performScrollTo().assertIsSelected()
        assertEquals(View.LAYOUT_DIRECTION_RTL, compose.activity.resources.configuration.layoutDirection)
    }

    /** Ekran okuyucu etiketleri, dokunma alanları ve renk karşıtlığı. */
    @Test
    @SdkSuppress(minSdkVersion = 34)
    fun screensPassAccessibilityChecks() {
        compose.enableAccessibilityChecks()
        compose.onRoot().tryPerformAccessibilityChecks()
        open(R.string.section_language)
        compose.onRoot().tryPerformAccessibilityChecks()
        compose.onNodeWithContentDescription(text(CoreUiR.string.back)).performClick()
        open(R.string.section_settings)
        compose.onRoot().tryPerformAccessibilityChecks()
        open(R.string.sources_title)
        compose.onRoot().tryPerformAccessibilityChecks()
    }

    @Test
    fun letterPageShowsShapesAndNextLetter() {
        openFirstLetter()
        compose.onNodeWithText(text(LettersR.string.next_letter)).performScrollTo().performClick()
        compose.onAllNodesWithText("ب")[0].assertIsDisplayed()
        compose.onNodeWithText(text(LettersR.string.shape_middle), substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    @SdkSuppress(minSdkVersion = 34)
    fun letterScreensPassAccessibilityChecks() {
        compose.enableAccessibilityChecks()
        openFirstLetter()
        compose.onRoot().tryPerformAccessibilityChecks()
    }

    /** Room ve ayarlar gerçek cihazda da çalışmalı; etkinlik yeniden kurulunca adım durmalı. */
    @Test
    fun answeredQuestionIsRemembered() {
        val before = stepsToday()
        open(R.string.section_tests)
        waitForText(text(CoreUiR.string.level_forms))
        compose.onNodeWithText(text(CoreUiR.string.level_forms)).performClick()
        val back = text(CoreUiR.string.back)
        compose.onAllNodes(hasClickAction() and !hasContentDescription(back)).onFirst().performScrollTo().performClick()
        waitForText(text(QuizR.string.next_question))
        repeat(2) { compose.onNodeWithContentDescription(back).performScrollTo().performClick() }

        compose.activityRule.scenario.recreate()
        assertEquals(before + 1, stepsToday())
    }

    private fun stepsToday(): Int {
        open(R.string.section_progress)
        val prefix = text(ProgressR.string.steps_today).substringBefore('%')
        // Aynı sözcük aşağıdaki hedef seçeneklerinde de geçer; sayaç en üsttedir.
        val counter = compose.onAllNodesWithText(prefix, substring = true)
        compose.waitUntil(timeoutMillis = 30_000) { counter.fetchSemanticsNodes().isNotEmpty() }
        // Kayıtlar arka planda okunur.
        Thread.sleep(1_000)
        compose.waitForIdle()
        val line = counter.onFirst().fetchSemanticsNode().config[SemanticsProperties.Text].single().text
        compose.onNodeWithContentDescription(text(CoreUiR.string.back)).performClick()
        return line.removePrefix(prefix).substringBefore(' ').toInt()
    }

    private fun waitForText(text: String) = compose.waitUntil(timeoutMillis = 30_000) {
        compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun quranTextIsReadableOffline() {
        val quran = QuranText.parse(compose.activity.assets.open(QuranText.ASSET_PATH))
        assertEquals(6236, quran.verseCount)
    }

    @Test
    fun hasNoInternetAccess() {
        for (permission in listOf(Manifest.permission.INTERNET, Manifest.permission.ACCESS_NETWORK_STATE)) {
            assertEquals(PackageManager.PERMISSION_DENIED, compose.activity.checkSelfPermission(permission))
        }
    }

    /** İçerik dosyaları arka planda okunur. */
    private fun openFirstLetter() {
        open(R.string.section_letters)
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText("ا").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().tryPerformAccessibilityChecks()
        compose.onNodeWithText("ا").performClick()
    }

    private fun open(@StringRes title: Int) {
        compose.onNodeWithText(text(title)).performScrollTo().performClick()
    }

    private fun text(@StringRes id: Int) = compose.activity.getString(id)
}
