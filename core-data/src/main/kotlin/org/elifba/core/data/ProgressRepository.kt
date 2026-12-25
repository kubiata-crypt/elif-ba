package org.elifba.core.data

import android.content.Context
import androidx.room.Room
import java.util.TimeZone
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

data class Progress(
    val completedLessons: Set<String> = emptySet(),
    val lastOpenedLesson: String? = null,
    /** Seviyeden en iyi test yüzdesine. */
    val bestResults: Map<String, Int> = emptyMap(),
    /** Bugün bitirilen dersler ve cevaplanan sorular. */
    val stepsToday: Int = 0,
)

/** İlerleme yalnızca cihazda saklanır. */
class ProgressRepository internal constructor(
    private val dao: ProgressDao,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Gün, izlemeye başlandığı anda belirlenir; ekran yeniden açılınca yenilenir. */
    val progress: Flow<Progress> = flow {
        emitAll(
            combine(dao.lessons(), dao.testResults(), dao.steps(today())) { lessons, results, steps ->
                Progress(
                    completedLessons = lessons.filter { it.completedDay != null }.map { it.id }.toSet(),
                    lastOpenedLesson = lessons.maxByOrNull { it.openedAt }?.id,
                    bestResults = results.associate { it.level to it.bestPercent },
                    stepsToday = steps ?: 0,
                )
            },
        )
    }

    suspend fun openLesson(id: String) = dao.openLesson(id, now())

    suspend fun completeLesson(id: String) = dao.completeLesson(id, now(), today())

    suspend fun answerQuestion() = dao.addStep(today())

    suspend fun finishTest(level: String, percent: Int) = dao.saveTestResult(level, percent)

    /** Cihazın saat dilimine göre gün sayısı (java.time Android 7'de yoktur). */
    private fun today(): Long = now().let { Math.floorDiv(it + TimeZone.getDefault().getOffset(it), DAY_MS) }

    companion object {
        private const val DAY_MS = 86_400_000L

        fun create(context: Context): ProgressRepository =
            ProgressRepository(Room.databaseBuilder(context, ProgressDatabase::class.java, "progress.db").build().dao())
    }
}
