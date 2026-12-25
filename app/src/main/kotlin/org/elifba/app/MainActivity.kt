package org.elifba.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import org.elifba.core.data.ThemeChoice
import org.elifba.core.ui.ElifBaTheme

// AppCompatActivity: Android 12 ve altında uygulama dilini değiştirebilmek için gerekir.
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels {
        viewModelFactory { initializer { MainViewModel((application as ElifBaApp).settings) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { viewModel.settings.value == null }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settings = viewModel.settings.collectAsStateWithLifecycle().value ?: return@setContent
            val dark = when (settings.theme) {
                ThemeChoice.SYSTEM -> isSystemInDarkTheme()
                ThemeChoice.LIGHT -> false
                ThemeChoice.DARK -> true
            }
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            ElifBaTheme(darkTheme = dark, textScale = settings.textSize.scale) {
                ElifBaNavigation(
                    settings = settings,
                    onThemeChange = viewModel::setTheme,
                    onTextSizeChange = viewModel::setTextSize,
                    onDailyGoalChange = viewModel::setDailyGoal,
                )
            }
        }
    }

    // Uygulama arka plana geçince ders sesi susar.
    override fun onStop() {
        super.onStop()
        (application as ElifBaApp).audio.stop()
    }
}
