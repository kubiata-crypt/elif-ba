package org.elifba.core.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.TimeZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36])
class ProgressRepositoryTest {
    private val defaultZone = TimeZone.getDefault()
    private var time = 0L
    private lateinit var database: ProgressDatabase
    private lateinit var repository: ProgressRepository

    @Before
    fun open() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Istanbul"))
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.databaseBuilder(context, ProgressDatabase::class.java, "progress.db").build()
        repository = ProgressRepository(database.dao()) { time }
    }

    @After
    fun close() {
        database.close()
        TimeZone.setDefault(defaultZone)
    }

    @Test
    fun progressSurvivesRestart() = runBlocking {
        repository.openLesson("letters-1")
        repository.completeLesson("letters-1")
        time += 1
        repository.openLesson("letters-2")
        repository.answerQuestion()
        repository.finishTest("letters", 70)
        val expected = Progress(setOf("letters-1"), "letters-2", mapOf("letters" to 70), stepsToday = 2)
        assertEquals(expected, repository.progress.first())

        database.close()
        open()
        assertEquals(expected, repository.progress.first())
    }

    @Test
    fun reopeningALessonKeepsItCompleted() = runBlocking {
        repository.completeLesson("letters-1")
        repository.openLesson("letters-1")
        assertEquals(setOf("letters-1"), repository.progress.first().completedLessons)
    }

    @Test
    fun sameLessonCountsOncePerDay() = runBlocking {
        repeat(3) { repository.completeLesson("letters-1") }
        assertEquals(1, repository.progress.first().stepsToday)
        time += 24 * 60 * 60 * 1000
        repository.completeLesson("letters-1")
        assertEquals(1, repository.progress.first().stepsToday)
    }

    @Test
    fun bestResultIsKept() = runBlocking {
        for (percent in listOf(60, 90, 40)) repository.finishTest("letters", percent)
        assertEquals(mapOf("letters" to 90), repository.progress.first().bestResults)
    }

    /** İstanbul'da gün, UTC'ye göre üç saat önce başlar. */
    @Test
    fun stepsResetAtLocalMidnight() = runBlocking {
        val midnight = 1_798_232_400_000 // 2026-12-26 00:00, İstanbul
        time = midnight - 1
        repository.answerQuestion()
        assertEquals(1, repository.progress.first().stepsToday)
        time = midnight
        assertEquals(0, repository.progress.first().stepsToday)
    }
}
