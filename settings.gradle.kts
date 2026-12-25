pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "elif-ba"

include(
    ":app",
    ":benchmark",
    ":core-ui",
    ":core-data",
    ":core-audio",
    ":content",
    ":feature-lessons",
    ":feature-letters",
    ":feature-quiz",
    ":feature-progress",
)
