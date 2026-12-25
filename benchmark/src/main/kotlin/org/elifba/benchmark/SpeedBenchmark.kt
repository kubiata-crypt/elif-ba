package org.elifba.benchmark

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Sonuçları ve sınırları tools/olcum_ozeti.py değerlendirir. */
@RunWith(AndroidJUnit4::class)
class SpeedBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    /** En kötü durum: kurulumdan sonraki ilk açılış gibi, hiçbir kod önceden derlenmemiş. */
    @Test
    fun coldStartNotCompiled() = coldStart(CompilationMode.None())

    @Test
    fun coldStartWithProfile() = coldStart(CompilationMode.Partial())

    @Test
    fun walkThroughScreens() = rule.measureRepeated(
        packageName = APP,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 3,
        setupBlock = {
            killProcess()
            openHome()
        },
    ) { walkThroughApp() }

    private fun coldStart(mode: CompilationMode) = rule.measureRepeated(
        packageName = APP,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = mode,
        startupMode = StartupMode.COLD,
        iterations = 8,
        setupBlock = { pressHome() },
    ) { startActivityAndWait() }
}
