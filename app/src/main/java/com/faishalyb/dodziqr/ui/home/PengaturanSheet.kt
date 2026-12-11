package com.faishalyb.dodziqr.ui.home

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.faishalyb.dodziqr.data.Tema
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import com.faishalyb.dodziqr.data.menitDariCalendar
import com.faishalyb.dodziqr.data.pengingat.MENIT_SEBELUM_SHALAT
import com.faishalyb.dodziqr.data.pengingat.NotifikasiPengingat
import com.faishalyb.dodziqr.data.pengingat.PengaturanPengingat
import com.faishalyb.dodziqr.data.pengingat.PengingatShalat
import com.faishalyb.dodziqr.data.tanggalKey
import com.faishalyb.dodziqr.ui.components.BarisKartu
import com.faishalyb.dodziqr.ui.components.IkonKotak
import com.faishalyb.dodziqr.ui.components.Ikon
import com.faishalyb.dodziqr.ui.components.JarakLayar
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.PemisahBaris
import java.util.Calendar

/** Keadaan & aksi pengingat shalat untuk [PengaturanSheet]. */
class PengingatUi(
    val pengaturan: PengaturanPengingat,
    val berikutnya: PengingatShalat?,
    val jadwalHariIni: JadwalHarian?,
    val bisaTepatWaktu: () -> Boolean,
    val onAktif: (Boolean) -> Unit,
    val onShalat: (WaktuShalat, Boolean) -> Unit,
    /** Dipanggil saat kembali dari pengaturan sistem: izin mungkin berubah. */
    val onPeriksaUlang: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PengaturanSheet(
    tema: Tema,
    onPilihTema: (Tema) -> Unit,
    pengingat: PengingatUi,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = JarakLayar),
        ) {
            Text("Pengaturan", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            LabelBagian("Tema")
            PilihTema(tema, onPilihTema)
            Spacer(Modifier.height(24.dp))
            LabelBagian("Pengingat shalat")
            BagianPengingat(pengingat)
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun LabelBagian(teks: String) {
    Text(
        teks,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun PilihTema(tema: Tema, onPilihTema: (Tema) -> Unit) {
    Kartu(Modifier.selectableGroup(), padding = 0.dp) {
        Tema.entries.forEachIndexed { i, t ->
            if (i > 0) PemisahBaris()
            val dipilih = t == tema
            BarisKartu(
                Modifier.selectable(
                    selected = dipilih,
                    onClick = { onPilihTema(t) },
                    role = Role.RadioButton,
                ),
            ) {
                IkonKotak(
                    when (t) {
                        Tema.SISTEM -> Ikon.Sistem
                        Tema.TERANG -> Ikon.Siang
                        Tema.GELAP -> Ikon.Malam
                    },
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(t.label, style = MaterialTheme.typography.titleMedium)
                    Keterangan(t.keterangan)
                }
                if (dipilih) {
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Filled.Check, contentDescription = "Dipilih", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun BagianPengingat(ui: PengingatUi) {
    val context = LocalContext.current
    val p = ui.pengaturan

    // Status izin dibaca ulang setiap kali kembali ke aplikasi (mis. dari pengaturan sistem).
    var izinNotifikasi by remember { mutableStateOf(NotifikasiPengingat.diizinkan(context)) }
    var tepatWaktu by remember { mutableStateOf(ui.bisaTepatWaktu()) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                izinNotifikasi = NotifikasiPengingat.diizinkan(context)
                tepatWaktu = ui.bisaTepatWaktu()
                ui.onPeriksaUlang()
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val mintaIzinNotifikasi = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        izinNotifikasi = NotifikasiPengingat.diizinkan(context)
    }

    Kartu(padding = 0.dp) {
        BarisKartu(
            Modifier.toggleable(
                value = p.aktif,
                role = Role.Switch,
                onValueChange = { aktif ->
                    ui.onAktif(aktif)
                    if (aktif && !izinNotifikasi && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
            ),
        ) {
            IkonKotak(Ikon.Lonceng)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Ingatkan sebelum shalat", style = MaterialTheme.typography.titleMedium)
                Keterangan(keteranganPengingat(ui))
            }
            Spacer(Modifier.width(8.dp))
            Switch(checked = p.aktif, onCheckedChange = null)
        }
        if (p.aktif) {
            WaktuShalat.entries.forEach { s ->
                PemisahBaris()
                val aktif = s in p.shalat
                BarisKartu(
                    Modifier.toggleable(value = aktif, role = Role.Switch, onValueChange = { ui.onShalat(s, it) }),
                ) {
                    // Sejajar dengan teks baris utama (setelah ikon), menandai sub-pilihan.
                    Spacer(Modifier.width(56.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.nama, style = MaterialTheme.typography.bodyLarge)
                        ui.jadwalHariIni?.let { Keterangan("Hari ini ${formatMenit(it.waktu(s))}") }
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = aktif, onCheckedChange = null)
                }
            }
        }
    }

    val perluNotifikasi = p.aktif && !izinNotifikasi
    val perluTepatWaktu = p.aktif && !tepatWaktu
    if (perluNotifikasi || perluTepatWaktu) {
        Spacer(Modifier.height(16.dp))
        Kartu(padding = 0.dp) {
            if (perluNotifikasi) {
                BarisIzin(
                    judul = "Notifikasi belum diizinkan",
                    keterangan = "Tanpa izin ini pengingat tidak akan muncul.",
                    onIzinkan = { context.bukaPengaturanNotifikasi() },
                )
            }
            if (perluNotifikasi && perluTepatWaktu) PemisahBaris(menjorok = 16.dp)
            if (perluTepatWaktu) {
                BarisIzin(
                    judul = "Alarm tepat waktu",
                    keterangan = "Tanpa izin \"Alarm & pengingat\", pengingat bisa terlambat beberapa menit.",
                    onIzinkan = { context.bukaPengaturanAlarm() },
                )
            }
        }
    }

    if (p.aktif && Build.MANUFACTURER.lowercase() in MEREK_HEMAT_AGRESIF) {
        Spacer(Modifier.height(12.dp))
        Text(
            "Pengingat tidak muncul? Di ponsel ini, izinkan dodziqr berjalan otomatis (Mulai otomatis) " +
                "dan matikan penghemat baterai untuk dodziqr di pengaturan ponsel.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun BarisIzin(judul: String, keterangan: String, onIzinkan: () -> Unit) {
    BarisKartu(onClick = onIzinkan) {
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            Keterangan(keterangan)
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onIzinkan) { Text("Izinkan") }
    }
}

@Composable
private fun Keterangan(teks: String) {
    Text(teks, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun keteranganPengingat(ui: PengingatUi): String {
    val p = ui.pengaturan
    val berikut = ui.berikutnya
    return when {
        !p.aktif -> "Notifikasi $MENIT_SEBELUM_SHALAT menit sebelum masuk waktu shalat"
        p.shalat.isEmpty() -> "Pilih minimal satu shalat di bawah"
        berikut == null -> "Tentukan lokasi atau pilih kota agar pengingat bisa dijadwalkan"
        else -> {
            val alarm = Calendar.getInstance().apply { timeInMillis = berikut.waktuAlarm }
            val besok = if (berikut.tanggal != tanggalKey(Calendar.getInstance())) " besok" else ""
            "Berikutnya: ${berikut.namaWaktu}$besok, diingatkan pukul ${formatMenit(menitDariCalendar(alarm))}"
        }
    }
}

/** Merek yang dikenal sering menghentikan alarm aplikasi di latar. */
private val MEREK_HEMAT_AGRESIF = setOf("xiaomi", "redmi", "poco", "oppo", "realme", "vivo", "oneplus", "huawei", "honor", "infinix", "tecno", "itel")

private fun Context.bukaPengaturanNotifikasi() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    }
    runCatching { startActivity(intent) }
}

private fun Context.bukaPengaturanAlarm() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    runCatching {
        startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
    }
}
