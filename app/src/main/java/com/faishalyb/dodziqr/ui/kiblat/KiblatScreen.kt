package com.faishalyb.dodziqr.ui.kiblat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import com.faishalyb.dodziqr.data.jadwal.Koordinat
import com.faishalyb.dodziqr.data.kiblat.arahKiblat
import com.faishalyb.dodziqr.data.kiblat.jarakKeKaabah
import com.faishalyb.dodziqr.data.kiblat.selisihSudut
import com.faishalyb.dodziqr.ui.components.BarisKartu
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.JarakLayar
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.Nada
import com.faishalyb.dodziqr.ui.components.PemisahBaris
import com.faishalyb.dodziqr.ui.components.Pil
import com.faishalyb.dodziqr.ui.theme.angka
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Dianggap menghadap kiblat bila selisihnya tidak lebih dari ini (derajat). */
private const val TOLERANSI_KIBLAT = 3.0

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KiblatScreen(jadwalRepository: JadwalRepository, onBack: () -> Unit) {
    var koordinat by remember { mutableStateOf<Koordinat?>(null) }
    var memuat by remember { mutableStateOf(true) }
    var izin by remember { mutableStateOf(jadwalRepository.punyaIzinLokasi()) }
    var cobaLagi by remember { mutableIntStateOf(0) }

    val izinLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        izin = jadwalRepository.punyaIzinLokasi()
        if (izin) jadwalRepository.perbarui(paksa = true)
        cobaLagi++
    }
    LaunchedEffect(cobaLagi) {
        memuat = true
        koordinat = jadwalRepository.koordinatKiblat()
        memuat = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Arah Kiblat", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val k = koordinat
            when {
                k != null -> IsiKiblat(k)
                memuat -> Memuat()
                else -> TanpaLokasi(
                    izin = izin,
                    onIzinkan = { izinLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                    onCobaLagi = { cobaLagi++ },
                )
            }
        }
    }
}

@Composable
private fun IsiKiblat(lokasi: Koordinat) {
    val kiblat = remember(lokasi) { arahKiblat(lokasi) }
    val jarak = remember(lokasi) { jarakKeKaabah(lokasi) }
    val kompas by rememberKompas(lokasi)
    val arah = kompas.arah
    val selisih = arah?.let { selisihSudut(it.toDouble(), kiblat) }
    val sejajar = selisih != null && abs(selisih) <= TOLERANSI_KIBLAT

    // Getar sekali setiap kali ponsel mulai menghadap kiblat.
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(sejajar) { if (sejajar) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = JarakLayar, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "${kiblat.roundToInt()}°",
            style = MaterialTheme.typography.displaySmall.angka(),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            "Arah kiblat dari utara",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))

        DialKompas(
            arah = arah ?: 0f,
            kiblat = kiblat.toFloat(),
            sejajar = sejajar,
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics { contentDescription = "Kompas arah kiblat" },
        )
        Spacer(Modifier.height(24.dp))

        when {
            !kompas.tersedia -> Petunjuk(
                "Perangkat ini tidak punya sensor kompas. Hadapkan badan ${kiblat.roundToInt()}° dari utara memakai kompas lain.",
            )
            selisih == null -> Petunjuk("Menyiapkan kompas…")
            sejajar -> Pil("Kamu sudah menghadap kiblat", nada = Nada.AKSEN)
            else -> {
                val derajat = abs(selisih).roundToInt()
                Text(
                    if (selisih > 0) "Putar ke kanan $derajat°" else "Putar ke kiri $derajat°",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        Kartu(padding = 0.dp) {
            Baris("Jarak ke Ka'bah", String.format(Locale("id", "ID"), "%,.0f km", jarak))
            PemisahBaris(menjorok = 16.dp)
            Baris("Koordinat", teksKoordinat(lokasi))
            if (kompas.tersedia) {
                PemisahBaris(menjorok = 16.dp)
                Baris("Akurasi kompas", if (kompas.akurasiRendah) "Perlu kalibrasi" else "Baik")
            }
        }
        if (kompas.tersedia && kompas.akurasiRendah) {
            Spacer(Modifier.height(16.dp))
            Kartu(Modifier.fillMaxWidth()) {
                Text("Kalibrasi kompas", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Gerakkan ponsel membentuk angka 8 di udara beberapa kali sampai akurasi menjadi baik.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "Letakkan ponsel mendatar dan jauhkan dari benda logam atau magnet agar arah lebih akurat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

/** Koordinat gaya Indonesia, mis. "6,225° LS · 106,900° BT". Dihitung di perangkat, tanpa internet. */
private fun teksKoordinat(k: Koordinat): String {
    val id = Locale("id", "ID")
    val lintang = String.format(id, "%.3f° %s", abs(k.lat), if (k.lat < 0) "LS" else "LU")
    val bujur = String.format(id, "%.3f° %s", abs(k.lon), if (k.lon < 0) "BB" else "BT")
    return "$lintang · $bujur"
}

@Composable
private fun Baris(label: String, nilai: String) {
    BarisKartu {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(16.dp))
        Text(nilai, style = MaterialTheme.typography.titleMedium.angka(), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Petunjuk(teks: String) {
    Text(
        teks,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/**
 * Dial kompas yang berputar mengikuti arah ponsel: huruf mata angin (U, T, S, B),
 * garis derajat, dan jarum menuju Ka'bah. Segitiga di atas = arah hadap ponsel.
 */
@Composable
private fun DialKompas(arah: Float, kiblat: Float, sejajar: Boolean, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val pengukur = rememberTextMeasurer()
    val gayaHuruf = MaterialTheme.typography.titleMedium
    val cincin by animateColorAsState(if (sejajar) c.primary else c.outlineVariant, label = "cincin")
    val jarum by animateColorAsState(if (sejajar) c.primary else c.onSurfaceVariant, label = "jarum")
    val latar = c.surface
    val garis = c.onSurfaceVariant
    val utara = c.primary
    val teks = c.onSurface
    val emas = c.tertiary

    Canvas(modifier) {
        val r = size.minDimension / 2 - 16.dp.toPx()
        val pusat = center

        // Penanda arah hadap ponsel (tetap di atas).
        val segitiga = Path().apply {
            moveTo(pusat.x, pusat.y - r - 2.dp.toPx())
            lineTo(pusat.x - 8.dp.toPx(), pusat.y - r - 14.dp.toPx())
            lineTo(pusat.x + 8.dp.toPx(), pusat.y - r - 14.dp.toPx())
            close()
        }
        drawPath(segitiga, if (sejajar) utara else teks)

        drawCircle(latar, r, pusat)
        drawCircle(cincin, r, pusat, style = Stroke(if (sejajar) 3.dp.toPx() else 1.dp.toPx()))

        rotate(-arah, pusat) {
            // Garis derajat: tiap 5°, lebih panjang tiap 30°.
            for (d in 0 until 360 step 5) {
                val panjang = if (d % 30 == 0) 12.dp.toPx() else 6.dp.toPx()
                rotate(d.toFloat(), pusat) {
                    drawLine(
                        garis.copy(alpha = if (d % 30 == 0) 0.8f else 0.35f),
                        Offset(pusat.x, pusat.y - r + 8.dp.toPx()),
                        Offset(pusat.x, pusat.y - r + 8.dp.toPx() + panjang),
                        strokeWidth = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            // Huruf mata angin, ikut berputar bersama dial.
            listOf("U" to 0f, "T" to 90f, "S" to 180f, "B" to 270f).forEach { (huruf, sudut) ->
                rotate(sudut, pusat) {
                    val hasil = pengukur.measure(
                        huruf,
                        TextStyle(
                            color = if (huruf == "U") utara else teks,
                            fontSize = gayaHuruf.fontSize,
                            fontWeight = gayaHuruf.fontWeight,
                            fontFamily = gayaHuruf.fontFamily,
                        ),
                    )
                    drawText(
                        hasil,
                        topLeft = Offset(
                            pusat.x - hasil.size.width / 2f,
                            pusat.y - r + 26.dp.toPx(),
                        ),
                    )
                }
            }
            // Jarum kiblat menuju Ka'bah.
            rotate(kiblat, pusat) {
                val ujung = Offset(pusat.x, pusat.y - r + 56.dp.toPx())
                drawLine(jarum, pusat, ujung, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                kaabah(Offset(ujung.x, ujung.y - 14.dp.toPx()), emas, teks)
            }
        }
        drawCircle(jarum, 7.dp.toPx(), pusat)
        drawCircle(latar, 3.dp.toPx(), pusat)
    }
}

/** Ka'bah sederhana: kubus hitam bersabuk emas, bergaris tepi agar terlihat di tema gelap. */
private fun DrawScope.kaabah(pusat: Offset, emas: Color, tepi: Color) {
    val s = 22.dp.toPx()
    val kiri = Offset(pusat.x - s / 2, pusat.y - s / 2)
    val sudut = CornerRadius(3.dp.toPx())
    drawRoundRect(Color(0xFF1C1C1C), kiri, Size(s, s), sudut)
    drawRect(emas, Offset(kiri.x, kiri.y + s * 0.26f), Size(s, s * 0.14f))
    drawRoundRect(tepi.copy(alpha = 0.7f), kiri, Size(s, s), sudut, style = Stroke(1.5.dp.toPx()))
}

@Composable
private fun Memuat() {
    Column(
        Modifier.padding(top = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(Modifier.size(32.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(16.dp))
        Text(
            "Mencari lokasi…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun TanpaLokasi(izin: Boolean, onIzinkan: () -> Unit, onCobaLagi: () -> Unit) {
    Column(
        Modifier
            .padding(JarakLayar)
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Lokasi dibutuhkan",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            if (izin) {
                "Lokasi belum ditemukan. Pastikan lokasi (GPS) di perangkat aktif, lalu coba lagi."
            } else {
                "Arah kiblat dihitung dari posisimu. Izinkan akses lokasi perkiraan; lokasi tidak dikirim ke mana pun."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(16.dp))
        if (izin) {
            OutlinedButton(onClick = onCobaLagi, shape = BentukSedang) { Text("Coba lagi") }
        } else {
            Button(onClick = onIzinkan, shape = BentukSedang) { Text("Izinkan lokasi") }
        }
    }
}
