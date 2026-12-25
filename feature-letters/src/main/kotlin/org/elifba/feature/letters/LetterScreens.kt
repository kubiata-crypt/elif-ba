package org.elifba.feature.letters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.Letter
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.CenteredLetter
import org.elifba.core.ui.DraftNotice
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LetterText
import org.elifba.core.ui.LetterTile
import org.elifba.core.ui.PlayableWord
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen

/** Harfler ekranındaki ve derslerdeki harf düğmesi. */
fun ContentLibrary.tile(letter: Letter) = LetterTile(letter.id, letter.char, text("letter.${letter.id}")?.title)

@Composable
fun LettersScreen(content: ContentLibrary, onOpen: (String) -> Unit, onBack: () -> Unit) {
    Screen(title = stringResource(R.string.letters_title), onBack = onBack) {
        LetterGrid(content.letters.map(content::tile), onOpen = onOpen)
    }
}

@Composable
fun LetterScreen(
    content: ContentLibrary,
    audio: ClipAudio,
    letterId: String,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
    val listening = rememberListening(audio)
    val index = content.letters.indexOfFirst { it.id == letterId }
    val letter = content.letters[index]
    val item = "letter.${letter.id}"
    val text = content.text(item)

    Screen(title = text?.title ?: letter.char, onBack = onBack) {
        BoxWithConstraints {
            val description: @Composable () -> Unit = {
                if (text == null) {
                    BodyText(stringResource(CoreUiR.string.content_preparing))
                } else {
                    if (content.isDraft(item)) DraftNotice()
                    text.body.forEach { BodyText(it) }
                }
            }
            // Yan çevrilmiş telefonda açıklama harfin yanında durur; kaydırmadan okunur.
            if (maxWidth >= 600.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    LetterCard(letter.char, Modifier.width(220.dp))
                    Column(Modifier.weight(1f), Arrangement.spacedBy(16.dp)) { description() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    LetterCard(letter.char, Modifier.fillMaxWidth())
                    description()
                }
            }
        }
        LetterSounds(letter.id, Clips.soundsOf(letter), listening)

        Heading(stringResource(R.string.shapes_title))
        if (shapesOf(letter).isEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                HAMZA_SHAPES.forEach { LetterText(it, 48.dp) }
            }
        }
        for (shape in shapesOf(letter)) {
            // Örneğin kurala uyduğu, harfin metniyle birlikte onaylanır.
            val example = shape.example?.takeIf { text != null }
            val clip = example?.let(Clips::word)?.takeIf(audio::has)
            ShapeCard(shape, example?.let(content::words), onPlay = clip?.let { { listening.play(it) } })
        }

        content.text("makhraj.${letter.makhraj}")?.let { makhraj ->
            Heading(stringResource(R.string.makhraj_title))
            Text(makhraj.title, style = MaterialTheme.typography.titleMedium)
            makhraj.body.forEach { BodyText(it) }
        }

        content.letters.getOrNull(index + 1)?.let { next ->
            Button(onClick = { onOpen(next.id) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                ButtonText(stringResource(R.string.next_letter))
            }
        }
        content.letters.getOrNull(index - 1)?.let { previous ->
            OutlinedButton(onClick = { onOpen(previous.id) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                ButtonText(stringResource(R.string.previous_letter))
            }
        }
    }
}

@Composable
private fun LetterCard(letter: String, modifier: Modifier) {
    Surface(modifier, MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primary) {
        CenteredLetter(letter, 96.dp, Modifier.padding(16.dp), grows = false)
    }
}

@Composable
private fun ButtonText(text: String) {
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun ShapeCard(shape: LetterShape, word: String?, onPlay: (() -> Unit)?) {
    Surface(
        // Ekran okuyucu yeri, şekli ve örneği birlikte okur.
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(stringResource(shape.label), style = MaterialTheme.typography.titleMedium)
            if (word == null) {
                CenteredLetter(shape.text, 48.dp, Modifier.fillMaxWidth().padding(vertical = 4.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LetterText(shape.text, 48.dp, Modifier.weight(1f))
                    PlayableWord(word, 36.dp, stringResource(R.string.listen), Modifier.weight(2f), onPlay)
                }
            }
        }
    }
}
