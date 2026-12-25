plugins {
    id("elifba.library")
}

dependencies {
    api(libs.androidx.datastore.preferences)

    testImplementation(libs.kotlinx.coroutines.test)
}
