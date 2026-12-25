plugins {
    id("elifba.library")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Şema dosyaları depoda durur; sürüm değişince eski ilerleme kayıtları bunlarla taşınır.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    "implementation"(catalog.findLibrary("androidx-room-ktx").get())
    "ksp"(catalog.findLibrary("androidx-room-compiler").get())
}
