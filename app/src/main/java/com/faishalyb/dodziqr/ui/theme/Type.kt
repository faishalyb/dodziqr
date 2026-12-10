package com.faishalyb.dodziqr.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.faishalyb.dodziqr.R

/**
 * Font teks Arab: Scheherazade New (SIL, lisensi OFL) yang dibundel di
 * assets/fonts/. Disediakan oleh [MyApplicationTheme]; nilai default ini
 * (font sistem) hanya dipakai di luar tema, mis. di preview.
 */
val LocalArabicFontFamily = staticCompositionLocalOf<FontFamily> { FontFamily.Default }

const val ARABIC_FONT_ASSET = "fonts/ScheherazadeNew-Regular.ttf"

const val ARABIC_SIZE_DEFAULT = 26
const val ARABIC_SIZE_MIN = 20
const val ARABIC_SIZE_MAX = 40
const val ARABIC_SIZE_STEP = 2

/**
 * Font antarmuka (teks Latin): Poppins (lisensi OFL, res/font/, lisensi di
 * assets/fonts/Poppins-OFL.txt). Teks Arab tetap memakai Scheherazade New.
 */
val Poppins = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_semibold, FontWeight.SemiBold),
)

/**
 * Gaya untuk angka (jam, hitungan). Poppins tidak punya angka tabular, jadi
 * `tnum` diabaikan olehnya; tetap dipasang agar berlaku bila font diganti.
 * Angka yang berubah langsung di tempat perlu lebar tetap sendiri.
 */
fun TextStyle.angka(): TextStyle = copy(fontFeatureSettings = "tnum")

// Skala tipografi dibatasi: 4 ukuran utama (32 / 20 / 16 / 13) dan 2 bobot.
private val Skala = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.4.sp),
)

/** Semua gaya Material 3 (termasuk yang tidak diatur di atas) memakai Poppins. */
val Typography = Skala.run {
    Typography(
        displayLarge = displayLarge.copy(fontFamily = Poppins),
        displayMedium = displayMedium.copy(fontFamily = Poppins),
        displaySmall = displaySmall.copy(fontFamily = Poppins),
        headlineLarge = headlineLarge.copy(fontFamily = Poppins),
        headlineMedium = headlineMedium.copy(fontFamily = Poppins),
        headlineSmall = headlineSmall.copy(fontFamily = Poppins),
        titleLarge = titleLarge.copy(fontFamily = Poppins),
        titleMedium = titleMedium.copy(fontFamily = Poppins),
        titleSmall = titleSmall.copy(fontFamily = Poppins),
        bodyLarge = bodyLarge.copy(fontFamily = Poppins),
        bodyMedium = bodyMedium.copy(fontFamily = Poppins),
        bodySmall = bodySmall.copy(fontFamily = Poppins),
        labelLarge = labelLarge.copy(fontFamily = Poppins),
        labelMedium = labelMedium.copy(fontFamily = Poppins),
        labelSmall = labelSmall.copy(fontFamily = Poppins),
    )
}
