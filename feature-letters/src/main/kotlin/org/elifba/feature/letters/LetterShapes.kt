package org.elifba.feature.letters

import androidx.annotation.StringRes
import org.elifba.content.Letter

/** Harfin bir yerdeki yazılışı ve o yerde geçtiği örnek kelimenin adresi. */
data class LetterShape(@param:StringRes val label: Int, val text: String, val example: String?)

// Görünmez birleştirici: yanında harf varmış gibi bitişik şekli gösterir.
private const val JOINER = "\u200D"
private const val HAMZA = "ء"

/** Hemzenin bitişik şekli yoktur; bunun yerine üzerinde durduğu harflerle gösterilir. */
val HAMZA_SHAPES = listOf("ء", "أ", "إ", "ؤ", "ئ")

fun shapesOf(letter: Letter): List<LetterShape> {
    if (letter.char == HAMZA) return emptyList()
    val after = if (letter.connects) JOINER else ""
    return listOf(
        LetterShape(R.string.shape_isolated, letter.char, null),
        LetterShape(R.string.shape_start, letter.char + after, letter.start),
        LetterShape(R.string.shape_middle, JOINER + letter.char + after, letter.middle),
        LetterShape(R.string.shape_end, JOINER + letter.char, letter.end),
    )
}
