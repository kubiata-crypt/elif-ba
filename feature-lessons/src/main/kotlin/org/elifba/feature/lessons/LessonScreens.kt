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
import org.elifba.content.LessonKind
import org.elifba.content.Level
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

/** Ekranları hazır olan seviyeler; sonrakiler kendi aşamalarında eklenir. */
private val READY_LEVELS = setOf("letters", "forms")

private fun readyLevels(content: ContentLibrary): List<Level> = content.levels
    .filter { it.id in READY_LEVELS }
    .map { level -> level.copy(lessons = level.lessons.filter { isReady(content, it) }) }
    .filter { it.lessons.isNotEmpty() }

private fun isReady(content: ContentLibrary, lesson: Lesson) =
    lesson.kind == LessonKind.LESSON && content.text("lesson.${lesson.id}") != null

@Composable
fun LessonListScreen(content: ContentLibrary, onOpen: (String) -> Unit, onBack: () -> Unit) {
    val levels = readyLevels(content)
    Screen(title = stringResource(R.string.lessons_title), onBack = onBack) {
        if (levels.isEmpty()) {
            BodyText(stringResource(CoreUiR.string.content_preparing))
            return@Screen
        }
        for (level in levels) {
            Heading(content.levelTitle(level).orEmpty())
            Column {
                for (lesson in level.lessons) {
                    LinkRow(content.text("lesson.${lesson.id}")?.title.orEmpty()) { onOpen(lesson.id) }
                }
            }
        }
        BodyText(stringResource(R.string.more_levels_soon))
    }
}

@Composable
fun LessonScreen(
    content: ContentLibrary,
    audio: ClipAudio,
    lessonId: String,
    onOpenLesson: (String) -> Unit,
    onOpenLetter: (String) -> Unit,
    onBack: () -> Unit,
) {
    val listening = rememberListening(audio)
    val lessons = readyLevels(content).flatMap { it.lessons }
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
        lessons.getOrNull(index + 1)?.let { next ->
            Button(onClick = { onOpenLesson(next.id) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                Text(
                    stringResource(R.string.next_lesson),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
