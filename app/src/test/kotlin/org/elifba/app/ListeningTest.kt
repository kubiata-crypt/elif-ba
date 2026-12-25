package org.elifba.app

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import org.elifba.content.ContentRepository
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.ElifBaTheme
import org.elifba.feature.lessons.LessonScreen
import org.elifba.feature.letters.LetterScreen
import org.elifba.feature.letters.ListenScreen
import org.elifba.feature.quiz.QuizScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Kayıtlar gelince ekranların nasıl davranacağı; ses yerine istekler tutulur. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "tr-w360dp-h900dp-xhdpi")
class ListeningTest {
    @get:Rule
    val compose = createComposeRule()

    private val content = ContentRepository(ApplicationProvider.getApplicationContext<ElifBaApp>().assets, true).load("tr")

    private class FakeAudio(private val recorded: (String) -> Boolean = { true }) : ClipAudio {
        data class Request(val clips: List<String>, val slow: Boolean, val times: Int)

        val requests = mutableListOf<Request>()
        override val playing = MutableStateFlow<String?>(null)

        override fun has(clip: String) = recorded(clip)

        override fun play(clips: List<String>, slow: Boolean, times: Int) {
            requests += Request(clips, slow, times)
            playing.value = clips.first()
        }

        override fun stop() {
            playing.value = null
        }
    }

    @Test
    fun tappingLetterPlaysItsSoundsWithChosenOptions() {
        val audio = FakeAudio()
        compose.setContent { ElifBaTheme { ListenScreen(content, audio) {} } }

        compose.onNodeWithText("Be").performClick()
        val sounds = listOf("name", "sukun", "fatha", "kasra", "damma").map { "letter.ba.$it" }
        assertEquals(FakeAudio.Request(sounds, slow = false, times = 1), audio.requests.last())
        screenshot("dinle")

        compose.onNodeWithText("Yavaş dinle").performClick()
        compose.onNodeWithText("Üç kez tekrarla").performClick()
        compose.onNodeWithText("Elif").performClick()
        assertEquals(FakeAudio.Request(listOf("letter.alif.name"), slow = true, times = 3), audio.requests.last())
    }

    @Test
    fun letterPagePlaysSoundsAndExamples() {
        val audio = FakeAudio()
        compose.setContent { ElifBaTheme { LetterScreen(content, audio, "ba", {}, {}) } }

        compose.onNodeWithText("Üstün ile").performScrollTo().performClick()
        assertEquals("letter.ba.fatha", audio.requests.last().clips.single())
        screenshot("harf-sesli")
        compose.onNodeWithText("Üstün ile").performClick()
        assertEquals("İkinci dokunuş durdurur", null, audio.playing.value)

        compose.onNodeWithText(content.words("111:5:3")).performScrollTo().performClick()
        assertEquals("word.111.5.3", audio.requests.last().clips.single())
        screenshot("harf-sesli-ornek")
    }

    @Test
    fun lessonExamplesArePlayable() {
        val audio = FakeAudio()
        compose.setContent { ElifBaTheme { LessonScreen(content, audio, "forms-lam-alif", {}, {}, {}) } }
        compose.onNodeWithText(content.words("93:9:3")).performScrollTo().performClick()
        assertEquals("word.93.9.3", audio.requests.last().clips.single())
    }

    @Test
    fun quizAsksBySoundWhenRecorded() {
        val audio = FakeAudio()
        compose.setContent { ElifBaTheme { QuizScreen(content, audio, "letters", {}, {}, {}, {}, {}) } }
        // Harf testinde her üçüncü soru dinlemedir ve kaydı kendiliğinden çalar.
        repeat(2) {
            compose.onAllNodes(hasClickAction() and !hasContentDescription("Geri")).onFirst().performClick()
            compose.onNodeWithText("Devam").performScrollTo().performClick()
        }
        compose.onNodeWithText("Hangi harfi duydunuz?").assertIsDisplayed()
        assertEquals(1, audio.requests.size)
        compose.onNodeWithContentDescription("Yeniden dinle").performClick()
        assertEquals(audio.requests[0], audio.requests[1])
        screenshot("soru-ses")
    }

    @Test
    fun withoutRecordingsNoSoundIsOffered() {
        compose.setContent { ElifBaTheme { ListenScreen(content, FakeAudio { false }) {} } }
        compose.onNodeWithText("Ses kayıtları hazırlanıyor.").assertIsDisplayed()
        compose.onAllNodesWithText("Yavaş dinle").fetchSemanticsNodes().let { assertEquals(0, it.size) }
    }

    @Test
    fun leavingTheScreenStopsTheSound() {
        val audio = FakeAudio()
        val visible = mutableStateOf(true)
        compose.setContent { ElifBaTheme { if (visible.value) ListenScreen(content, audio) {} } }
        compose.onNodeWithText("Be").performClick()
        compose.runOnIdle { visible.value = false }
        compose.waitForIdle()
        assertEquals(null, audio.playing.value)
    }

    private fun screenshot(name: String) {
        val file = File("build/screenshots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }
}
