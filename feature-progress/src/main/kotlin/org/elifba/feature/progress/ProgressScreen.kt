package org.elifba.feature.progress

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import org.elifba.content.ContentLibrary
import org.elifba.content.Lesson
import org.elifba.content.LessonKind
import org.elifba.core.data.DAILY_GOALS
import org.elifba.core.data.Progress
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.Choice
import org.elifba.core.ui.Heading
import org.elifba.core.ui.R as CoreUiR
import org.elifba.core.ui.Screen
import org.elifba.core.ui.levelName

/** [testLevels], testi bu dilde çözülebilen seviyeler. */
@Composable
fun ProgressScreen(
    content: ContentLibrary,
    progress: Progress,
    dailyGoal: Int,
    testLevels: List<String>,
    onGoalChange: (Int) -> Unit,
    onOpenLesson: (Lesson) -> Unit,
    onBack: () -> Unit,
) {
    val finished = content.finished(progress.completedLessons, progress.bestResults)
    val next = content.nextLesson(finished, progress.lastOpenedLesson)

    Screen(title = stringResource(R.string.progress_title), onBack = onBack) {
        Heading(stringResource(R.string.today))
        BodyText(stringResource(R.string.steps_today, progress.stepsToday, dailyGoal))
        ProgressBar(progress.stepsToday, dailyGoal)
        if (progress.stepsToday >= dailyGoal) BodyText(stringResource(R.string.goal_reached))

        if (next != null) {
            Button(onClick = { onOpenLesson(next) }, Modifier.fillMaxWidth().heightIn(min = 60.dp)) {
                Text(
                    stringResource(CoreUiR.string.continue_with, content.text("lesson.${next.id}")?.title.orEmpty()),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }

        for (id in content.levelIds) {
            val lessons = content.readyLevels.find { it.id == id }?.lessons.orEmpty()
                .filter { it.kind == LessonKind.LESSON }
            val best = progress.bestResults[id]
            if (lessons.isEmpty() && best == null && id !in testLevels) continue
            Heading(levelName(id))
            if (lessons.isNotEmpty()) {
                val done = lessons.count { it.id in finished }
                BodyText(stringResource(CoreUiR.string.completed_lessons, done, lessons.size))
                ProgressBar(done, lessons.size)
            }
            if (best != null) {
                val percent = NumberFormat.getPercentInstance().format(best / 100.0)
                BodyText(stringResource(CoreUiR.string.best_result, percent))
                if (best >= content.passPercent) BodyText(stringResource(R.string.level_passed))
            } else if (id in testLevels) {
                BodyText(stringResource(R.string.no_test_result))
            }
        }

        Heading(stringResource(R.string.daily_goal))
        BodyText(stringResource(R.string.step_explanation))
        Column(Modifier.selectableGroup()) {
            for (goal in DAILY_GOALS) {
                Choice(stringResource(R.string.steps_per_day, goal), goal == dailyGoal) { onGoalChange(goal) }
            }
        }
    }
}

/** Değeri yanındaki metin söyler; ekran okuyucu çubuğu atlar. */
@Composable
private fun ProgressBar(value: Int, total: Int) {
    LinearProgressIndicator(
        progress = { (value.toFloat() / total).coerceAtMost(1f) },
        modifier = Modifier.fillMaxWidth().height(12.dp).clearAndSetSemantics {},
    )
}
