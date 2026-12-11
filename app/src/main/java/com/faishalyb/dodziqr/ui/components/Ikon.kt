package com.faishalyb.dodziqr.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.Kategori

/**
 * Ikon garis satu gaya (24dp, garis 1.8) untuk waktu dan kategori bacaan.
 * Satu warna — selalu diwarnai lewat `tint`, tidak pernah berwarna sendiri.
 */
object Ikon {
    val Pagi: ImageVector by lazy {
        garis("Pagi") {
            matahariSetengah()
            // Panah naik.
            moveTo(12f, 10f); lineTo(12f, 3f)
            moveTo(9f, 6f); lineTo(12f, 3f); lineTo(15f, 6f)
        }
    }

    val Siang: ImageVector by lazy {
        garis("Siang") {
            moveTo(8f, 12f)
            arcTo(4f, 4f, 0f, true, true, 16f, 12f)
            arcTo(4f, 4f, 0f, true, true, 8f, 12f)
            close()
            sinar(12f, 2.5f, 12f, 4.5f); sinar(12f, 19.5f, 12f, 21.5f)
            sinar(2.5f, 12f, 4.5f, 12f); sinar(19.5f, 12f, 21.5f, 12f)
            sinar(5.3f, 5.3f, 6.7f, 6.7f); sinar(17.3f, 17.3f, 18.7f, 18.7f)
            sinar(5.3f, 18.7f, 6.7f, 17.3f); sinar(17.3f, 6.7f, 18.7f, 5.3f)
        }
    }

    val Petang: ImageVector by lazy {
        garis("Petang") {
            matahariSetengah()
            // Panah turun.
            moveTo(12f, 3f); lineTo(12f, 10f)
            moveTo(9f, 7f); lineTo(12f, 10f); lineTo(15f, 7f)
        }
    }

    val Malam: ImageVector by lazy {
        garis("Malam") {
            moveTo(20.5f, 13.2f)
            arcTo(8.5f, 8.5f, 0f, true, true, 10.8f, 3.5f)
            arcTo(6.6f, 6.6f, 0f, false, false, 20.5f, 13.2f)
            close()
        }
    }

    /** Lingkaran terbelah: terang/gelap mengikuti sistem. */
    val Sistem: ImageVector by lazy {
        garis("Sistem") {
            moveTo(4f, 12f)
            arcTo(8f, 8f, 0f, true, true, 20f, 12f)
            arcTo(8f, 8f, 0f, true, true, 4f, 12f)
            close()
            moveTo(12f, 4f); lineTo(12f, 20f)
            moveTo(12f, 8f); lineTo(16f, 8f)
            moveTo(12f, 12f); lineTo(18f, 12f)
            moveTo(12f, 16f); lineTo(16f, 16f)
        }
    }

    /** Kompas: lingkaran dengan jarum belah ketupat. */
    val Kiblat: ImageVector by lazy {
        garis("Kiblat") {
            moveTo(3f, 12f)
            arcTo(9f, 9f, 0f, true, true, 21f, 12f)
            arcTo(9f, 9f, 0f, true, true, 3f, 12f)
            close()
            moveTo(15.5f, 8.5f); lineTo(13.4f, 13.4f); lineTo(8.5f, 15.5f); lineTo(10.6f, 10.6f); close()
        }
    }

    val Lonceng: ImageVector by lazy {
        garis("Lonceng") {
            moveTo(6f, 16.5f); lineTo(6f, 11f)
            arcTo(6f, 6f, 0f, false, true, 18f, 11f)
            lineTo(18f, 16.5f); lineTo(19.5f, 18f); lineTo(4.5f, 18f); lineTo(6f, 16.5f)
            moveTo(10f, 20.5f)
            arcTo(2f, 2f, 0f, false, false, 14f, 20.5f)
            moveTo(12f, 3f); lineTo(12f, 5f)
        }
    }

    val Masjid: ImageVector by lazy {
        garis("Masjid") {
            moveTo(5f, 20f); lineTo(5f, 13f)
            arcTo(7f, 7f, 0f, false, true, 19f, 13f)
            lineTo(19f, 20f)
            moveTo(12f, 6f); lineTo(12f, 2.5f)
            moveTo(3f, 20f); lineTo(21f, 20f)
            moveTo(10f, 20f); lineTo(10f, 16f)
            arcTo(2f, 2f, 0f, false, true, 14f, 16f)
            lineTo(14f, 20f)
        }
    }
}

fun Kategori.ikon(): ImageVector = when (this) {
    Kategori.SETELAH_SHALAT -> Ikon.Masjid
    Kategori.PAGI -> Ikon.Pagi
    Kategori.PETANG -> Ikon.Petang
}

private fun PathBuilder.sinar(x1: Float, y1: Float, x2: Float, y2: Float) {
    moveTo(x1, y1); lineTo(x2, y2)
}

/** Matahari di garis cakrawala, dipakai ikon pagi & petang. */
private fun PathBuilder.matahariSetengah() {
    moveTo(7f, 17f)
    arcTo(5f, 5f, 0f, false, true, 17f, 17f)
    moveTo(3f, 17f); lineTo(21f, 17f)
    moveTo(7f, 20.5f); lineTo(17f, 20.5f)
    sinar(4.9f, 11.9f, 6.3f, 13.3f)
    sinar(19.1f, 11.9f, 17.7f, 13.3f)
}

private fun garis(nama: String, isi: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(nama, 24.dp, 24.dp, 24f, 24f)
        .path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = isi,
        )
        .build()
