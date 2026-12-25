package org.elifba.content

import kotlinx.serialization.Serializable

/** Bir harfin ayrı ayrı kaydedilen sesleri; [key] dosya adında kullanılır. */
enum class LetterSound(val key: String) {
    NAME("name"),

    /** Harfin çıkış yerini duyuran cezmli okunuş; önüne üstünlü bir harf gelir. */
    SUKUN("sukun"),
    FATHA("fatha"),
    KASRA("kasra"),
    DAMMA("damma"),
}

/** Kayıtların kimlikleri; `docs/kayit-listesi.md` ve dosya adları aynı kimliği kullanır. */
object Clips {
    fun letter(letterId: String, sound: LetterSound) = "letter.$letterId.${sound.key}"

    /** [ref] bir [WordRef] adresidir. */
    fun word(ref: String) = "word." + ref.replace(':', '.')

    fun ayah(surah: String, ayah: Int) = "ayah.$surah.$ayah"

    /** Uzatma elifinin kendine ait sesi yoktur, yalnızca adı kaydedilir. */
    fun soundsOf(letter: Letter): List<LetterSound> =
        if (letter.id == "alif") listOf(LetterSound.NAME) else LetterSound.entries
}

/**
 * Uygulamadaki ses kayıtları (`audio/recordings.json`). [clips], kayıt kimliğinden dosyanın
 * SHA-256 özetine gider. [reviewer], kayıtları dinleyip onaylayan uzmandır.
 */
@Serializable
data class Recordings(
    val reader: String,
    val reviewer: String,
    val license: String,
    val clips: Map<String, String>,
) {
    fun available(includeDrafts: Boolean): Set<String> =
        if (includeDrafts || reviewer.isNotBlank()) clips.keys else emptySet()

    companion object {
        const val ASSET_DIR = "audio"

        fun assetPath(clip: String) = "$ASSET_DIR/$clip.ogg"
    }
}
