package org.elifba.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.elifba.content.ContentLibrary
import org.elifba.content.Lesson
import org.elifba.content.LessonKind
import org.elifba.core.data.Progress
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice
import org.elifba.core.ui.LoadingScreen
import org.elifba.feature.lessons.LessonScreen
import org.elifba.feature.lessons.LevelListScreen
import org.elifba.feature.lessons.LevelScreen
import org.elifba.feature.letters.LetterScreen
import org.elifba.feature.letters.LettersScreen
import org.elifba.feature.letters.ListenScreen
import org.elifba.feature.progress.ProgressScreen
import org.elifba.feature.quiz.QuizListScreen
import org.elifba.feature.quiz.QuizScreen
import org.elifba.feature.quiz.quizLevels

@Serializable
internal object HomeRoute

@Serializable
internal object LanguageRoute

@Serializable
internal object SettingsRoute

@Serializable
internal object SourcesRoute

@Serializable
internal data class LicenseRoute(val license: License)

@Serializable
internal object LettersRoute

@Serializable
internal data class LetterRoute(val id: String)

@Serializable
internal object QuizzesRoute

@Serializable
internal data class QuizRoute(val level: String)

@Serializable
internal object ProgressRoute

@Serializable
internal object ListenRoute

@Serializable
internal object LessonsRoute

@Serializable
internal data class LessonRoute(val id: String)

@Serializable
internal data class LevelRoute(val id: String)

@Composable
fun ElifBaNavigation(
    settings: Settings,
    onThemeChange: (ThemeChoice) -> Unit,
    onTextSizeChange: (TextSize) -> Unit,
    onDailyGoalChange: (Int) -> Unit,
) {
    val navController = rememberNavController()
    val content = rememberContent()
    val testLevels = rememberTestLevels(content)
    val app = LocalContext.current.applicationContext as ElifBaApp
    val onBack: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }
    // Sonraki harfe veya derse geçince geri tuşu yine listeye döner.
    val openLetter: (String) -> Unit = { id ->
        navController.navigate(LetterRoute(id)) { popUpTo<LetterRoute> { inclusive = true } }
    }
    val openQuiz: (String) -> Unit = { level ->
        navController.navigate(QuizRoute(level)) { popUpTo<LessonRoute> { inclusive = true } }
    }
    val openLesson: (Lesson) -> Unit = { lesson ->
        when (lesson.kind) {
            LessonKind.TEST -> openQuiz(content?.levels.orEmpty().first { lesson in it.lessons }.id)
            LessonKind.LESSON ->
                navController.navigate(LessonRoute(lesson.id)) { popUpTo<LessonRoute> { inclusive = true } }
        }
    }
    val progress by remember { app.progress.progress }.collectAsStateWithLifecycle(initialValue = Progress())

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onOpen = { section ->
                    navController.navigate(
                        when (section) {
                            Section.START -> LessonsRoute
                            Section.LETTERS -> LettersRoute
                            Section.AUDIO -> ListenRoute
                            Section.TAJWID -> LevelRoute("tajwid")
                            Section.TESTS -> QuizzesRoute
                            Section.PROGRESS -> ProgressRoute
                            Section.LANGUAGE -> LanguageRoute
                            Section.SETTINGS -> SettingsRoute
                        },
                    ) { launchSingleTop = true }
                },
            )
        }
        composable<LettersRoute> {
            if (content != null) {
                LettersScreen(content, openLetter, onBack)
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<LetterRoute> { entry ->
            if (content != null) {
                LetterScreen(content, app.audio, entry.toRoute<LetterRoute>().id, openLetter) {
                    navController.popBackStack<LetterRoute>(inclusive = true)
                }
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<ListenRoute> {
            if (content != null) {
                ListenScreen(content, app.audio, onBack)
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<LessonsRoute> {
            if (content != null) {
                val finished = content.finished(progress.completedLessons, progress.bestResults)
                val openLevel: (String) -> Unit = { navController.navigate(LevelRoute(it)) { launchSingleTop = true } }
                LevelListScreen(content, finished, progress.lastOpenedLesson, openLevel, openLesson, onBack)
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<LevelRoute> { entry ->
            if (content != null) {
                val finished = content.finished(progress.completedLessons, progress.bestResults)
                LevelScreen(content, entry.toRoute<LevelRoute>().id, finished, openLesson) {
                    navController.popBackStack<LevelRoute>(inclusive = true)
                }
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<LessonRoute> { entry ->
            if (content != null) {
                val id = entry.toRoute<LessonRoute>().id
                val close: () -> Unit = { navController.popBackStack<LessonRoute>(inclusive = true) }
                LaunchedEffect(id) { app.record { this.openLesson(id) } }
                LessonScreen(
                    content = content,
                    audio = app.audio,
                    lessonId = id,
                    onFinish = { next ->
                        app.record { completeLesson(id) }
                        if (next != null) openLesson(next) else close()
                    },
                    onOpenLetter = openLetter,
                    onBack = close,
                )
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<QuizzesRoute> {
            if (content != null && testLevels != null) {
                QuizListScreen(content, testLevels, progress.bestResults, openQuiz, onBack)
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<QuizRoute> { entry ->
            if (content != null) {
                val level = entry.toRoute<QuizRoute>().level
                QuizScreen(
                    content = content,
                    audio = app.audio,
                    level = level,
                    onAnswer = { app.record { answerQuestion() } },
                    onFinish = { percent -> app.record { finishTest(level, percent) } },
                    onOpenLetter = openLetter,
                    onOpenLesson = { id -> openLesson(content.levels.flatMap { it.lessons }.first { it.id == id }) },
                    onBack = { navController.popBackStack<QuizRoute>(inclusive = true) },
                )
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<ProgressRoute> {
            if (content != null && testLevels != null) {
                ProgressScreen(content, progress, settings.dailyGoal, testLevels, onDailyGoalChange, openLesson, onBack)
            } else {
                LoadingScreen(onBack)
            }
        }
        composable<LanguageRoute> { LanguageScreen(onBack) }
        composable<SettingsRoute> {
            SettingsScreen(
                settings = settings,
                onThemeChange = onThemeChange,
                onTextSizeChange = onTextSizeChange,
                onOpenSources = { navController.navigate(SourcesRoute) { launchSingleTop = true } },
                onBack = onBack,
            )
        }
        composable<SourcesRoute> {
            SourcesScreen(
                reader = app.recordings.reader.ifBlank { null },
                onOpenLicense = { navController.navigate(LicenseRoute(it)) { launchSingleTop = true } },
                onBack = { navController.popBackStack(SettingsRoute, inclusive = false) },
            )
        }
        composable<LicenseRoute> { entry ->
            LicenseScreen(entry.toRoute<LicenseRoute>().license, onBack = { navController.popBackStack(SourcesRoute, inclusive = false) })
        }
    }
}

/** Dosyalar arka planda okunur; hazır olana kadar `null`. */
@Composable
private fun rememberContent(): ContentLibrary? {
    val app = LocalContext.current.applicationContext as ElifBaApp
    // Telefonun dili uygulamada yoksa dersler de düğmelerle aynı dilde açılsın.
    val language = stringResource(R.string.content_language)
    val content by produceState<ContentLibrary?>(initialValue = null, language) {
        value = withContext(Dispatchers.IO) { app.content.load(language) }
    }
    return content
}

/** Soruları hazırlamak uzun sürer; dersler onu beklemez. */
@Composable
private fun rememberTestLevels(content: ContentLibrary?): List<String>? {
    val app = LocalContext.current.applicationContext as ElifBaApp
    val levels by produceState<List<String>?>(initialValue = null, content) {
        value = content?.let { withContext(Dispatchers.Default) { quizLevels(it, app.availableClips::contains) } }
    }
    return levels
}
