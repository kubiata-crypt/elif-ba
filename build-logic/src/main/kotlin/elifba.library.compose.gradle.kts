plugins {
    id("elifba.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    buildFeatures {
        compose = true
    }
}

dependencies {
    val bom = platform(catalog.findLibrary("androidx-compose-bom").get())
    "implementation"(bom)
    "implementation"(catalog.findLibrary("androidx-compose-material3").get())
    "implementation"(catalog.findLibrary("androidx-compose-ui-tooling-preview").get())
    "debugImplementation"(catalog.findLibrary("androidx-compose-ui-tooling").get())
}
