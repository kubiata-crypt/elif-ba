plugins {
    id("com.android.library")
}

android {
    namespace = "org.elifba." + project.name.replace("-", ".")
    compileSdk {
        version = release(catalog.int("compileSdk")) {
            minorApiLevel = catalog.int("compileSdkMinor")
        }
    }
    defaultConfig {
        minSdk = catalog.int("minSdk")
    }
    lint {
        warningsAsErrors = true
        disable += updateNoticeChecks
    }
}

dependencies {
    "testImplementation"(catalog.findLibrary("junit").get())
}
