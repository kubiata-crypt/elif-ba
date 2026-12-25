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

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Normal ve büyük yazı testleri aynı anda çalışır.
        unitTests.all { it.maxParallelForks = 2 }
    }
}

dependencies {
    implementation(project(":content"))
    implementation(project(":core-audio"))
    implementation(project(":core-data"))
    implementation(project(":core-ui"))
    implementation(project(":feature-lessons"))
    implementation(project(":feature-letters"))
    implementation(project(":feature-quiz"))
    implementation(project(":feature-progress"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.accessibility)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
