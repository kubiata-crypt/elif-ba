package org.elifba.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

/** [scale], telefonun kendi yazı boyutu ayarıyla çarpılır. */
enum class TextSize(val scale: Float) { NORMAL(1f), LARGE(1.2f), EXTRA_LARGE(1.4f) }

data class Settings(
    val theme: ThemeChoice = ThemeChoice.SYSTEM,
    val textSize: TextSize = TextSize.NORMAL,
    /** Günde kaç adım; bir ders veya bir soru bir adımdır. */
    val dailyGoal: Int = DAILY_GOALS.first(),
)

val DAILY_GOALS = listOf(10, 20, 30)

/** Ayarlar yalnızca cihazda saklanır. Dil seçimini Android'in kendisi saklar. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<Settings> = store.data.map { preferences ->
        Settings(
            theme = preferences[THEME].toEnum(ThemeChoice.SYSTEM),
            textSize = preferences[TEXT_SIZE].toEnum(TextSize.NORMAL),
            dailyGoal = preferences[DAILY_GOAL]?.takeIf { it in DAILY_GOALS } ?: DAILY_GOALS.first(),
        )
    }

    suspend fun setTheme(theme: ThemeChoice) {
        store.edit { it[THEME] = theme.name }
    }

    suspend fun setTextSize(size: TextSize) {
        store.edit { it[TEXT_SIZE] = size.name }
    }

    suspend fun setDailyGoal(steps: Int) {
        store.edit { it[DAILY_GOAL] = steps }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val DAILY_GOAL = intPreferencesKey("daily_goal")

        inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
            enumValues<T>().find { it.name == this } ?: default
    }
}
