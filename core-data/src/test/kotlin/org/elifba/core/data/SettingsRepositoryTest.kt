package org.elifba.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun choicesSurviveRestart() = runTest {
        val file = File(folder.root, "settings.preferences_pb")
        val firstRun = Job()
        SettingsRepository(PreferenceDataStoreFactory.create(scope = CoroutineScope(firstRun)) { file }).run {
            assertEquals(Settings(), settings.first())
            setTheme(ThemeChoice.DARK)
            setTextSize(TextSize.EXTRA_LARGE)
            setDailyGoal(20)
        }
        firstRun.cancelAndJoin()

        val reopened = SettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { file })
        assertEquals(Settings(ThemeChoice.DARK, TextSize.EXTRA_LARGE, dailyGoal = 20), reopened.settings.first())
    }

    @Test
    fun unknownStoredValueFallsBackToDefault() = runTest {
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            File(folder.root, "settings.preferences_pb")
        }
        store.edit { it[stringPreferencesKey("theme")] = "MAVI" }
        assertEquals(ThemeChoice.SYSTEM, SettingsRepository(store).settings.first().theme)
    }
}
