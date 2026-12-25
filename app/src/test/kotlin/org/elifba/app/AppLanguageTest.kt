package org.elifba.app

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun everyTranslationIsOffered() {
        val folders = File("src/main/res").list().orEmpty()
            .mapNotNull { Regex("values-([a-z]{2})").matchEntire(it)?.groupValues?.get(1) }
            .map { if (it == "in") "id" else it } // Android'in Endonezce için eski kodu
        assertEquals((folders + "en").toSet(), AppLanguage.entries.map { it.tag }.toSet())
    }
}
