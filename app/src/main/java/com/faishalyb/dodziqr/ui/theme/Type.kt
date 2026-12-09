package com.faishalyb.dodziqr.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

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

/** Angka dengan lebar seragam (jam, hitungan) tanpa mengganti font. */
fun TextStyle.angka(): TextStyle = copy(fontFeatureSettings = "tnum")

// Skala tipografi dibatasi: 4 ukuran utama (32 / 20 / 16 / 13) dan 2 bobot.
val Typography = Typography(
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
