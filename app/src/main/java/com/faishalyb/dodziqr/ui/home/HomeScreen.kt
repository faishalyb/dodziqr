package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.faishalyb.dodziqr.data.DzikirDokumen
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.Sesi
import com.faishalyb.dodziqr.data.WaktuHari
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.formatJam
import com.faishalyb.dodziqr.data.formatTanggal
import com.faishalyb.dodziqr.data.jadwal.JadwalState
import com.faishalyb.dodziqr.data.jadwal.SumberJadwal
import com.faishalyb.dodziqr.data.menitDariCalendar
import com.faishalyb.dodziqr.data.rentang
import com.faishalyb.dodziqr.data.jumlahDzikir
import com.faishalyb.dodziqr.data.jumlahSurah
import com.faishalyb.dodziqr.data.tanggalKey
import com.faishalyb.dodziqr.ui.components.LogoPlaceholder
import com.faishalyb.dodziqr.ui.components.rememberSekarang
import com.faishalyb.dodziqr.ui.theme.DzikirGreen
import com.faishalyb.dodziqr.ui.theme.DzikirTheme

@Composable
fun HomeScreen(
    dzikirRepository: DzikirRepository,
    sesi: List<Sesi>,
    jadwal: JadwalState,
    onPerbaruiJadwal: () -> Unit,
    onMintaIzinLokasi: () -> Unit,
    onPilihKota: () -> Unit,
    onBaca: (Kategori) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sekarang by rememberSekarang()
    val menit = menitDariCalendar(sekarang)
    val hariIni = tanggalKey(sekarang)
    val info = jadwal.info?.takeIf { it.hariIni.tanggal == hariIni }
    val waktu = WaktuHari.dari(info?.hariIni, menit)
    // Ganti hari -> ambil jadwal hari baru.
    LaunchedEffect(hariIni) { onPerbaruiJadwal() }
    val sesiHariIni = sesi.filter { it.tanggal == hariIni }
    val dokumen = remember { Kategori.entries.associateWith { dzikirRepository.load(it) } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Header(formatTanggal(sekarang.time)) }
        item {
            WaktuCard(
                waktu = waktu,
                jam = formatJam(sekarang.time),
                rentang = waktu.rentang(info?.hariIni),
                sumber = when (info?.sumber) {
                    SumberJadwal.KEMENAG -> "Periode mengikuti jadwal shalat ${info.lokasi ?: "setempat"}."
                    SumberJadwal.HITUNGAN -> "Periode mengikuti jadwal shalat yang dihitung dari lokasimu."
                    null -> "Perkiraan berdasarkan jam. Atur lokasi agar mengikuti jadwal shalat."
                },
                saranTersedia = dokumen[waktu.saran] != null,
                onBaca = { onBaca(waktu.saran) },
            )
        }
        item {
            JadwalShalatCard(
                state = jadwal.copy(info = info),
                menitSekarang = menit,
                onMintaIzinLokasi = onMintaIzinLokasi,
                onPilihKota = onPilihKota,
            )
        }
        item {
            Text(
                "Pilih bacaan",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp, bottom = 0.dp),
            )
        }
        Kategori.entries.forEach { kategori ->
            item(key = kategori.id) {
                KategoriCard(
                    kategori = kategori,
                    dokumen = dokumen[kategori],
                    sesiHariIni = sesiHariIni.filter { it.kategori == kategori },
                    disarankan = kategori == waktu.saran,
                    onClick = { onBaca(kategori) },
                )
            }
        }
    }
}

@Composable
private fun Header(tanggal: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                "Assalamu’alaikum",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                tanggal,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LogoPlaceholder(size = 40.dp, tile = DzikirGreen, star = Color.White)
    }
}

@Composable
private fun WaktuCard(
    waktu: WaktuHari,
    jam: String,
    rentang: String,
    sumber: String,
    saranTersedia: Boolean,
    onBaca: () -> Unit,
) {
    val gradient = Brush.linearGradient(listOf(DzikirGreen, Color(0xFF155240)))
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(gradient)
            .padding(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Waktu ${waktu.nama}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Text(
                    jam,
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 40.sp),
                    color = Color.White,
                )
                Text(rentang, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
            }
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) { Text(waktu.emoji, fontSize = 32.sp) }
        }
        Spacer(Modifier.height(16.dp))
        PeriodeTimeline(waktu)
        Spacer(Modifier.height(16.dp))
        Text(waktu.ajakan, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onBaca,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = DzikirGreen,
            ),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                if (saranTersedia) "Baca ${waktu.saran.judul}" else "${waktu.saran.judul} · segera hadir",
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            sumber,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun PeriodeTimeline(aktif: WaktuHari) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        WaktuHari.entries.forEach { w ->
            val selected = w == aktif
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) Color.White.copy(alpha = 0.2f) else Color.Transparent)
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (selected) 0.4f else 0.12f),
                        RoundedCornerShape(12.dp),
                    )
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(w.emoji, fontSize = 16.sp)
                Text(
                    w.nama,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = if (selected) 1f else 0.7f),
                )
            }
        }
    }
}

@Composable
private fun KategoriCard(
    kategori: Kategori,
    dokumen: DzikirDokumen?,
    sesiHariIni: List<Sesi>,
    disarankan: Boolean,
    onClick: () -> Unit,
) {
    val colors = DzikirTheme.colors
    val bg = when (kategori) {
        Kategori.SETELAH_SHALAT -> colors.categoryShalat
        Kategori.PAGI -> colors.categoryPagi
        Kategori.PETANG -> colors.categoryPetang
    }
    val tersedia = dokumen != null
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .then(
                if (disarankan) {
                    Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                } else Modifier,
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) { Text(kategori.emoji, fontSize = 28.sp) }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(kategori.judul, style = MaterialTheme.typography.titleMedium)
            Text(
                if (dokumen != null) ringkasan(dokumen) else kategori.deskripsi,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            StatusChip(kategori, tersedia, sesiHariIni)
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (tersedia) 1f else 0.4f),
        )
    }
}

private fun ringkasan(d: DzikirDokumen): String = buildList {
    if (d.jumlahDzikir > 0) add("${d.jumlahDzikir} dzikir")
    if (d.jumlahSurah > 0) add("${d.jumlahSurah} surah")
}.joinToString(" · ")

@Composable
private fun StatusChip(kategori: Kategori, tersedia: Boolean, sesiHariIni: List<Sesi>) {
    val (teks, container, content) = when {
        !tersedia -> Triple(
            "Segera hadir",
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        kategori == Kategori.SETELAH_SHALAT -> {
            val selesai = sesiHariIni.mapNotNull { it.shalat }.toSet().size
            Triple(
                "$selesai/${WaktuShalat.entries.size} shalat hari ini",
                if (selesai > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                if (selesai > 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        sesiHariIni.isNotEmpty() -> Triple(
            "✓ Sudah dibaca hari ini",
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
        )
        else -> Triple(
            "Belum dibaca hari ini",
            MaterialTheme.colorScheme.surface,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Text(
        teks,
        style = MaterialTheme.typography.labelSmall,
        color = content,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}
