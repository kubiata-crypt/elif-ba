package org.elifba.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Bütün ekranların ortak çerçevesi. Başlık içerikle birlikte kayar; böylece çok büyük
 * yazıda bile kesilmez ve ekranı kaplamaz. İçerik saat ve pil simgelerinin altına girmez.
 * [besideBack] geri okuyla aynı satırda durur.
 */
@Composable
fun Screen(
    title: String?,
    onBack: (() -> Unit)?,
    besideBack: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold { insets ->
        Box(
            modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (onBack != null) {
                    // Okun kendisi başlıkla hizalansın; dokunma alanı dışa taşar.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(56.dp)) {
                            Icon(
                                painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.back),
                                modifier = Modifier.size(32.dp),
                            )
                        }
                        besideBack()
                    }
                }
                if (title != null) {
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                content()
            }
        }
    }
}

/** Dosyalar okunurken: ekran boş kalmasın, geri dönülebilsin. */
@Composable
fun LoadingScreen(onBack: () -> Unit) = Screen(title = null, onBack = onBack) {}

@Composable
fun BodyText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun Heading(text: String) {
    Text(text, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
}

@Composable
fun LinkRow(
    label: String,
    detail: String? = null,
    @DrawableRes icon: Int? = null,
    iconDescription: String? = null,
    onClick: () -> Unit,
) {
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
        if (icon != null) {
            Icon(painterResource(icon), iconDescription, Modifier.size(28.dp))
        }
    }
}

/** Uzman onayı olmayan metnin üstünde durur; yalnızca deneme sürümünde görünür. */
@Composable
fun DraftNotice() {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.medium) {
        Text(
            stringResource(R.string.draft_notice),
            Modifier.fillMaxWidth().padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Tek seçimlik listenin satırı; satırlar `selectableGroup` içinde olmalıdır. */
@Composable
fun Choice(label: String, selected: Boolean, onSelect: () -> Unit) {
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

/** Test ve ilerleme ekranlarındaki seviye adı; ders metni çevrilmemiş dillerde de vardır. */
@Composable
fun levelName(id: String): String = when (id) {
    "letters" -> stringResource(R.string.level_letters)
    "forms" -> stringResource(R.string.level_forms)
    "vowels" -> stringResource(R.string.level_vowels)
    "signs" -> stringResource(R.string.level_signs)
    "reading" -> stringResource(R.string.level_reading)
    "tajwid" -> stringResource(R.string.level_tajwid)
    "quran" -> stringResource(R.string.level_quran)
    else -> error("Bilinmeyen seviye: $id")
}
