package org.elifba.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Telefonun uygulamayı kurarken önceden derleyeceği kodu belirler. Çıktısı
 * app/src/main/baseline-prof.txt dosyasına konur.
 */
@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 33)
class ProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = APP, includeInStartupProfile = true, maxIterations = 4) {
        openHome()
        walkThroughApp()
    }
}
