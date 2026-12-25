package org.elifba.core.audio

import kotlinx.coroutines.flow.StateFlow

/** Kısa ses kayıtlarını çalar. */
interface ClipAudio {
    /** Şu anda duyulan kayıt; ses yoksa `null`. */
    val playing: StateFlow<String?>

    fun has(clip: String): Boolean

    /**
     * [clips] sırayla çalınır; aralarında öğrencinin tekrar edebileceği kadar sessizlik kalır.
     * Kaydı olmayanlar atlanır. Önceki ses kesilir.
     */
    fun play(clips: List<String>, slow: Boolean = false, times: Int = 1)

    fun stop()
}
