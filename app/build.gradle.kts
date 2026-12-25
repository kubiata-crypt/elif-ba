plugins {
    id("elifba.application")
}

android {
    namespace = "org.elifba.app"

    defaultConfig {
        applicationId = "org.elifba.app"
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // Sistem ayarlarındaki uygulama dili listesini values-* klasörlerinden üretir.
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(project(":content"))
    implementation(project(":core-ui"))
    implementation(project(":feature-lessons"))
    implementation(project(":feature-letters"))
    implementation(project(":feature-quiz"))
    implementation(project(":feature-progress"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
}
