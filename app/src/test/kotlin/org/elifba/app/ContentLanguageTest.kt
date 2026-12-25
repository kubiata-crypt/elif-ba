package org.elifba.app

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.elifba.core.ui.R as CoreUiR
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Dersler, düğmelerle aynı dilde açılmalı; telefonun dili uygulamada olmasa bile. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ContentLanguageTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "nl")
    fun unsupportedPhoneLanguageGetsEnglishLessons() = assertLessonsOpen("Getting started")

    @Test
    @Config(qualifiers = "tr-rTR")
    fun turkishPhoneGetsTurkishLessons() = assertLessonsOpen("Başlarken")

    @Test
    @Config(qualifiers = "in")
    fun indonesianPhoneGetsIndonesianLessons() = assertLessonsOpen("Memulai")

    private fun assertLessonsOpen(firstLesson: String) {
        compose.onNodeWithText(compose.activity.getString(R.string.section_start)).performScrollTo().performClick()
        val level = compose.activity.getString(CoreUiR.string.level_letters)
        for (text in listOf(level, firstLesson)) {
            compose.waitUntil(timeoutMillis = 30_000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText(text).performClick()
        }
    }
}
