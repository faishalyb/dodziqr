package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalInfo
import com.faishalyb.dodziqr.data.jadwal.JadwalState
import com.faishalyb.dodziqr.data.jadwal.SumberJadwal
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import com.faishalyb.dodziqr.data.jadwal.shalatBerikut

@Composable
fun JadwalShalatCard(
    state: JadwalState,
    menitSekarang: Int,
    onMintaIzinLokasi: () -> Unit,
    onPilihKota: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Jadwal shalat", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            LokasiChip(state, onPilihKota)
        }
        val info = state.info
        when {
            info != null -> IsiJadwal(info, menitSekarang)
            state.memuat -> {
                Spacer(Modifier.height(16.dp))
                Text(
                    "Memuat jadwal…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> KosongJadwal(state.izinLokasi, onMintaIzinLokasi, onPilihKota)
        }
    }
}

@Composable
private fun LokasiChip(state: JadwalState, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick, onClickLabel = "Ubah lokasi jadwal")
            .heightIn(min = 40.dp)
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.memuat) {
            CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 2.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            "📍 " + (state.info?.lokasi ?: if (state.info != null) "Lokasimu" else "Atur lokasi"),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Icon(
            Icons.Filled.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun IsiJadwal(info: JadwalInfo, menitSekarang: Int) {
    val berikut = info.shalatBerikut(menitSekarang)
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Berikutnya",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "${berikut.shalat.nama}  ${formatMenit(berikut.menit)}",
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            sisa(berikut.sisaMenit),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.tertiaryContainer)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
    Spacer(Modifier.height(16.dp))
    val j = info.hariIni
    val berikutHariIni = berikut.menit < 24 * 60
    fun aktif(w: WaktuShalat) = berikutHariIni && berikut.shalat == w
    val baris = listOf(
        Triple("Subuh", j.subuh, aktif(WaktuShalat.SHUBUH)),
        Triple("Terbit", j.terbit, false),
        Triple("Dzuhur", j.dzuhur, aktif(WaktuShalat.DZUHUR)),
        Triple("Ashar", j.ashar, aktif(WaktuShalat.ASHAR)),
        Triple("Maghrib", j.maghrib, aktif(WaktuShalat.MAGHRIB)),
        Triple("Isya", j.isya, aktif(WaktuShalat.ISYA)),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        baris.forEach { (nama, m, aktif) ->
            val lewat = m <= menitSekarang
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (aktif) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .padding(vertical = 8.dp)
                    .alpha(if (lewat && !aktif) 0.55f else 1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    nama,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    formatMenit(m),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (aktif) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    Text(
        when (info.sumber) {
            SumberJadwal.KEMENAG -> "Jadwal Kemenag RI · via MyQuran"
            SumberJadwal.HITUNGAN -> "Dihitung di perangkat (offline) dengan kriteria Kemenag"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun sisa(menit: Int): String {
    val j = menit / 60
    val m = menit % 60
    return when {
        j == 0 -> "$m menit lagi"
        m == 0 -> "$j jam lagi"
        else -> "$j jam $m menit lagi"
    }
}

@Composable
private fun KosongJadwal(izinLokasi: Boolean, onMintaIzinLokasi: () -> Unit, onPilihKota: () -> Unit) {
    Spacer(Modifier.height(8.dp))
    Text(
        if (izinLokasi) {
            "Lokasi belum didapat. Pilih kota agar periode waktu dan jadwal shalat akurat."
        } else {
            "Izinkan lokasi atau pilih kota agar periode waktu dan jadwal shalat akurat."
        },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!izinLokasi) {
            Button(onClick = onMintaIzinLokasi, shape = RoundedCornerShape(16.dp)) { Text("Gunakan lokasi") }
        }
        OutlinedButton(onClick = onPilihKota, shape = RoundedCornerShape(16.dp)) { Text("Pilih kota") }
    }
}
