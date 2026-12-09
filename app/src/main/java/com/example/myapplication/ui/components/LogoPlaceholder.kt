package com.example.myapplication.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.ui.theme.BadgeGold
import com.example.myapplication.ui.theme.DzikirGreen

/**
 * Logo sementara: bintang delapan sudut (rub el hizb) dari dua persegi yang
 * diputar 45°. Ganti dengan logo final sebelum rilis.
 */
@Composable
fun LogoPlaceholder(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    tile: Color = Color.White,
    star: Color = DzikirGreen,
    center: Color = BadgeGold,
) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        drawRoundRect(tile, cornerRadius = CornerRadius(s * 0.28f))
        val side = s * 0.46f
        val topLeft = Offset((s - side) / 2, (s - side) / 2)
        val stroke = Stroke(width = s * 0.05f)
        drawRect(star, topLeft, Size(side, side), style = stroke)
        rotate(45f) { drawRect(star, topLeft, Size(side, side), style = stroke) }
        drawCircle(center, radius = s * 0.075f)
    }
}
