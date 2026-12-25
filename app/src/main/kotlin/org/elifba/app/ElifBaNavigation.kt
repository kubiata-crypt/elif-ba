package org.elifba.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import org.elifba.core.data.Settings
import org.elifba.core.data.TextSize
import org.elifba.core.data.ThemeChoice

@Serializable
internal object HomeRoute

@Serializable
internal object LanguageRoute

@Serializable
internal object SettingsRoute

@Serializable
internal object SourcesRoute

@Serializable
internal object LicenseRoute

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
    val onBack: () -> Unit = { navController.popBackStack(HomeRoute, inclusive = false) }

    NavHost(navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onOpen = { section ->
                    navController.navigate(
                        when (section) {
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
                onOpenLicense = { navController.navigate(LicenseRoute) { launchSingleTop = true } },
                onBack = { navController.popBackStack(SettingsRoute, inclusive = false) },
            )
        }
        composable<LicenseRoute> {
            LicenseScreen(onBack = { navController.popBackStack(SourcesRoute, inclusive = false) })
        }
    }
}

@Composable
private fun PreparingScreen(section: Section, onBack: () -> Unit) {
    Screen(title = stringResource(section.title), onBack = onBack) {
        BodyText(stringResource(R.string.section_preparing))
    }
}
