package org.elifba.feature.lessons

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.Lesson
import org.elifba.content.LetterSound
import org.elifba.content.signText
import org.elifba.content.syllable
import org.elifba.core.ui.ArabicText
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LetterTile
import org.elifba.core.ui.PlayableWord
import org.elifba.feature.letters.Listening
import org.elifba.feature.letters.R as LettersR
import org.elifba.feature.letters.tile

internal const val MAKHARIJ_LESSON = "makharij"

/** Ayet sonu işareti; ayet numarası içine yazılır. */
private const val END_OF_AYAH = "\u06DD"

/** Kaydı varsa dokununca okunan Kur'an metni. */
@Composable
internal fun PlayableText(text: String, clip: String, size: Dp, listening: Listening) {
    PlayableWord(
        word = text,
        size = size,
        playLabel = stringResource(LettersR.string.listen),
        modifier = Modifier.fillMaxWidth(),
        onPlay = if (listening.audio.has(clip)) ({ listening.play(clip) }) else null,
    )
}

/** Derste öğretilen işaretlerin büyük gösterimi. */
@Composable
internal fun Signs(lesson: Lesson) {
    if (lesson.marks.isEmpty()) return
    Heading(stringResource(R.string.signs_title))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        ArabicText(lesson.marks.joinToString("   ", transform = ::signText), 56.dp)
    }
}

/** Üstün, esre ve ötre derslerinde bütün harflerin o hareke ile yazılışı. */
@Composable
internal fun Syllables(content: ContentLibrary, lesson: Lesson, listening: Listening, onOpenLetter: (String) -> Unit) {
    val sound = when (lesson.id) {
        "vowel-fatha" -> LetterSound.FATHA
        "vowel-kasra" -> LetterSound.KASRA
        "vowel-damma" -> LetterSound.DAMMA
        else -> return
    }
    Heading(stringResource(R.string.syllables_title))
    val tiles = content.letters.mapNotNull { letter ->
        syllable(letter, sound)?.let { LetterTile(letter.id, it, content.tile(letter).name) }
    }
    LetterGrid(tiles) { id ->
        val clip = Clips.letter(id, sound)
        if (listening.audio.has(clip)) listening.play(clip) else onOpenLetter(id)
    }
}

/** Her çıkış yeri, açıklaması ve oradan çıkan harfler. */
@Composable
internal fun Makharij(content: ContentLibrary, onOpenLetter: (String) -> Unit) {
    for (id in content.makharij) {
        val text = content.text("makhraj.$id") ?: continue
        Heading(text.title)
        text.body.forEach { BodyText(it) }
        val letters = content.letters.filter { it.makhraj == id }
        if (letters.isNotEmpty()) LetterGrid(letters.map(content::tile), onOpen = onOpenLetter)
    }
}

/** Sure, doğrulanmış metindeki durak işaretleriyle ve ayet ayet. */
@Composable
internal fun Surah(surah: String, content: ContentLibrary, listening: Listening) {
    val ayahs = content.ayahs(surah)
    val clips = ayahs.indices.map { Clips.ayah(surah, it + 1) }.filter(listening.audio::has)
    if (clips.isEmpty()) {
        BodyText(stringResource(LettersR.string.recordings_preparing))
    } else {
        OutlinedButton(
            onClick = { listening.play(*clips.toTypedArray()) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        ) { ButtonText(stringResource(R.string.listen_all)) }
    }
    content.basmala(surah)?.let { ArabicText(it, 32.dp, Modifier.fillMaxWidth()) }
    val digits = NumberFormat.getIntegerInstance(Locale.forLanguageTag("ar-u-nu-arab"))
    ayahs.forEachIndexed { i, ayah ->
        PlayableText("$ayah $END_OF_AYAH${digits.format(i + 1L)}", Clips.ayah(surah, i + 1), 36.dp, listening)
    }
}
