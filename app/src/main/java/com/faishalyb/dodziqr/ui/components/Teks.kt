package com.faishalyb.dodziqr.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.faishalyb.dodziqr.ui.theme.LocalArabicFontFamily

/** Teks Arab: selalu RTL & rata kanan, ukuran mengikuti pengaturan pengguna. Teks tidak diubah sama sekali. */
@Composable
fun ArabicText(
    text: String,
    sizeSp: Int,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Right,
    color: Color = LocalContentColor.current,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        style = TextStyle(
            fontFamily = LocalArabicFontFamily.current,
            fontSize = sizeSp.sp,
            lineHeight = (sizeSp * 1.9f).sp,
            textDirection = TextDirection.Rtl,
            textAlign = textAlign,
        ),
    )
}

/** Teks dari field *Html di JSON (hanya <b>, <i>, <br>). */
@Composable
fun HtmlText(
    html: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
) {
    val annotated = remember(html) { AnnotatedString.fromHtml(html) }
    Text(
        annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Angka yang berubah di tempat (mis. penghitung). Poppins tidak punya angka
 * berlebar sama, jadi lebarnya dipatok selebar [terlebar] (teks tak terlihat)
 * agar tombol tidak melebar-menyempit setiap angka berubah.
 */
@Composable
fun AngkaTetap(
    teks: String,
    terlebar: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.CenterEnd) {
        Text(terlebar, style = style, color = Color.Transparent, modifier = Modifier.clearAndSetSemantics {})
        Text(teks, style = style, color = color)
    }
}

/** Contoh angka terlebar di Poppins ("4") sepanjang [digit] digit. */
fun angkaTerlebar(digit: Int): String = "4".repeat(digit)
