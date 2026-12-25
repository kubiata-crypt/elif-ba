package org.elifba.app

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.elifba.content.QuranText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppLaunchTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensAndShowsAppName() {
        compose.onNodeWithText(compose.activity.getString(R.string.app_name)).assertIsDisplayed()
    }

    @Test
    fun showsQuranTextSource() {
        compose.onNodeWithText("tanzil.net", substring = true).assertIsDisplayed()
    }

    @Test
    fun quranTextIsReadableOffline() {
        val quran = QuranText.parse(compose.activity.assets.open(QuranText.ASSET_PATH))
        assertEquals(6236, quran.verseCount)
    }

    @Test
    fun hasNoInternetAccess() {
        assertEquals(
            PackageManager.PERMISSION_DENIED,
            compose.activity.checkSelfPermission(Manifest.permission.INTERNET),
        )
    }
}
