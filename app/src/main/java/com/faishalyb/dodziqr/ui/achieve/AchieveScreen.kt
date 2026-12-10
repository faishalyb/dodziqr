package com.faishalyb.dodziqr.ui.achieve

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.Lencana
import com.faishalyb.dodziqr.data.Sesi
import com.faishalyb.dodziqr.data.Statistik
import com.faishalyb.dodziqr.data.formatHariSingkat
import com.faishalyb.dodziqr.data.lencana
import com.faishalyb.dodziqr.data.tanggalKey
import com.faishalyb.dodziqr.ui.components.BarisKartu
import com.faishalyb.dodziqr.ui.components.BentukKecil
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.JarakLayar
import com.faishalyb.dodziqr.ui.components.JudulBagian
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.KartuSorot
import com.faishalyb.dodziqr.ui.components.PemisahBaris
import com.faishalyb.dodziqr.ui.components.rememberSekarang
import com.faishalyb.dodziqr.ui.components.warnaSorot
import com.faishalyb.dodziqr.ui.theme.angka
import java.util.Calendar

@Composable
fun AchieveScreen(
    sesi: List<Sesi>,
    onMulai: () -> Unit,
    modifier: Modifier = Modifier,
    ruangBawah: Dp = 0.dp,
) {
    val sekarang by rememberSekarang()
    val hariIni = tanggalKey(sekarang)
    val stat = Statistik.hitung(sesi, hariIni)
    val lencana = stat.lencana()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = JarakLayar, end = JarakLayar, top = 24.dp, bottom = 32.dp + ruangBawah),
        verticalArrangement = Arrangement.spacedBy(JarakLayar),
    ) {
        item {
            Text(
                "Pencapaian",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        item { SorotRuntun(stat, sesi, sekarang, onMulai) }
        if (sesi.isNotEmpty()) {
            item {
                Kartu(padding = 0.dp) {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        StatSel("Total sesi", stat.totalSesi.toString(), Modifier.weight(1f))
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        StatSel("Hari aktif", stat.hariAktif.toString(), Modifier.weight(1f))
                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        StatSel(
                            "Lencana",
                            "${lencana.count { it.terbuka }}/${lencana.size}",
                            Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        item { JudulBagian("Lencana") }
        item {
            Kartu(padding = 0.dp) {
                lencana.forEachIndexed { i, l ->
                    if (i > 0) PemisahBaris()
                    LencanaBaris(l)
                }
            }
        }
    }
}

/** Kartu utama: runtun hari + 7 hari terakhir; saat kosong menjadi ajakan mulai. */
@Composable
private fun SorotRuntun(stat: Statistik, sesi: List<Sesi>, sekarang: Calendar, onMulai: () -> Unit) {
    val sorot = warnaSorot()
    val onPrimary = sorot.isi
    KartuSorot {
        Text("Runtun harian", style = MaterialTheme.typography.labelMedium, color = onPrimary.copy(alpha = 0.8f))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                stat.runtunSaatIni.toString(),
                style = MaterialTheme.typography.displaySmall.angka(),
                color = onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "hari",
                style = MaterialTheme.typography.bodyMedium,
                color = onPrimary.copy(alpha = 0.8f),
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Text(
            if (sesi.isEmpty()) {
                "Selesaikan satu sesi dzikir untuk mulai mencatat runtun dan membuka lencana."
            } else {
                "Terbaik ${stat.runtunTerbaik} hari"
            },
            style = MaterialTheme.typography.bodySmall,
            color = onPrimary.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(24.dp))
        if (sesi.isEmpty()) {
            Button(
                onClick = onMulai,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = BentukSedang,
                colors = ButtonDefaults.buttonColors(
                    containerColor = sorot.tombol,
                    contentColor = sorot.isiTombol,
                ),
            ) { Text("Pilih bacaan", style = MaterialTheme.typography.labelLarge) }
        } else {
            TujuhHari(sesi, sekarang)
        }
    }
}

@Composable
private fun TujuhHari(sesi: List<Sesi>, sekarang: Calendar) {
    val sorot = warnaSorot()
    val onPrimary = sorot.isi
    val aktif = sesi.map { it.tanggal }.toSet()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (mundur in 6 downTo 0) {
            val cal = (sekarang.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -mundur) }
            val ada = tanggalKey(cal) in aktif
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatHariSingkat(cal.time),
                    style = MaterialTheme.typography.labelMedium,
                    color = onPrimary.copy(alpha = if (mundur == 0) 1f else 0.6f),
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(onPrimary.copy(alpha = if (ada) 1f else 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        cal.get(Calendar.DAY_OF_MONTH).toString(),
                        style = MaterialTheme.typography.labelMedium.angka(),
                        color = if (ada) sorot.latar else onPrimary.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatSel(label: String, nilai: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxHeight()
            .padding(16.dp),
    ) {
        Text(nilai, style = MaterialTheme.typography.titleLarge.angka())
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LencanaBaris(l: Lencana) {
    val c = MaterialTheme.colorScheme
    BarisKartu {
        Box(
            Modifier
                .size(40.dp)
                .clip(BentukSedang)
                .background(if (l.terbuka) c.tertiaryContainer else c.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (l.terbuka) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = null,
                tint = if (l.terbuka) c.tertiary else c.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                l.judul,
                style = MaterialTheme.typography.titleMedium,
                color = c.onSurface.copy(alpha = if (l.terbuka) 1f else 0.8f),
            )
            Text(l.syarat, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            if (!l.terbuka && l.target > 1) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { l.progres.toFloat() / l.target },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(BentukKecil),
                    trackColor = c.surfaceVariant,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        if (l.terbuka) {
            Icon(Icons.Filled.Check, contentDescription = "Terbuka", tint = c.tertiary)
        } else if (l.target > 1) {
            Text(
                "${l.progres.coerceAtMost(l.target)}/${l.target}",
                style = MaterialTheme.typography.labelMedium.angka(),
                color = c.onSurfaceVariant,
            )
        }
    }
}
