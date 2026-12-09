package com.faishalyb.dodziqr.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.faishalyb.dodziqr.data.DzikirDokumen
import com.faishalyb.dodziqr.data.DzikirItem
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.Paragraf
import com.faishalyb.dodziqr.data.Penjelasan
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.SurahGroup
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.hitunganUntuk
import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.menitDariCalendar
import com.faishalyb.dodziqr.data.punyaBacaanKhususShalat
import com.faishalyb.dodziqr.data.tebakShalatTerakhir
import com.faishalyb.dodziqr.ui.components.BentukKartu
import com.faishalyb.dodziqr.ui.components.BentukSedang
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Check
import com.faishalyb.dodziqr.ui.theme.ARABIC_SIZE_MAX
import com.faishalyb.dodziqr.ui.theme.ARABIC_SIZE_MIN
import com.faishalyb.dodziqr.ui.theme.ARABIC_SIZE_STEP
import java.util.Calendar

private val CountsSaver = listSaver<SnapshotStateMap<String, Int>, Any>(
    save = { m -> m.flatMap { listOf(it.key, it.value) } },
    restore = { l ->
        mutableStateMapOf<String, Int>().apply {
            l.chunked(2).forEach { (k, v) -> put(k as String, v as Int) }
        }
    },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    kategori: Kategori,
    dokumen: DzikirDokumen,
    jadwal: JadwalHarian?,
    progressRepository: ProgressRepository,
    onBack: () -> Unit,
) {
    val ukuranArab by progressRepository.ukuranArab.collectAsState()
    val counts = rememberSaveable(saver = CountsSaver) { mutableStateMapOf() }
    val penghitung = remember(counts) { Penghitung({ counts[it] ?: 0 }, { k, v -> counts[k] = v }) }

    val pilihShalat = kategori == Kategori.SETELAH_SHALAT
    var shalatId by rememberSaveable {
        mutableStateOf(tebakShalatTerakhir(jadwal, menitDariCalendar(Calendar.getInstance())).id)
    }
    val shalat = if (pilihShalat) WaktuShalat.fromId(shalatId) else null

    val wajib = dokumen.hitunganUntuk(shalat)
    val totalTarget = wajib.sumOf { it.target }
    val totalNilai = wajib.sumOf { minOf(penghitung.nilai(it), it.target) }
    val selesai = wajib.isNotEmpty() && wajib.all { penghitung.nilai(it) >= it.target }

    var tampilkanSelesai by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selesai, shalatId) {
        if (selesai) {
            progressRepository.catat(kategori, shalat)
            tampilkanSelesai = true
        } else {
            tampilkanSelesai = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(kategori.judul, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { progressRepository.setUkuranArab(ukuranArab - ARABIC_SIZE_STEP) },
                            enabled = ukuranArab > ARABIC_SIZE_MIN,
                        ) { Text("A−", fontSize = 14.sp) }
                        TextButton(
                            onClick = { progressRepository.setUkuranArab(ukuranArab + ARABIC_SIZE_STEP) },
                            enabled = ukuranArab < ARABIC_SIZE_MAX,
                        ) { Text("A+", fontSize = 18.sp) }
                        IconButton(onClick = { counts.clear() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Ulangi semua hitungan")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
                LinearProgressIndicator(
                    progress = { if (totalTarget == 0) 0f else totalNilai.toFloat() / totalTarget },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
            }
        },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 160.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (pilihShalat && dokumen.punyaBacaanKhususShalat) {
                    item(key = "pilih-shalat") {
                        PilihShalat(shalat) { shalatId = it.id }
                    }
                }
                itemsIndexed(dokumen.konten) { i, k ->
                    when (k) {
                        is DzikirItem -> DzikirItemCard(k, shalat, ukuranArab, penghitung)
                        is Penjelasan -> PenjelasanCard(k, ukuranArab)
                        is Paragraf -> ParagrafText(k.html)
                        is SurahGroup -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            k.petunjukHtml?.let { ParagrafText(it) }
                            k.surah.forEachIndexed { si, s -> SurahCard(s, si, ukuranArab, penghitung) }
                            k.catatanHtml?.let {
                                Box(
                                    Modifier
                                        .clip(BentukSedang)
                                        .background(MaterialTheme.colorScheme.surface),
                                ) { CatatanBlock(it) }
                            }
                        }
                    }
                }
                dokumen.sumber?.let {
                    item(key = "sumber") {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = tampilkanSelesai,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                SelesaiCard(
                    kategori = kategori,
                    shalat = shalat,
                    totalBacaan = totalTarget,
                    onKembali = onBack,
                    onTutup = { tampilkanSelesai = false },
                )
            }
        }
    }
}

@Composable
private fun PilihShalat(terpilih: WaktuShalat?, onPilih: (WaktuShalat) -> Unit) {
    Column {
        Text(
            "Setelah shalat apa?",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        // Kontrol segmen: kelima shalat selalu terlihat tanpa digeser.
        Row(
            Modifier
                .fillMaxWidth()
                .clip(BentukSedang)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, BentukSedang)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            WaktuShalat.entries.forEach { w ->
                val dipilih = w == terpilih
                Box(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dipilih) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = dipilih, onClick = { onPilih(w) }, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        w.nama,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (dipilih) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SelesaiCard(
    kategori: Kategori,
    shalat: WaktuShalat?,
    totalBacaan: Int,
    onKembali: () -> Unit,
    onTutup: () -> Unit,
) {
    Column(
        Modifier
            .navigationBarsPadding()
            .padding(16.dp)
            .fillMaxWidth()
            .clip(BentukKartu)
            .background(MaterialTheme.colorScheme.primary)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Alhamdulillah, selesai!",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            buildString {
                append(kategori.judul)
                if (shalat != null) append(" ${shalat.nama}")
                append(" · $totalBacaan hitungan")
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onTutup) {
                Text("Tutup", color = MaterialTheme.colorScheme.onPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onKembali,
                shape = BentukSedang,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onPrimary,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) { Text("Kembali ke beranda") }
        }
    }
}
