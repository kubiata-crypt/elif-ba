package org.elifba.app

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.elifba.core.ui.Screen

// Adı gezinme adresinde saklandığı için küçültmede değişmemeli.
@Keep
enum class Section(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    START(R.string.section_start, R.drawable.ic_school),
    LETTERS(R.string.section_letters, R.drawable.ic_letter_ba),
    AUDIO(R.string.section_audio, R.drawable.ic_volume_up),
    TAJWID(R.string.section_tajwid, R.drawable.ic_menu_book),
    TESTS(R.string.section_tests, R.drawable.ic_quiz),
    PROGRESS(R.string.section_progress, R.drawable.ic_bar_chart),
    LANGUAGE(R.string.section_language, R.drawable.ic_language),
    SETTINGS(R.string.section_settings, R.drawable.ic_settings),
}

@Composable
fun HomeScreen(onOpen: (Section) -> Unit) {
    Screen(title = stringResource(R.string.app_name), onBack = null) {
        BoxWithConstraints {
            // Yazı büyüdükçe sütunlar daralır; sığmayacaksa bölümler alt alta dizilir.
            val width = maxWidth / LocalDensity.current.fontScale
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    // Yan çevrilmiş telefonda bütün bölümler kaydırmadan görünür.
                    width >= 600.dp -> {
                        TileRow(onOpen, Section.START, Section.LETTERS, Section.AUDIO, Section.TAJWID)
                        TileRow(onOpen, Section.TESTS, Section.PROGRESS, Section.LANGUAGE, Section.SETTINGS)
                    }
                    width >= 300.dp -> {
                        WideTile(Section.START, onOpen)
                        TileRow(onOpen, Section.LETTERS, Section.AUDIO)
                        TileRow(onOpen, Section.TAJWID, Section.TESTS)
                        WideTile(Section.PROGRESS, onOpen)
                        TileRow(onOpen, Section.LANGUAGE, Section.SETTINGS)
                    }
                    else -> Section.entries.forEach { WideTile(it, onOpen) }
                }
            }
        }
    }
}

@Composable
private fun TileRow(onOpen: (Section) -> Unit, vararg sections: Section) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for (section in sections) TallTile(section, onOpen, Modifier.weight(1f))
    }
}

@Composable
private fun WideTile(section: Section, onOpen: (Section) -> Unit) {
    val highlighted = section == Section.START
    TileSurface(section, onOpen, Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.heightIn(min = if (highlighted) 104.dp else 80.dp).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Icon(painterResource(section.icon), contentDescription = null, Modifier.size(40.dp))
            Text(
                text = stringResource(section.title),
                style = if (highlighted) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun TallTile(section: Section, onOpen: (Section) -> Unit, modifier: Modifier) {
    TileSurface(section, onOpen, modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.heightIn(min = 116.dp).padding(horizontal = 12.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(painterResource(section.icon), contentDescription = null, Modifier.size(40.dp))
            Text(stringResource(section.title), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun TileSurface(
    section: Section,
    onOpen: (Section) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val highlighted = section == Section.START
    Surface(
        onClick = { onOpen(section) },
        modifier = modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = if (highlighted) colors.primary else colors.surfaceContainer,
        contentColor = if (highlighted) colors.onPrimary else colors.onSurface,
        content = content,
    )
}
