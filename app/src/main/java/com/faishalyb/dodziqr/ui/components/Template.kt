package com.faishalyb.dodziqr.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.ui.theme.DzikirGreen

/*
 * Template visual aplikasi. Semua layar disusun dari blok-blok ini supaya
 * tampilannya seragam:
 *   - KartuSorot : satu kartu hijau per layar untuk informasi terpenting
 *   - Kartu      : permukaan putih bergaris tipis untuk isi lainnya
 *   - BarisKartu : baris dalam Kartu (ikon · judul/keterangan · trailing)
 *   - Pil        : label kecil status
 *   - IkonKotak  : wadah ikon — selalu hijau, satu warna
 */

val BentukKartu = RoundedCornerShape(20.dp)
val BentukSedang = RoundedCornerShape(12.dp)
val BentukKecil = RoundedCornerShape(8.dp)

/** Jarak tepi layar dan antarkartu. */
val JarakLayar = 16.dp

@Composable
fun Kartu(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(BentukKartu)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, BentukKartu)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

/** Warna isi [KartuSorot]; mode gelap memakai hijau tua agar tidak menyilaukan. */
@Immutable
data class WarnaSorot(val latar: Color, val isi: Color, val tombol: Color, val isiTombol: Color)

/** True jika tema yang sedang dipakai (pilihan pengguna atau sistem) adalah gelap. */
@Composable
fun temaGelap(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun warnaSorot(): WarnaSorot {
    val c = MaterialTheme.colorScheme
    return if (temaGelap()) {
        // Tombol tetap putih bertulisan hijau tua, sama seperti di tema terang.
        WarnaSorot(c.primaryContainer, c.onPrimaryContainer, Color.White, DzikirGreen)
    } else {
        WarnaSorot(c.primary, c.onPrimary, c.onPrimary, c.primary)
    }
}

/**
 * Kartu aksen hijau. Cukup satu per layar agar tetap menonjol.
 * [ilustrasi] opsional digambar penuh di bagian atas kartu (mis. [PemandanganWaktu]);
 * [latar] sebaiknya sama dengan warna dasar ilustrasi agar keduanya menyatu.
 */
@Composable
fun KartuSorot(
    modifier: Modifier = Modifier,
    latar: Color = warnaSorot().latar,
    ilustrasi: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(BentukKartu)
            .background(latar),
    ) {
        ilustrasi?.invoke()
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = if (ilustrasi != null) 8.dp else 24.dp),
            content = content,
        )
    }
}

@Composable
fun JudulBagian(teks: String, modifier: Modifier = Modifier) {
    Text(
        teks,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = modifier.padding(top = 8.dp, start = 4.dp),
    )
}

/** Baris dalam [Kartu] berisi daftar. Pakai `Kartu(padding = 0.dp)` sebagai wadahnya. */
@Composable
fun BarisKartu(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Garis pemisah antarbaris; menjorok agar sejajar dengan teks setelah [IkonKotak]. */
@Composable
fun PemisahBaris(menjorok: Dp = 72.dp) {
    HorizontalDivider(
        Modifier.padding(start = menjorok),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

enum class Nada { NETRAL, AKSEN, EMAS }

@Composable
fun Pil(teks: String, modifier: Modifier = Modifier, nada: Nada = Nada.NETRAL, maxLines: Int = 1) {
    val c = MaterialTheme.colorScheme
    val (latar, isi) = when (nada) {
        Nada.NETRAL -> c.surfaceVariant to c.onSurfaceVariant
        Nada.AKSEN -> c.primaryContainer to c.onPrimaryContainer
        Nada.EMAS -> c.tertiaryContainer to c.onTertiaryContainer
    }
    Text(
        teks,
        style = MaterialTheme.typography.labelMedium,
        color = isi,
        maxLines = maxLines,
        modifier = modifier
            .clip(BentukKecil)
            .background(latar)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
fun IkonKotak(ikon: ImageVector, modifier: Modifier = Modifier, redup: Boolean = false) {
    val alpha = if (redup) 0.45f else 1f
    Box(
        modifier
            .size(40.dp)
            .clip(BentukSedang)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            ikon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
            modifier = Modifier.size(22.dp),
        )
    }
}
