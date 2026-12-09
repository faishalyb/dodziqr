package com.faishalyb.dodziqr.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocationOn
import com.faishalyb.dodziqr.ui.components.BentukKartu
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.IkonKotak
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalState
import com.faishalyb.dodziqr.data.jadwal.KotaMyQuran

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PilihKotaSheet(
    jadwalRepository: JadwalRepository,
    state: JadwalState,
    onMintaIzin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var daftar by remember { mutableStateOf<List<KotaMyQuran>?>(null) }
    var memuat by remember { mutableStateOf(true) }
    var cari by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        daftar = jadwalRepository.daftarKota()
        memuat = false
    }

    val hasil = remember(daftar, cari) {
        val q = cari.trim().lowercase()
        daftar.orEmpty().filter { q.isEmpty() || q in it.nama.lowercase() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Text("Lokasi jadwal shalat", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            Opsi(
                judul = "Gunakan lokasi otomatis",
                keterangan = when {
                    !state.izinLokasi -> "Butuh izin lokasi perkiraan"
                    !state.kotaManual -> "Sedang dipakai · kota ditentukan dari GPS"
                    else -> "Kota ditentukan dari GPS"
                },
                terpilih = state.izinLokasi && !state.kotaManual,
                onClick = {
                    if (!state.izinLokasi) onMintaIzin()
                    jadwalRepository.gunakanLokasiOtomatis()
                    onDismiss()
                },
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari kabupaten/kota…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = BentukSedang,
            )
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 420.dp),
            ) {
                when {
                    memuat -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    daftar == null -> Pesan("Butuh koneksi internet untuk memuat daftar kota pertama kali.")
                    hasil.isEmpty() -> Pesan("Kota tidak ditemukan.")
                    else -> LazyColumn {
                        items(hasil, key = { it.id }) { kota ->
                            Text(
                                kota.namaTampil,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        jadwalRepository.pilihKota(kota)
                                        onDismiss()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Opsi(judul: String, keterangan: String, terpilih: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(BentukKartu)
            .border(
                1.dp,
                if (terpilih) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                BentukKartu,
            )
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IkonKotak(Icons.Outlined.LocationOn)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            Text(keterangan, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (terpilih) Icon(Icons.Filled.Check, contentDescription = "Dipakai", tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Pesan(teks: String) {
    Text(
        teks,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 24.dp, horizontal = 8.dp),
    )
}
