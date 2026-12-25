package org.elifba.core.ui

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.times
import kotlin.math.roundToInt

/** Kur'an metnindeki bütün işaretleri içerir; her cihazda aynı görünür. */
private val QuranFont = FontFamily(Font(R.font.amiri_quran))

private const val MAX_ARABIC_SCALE = 1.5f

/** Yazı tipindeki harfler taban çizgisinin 0,58 altı ile 1,01 üstü arasındadır. */
private const val LETTER_LINE_HEIGHT = 1.8f

/** En uzun harfler bile bu yüksekliğe sığar; böylece bütün kutular aynı boydadır. */
private const val CENTERED_HEIGHT = 1.15f

/** Harekeli Kur'an kelimesi; satır, en yüksek işaret için bile yeterince geniştir. */
@Composable
fun ArabicText(text: String, size: Dp, modifier: Modifier = Modifier) {
    Text(text, modifier, style = arabicStyle(size))
}

/** Harekesiz tek harf; harekeler için ayrılan üst boşluk kısaltılır. */
@Composable
fun LetterText(letter: String, size: Dp, modifier: Modifier = Modifier) {
    val style = arabicStyle(size).copy(
        lineHeight = LETTER_LINE_HEIGHT.em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None),
    )
    Text(letter, modifier, style = style)
}

/**
 * Kutusunda tek duran büyük harf. Kutu yalnızca harf kadardır ve harf tam ortasındadır;
 * satırdaki boş paylar yer kaplamaz. [grows] değilse yazı boyutu ayarıyla büyümez.
 */
@Composable
fun CenteredLetter(letter: String, size: Dp, modifier: Modifier = Modifier, grows: Boolean = true) {
    val style = if (grows) arabicStyle(size) else arabicStyle(size, maxScale = 1f)
    val font by LocalFontFamilyResolver.current.resolve(QuranFont)
    val fontPx = with(LocalDensity.current) { style.fontSize.toPx() }
    val ink = remember(letter, fontPx, font) {
        val paint = Paint().apply {
            typeface = font as Typeface
            textSize = fontPx
        }
        Rect().also { paint.getTextBounds(letter, 0, letter.length, it) }
    }
    Text(
        letter,
        modifier.layout { measurable, constraints ->
            val text = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            val height = maxOf(ink.height(), (fontPx * CENTERED_HEIGHT).roundToInt())
            // Mürekkebin ortası kutunun ortasına gelsin.
            layout(text.width, height) { text.place(0, height / 2 - text[FirstBaseline] - ink.centerY()) }
        },
        style = style,
    )
}

/** Kaydı varsa dokununca okunan kelime; [onPlay] yoksa düz metindir. */
@Composable
fun PlayableWord(word: String, size: Dp, playLabel: String, modifier: Modifier = Modifier, onPlay: (() -> Unit)?) {
    if (onPlay == null) {
        ArabicText(word, size, modifier)
        return
    }
    Row(
        modifier = modifier.clickable(onClickLabel = playLabel, role = Role.Button, onClick = onPlay),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArabicText(word, size, Modifier.weight(1f))
        Icon(
            painterResource(R.drawable.ic_play_arrow),
            contentDescription = null,
            modifier = Modifier.size(32.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * [size] baştan büyüktür; yazı boyutu ayarıyla en çok bir buçuk kat büyür ki kelime
 * ekrana sığsın.
 */
@Composable
private fun arabicStyle(size: Dp, maxScale: Float = MAX_ARABIC_SCALE): TextStyle {
    val density = LocalDensity.current
    return TextStyle(
        fontFamily = QuranFont,
        fontSize = with(density) { (fontScale.coerceIn(1f, maxScale) * size).toSp() },
        textAlign = TextAlign.Center,
        textDirection = TextDirection.Rtl,
        // Ekran okuyucu Arapça sesiyle okusun.
        localeList = LocaleList("ar"),
    )
}

/** [name], bu dilde harf adı yoksa `null`. */
data class LetterTile(val id: String, val char: String, val name: String?)

/** Harfler, dil ne olursa olsun alfabedeki gibi sağdan sola dizilir. [selectedId] vurgulanır. */
@Composable
fun LetterGrid(letters: List<LetterTile>, selectedId: String? = null, onOpen: (String) -> Unit) {
    BoxWithConstraints {
        val columns = (maxWidth / (76.dp * LocalDensity.current.fontScale)).toInt().coerceIn(2, 8)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in letters.chunked(columns)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (letter in row) Tile(letter, letter.id == selectedId, onOpen, Modifier.weight(1f))
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(letter: LetterTile, selected: Boolean, onOpen: (String) -> Unit, modifier: Modifier) {
    Surface(
        onClick = { onOpen(letter.id) },
        modifier = modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LetterText(letter.char, 40.dp)
            if (letter.name != null) Text(letter.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
        }
    }
}
