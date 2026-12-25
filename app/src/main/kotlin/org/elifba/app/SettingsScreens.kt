package org.elifba.app

import androidx.annotation.Keep
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LinkRow
import org.elifba.core.ui.Screen

@Composable
fun LanguageScreen(onBack: () -> Unit) {
    val selected = AppLanguage.selected()
    Screen(title = stringResource(R.string.section_language), onBack = onBack) {
        Column(Modifier.selectableGroup()) {
            Choice(stringResource(R.string.language_system), selected == null) { AppLanguage.select(null) }
            for (language in AppLanguage.entries) {
                Choice(language.nativeName, selected == language) { AppLanguage.select(language) }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: Settings,
    onThemeChange: (ThemeChoice) -> Unit,
    onTextSizeChange: (TextSize) -> Unit,
    onOpenSources: () -> Unit,
    onBack: () -> Unit,
) {
    Screen(title = stringResource(R.string.section_settings), onBack = onBack) {
        Heading(stringResource(R.string.text_size_title))
        Column(Modifier.selectableGroup()) {
            for (size in TextSize.entries) {
                val label = when (size) {
                    TextSize.NORMAL -> R.string.text_size_normal
                    TextSize.LARGE -> R.string.text_size_large
                    TextSize.EXTRA_LARGE -> R.string.text_size_extra_large
                }
                Choice(stringResource(label), settings.textSize == size) { onTextSizeChange(size) }
            }
        }
        Heading(stringResource(R.string.theme_title))
        Column(Modifier.selectableGroup()) {
            for (theme in ThemeChoice.entries) {
                val label = when (theme) {
                    ThemeChoice.SYSTEM -> R.string.theme_system
                    ThemeChoice.LIGHT -> R.string.theme_light
                    ThemeChoice.DARK -> R.string.theme_dark
                }
                Choice(stringResource(label), settings.theme == theme) { onThemeChange(theme) }
            }
        }
        LinkRow(stringResource(R.string.sources_title), onClick = onOpenSources)
    }
}

// Adı gezinme adresinde saklandığı için küçültmede değişmemeli.
@Keep
enum class License(@param:StringRes val title: Int, val asset: String) {
    APACHE(R.string.license_text, "licenses/apache-2.0.txt"),
    OFL(R.string.ofl_text, "licenses/ofl-1.1.txt"),
}

private data class Source(val name: String, val license: String, val url: String)

/** Ayrıntılı liste KAYNAKLAR.md dosyasındadır; burada uygulamanın içindekiler yer alır. */
private val SOFTWARE_SOURCES = listOf(
    Source("AndroidX, Jetpack Compose, Media3", "Apache 2.0", "https://developer.android.com/jetpack/androidx"),
    Source("Kotlin", "Apache 2.0", "https://kotlinlang.org"),
    Source("Material Symbols", "Apache 2.0", "https://fonts.google.com/icons"),
    Source("Amiri, Amiri Quran", "SIL Open Font License 1.1", "https://github.com/aliftype/amiri"),
)

@Composable
fun SourcesScreen(reader: String?, onOpenLicense: (License) -> Unit, onBack: () -> Unit) {
    // Tanzil'in kullanım koşulu: kaynak ve bağlantı uygulamada görünmeli.
    val quran = Source(
        stringResource(R.string.quran_text_source),
        "Creative Commons Attribution 3.0",
        "https://tanzil.net",
    )
    val recordings = reader?.let {
        Source(
            stringResource(R.string.recordings_source, it),
            "Creative Commons Attribution 4.0",
            "https://creativecommons.org/licenses/by/4.0/",
        )
    }
    val uriHandler = LocalUriHandler.current
    Screen(title = stringResource(R.string.sources_title), onBack = onBack) {
        Column {
            for (source in listOfNotNull(quran, recordings) + SOFTWARE_SOURCES) {
                LinkRow(source.name, "${source.license}\n${source.url.removePrefix("https://")}", icon = R.drawable.ic_open_in_new) {
                    try {
                        uriHandler.openUri(source.url)
                    } catch (_: IllegalArgumentException) {
                        // Cihazda tarayıcı yok; adres zaten ekranda yazılı.
                    }
                }
            }
            LinkRow(stringResource(R.string.license_text)) { onOpenLicense(License.APACHE) }
            LinkRow(stringResource(R.string.ofl_text)) { onOpenLicense(License.OFL) }
        }
    }
}

@Composable
fun LicenseScreen(license: License, onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember { context.assets.open(license.asset).bufferedReader().use { it.readText() } }
    Screen(title = stringResource(license.title), onBack = onBack) {
        // Lisans İngilizcedir; Arapça ve Urducada da soldan sağa gösterilir.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(text.trimIndent(), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RadioButton(selected, onClick = null)
        BodyText(label)
    }
}
