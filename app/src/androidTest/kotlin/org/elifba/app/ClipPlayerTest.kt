package org.elifba.app

import android.net.Uri
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.elifba.core.audio.ClipPlayer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Kayıtlarla aynı biçimdeki (Ogg Opus) iki saniyelik bir bip sesini gerçek oynatıcıyla çalar. */
@RunWith(AndroidJUnit4::class)
class ClipPlayerTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val tone = File(context.cacheDir, "ton.ogg").also { file ->
        instrumentation.context.assets.open("ton.ogg").use { input -> file.outputStream().use(input::copyTo) }
    }
    private val player = ClipPlayer(context, setOf("ton")) { Uri.fromFile(tone) }

    @After
    fun stop() = instrumentation.runOnMainSync(player::stop)

    @Test
    fun repeatsWithPausesThenStops() {
        val (states, _) = playToEnd(slow = false, times = 2)
        assertEquals(listOf("ton", null, "ton", null), states)
    }

    @Test
    fun slowPlaybackTakesLonger() {
        // İlk çalmada ses biriminin açılması bir saniyeyi bulabilir; ölçüme karışmasın.
        val _ = playToEnd(slow = false, times = 1)
        val (_, normal) = playToEnd(slow = false, times = 1)
        val (_, slow) = playToEnd(slow = true, times = 1)
        assertTrue("Normal $normal ms, yavaş $slow ms", slow > normal + 400)
    }

    @Test
    fun missingClipIsSkipped() = runBlocking(Dispatchers.Main) {
        player.play(listOf("yok"))
        assertEquals(null, player.playing.value)
    }

    /** Duyulan kayıtlar ve toplam süre (ms). */
    private fun playToEnd(slow: Boolean, times: Int): Pair<List<String?>, Long> = runBlocking {
        withContext(Dispatchers.Main) {
            val states = mutableListOf<String?>()
            val scope = CoroutineScope(Dispatchers.Main.immediate)
            scope.launch { player.playing.toList(states) }
            try {
                player.play(listOf("ton"), slow, times)
                withTimeout(30_000) { player.playing.first { it != null } }
                val start = SystemClock.elapsedRealtime()
                withTimeout(30_000) { while (states.count { it != null } < times) delay(20) }
                withTimeout(30_000) { player.playing.first { it == null } }
                states.drop(1) to SystemClock.elapsedRealtime() - start
            } finally {
                scope.cancel()
            }
        }
    }
}
