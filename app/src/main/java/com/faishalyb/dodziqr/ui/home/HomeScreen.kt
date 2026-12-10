package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.faishalyb.dodziqr.ui.theme.DzikirGreen
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.DzikirDokumen
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.Sesi
import com.faishalyb.dodziqr.data.SaranBacaan
import com.faishalyb.dodziqr.data.WaktuHari
import com.faishalyb.dodziqr.data.saranBacaan
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.formatJam
import com.faishalyb.dodziqr.data.formatTanggal
import com.faishalyb.dodziqr.data.jadwal.JadwalInfo
import com.faishalyb.dodziqr.data.jadwal.JadwalState
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import com.faishalyb.dodziqr.data.jadwal.shalatBerikut
import com.faishalyb.dodziqr.data.jumlahDzikir
import com.faishalyb.dodziqr.data.jumlahSurah
import com.faishalyb.dodziqr.data.menitDariCalendar
import com.faishalyb.dodziqr.data.rentang
import com.faishalyb.dodziqr.data.tanggalKey
import com.faishalyb.dodziqr.ui.components.BarisKartu
import com.faishalyb.dodziqr.ui.components.BentukKecil
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.IkonKotak
import com.faishalyb.dodziqr.ui.components.JarakLayar
import com.faishalyb.dodziqr.ui.components.JudulBagian
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.KartuSorot
import com.faishalyb.dodziqr.ui.components.Nada
import com.faishalyb.dodziqr.ui.components.PemisahBaris
import com.faishalyb.dodziqr.ui.components.Pil
import com.faishalyb.dodziqr.ui.components.ikon
import com.faishalyb.dodziqr.ui.components.rememberSekarang
import com.faishalyb.dodziqr.ui.components.PemandanganWaktu
import com.faishalyb.dodziqr.ui.components.temaGelap
import com.faishalyb.dodziqr.ui.components.warnaTanah
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import com.faishalyb.dodziqr.ui.theme.angka

@Composable
fun HomeScreen(
    dzikirRepository: DzikirRepository,
    sesi: List<Sesi>,
    jadwal: JadwalState,
    onPerbaruiJadwal: () -> Unit,
    onMintaIzinLokasi: () -> Unit,
    onPilihKota: () -> Unit,
    onPengaturan: () -> Unit,
    onBaca: (Kategori) -> Unit,
    modifier: Modifier = Modifier,
    ruangBawah: Dp = 0.dp,
) {
    val sekarang by rememberSekarang()
    val menit = menitDariCalendar(sekarang)
    val hariIni = tanggalKey(sekarang)
    val info = jadwal.info?.takeIf { it.hariIni.tanggal == hariIni }
    val waktu = WaktuHari.dari(info?.hariIni, menit)
    val saran = saranBacaan(info?.hariIni, menit)
    // Ganti hari -> ambil jadwal hari baru.
    LaunchedEffect(hariIni) { onPerbaruiJadwal() }
    val sesiHariIni = sesi.filter { it.tanggal == hariIni }
    val dokumen = remember { Kategori.entries.associateWith { dzikirRepository.load(it) } }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = JarakLayar, end = JarakLayar, top = 24.dp, bottom = 32.dp + ruangBawah),
        verticalArrangement = Arrangement.spacedBy(JarakLayar),
    ) {
        item { Header(formatTanggal(sekarang.time), onPengaturan) }
        item {
            SorotWaktu(
                waktu = waktu,
                info = info,
                menit = menit,
                jam = formatJam(sekarang.time),
                saran = saran,
                saranTersedia = dokumen[saran.kategori] != null,
                onBaca = { onBaca(saran.kategori) },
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
        item { JudulBagian("Bacaan") }
        item {
            Kartu(padding = 0.dp) {
                Kategori.entries.forEachIndexed { i, kategori ->
                    if (i > 0) PemisahBaris()
                    KategoriBaris(
                        kategori = kategori,
                        dokumen = dokumen[kategori],
                        sesiHariIni = sesiHariIni.filter { it.kategori == kategori },
                        disarankan = kategori == saran.kategori,
                        onClick = { onBaca(kategori) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(tanggal: String, onPengaturan: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                tanggal,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Assalamu’alaikum",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        IconButton(onClick = onPengaturan) {
            Icon(
                Icons.Outlined.Settings,
                contentDescription = "Pengaturan tampilan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Kartu utama Beranda: periode sekarang, shalat berikutnya, dan bacaan yang disarankan. */
@Composable
private fun SorotWaktu(
    waktu: WaktuHari,
    info: JadwalInfo?,
    menit: Int,
    jam: String,
    saran: SaranBacaan,
    saranTersedia: Boolean,
    onBaca: () -> Unit,
) {
    // Latar kartu ini selalu hijau tua (warna tanah ilustrasi), jadi teksnya putih di tema apa pun.
    val onPrimary = Color.White
    val gelap = temaGelap()
    val tanah by animateColorAsState(waktu.warnaTanah(gelap), tween(800), label = "tanah")
    KartuSorot(
        latar = tanah,
        ilustrasi = {
            PemandanganWaktu(
                waktu = waktu,
                gelap = gelap,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
            )
        },
    ) {
        Text(
            buildString {
                append("Waktu ${waktu.nama}")
                info?.lokasi?.let { append(" · $it") }
            },
            style = MaterialTheme.typography.labelMedium,
            color = onPrimary.copy(alpha = 0.8f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(8.dp))
        if (info != null) {
            val berikut = info.shalatBerikut(menit)
            Text(
                "${berikut.shalat.nama} ${formatMenit(berikut.menit)}",
                style = MaterialTheme.typography.displaySmall.angka(),
                color = onPrimary,
            )
            Text(
                buildString {
                    if (berikut.menit >= 24 * 60) append("Besok · ")
                    append("${sisa(berikut.sisaMenit)} lagi")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = onPrimary.copy(alpha = 0.8f),
            )
        } else {
            Text(jam, style = MaterialTheme.typography.displaySmall.angka(), color = onPrimary)
            Text(
                "Perkiraan ${waktu.rentang(null)} · atur lokasi untuk jadwal shalat",
                style = MaterialTheme.typography.bodySmall,
                color = onPrimary.copy(alpha = 0.8f),
            )
        }
        Spacer(Modifier.height(24.dp))
        PeriodeBar(waktu)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBaca,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(
                // Sama di tema terang & gelap: tombol putih, tulisan hijau tua.
                containerColor = Color.White,
                contentColor = DzikirGreen,
            ),
            shape = BentukSedang,
        ) {
            Text(
                if (saranTersedia) "Baca ${saran.judul}" else "${saran.judul} segera hadir",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Empat periode hari dalam satu garis; periode aktif paling terang. */
@Composable
private fun PeriodeBar(aktif: WaktuHari) {
    val onPrimary = Color.White
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        WaktuHari.entries.forEach { w ->
            val ini = w == aktif
            Column(Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(BentukKecil)
                        .background(onPrimary.copy(alpha = if (ini) 1f else 0.25f)),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    w.nama,
                    style = MaterialTheme.typography.labelMedium,
                    color = onPrimary.copy(alpha = if (ini) 1f else 0.6f),
                )
            }
        }
    }
}

@Composable
private fun KategoriBaris(
    kategori: Kategori,
    dokumen: DzikirDokumen?,
    sesiHariIni: List<Sesi>,
    disarankan: Boolean,
    onClick: () -> Unit,
) {
    val tersedia = dokumen != null
    val shalatSelesai = sesiHariIni.mapNotNull { it.shalat }.toSet().size
    val tuntas = when {
        !tersedia -> false
        kategori == Kategori.SETELAH_SHALAT -> shalatSelesai >= WaktuShalat.entries.size
        else -> sesiHariIni.isNotEmpty()
    }
    val keterangan = when {
        dokumen == null -> "Segera hadir"
        kategori == Kategori.SETELAH_SHALAT ->
            "${ringkasan(dokumen)} · $shalatSelesai/${WaktuShalat.entries.size} shalat hari ini"
        sesiHariIni.isNotEmpty() -> "${ringkasan(dokumen)} · sudah dibaca hari ini"
        else -> "${ringkasan(dokumen)} · belum dibaca hari ini"
    }
    val warnaTeks = MaterialTheme.colorScheme.onSurface.copy(alpha = if (tersedia) 1f else 0.5f)

    BarisKartu(onClick = onClick) {
        IkonKotak(kategori.ikon(), redup = !tersedia)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(kategori.judul, style = MaterialTheme.typography.titleMedium, color = warnaTeks)
                if (disarankan && tersedia && !tuntas) {
                    Spacer(Modifier.width(8.dp))
                    Pil("Sekarang", nada = Nada.AKSEN)
                }
            }
            Text(
                keterangan,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        if (tuntas) {
            Icon(Icons.Filled.Check, contentDescription = "Selesai hari ini", tint = MaterialTheme.colorScheme.primary)
        } else {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (tersedia) 1f else 0.4f),
            )
        }
    }
}

private fun ringkasan(d: DzikirDokumen): String = buildList {
    if (d.jumlahDzikir > 0) add("${d.jumlahDzikir} dzikir")
    if (d.jumlahSurah > 0) add("${d.jumlahSurah} surah")
}.joinToString(" · ")

/** "2 jam 5 menit", "40 menit", "1 jam". */
internal fun sisa(menit: Int): String {
    val j = menit / 60
    val m = menit % 60
    return when {
        j == 0 -> "$m menit"
        m == 0 -> "$j jam"
        else -> "$j jam $m menit"
    }
}
