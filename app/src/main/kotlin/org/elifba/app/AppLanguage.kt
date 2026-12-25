package org.elifba.app

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** Uygulamanın dilleri; adlar her dilin kendi yazımıyladır, çevrilmez. */
enum class AppLanguage(val tag: String, val nativeName: String) {
    TURKISH("tr", "Türkçe"),
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français"),
    SPANISH("es", "Español"),
    RUSSIAN("ru", "Русский"),
    INDONESIAN("id", "Bahasa Indonesia"),
    URDU("ur", "اردو");

    companion object {
        /** Kullanıcının seçtiği dil; telefonun dili kullanılıyorsa `null`. */
        fun selected(): AppLanguage? {
            val locale = AppCompatDelegate.getApplicationLocales()[0] ?: return null
            return entries.find { it.tag == locale.toLanguageTag().substringBefore('-') }
        }

        fun select(language: AppLanguage?) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language?.tag.orEmpty()))
        }
    }
}
