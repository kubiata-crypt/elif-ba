package org.elifba.app

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.core.net.toUri
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.elifba.content.ContentRepository
import org.elifba.content.Recordings
import org.elifba.core.audio.ClipAudio
import org.elifba.core.audio.ClipPlayer
import org.elifba.core.data.ProgressRepository
import org.elifba.core.data.SettingsRepository

/** Uygulama boyunca tek kopya olan nesneleri tutar. */
class ElifBaApp : Application() {
    private val settingsStore by preferencesDataStore(name = "settings")

    val settings by lazy { SettingsRepository(settingsStore) }

    val progress by lazy { ProgressRepository.create(this) }

    // Kayıt, ekran o sırada kapansa bile tamamlanır.
    private val recording = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun record(action: suspend ProgressRepository.() -> Unit) {
        recording.launch { progress.action() }
    }

    /** Onaysız ders metinleri yalnızca deneme (debug) sürümünde görünür. */
    val content by lazy {
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ContentRepository(assets, includeDrafts = debuggable)
    }

    val recordings by lazy { content.recordings() }

    val audio: ClipAudio by lazy {
        ClipPlayer(this, recordings.available(content.includeDrafts)) { clip ->
            "asset:///${Recordings.assetPath(clip)}".toUri()
        }
    }
}
