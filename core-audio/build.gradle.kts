plugins {
    id("elifba.library")
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.media3.exoplayer)
}
