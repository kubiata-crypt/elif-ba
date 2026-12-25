package org.elifba.app

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.datastore.preferences.preferencesDataStore
import org.elifba.content.ContentRepository
import org.elifba.core.data.SettingsRepository

/** Uygulama boyunca tek kopya olan nesneleri tutar. */
class ElifBaApp : Application() {
    private val settingsStore by preferencesDataStore(name = "settings")

    val settings by lazy { SettingsRepository(settingsStore) }

    /** Onaysız ders metinleri yalnızca deneme (debug) sürümünde görünür. */
    val content by lazy {
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ContentRepository(assets, includeDrafts = debuggable)
    }
}
