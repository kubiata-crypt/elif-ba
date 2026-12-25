plugins {
    id("com.android.test")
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
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    lint {
        warningsAsErrors = true
        disable += updateNoticeChecks
    }
}
