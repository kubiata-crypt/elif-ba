package org.elifba.feature.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import kotlin.random.Random
import org.elifba.content.ContentLibrary
import org.elifba.content.Letter
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LetterText
import org.elifba.core.ui.LinkRow
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen
import org.elifba.core.ui.levelName
import org.elifba.feature.letters.tile

/** [bestResults], seviyeden en iyi yüzdeye. */
@Composable
fun QuizListScreen(
    content: ContentLibrary,
    audio: ClipAudio,
    bestResults: Map<String, Int>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
    val levels = ContentLibrary.READY_LEVELS.filter { makeQuiz(it, content, audio::has, seed = 0).isNotEmpty() }
    Screen(title = stringResource(R.string.quizzes_title), onBack = onBack) {
        Column {
            for (level in levels) {
                val best = bestResults[level]
                LinkRow(
                    label = levelName(level),
                    detail = best?.let { stringResource(CoreUiR.string.best_result, percentText(it)) }
                        ?: stringResource(R.string.not_tried_yet),
                    icon = CoreUiR.drawable.ic_check.takeIf { best != null && best >= content.passPercent },
                ) { onOpen(level) }
            }
        }
    }
}

private fun percentText(percent: Int): String = NumberFormat.getPercentInstance().format(percent / 100.0)

/**
 * [onAnswer] her cevapta, [onFinish] test bitince bir kez, yüzdeyle çağrılır.
 */
@Composable
fun QuizScreen(
    content: ContentLibrary,
    audio: ClipAudio,
    level: String,
    onAnswer: () -> Unit,
    onFinish: (Int) -> Unit,
    onOpenLetter: (String) -> Unit,
    onBack: () -> Unit,
) {
    DisposableEffect(audio) { onDispose(audio::stop) }
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var answers by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    var current by rememberSaveable { mutableIntStateOf(0) }
    val questions = remember(seed, level, content) { makeQuiz(level, content, audio::has, seed) }
    val correctCount = questions.indices.count { answers.getOrNull(it) == questions[it].correct }

    if (questions.isEmpty()) {
        Screen(title = levelName(level), onBack = onBack) { BodyText(stringResource(CoreUiR.string.content_preparing)) }
        return
    }
    // Yeni soru ekranın en üstünden başlar.
    key(seed, current) {
        val question = questions.getOrNull(current)
        if (question != null) {
            QuestionScreen(
                title = levelName(level),
                number = current + 1,
                question = question,
                content = content,
                audio = audio,
                answer = answers.getOrNull(current),
                onAnswer = { option ->
                    answers = answers + option
                    onAnswer()
                },
                onNext = {
                    audio.stop()
                    current++
                    if (current == questions.size) onFinish(correctCount * 100 / questions.size)
                },
                onBack = onBack,
            )
        } else {
            ResultScreen(
                correctCount = correctCount,
                passed = correctCount * 100 / questions.size >= content.passPercent,
                missed = questions.filterIndexed { i, q -> answers[i] != q.correct }.map { it.letter },
                content = content,
                onOpenLetter = onOpenLetter,
                onRetry = {
                    answers = emptyList()
                    current = 0
                    seed = Random.nextInt()
                },
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun QuestionScreen(
    title: String,
    number: Int,
    question: Question,
    content: ContentLibrary,
    audio: ClipAudio,
    answer: Int?,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    Screen(title = title, onBack = onBack) {
        BodyText(stringResource(CoreUiR.string.count_of, number, QUESTION_COUNT))
        LinearProgressIndicator(
            progress = { (number - 1f) / QUESTION_COUNT },
            // Sayı zaten okunuyor.
            modifier = Modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
        )
        when (question) {
            is Question.LetterByName -> {
                Heading(stringResource(R.string.ask_letter_by_name, question.name))
                LetterOptions(question.options, question.correct, answer, onAnswer)
            }
            is Question.NameByLetter -> {
                Heading(stringResource(R.string.ask_name))
                Prompt(question.letter.char)
                question.names.forEachIndexed { i, name -> TextOption(name, i, question.correct, answer, onAnswer) }
            }
            is Question.LetterBySound -> {
                Heading(stringResource(R.string.ask_letter_by_sound))
                LaunchedEffect(question) { if (answer == null) audio.play(listOf(question.clip)) }
                OutlinedButton(
                    onClick = { audio.play(listOf(question.clip)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                ) {
                    Icon(
                        painterResource(CoreUiR.drawable.ic_play_arrow),
                        contentDescription = stringResource(R.string.play_again),
                        modifier = Modifier.size(40.dp),
                    )
                }
                LetterOptions(question.options, question.correct, answer, onAnswer)
            }
            is Question.LetterByShape -> {
                Heading(stringResource(R.string.ask_letter_by_shape))
                Prompt(question.shape.text)
                LetterOptions(question.options, question.correct, answer, onAnswer)
            }
            is Question.PlaceOfShape -> {
                Heading(stringResource(R.string.ask_place))
                Prompt(question.shape.text)
                question.places.forEachIndexed { i, place ->
                    TextOption(stringResource(place), i, question.correct, answer, onAnswer)
                }
            }
        }
        if (answer != null) {
            Feedback(right = answer == question.correct)
            Button(onClick = onNext, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                Text(stringResource(R.string.next_question), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Prompt(letter: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        LetterText(letter, 80.dp, Modifier.padding(bottom = 16.dp))
    }
}

@Composable
private fun Feedback(right: Boolean) {
    Row(
        // Ekran okuyucu sonucu kendiliğinden söyler.
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val color = if (right) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        Icon(
            painterResource(if (right) CoreUiR.drawable.ic_check else CoreUiR.drawable.ic_cancel),
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = color,
        )
        Text(
            stringResource(if (right) R.string.right_answer else R.string.wrong_answer),
            style = MaterialTheme.typography.titleLarge,
            color = color,
        )
    }
}

@Composable
private fun LetterOptions(options: List<Letter>, correct: Int, answer: Int?, onAnswer: (Int) -> Unit) {
    for (row in options.indices.chunked(2)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (i in row) {
                Option(i, correct, answer, onAnswer, Modifier.weight(1f)) {
                    LetterText(options[i].char, 52.dp, Modifier.fillMaxWidth().padding(bottom = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun TextOption(text: String, index: Int, correct: Int, answer: Int?, onAnswer: (Int) -> Unit) {
    Option(index, correct, answer, onAnswer, Modifier.fillMaxWidth()) {
        Text(
            text,
            Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 18.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** Cevaptan sonra doğru ve yanlış yalnızca renkle değil, işaretle de gösterilir. */
@Composable
private fun Option(
    index: Int,
    correct: Int,
    answer: Int?,
    onAnswer: (Int) -> Unit,
    modifier: Modifier,
    label: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isRight = answer != null && index == correct
    val isWrong = answer == index && index != correct
    val state = when {
        isRight -> stringResource(R.string.right_answer)
        isWrong -> stringResource(R.string.wrong_answer)
        else -> null
    }
    Surface(
        onClick = { if (answer == null) onAnswer(index) },
        modifier = modifier.semantics {
            role = Role.Button
            if (state != null) stateDescription = state
        },
        shape = MaterialTheme.shapes.large,
        color = when {
            isRight -> colors.primary
            isWrong -> colors.errorContainer
            else -> colors.surfaceContainer
        },
        contentColor = when {
            isRight -> colors.onPrimary
            isWrong -> colors.onErrorContainer
            else -> colors.onSurface
        },
    ) {
        Box {
            label()
            if (isRight || isWrong) {
                Icon(
                    painterResource(if (isRight) CoreUiR.drawable.ic_check else CoreUiR.drawable.ic_cancel),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp),
                )
            }
        }
    }
}

@Composable
private fun ResultScreen(
    correctCount: Int,
    passed: Boolean,
    missed: List<Letter>,
    content: ContentLibrary,
    onOpenLetter: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    Screen(title = stringResource(R.string.result_title), onBack = onBack) {
        Heading(stringResource(R.string.correct_answers, correctCount, QUESTION_COUNT))
        BodyText(
            if (passed) {
                stringResource(R.string.test_passed)
            } else {
                stringResource(R.string.test_not_passed, percentText(content.passPercent))
            },
        )
        if (missed.isNotEmpty()) {
            Heading(stringResource(R.string.letters_to_review))
            LetterGrid(missed.map(content::tile), onOpen = onOpenLetter)
        }
        Button(onClick = onRetry, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            Text(stringResource(R.string.try_again), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = onBack, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            Text(stringResource(R.string.finish_quiz), style = MaterialTheme.typography.titleMedium)
        }
    }
}
