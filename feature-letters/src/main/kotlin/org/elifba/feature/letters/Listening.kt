package org.elifba.feature.letters

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.LetterSound
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen

private const val REPEAT_COUNT = 3

@get:StringRes
private val LetterSound.label: Int
    get() = when (this) {
        LetterSound.NAME -> R.string.sound_name
        LetterSound.SUKUN -> R.string.sound_sukun
        LetterSound.FATHA -> R.string.sound_fatha
        LetterSound.KASRA -> R.string.sound_kasra
        LetterSound.DAMMA -> R.string.sound_damma
    }

/** Ekrandaki "yavaş" ve "üç kez" seçimlerine göre çalar. */
class Listening internal constructor(
    val audio: ClipAudio,
    internal val slow: MutableState<Boolean>,
    internal val repeated: MutableState<Boolean>,
) {
    fun play(vararg clips: String) =
        audio.play(clips.asList(), slow.value, times = if (repeated.value) REPEAT_COUNT else 1)
}

/** Ekrandan çıkınca ses durur. */
@Composable
fun rememberListening(audio: ClipAudio): Listening {
    DisposableEffect(audio) { onDispose(audio::stop) }
    val slow = rememberSaveable { mutableStateOf(false) }
    val repeated = rememberSaveable { mutableStateOf(false) }
    return Listening(audio, slow, repeated)
}

@Composable
fun ListeningOptions(listening: Listening) {
    Column {
        Option(stringResource(R.string.listen_slowly), listening.slow)
        Option(stringResource(R.string.repeat_three_times), listening.repeated)
    }
}

@Composable
private fun Option(label: String, state: MutableState<Boolean>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(state.value, role = Role.Switch) { state.value = it }
            .heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(state.value, onCheckedChange = null)
    }
}

/** Harfin kaydı olan sesleri; hiç kaydı yoksa görünmez. */
@Composable
internal fun LetterSounds(letterId: String, sounds: List<LetterSound>, listening: Listening) {
    val recorded = sounds.filter { listening.audio.has(Clips.letter(letterId, it)) }
    if (recorded.isEmpty()) return
    ListeningOptions(listening)
    for (sound in recorded) {
        PlayButton(stringResource(sound.label), Clips.letter(letterId, sound), listening)
    }
}

/** Kayıt çalarken aynı düğme durdurur. */
@Composable
private fun PlayButton(label: String, clip: String, listening: Listening) {
    val playing by listening.audio.playing.collectAsState()
    val isPlaying = playing == clip
    val modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp)
    val onClick = { if (isPlaying) listening.audio.stop() else listening.play(clip) }
    val content: @Composable () -> Unit = {
        Icon(
            painterResource(if (isPlaying) CoreUiR.drawable.ic_stop else CoreUiR.drawable.ic_play_arrow),
            contentDescription = stringResource(if (isPlaying) R.string.stop else R.string.listen),
            modifier = Modifier.padding(end = 12.dp).size(28.dp),
        )
        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
    if (isPlaying) Button(onClick, modifier) { content() } else OutlinedButton(onClick, modifier) { content() }
}

/** Sesli eğitim: harfe dokununca adı, mahreci ve harekeli okunuşları sırayla duyulur. */
@Composable
fun ListenScreen(content: ContentLibrary, audio: ClipAudio, onBack: () -> Unit) {
    val listening = rememberListening(audio)
    val playing by audio.playing.collectAsState()
    val clips = content.letters.associate { letter ->
        letter.id to Clips.soundsOf(letter).map { Clips.letter(letter.id, it) }.filter(audio::has)
    }
    val letters = content.letters.filter { clips.getValue(it.id).isNotEmpty() }

    Screen(title = stringResource(R.string.listen_title), onBack = onBack) {
        if (letters.isEmpty()) {
            BodyText(stringResource(R.string.recordings_preparing))
            return@Screen
        }
        BodyText(stringResource(R.string.listen_hint))
        ListeningOptions(listening)
        LetterGrid(
            letters = letters.map(content::tile),
            selectedId = letters.find { playing in clips.getValue(it.id) }?.id,
        ) { id -> listening.play(*clips.getValue(id).toTypedArray()) }
    }
}
