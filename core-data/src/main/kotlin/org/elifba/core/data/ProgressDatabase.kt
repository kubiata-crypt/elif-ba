package org.elifba.core.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lesson")
internal data class LessonEntity(
    @PrimaryKey val id: String,
    /** Son açılış; kaldığı yerden devam için. */
    val openedAt: Long,
    /** Son bitirildiği gün; hiç bitirilmediyse `null`. */
    val completedDay: Long?,
)

/** Bir seviyenin testindeki en iyi sonuç. */
@Entity(tableName = "test_result")
internal data class TestResultEntity(
    @PrimaryKey val level: String,
    val bestPercent: Int,
)

/** Bir günde atılan adım sayısı. */
@Entity(tableName = "daily_steps")
internal data class DailyStepsEntity(
    @PrimaryKey val day: Long,
    val steps: Int,
)

@Dao
internal abstract class ProgressDao {
    @Query("SELECT * FROM lesson")
    abstract fun lessons(): Flow<List<LessonEntity>>

    @Query("SELECT * FROM test_result")
    abstract fun testResults(): Flow<List<TestResultEntity>>

    @Query("SELECT steps FROM daily_steps WHERE day = :day")
    abstract fun steps(day: Long): Flow<Int?>

    @Query("SELECT * FROM lesson WHERE id = :id")
    protected abstract suspend fun lesson(id: String): LessonEntity?

    @Query("SELECT steps FROM daily_steps WHERE day = :day")
    protected abstract suspend fun stepsNow(day: Long): Int?

    @Query("SELECT bestPercent FROM test_result WHERE level = :level")
    protected abstract suspend fun bestPercent(level: String): Int?

    @Upsert
    protected abstract suspend fun save(lesson: LessonEntity)

    @Upsert
    protected abstract suspend fun save(steps: DailyStepsEntity)

    @Upsert
    protected abstract suspend fun save(result: TestResultEntity)

    @Transaction
    open suspend fun addStep(day: Long) = save(DailyStepsEntity(day, (stepsNow(day) ?: 0) + 1))

    @Transaction
    open suspend fun openLesson(id: String, now: Long) = save(LessonEntity(id, now, lesson(id)?.completedDay))

    /** Aynı gün aynı dersi yeniden bitirmek ikinci adım sayılmaz. */
    @Transaction
    open suspend fun completeLesson(id: String, now: Long, day: Long) {
        val previous = lesson(id)
        if (previous?.completedDay == day) return
        save(LessonEntity(id, previous?.openedAt ?: now, day))
        addStep(day)
    }

    @Transaction
    open suspend fun saveTestResult(level: String, percent: Int) {
        if (percent > (bestPercent(level) ?: -1)) save(TestResultEntity(level, percent))
    }
}

@Database(
    entities = [LessonEntity::class, TestResultEntity::class, DailyStepsEntity::class],
    version = 1,
)
internal abstract class ProgressDatabase : RoomDatabase() {
    abstract fun dao(): ProgressDao
}
