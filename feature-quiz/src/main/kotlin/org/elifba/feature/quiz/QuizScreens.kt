package org.elifba.feature.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import org.elifba.core.audio.ClipAudio
import org.elifba.core.ui.ArabicText
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.CenteredLetter
import org.elifba.core.ui.Heading
import org.elifba.core.ui.LetterGrid
import org.elifba.core.ui.LinkRow
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen
import org.elifba.core.ui.levelName
import org.elifba.feature.letters.tile

/** [levels], [quizLevels] sonucudur; [bestResults], seviyeden en iyi yüzdeye. */
@Composable
fun QuizListScreen(
    content: ContentLibrary,
    levels: List<String>,
    bestResults: Map<String, Int>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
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
    onOpenLesson: (String) -> Unit,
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
                missed = questions.filterIndexed { i, q -> answers[i] != q.correct },
                content = content,
                onOpenLetter = onOpenLetter,
                onOpenLesson = onOpenLesson,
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

/** Kaydırmayı azaltmak için sıra sayısı geri okunun yanında durur, seviyenin adı yazılmaz. */
@Composable
private fun QuestionScreen(
    number: Int,
    question: Question,
    content: ContentLibrary,
    audio: ClipAudio,
    answer: Int?,
    onAnswer: (Int) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    Screen(title = null, onBack = onBack, besideBack = { Progress(number) }) {
        BoxWithConstraints {
            val sideways = maxWidth >= 600.dp
            val hasPrompt = question.clip != null || question.prompt != null
            val prompt: @Composable () -> Unit = {
                Heading(questionText(question))
                question.clip?.let { SoundPrompt(it, audio, playNow = answer == null) }
                question.prompt?.let { Prompt(it) }
            }
            val columns = when {
                // Tek harf, hece ve harf adları yan yana sığar.
                question.options.all { it.isShort } -> if (sideways && !hasPrompt) 4 else 2
                question.ask == Ask.NAME_BY_LETTER -> 2
                sideways && question.options.none { it is Item.Arabic } -> 2
                else -> 1
            }
            if (sideways && hasPrompt) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Column(Modifier.weight(2f), Arrangement.spacedBy(16.dp)) { prompt() }
                    Column(Modifier.weight(3f), Arrangement.spacedBy(12.dp)) { Options(question, columns, answer, onAnswer) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    prompt()
                    Options(question, columns, answer, onAnswer)
                }
            }
        }
        if (answer != null) AnswerFeedback(right = answer == question.correct, onNext)
    }
}

@Composable
private fun RowScope.Progress(number: Int) {
    LinearProgressIndicator(
        progress = { (number - 1f) / QUESTION_COUNT },
        // Sayı zaten okunuyor.
        modifier = Modifier.weight(1f).height(8.dp).clearAndSetSemantics {},
    )
    Spacer(Modifier.width(16.dp))
    BodyText(stringResource(CoreUiR.string.count_of, number, QUESTION_COUNT))
}

@Composable
private fun Options(question: Question, columns: Int, answer: Int?, onAnswer: (Int) -> Unit) {
    for (row in question.options.indices.chunked(columns)) {
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
            for (i in row) {
                Option(i, question.correct, answer, onAnswer, Modifier.weight(1f).fillMaxHeight()) {
                    OptionLabel(question.options[i], narrow = columns > 1)
                }
            }
        }
    }
}

/** Uzun sorularda **Devam** düğmesi aşağıda kalmasın diye cevaptan sonra ekran oraya kayar. */
@Composable
private fun AnswerFeedback(right: Boolean, onNext: () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) { requester.bringIntoView() }
    Column(Modifier.bringIntoViewRequester(requester), Arrangement.spacedBy(12.dp)) {
        Feedback(right)
        Button(onClick = onNext, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            Text(stringResource(R.string.next_question), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun questionText(question: Question): String = when (question.ask) {
    Ask.LETTER_BY_NAME -> stringResource(R.string.ask_letter_by_name, question.name.orEmpty())
    Ask.NAME_BY_LETTER -> stringResource(R.string.ask_name)
    Ask.LETTER_BY_SOUND -> stringResource(R.string.ask_letter_by_sound)
    Ask.LETTER_BY_SHAPE -> stringResource(R.string.ask_letter_by_shape)
    Ask.PLACE_OF_SHAPE -> stringResource(R.string.ask_place)
    Ask.NAME_OF_SIGN -> stringResource(R.string.ask_name_of_sign)
    Ask.WORD_WITH_SIGN -> stringResource(R.string.ask_word_with_sign)
    Ask.HEARD -> stringResource(R.string.ask_heard)
    Ask.LETTERS_OF_WORD -> stringResource(R.string.ask_letters_of_word)
    Ask.RULE_OF_EXAMPLE -> stringResource(R.string.ask_rule_of_example)
    Ask.EXAMPLE_OF_RULE -> stringResource(R.string.ask_example_of_rule, question.name.orEmpty())
    Ask.NEXT_AYAH -> stringResource(R.string.ask_next_ayah)
}

private const val MAX_SHORT = 3

private val Item.isShort: Boolean
    get() = when (this) {
        is Item.Letters -> text.length <= MAX_SHORT
        is Item.Arabic -> text.length <= MAX_SHORT
        else -> false
    }

/** Soru açılınca kayıt bir kez kendiliğinden çalar. */
@Composable
private fun SoundPrompt(clip: String, audio: ClipAudio, playNow: Boolean) {
    LaunchedEffect(clip) { if (playNow) audio.play(listOf(clip)) }
    OutlinedButton(
        onClick = { audio.play(listOf(clip)) },
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
    ) {
        Icon(
            painterResource(CoreUiR.drawable.ic_play_arrow),
            contentDescription = stringResource(R.string.play_again),
            modifier = Modifier.size(40.dp),
        )
    }
}

@Composable
private fun Prompt(item: Item) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        when (item) {
            is Item.Letters -> CenteredLetter(item.text, 80.dp, Modifier.padding(16.dp), grows = false)
            is Item.Arabic -> if (item.isShort) {
                CenteredLetter(item.text, 72.dp, Modifier.padding(16.dp), grows = false)
            } else {
                ArabicText(item.text, 36.dp, Modifier.padding(12.dp))
            }
            is Item.Name -> Heading(item.text)
            is Item.Label -> Heading(stringResource(item.id))
        }
    }
}

@Composable
private fun OptionLabel(item: Item, narrow: Boolean) {
    val modifier = Modifier.fillMaxWidth()
    when (item) {
        is Item.Letters -> CenteredLetter(item.text, if (item.isShort) 52.dp else 36.dp, modifier.padding(horizontal = 8.dp, vertical = 16.dp))
        is Item.Arabic -> ArabicText(item.text, if (item.isShort) 44.dp else 32.dp, modifier.padding(horizontal = 40.dp, vertical = 8.dp))
        is Item.Name -> NameLabel(item.text, narrow)
        is Item.Label -> NameLabel(stringResource(item.id), narrow)
    }
}

/** Yan yana duran adlar kenara yaklaşır; cevap işareti üstlerinde kalır. */
@Composable
private fun NameLabel(text: String, narrow: Boolean) {
    Text(
        text,
        Modifier.fillMaxWidth().padding(horizontal = if (narrow) 8.dp else 48.dp, vertical = if (narrow) 24.dp else 18.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
    )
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
        Box(contentAlignment = Alignment.Center) {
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
    missed: List<Question>,
    content: ContentLibrary,
    onOpenLetter: (String) -> Unit,
    onOpenLesson: (String) -> Unit,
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
        val letters = missed.mapNotNull { it.letter }
        if (letters.isNotEmpty()) {
            Heading(stringResource(R.string.letters_to_review))
            LetterGrid(letters.map(content::tile), onOpen = onOpenLetter)
        }
        // Metni çevrilmemiş dersin adı da sayfası da yoktur.
        val lessons = missed.mapNotNull { it.lesson }.distinct()
            .mapNotNull { id -> content.text("lesson.$id")?.let { id to it.title } }
        if (lessons.isNotEmpty()) {
            Heading(stringResource(R.string.lessons_to_review))
            Column {
                for ((id, title) in lessons) LinkRow(title) { onOpenLesson(id) }
            }
        }
        Button(onClick = onRetry, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            Text(stringResource(R.string.try_again), style = MaterialTheme.typography.titleMedium)
        }
        OutlinedButton(onClick = onBack, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
            Text(stringResource(R.string.finish_quiz), style = MaterialTheme.typography.titleMedium)
        }
    }
}
