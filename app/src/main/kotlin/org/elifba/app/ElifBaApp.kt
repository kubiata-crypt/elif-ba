package org.elifba.app

import android.app.Application
import androidx.datastore.preferences.preferencesDataStore
import org.elifba.core.data.SettingsRepository

/** Uygulama boyunca tek kopya olan nesneleri tutar. */
class ElifBaApp : Application() {
    private val settingsStore by preferencesDataStore(name = "settings")

    val settings by lazy { SettingsRepository(settingsStore) }
}
