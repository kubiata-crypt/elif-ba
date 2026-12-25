plugins {
    id("elifba.library.compose")
}

dependencies {
    implementation(project(":core-ui"))
    implementation(project(":core-audio"))
    implementation(project(":content"))
    implementation(project(":feature-letters"))
}
