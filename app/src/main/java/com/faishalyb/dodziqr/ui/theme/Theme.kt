package com.faishalyb.dodziqr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

private val LightColors = lightColorScheme(
    primary = DzikirGreen,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = OnGreenContainer,
    secondary = DzikirGreen,
    onSecondary = Color.White,
    secondaryContainer = GreenContainer,
    onSecondaryContainer = OnGreenContainer,
    tertiary = BadgeGold,
    onTertiary = Color.White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = OnGoldContainer,
    background = BackgroundLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = ArabBackground,
    onSurfaceVariant = MutedLight,
    surfaceContainer = SurfaceLight,
    surfaceContainerLow = BackgroundLight,
    outline = LineLight,
    outlineVariant = LineLight,
)

private val DarkColors = darkColorScheme(
    primary = GreenDark,
    onPrimary = OnGreenDark,
    primaryContainer = GreenContainerDark,
    onPrimaryContainer = OnGreenContainerDark,
    secondary = GreenDark,
    onSecondary = OnGreenDark,
    secondaryContainer = GreenContainerDark,
    onSecondaryContainer = OnGreenContainerDark,
    tertiary = GoldDark,
    onTertiary = Color(0xFF3A2700),
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainerDark,
    background = BackgroundDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = ArabBackgroundDark,
    onSurfaceVariant = MutedDark,
    surfaceContainer = SurfaceDark,
    surfaceContainerLow = BackgroundDark,
    outline = LineDark,
    outlineVariant = LineDark,
)

/** Warna tambahan yang tidak ada di skema Material. */
@Immutable
data class DzikirColors(
    val arabBackground: Color,
    val warnBackground: Color,
    val warnBorder: Color,
    val categoryShalat: Color,
    val categoryPagi: Color,
    val categoryPetang: Color,
)

private val LightDzikirColors = DzikirColors(
    arabBackground = ArabBackground,
    warnBackground = WarnBackgroundLight,
    warnBorder = WarnBorderLight,
    categoryShalat = CategoryShalatLight,
    categoryPagi = CategoryPagiLight,
    categoryPetang = CategoryPetangLight,
)

private val DarkDzikirColors = DzikirColors(
    arabBackground = ArabBackgroundDark,
    warnBackground = WarnBackgroundDark,
    warnBorder = WarnBorderDark,
    categoryShalat = CategoryShalatDark,
    categoryPagi = CategoryPagiDark,
    categoryPetang = CategoryPetangDark,
)

val LocalDzikirColors = staticCompositionLocalOf { LightDzikirColors }

object DzikirTheme {
    val colors: DzikirColors
        @Composable get() = LocalDzikirColors.current
}

/**
 * Tema aplikasi. Warna dinamis (Material You) sengaja tidak dipakai agar nuansa
 * hijau-emas dari dokumen sumber tetap konsisten di semua perangkat.
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val assets = LocalContext.current.assets
    val arabicFontFamily = remember(assets) { FontFamily(Font(ARABIC_FONT_ASSET, assets)) }
    CompositionLocalProvider(
        LocalDzikirColors provides if (darkTheme) DarkDzikirColors else LightDzikirColors,
        LocalArabicFontFamily provides arabicFontFamily,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            content = content,
        )
    }
}
