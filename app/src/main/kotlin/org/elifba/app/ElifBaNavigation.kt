package org.elifba.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.elifba.content.ContentLibrary
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice
import org.elifba.core.ui.BodyText
import org.elifba.core.ui.Screen
import org.elifba.feature.lessons.LessonListScreen
import org.elifba.feature.lessons.LessonScreen
import org.elifba.feature.letters.LetterScreen
import org.elifba.feature.letters.LettersScreen
import org.elifba.feature.letters.ListenScreen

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
internal object ListenRoute

@Serializable
internal object LessonsRoute

@Serializable
internal data class LessonRoute(val id: String)

/** Ekranı henüz yazılmamış bölüm. */
@Serializable
internal data class PreparingRoute(val section: Section)

@Composable
fun ElifBaNavigation(
    settings: Settings,
    onThemeChange: (ThemeChoice) -> Unit,
    onTextSizeChange: (TextSize) -> Unit,
) {
    val navController = rememberNavController()
    val content = rememberContent()
    val app = LocalContext.current.applicationContext as ElifBaApp
    val onBack: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }
    // Sonraki harfe veya derse geçince geri tuşu yine listeye döner.
    val openLetter: (String) -> Unit = { id ->
        navController.navigate(LetterRoute(id)) { popUpTo<LetterRoute> { inclusive = true } }
    }
    val openLesson: (String) -> Unit = { id ->
        navController.navigate(LessonRoute(id)) { popUpTo<LessonRoute> { inclusive = true } }
    }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onOpen = { section ->
                    navController.navigate(
                        when (section) {
                            Section.START -> LessonsRoute
                            Section.LETTERS -> LettersRoute
                            Section.AUDIO -> ListenRoute
                            Section.LANGUAGE -> LanguageRoute
                            Section.SETTINGS -> SettingsRoute
                            else -> PreparingRoute(section)
                        },
                    ) { launchSingleTop = true }
                },
            )
        }
        composable<PreparingRoute> { entry ->
            PreparingScreen(entry.toRoute<PreparingRoute>().section, onBack)
        }
        composable<LettersRoute> {
            if (content != null) LettersScreen(content, openLetter, onBack)
        }
        composable<LetterRoute> { entry ->
            if (content != null) {
                LetterScreen(content, app.audio, entry.toRoute<LetterRoute>().id, openLetter) {
                    navController.popBackStack<LetterRoute>(inclusive = true)
                }
            }
        }
        composable<ListenRoute> {
            if (content != null) ListenScreen(content, app.audio, onBack)
        }
        composable<LessonsRoute> {
            if (content != null) LessonListScreen(content, openLesson, onBack)
        }
        composable<LessonRoute> { entry ->
            if (content != null) {
                LessonScreen(content, app.audio, entry.toRoute<LessonRoute>().id, openLesson, openLetter) {
                    navController.popBackStack<LessonRoute>(inclusive = true)
                }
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
    val repository = (LocalContext.current.applicationContext as ElifBaApp).content
    val language = LocalConfiguration.current.locales[0].language
    val content by produceState<ContentLibrary?>(initialValue = null, language) {
        value = withContext(Dispatchers.IO) { repository.load(language) }
    }
    return content
}

@Composable
private fun PreparingScreen(section: Section, onBack: () -> Unit) {
    Screen(title = stringResource(section.title), onBack = onBack) {
        BodyText(stringResource(R.string.section_preparing))
    }
}
