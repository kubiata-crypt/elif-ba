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
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.DraftNotice
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LinkRow
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen
import org.elifba.core.ui.levelName
import org.elifba.feature.letters.ListeningOptions
import org.elifba.feature.letters.rememberListening
import org.elifba.feature.letters.tile

/** Bütün seviyeler; her biri kendi ders listesini açar. */
@Composable
fun LevelListScreen(
    content: ContentLibrary,
    finished: Set<String>,
    lastOpened: String?,
    onOpenLevel: (String) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    Screen(title = stringResource(R.string.lessons_title), onBack = onBack) {
        if (content.readyLevels.isEmpty()) {
            BodyText(stringResource(CoreUiR.string.content_preparing))
            return@Screen
        }
        // Hiç ders açılmadıysa liste zaten baştan başlar.
        val next = lastOpened?.let { content.nextLesson(finished, it) }
        if (next != null) {
            Button(onClick = { onOpenLesson(next) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                ButtonText(stringResource(CoreUiR.string.continue_with, content.text("lesson.${next.id}")?.title.orEmpty()))
            }
        }
        Column {
            for (level in content.readyLevels) {
                val lessons = level.lessons.filter { it.kind == LessonKind.LESSON }
                val done = lessons.count { it.id in finished }
                LinkRow(
                    label = content.levelTitle(level).orEmpty(),
                    detail = stringResource(CoreUiR.string.completed_lessons, done, lessons.size),
                    icon = CoreUiR.drawable.ic_check.takeIf { level.lessons.all { it.id in finished } },
                    iconDescription = stringResource(CoreUiR.string.completed),
                ) { onOpenLevel(level.id) }
            }
        }
    }
}

@Composable
fun LevelScreen(
    content: ContentLibrary,
    levelId: String,
    finished: Set<String>,
    onOpen: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    val level = content.readyLevels.find { it.id == levelId }
    Screen(title = level?.let(content::levelTitle) ?: levelName(levelId), onBack = onBack) {
        if (level == null) {
            BodyText(stringResource(CoreUiR.string.content_preparing))
            return@Screen
        }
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
        val clips = lesson.examples.map(Clips::word) +
            lesson.passages.flatMap { surah -> content.ayahs(surah).indices.map { Clips.ayah(surah, it + 1) } }
        if (clips.any(audio::has)) ListeningOptions(listening)

        Signs(lesson)
        Syllables(content, lesson, listening, onOpenLetter)
        if (lesson.id == MAKHARIJ_LESSON) {
            Makharij(content, onOpenLetter)
        } else if (lesson.letters.isNotEmpty()) {
            val byId = content.letters.associateBy { it.id }
            LetterGrid(lesson.letters.map { content.tile(byId.getValue(it)) }, onOpen = onOpenLetter)
        }
        if (lesson.examples.isNotEmpty()) {
            Heading(stringResource(R.string.examples_title))
            for (example in lesson.examples) PlayableText(content.words(example), Clips.word(example), 40.dp, listening)
        }
        for (surah in lesson.passages) Surah(surah, content, listening)

        val next = lessons.getOrNull(index + 1)
        Button(onClick = { onFinish(next) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            ButtonText(stringResource(if (next != null) R.string.finish_and_continue else R.string.finish_lesson))
        }
    }
}

@Composable
internal fun ButtonText(text: String) {
    Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
}
