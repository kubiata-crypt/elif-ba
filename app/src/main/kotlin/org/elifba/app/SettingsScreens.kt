package org.elifba.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice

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
        LinkRow(stringResource(R.string.sources_title), detail = null, onClick = onOpenSources)
    }
}

private data class Source(val name: String, val license: String, val url: String)

/** Ayrıntılı liste KAYNAKLAR.md dosyasındadır; burada uygulamanın içindekiler yer alır. */
private val SOFTWARE_SOURCES = listOf(
    Source("AndroidX, Jetpack Compose", "Apache 2.0", "https://developer.android.com/jetpack/androidx"),
    Source("Kotlin", "Apache 2.0", "https://kotlinlang.org"),
    Source("Material Symbols", "Apache 2.0", "https://fonts.google.com/icons"),
    Source("Amiri", "SIL Open Font License 1.1", "https://github.com/aliftype/amiri"),
)

@Composable
fun SourcesScreen(onOpenLicense: () -> Unit, onBack: () -> Unit) {
    // Tanzil'in kullanım koşulu: kaynak ve bağlantı uygulamada görünmeli.
    val quran = Source(
        stringResource(R.string.quran_text_source),
        "Creative Commons Attribution 3.0",
        "https://tanzil.net",
    )
    val uriHandler = LocalUriHandler.current
    Screen(title = stringResource(R.string.sources_title), onBack = onBack) {
        Column {
            for (source in listOf(quran) + SOFTWARE_SOURCES) {
                LinkRow(source.name, "${source.license}\n${source.url.removePrefix("https://")}", external = true) {
                    try {
                        uriHandler.openUri(source.url)
                    } catch (_: IllegalArgumentException) {
                        // Cihazda tarayıcı yok; adres zaten ekranda yazılı.
                    }
                }
            }
            LinkRow(stringResource(R.string.license_text), detail = null, onClick = onOpenLicense)
        }
    }
}

@Composable
fun LicenseScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val text = remember { context.assets.open("licenses/apache-2.0.txt").bufferedReader().use { it.readText() } }
    Screen(title = stringResource(R.string.license_text), onBack = onBack) {
        // Lisans İngilizcedir; Arapça ve Urducada da soldan sağa gösterilir.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(text.trimIndent(), Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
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

@Composable
private fun LinkRow(label: String, detail: String?, external: Boolean = false, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (detail != null) {
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (external) {
            Icon(painterResource(R.drawable.ic_open_in_new), contentDescription = null, Modifier.size(28.dp))
        }
    }
}
