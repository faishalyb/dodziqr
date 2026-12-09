package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.LocationOn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalInfo
import com.faishalyb.dodziqr.data.jadwal.JadwalState
import com.faishalyb.dodziqr.data.jadwal.SumberJadwal
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import com.faishalyb.dodziqr.data.jadwal.shalatBerikut
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.theme.angka

@Composable
fun JadwalShalatCard(
    state: JadwalState,
    menitSekarang: Int,
    onMintaIzinLokasi: () -> Unit,
    onPilihKota: () -> Unit,
) {
    val info = state.info
    // Setelah Isya, yang relevan adalah jadwal besok.
    val tampilBesok = info != null && info.besok != null && info.shalatBerikut(menitSekarang).menit >= 24 * 60
    Kartu {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (tampilBesok) "Jadwal shalat besok" else "Jadwal shalat",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TombolLokasi(state, onPilihKota)
        }
        when {
            info != null -> IsiJadwal(info, menitSekarang, tampilBesok)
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
private fun TombolLokasi(state: JadwalState, onClick: () -> Unit) {
    val warna = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .clip(BentukSedang)
            .clickable(onClick = onClick, onClickLabel = "Ubah lokasi jadwal")
            .heightIn(min = 40.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.memuat) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = warna)
        } else {
            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = warna, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(4.dp))
        Text(
            state.info?.lokasi ?: if (state.info != null) "Lokasimu" else "Atur lokasi",
            style = MaterialTheme.typography.labelMedium,
            color = warna,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 160.dp),
        )
        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = warna, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun IsiJadwal(info: JadwalInfo, menitSekarang: Int, tampilBesok: Boolean) {
    val berikut = info.shalatBerikut(menitSekarang)
    val j = if (tampilBesok) info.besok!! else info.hariIni
    fun aktif(w: WaktuShalat) = berikut.shalat == w
    fun lewat(m: Int) = !tampilBesok && m <= menitSekarang
    fun sel(w: WaktuShalat) = j.waktu(w).let { Sel(w.nama, it, aktif(w), lewat(it) && !aktif(w)) }
    val sel = listOf(
        sel(WaktuShalat.SHUBUH),
        Sel("Terbit", j.terbit, false, lewat(j.terbit)),
        sel(WaktuShalat.DZUHUR),
        sel(WaktuShalat.ASHAR),
        sel(WaktuShalat.MAGHRIB),
        sel(WaktuShalat.ISYA),
    )
    Spacer(Modifier.height(12.dp))
    Spacer(Modifier.height(4.dp))
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        sel.chunked(3).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { SelJadwal(it, Modifier.weight(1f)) }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Text(
        when (info.sumber) {
            SumberJadwal.KEMENAG -> "Jadwal Kemenag RI · via MyQuran"
            SumberJadwal.HITUNGAN -> "Dihitung di perangkat (offline) dengan kriteria Kemenag"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private data class Sel(val nama: String, val menit: Int, val aktif: Boolean, val lewat: Boolean)

/** Shalat berikutnya berwarna aksen; waktu yang sudah lewat dipudarkan. */
@Composable
private fun SelJadwal(sel: Sel, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier.alpha(if (sel.lewat) 0.4f else 1f)) {
        Text(
            sel.nama,
            style = MaterialTheme.typography.labelMedium,
            color = if (sel.aktif) c.primary else c.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            formatMenit(sel.menit),
            style = MaterialTheme.typography.titleLarge.angka(),
            color = if (sel.aktif) c.primary else c.onSurface,
        )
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
            Button(onClick = onMintaIzinLokasi, shape = BentukSedang) { Text("Gunakan lokasi") }
        }
        OutlinedButton(onClick = onPilihKota, shape = BentukSedang) { Text("Pilih kota") }
    }
}
