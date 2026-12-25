import java.security.MessageDigest

plugins {
    id("elifba.library.serialization")
}

// Kur'an metninin tek bir baytı bile değişirse hiçbir derleme tamamlanmaz.
// Tanzil yeni sürüm yayımlarsa: dosyayı yenile, tools/kuran_metni_karsilastir.py'yi
// çalıştır, uzman onayından sonra özeti güncelle.
val verifyQuranText = tasks.register("verifyQuranText") {
    val quranFile = layout.projectDirectory.file("src/main/assets/quran/tanzil-uthmani-1.1.txt").asFile
    val expected = "7f30c647331a61100ebf24a80507dc0fcdd9f2df97f1312b5b2dfcb982a7f326"
    inputs.file(quranFile)
    doLast {
        val actual = MessageDigest.getInstance("SHA-256").digest(quranFile.readBytes())
            .joinToString("") { "%02x".format(it) }
        check(actual == expected) { "Kur'an metni değişmiş: ${quranFile.name}\nBeklenen: $expected\nBulunan:  $actual" }
    }
}

tasks.named("preBuild") {
    dependsOn(verifyQuranText)
}
