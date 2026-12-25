plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    compileSdk {
        version = release(catalog.int("compileSdk")) {
            minorApiLevel = catalog.int("compileSdkMinor")
        }
    }
    defaultConfig {
        minSdk = catalog.int("minSdk")
        targetSdk = catalog.int("targetSdk")
    }
    buildFeatures {
        compose = true
    }
    lint {
        warningsAsErrors = true
        // Bir dilde eksik çeviri varsa derleme başarısız olur.
        error += "MissingTranslation"
        disable += updateNoticeChecks
    }
}
