package com.example.myapplication.ui.achieve

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.data.Kategori
import com.example.myapplication.data.Lencana
import com.example.myapplication.data.Sesi
import com.example.myapplication.data.Statistik
import com.example.myapplication.data.formatHariSingkat
import com.example.myapplication.data.lencana
import com.example.myapplication.data.tanggalKey
import com.example.myapplication.ui.components.LogoPlaceholder
import com.example.myapplication.ui.components.rememberSekarang
import com.example.myapplication.ui.theme.BadgeGold
import com.example.myapplication.ui.theme.DzikirGreen
import java.util.Calendar

@Composable
fun AchieveScreen(sesi: List<Sesi>, onMulai: () -> Unit, modifier: Modifier = Modifier) {
    val sekarang by rememberSekarang()
    val hariIni = tanggalKey(sekarang)
    val stat = Statistik.hitung(sesi, hariIni)
    val lencana = stat.lencana()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("Pencapaian", style = MaterialTheme.typography.headlineSmall)
        }
        if (sesi.isEmpty()) {
            item { EmptyState(onMulai) }
        } else {
            item { RuntunCard(stat) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile("Total sesi", stat.totalSesi.toString(), Modifier.weight(1f))
                    StatTile("Hari aktif", stat.hariAktif.toString(), Modifier.weight(1f))
                    StatTile("Lencana", "${lencana.count { it.terbuka }}/${lencana.size}", Modifier.weight(1f))
                }
            }
            item { PekanIni(sesi, sekarang) }
        }
        item {
            Text(
                "Lencana",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        items(lencana, key = { it.judul }) { LencanaRow(it) }
    }
}

@Composable
private fun EmptyState(onMulai: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoPlaceholder(size = 64.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Mulai perjalanan dzikirmu",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Selesaikan satu sesi dzikir untuk mulai mencatat runtun harian dan membuka lencana.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onMulai, shape = RoundedCornerShape(16.dp)) { Text("Pilih bacaan") }
    }
}

@Composable
private fun RuntunCard(stat: Statistik) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(DzikirGreen)
            .padding(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Runtun saat ini", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    stat.runtunSaatIni.toString(),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = FontFamily.Monospace, fontSize = 48.sp),
                    color = Color.White,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "hari",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            Text(
                "Terbaik: ${stat.runtunTerbaik} hari",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
            )
        }
        Box(
            Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Text("🔥", fontSize = 36.sp) }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Text(
            value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace),
        )
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PekanIni(sesi: List<Sesi>, sekarang: Calendar) {
    val perTanggal = sesi.groupBy { it.tanggal }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Text("7 hari terakhir", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            for (mundur in 6 downTo 0) {
                val cal = (sekarang.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -mundur) }
                val hari = perTanggal[tanggalKey(cal)].orEmpty()
                val aktif = hari.isNotEmpty()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        formatHariSingkat(cal.time),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (aktif) DzikirGreen else MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            cal.get(Calendar.DAY_OF_MONTH).toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (aktif) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Kategori.entries.forEach { k ->
                            Box(
                                Modifier
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hari.any { it.kategori == k }) BadgeGold else Color.Transparent,
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LencanaRow(l: Lencana) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (l.terbuka) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (l.terbuka) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(l.emoji, fontSize = 24.sp, modifier = Modifier.alpha(if (l.terbuka) 1f else 0.35f))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(l.judul, style = MaterialTheme.typography.titleMedium)
            Text(
                l.syarat,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!l.terbuka && l.target > 1) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { l.progres.toFloat() / l.target },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
            }
        }
        if (l.terbuka) {
            Spacer(Modifier.width(8.dp))
            Text("✓", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
        } else if (l.target > 1) {
            Spacer(Modifier.width(8.dp))
            Text(
                "${l.progres.coerceAtMost(l.target)}/${l.target}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
