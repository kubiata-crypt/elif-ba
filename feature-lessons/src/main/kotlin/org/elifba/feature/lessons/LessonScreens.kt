package org.elifba.feature.lessons

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.elifba.content.Clips
import org.elifba.content.ContentLibrary
import org.elifba.content.Lesson
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.DraftNotice
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LinkRow
import org.elifba.core.ui.PlayableWord
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen
import org.elifba.feature.letters.ListeningOptions
import org.elifba.feature.letters.R as LettersR
import org.elifba.feature.letters.rememberListening
import org.elifba.feature.letters.tile

@Composable
fun LessonListScreen(
    content: ContentLibrary,
    finished: Set<String>,
    lastOpened: String?,
    onOpen: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    val levels = content.readyLevels
    Screen(title = stringResource(R.string.lessons_title), onBack = onBack) {
        if (levels.isEmpty()) {
            BodyText(stringResource(CoreUiR.string.content_preparing))
            return@Screen
        }
        // Hiç ders açılmadıysa liste zaten baştan başlar.
        val next = lastOpened?.let { content.nextLesson(finished, it) }
        if (next != null) {
            Button(onClick = { onOpen(next) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                ButtonText(stringResource(CoreUiR.string.continue_with, content.text("lesson.${next.id}")?.title.orEmpty()))
            }
        }
        for (level in levels) {
            Heading(content.levelTitle(level).orEmpty())
            Column {
                for (lesson in level.lessons) {
                    val done = lesson.id in finished
                    LinkRow(
                        label = content.text("lesson.${lesson.id}")?.title.orEmpty(),
                        icon = CoreUiR.drawable.ic_check.takeIf { done },
                        iconDescription = stringResource(CoreUiR.string.completed),
                    ) { onOpen(lesson) }
                }
            }
        }
        BodyText(stringResource(R.string.more_levels_soon))
    }
}

/** [onFinish], "Bitirdim" düğmesinde sıradaki dersle veya testle çağrılır. */
@Composable
fun LessonScreen(
    content: ContentLibrary,
    audio: ClipAudio,
    lessonId: String,
    onFinish: (next: Lesson?) -> Unit,
    onOpenLetter: (String) -> Unit,
    onBack: () -> Unit,
) {
    val listening = rememberListening(audio)
    val lessons = content.readyLevels.flatMap { it.lessons }
    val index = lessons.indexOfFirst { it.id == lessonId }
    val item = "lesson.$lessonId"
    val text = content.text(item)
    if (index < 0 || text == null) {
        // Dil değişince açık dersin metni bulunmayabilir.
        Screen(title = stringResource(R.string.lessons_title), onBack = onBack) {
            BodyText(stringResource(CoreUiR.string.content_preparing))
        }
        return
    }
    val lesson = lessons[index]

    Screen(title = text.title, onBack = onBack) {
        if (content.isDraft(item)) DraftNotice()
        text.body.forEach { BodyText(it) }
        if (lesson.letters.isNotEmpty()) {
            val byId = content.letters.associateBy { it.id }
            LetterGrid(lesson.letters.map { content.tile(byId.getValue(it)) }, onOpen = onOpenLetter)
        }
        if (lesson.examples.isNotEmpty()) {
            Heading(stringResource(R.string.examples_title))
            if (lesson.examples.any { audio.has(Clips.word(it)) }) ListeningOptions(listening)
            for (example in lesson.examples) {
                val clip = Clips.word(example).takeIf(audio::has)
                PlayableWord(
                    word = content.words(example),
                    size = 40.dp,
                    playLabel = stringResource(LettersR.string.listen),
                    modifier = Modifier.fillMaxWidth(),
                    onPlay = clip?.let { { listening.play(it) } },
                )
            }
        }
        val next = lessons.getOrNull(index + 1)
        Button(onClick = { onFinish(next) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            ButtonText(stringResource(if (next != null) R.string.finish_and_continue else R.string.finish_lesson))
        }
    }
}

@Composable
private fun ButtonText(text: String) {
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
}
