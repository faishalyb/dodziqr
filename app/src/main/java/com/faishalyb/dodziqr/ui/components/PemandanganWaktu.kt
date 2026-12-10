package com.faishalyb.dodziqr.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.DrawResult
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.WaktuHari
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ilustrasi kartu utama Beranda: langit, matahari/bulan, perbukitan, dan siluet
 * masjid, digambar dengan Canvas sehingga tajam di semua ukuran layar.
 *
 *   Pagi   : langit cerah, matahari baru terbit di atas bukit
 *   Siang  : langit biru, matahari terik tinggi dengan sinar
 *   Petang : langit senja, matahari redup setengah terbenam
 *   Malam  : langit gelap, bulan sabit, bintang berkerlip, pintu masjid menyala
 *
 * Cuaca, musim, dan fase bulan belum digambar (bulan selalu sabit).
 * Bukit depan berwarna [warnaTanah] agar menyatu dengan isi kartu di bawahnya.
 * Bentuk & gradasi dibuat sekali per ukuran (drawWithCache); animasi hanya
 * memicu gambar ulang, tanpa rekomposisi dan tanpa objek baru tiap frame.
 */

/** Warna bukit depan, dipakai juga sebagai latar isi kartu di bawah ilustrasi. */
fun WaktuHari.warnaTanah(gelap: Boolean): Color = when (this) {
    WaktuHari.PAGI, WaktuHari.SIANG -> if (gelap) Color(0xFF134D3B) else Color(0xFF1E6B52)
    WaktuHari.PETANG -> if (gelap) Color(0xFF113D30) else Color(0xFF195A45)
    WaktuHari.MALAM -> if (gelap) Color(0xFF0B2A21) else Color(0xFF113F32)
}

@Composable
fun PemandanganWaktu(waktu: WaktuHari, gelap: Boolean, modifier: Modifier = Modifier) {
    // Gerak halus: cahaya bernapas, sinar siang berputar pelan, bintang berkerlip.
    val gerak = rememberInfiniteTransition(label = "pemandangan")
    val nafas = gerak.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "nafas",
    )
    val putar = gerak.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(120_000, easing = LinearEasing)),
        label = "putar",
    )
    val kerlip = gerak.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4000, easing = LinearEasing)),
        label = "kerlip",
    )

    Crossfade(waktu, modifier, animationSpec = tween(800), label = "waktu") { w ->
        Spacer(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .drawWithCache { pemandangan(w, gelap, nafas, putar, kerlip) },
        )
    }
}

/** Matahari/bulan yang sudah disiapkan; dipanggil tiap frame dengan nilai animasi. */
private typealias Benda = DrawScope.(nafas: Float, putar: Float, kerlip: Float) -> Unit

private fun CacheDrawScope.pemandangan(
    waktu: WaktuHari,
    gelap: Boolean,
    nafas: State<Float>,
    putar: State<Float>,
    kerlip: State<Float>,
): DrawResult {
    val palet = waktu.palet()
    // Gradasi langit dipadatkan ke bagian yang terlihat di atas bukit.
    val langit = Brush.verticalGradient(*palet.langit, startY = 0f, endY = size.height - 36.dp.toPx())
    val benda: Benda = when (waktu) {
        WaktuHari.PAGI -> matahariPagi()
        WaktuHari.SIANG -> matahariSiang()
        WaktuHari.PETANG -> matahariPetang()
        WaktuHari.MALAM -> bulanDanBintang()
    }
    val warnaJauh = if (gelap) lerp(palet.bukitJauh, Color.Black, 0.35f) else palet.bukitJauh
    val tanah = waktu.warnaTanah(gelap)
    val jauh = bukitJauh()
    val dekat = bukitDekat()
    val dasarMasjid = Offset(size.width * 0.28f, size.height - 32.dp.toPx())
    val lampu = if (waktu == WaktuHari.MALAM) {
        Cahaya(dasarMasjid + Offset(0f, -5.dp.toPx()), 14.dp.toPx(), WarnaLampu, 0.4f)
    } else {
        null
    }

    return onDrawBehind {
        drawRect(langit)
        // Mode gelap: hanya langit yang diredupkan; matahari/bulan tetap bercahaya.
        if (gelap) drawRect(Color.Black.copy(alpha = 0.32f))
        benda(this, nafas.value, putar.value, kerlip.value)
        drawPath(jauh, warnaJauh)
        drawPath(dekat, tanah)
        masjid(dasarMasjid, tanah)
        if (lampu != null) pintuMenyala(dasarMasjid, lampu, redup = gelap)
    }
}

private class Palet(val langit: Array<Pair<Float, Color>>, val bukitJauh: Color)

private fun WaktuHari.palet(): Palet = when (this) {
    WaktuHari.PAGI -> Palet(
        langit = arrayOf(
            0f to Color(0xFF5FA8D3),
            0.55f to Color(0xFFA9D4E6),
            0.82f to Color(0xFFF7E0B5),
            1f to Color(0xFFF5C88C),
        ),
        bukitJauh = Color(0xFF5E9F87),
    )
    WaktuHari.SIANG -> Palet(
        langit = arrayOf(
            0f to Color(0xFF2B83C6),
            0.6f to Color(0xFF66B2E2),
            1f to Color(0xFFBFE4F3),
        ),
        bukitJauh = Color(0xFF3E8E70),
    )
    WaktuHari.PETANG -> Palet(
        langit = arrayOf(
            0f to Color(0xFF3B3768),
            0.45f to Color(0xFF8A5878),
            0.78f to Color(0xFFE5875A),
            1f to Color(0xFFF7B56E),
        ),
        bukitJauh = Color(0xFF5A3F5E),
    )
    WaktuHari.MALAM -> Palet(
        langit = arrayOf(
            0f to Color(0xFF0A1524),
            0.45f to Color(0xFF14304A),
            1f to Color(0xFF2C5C6B),
        ),
        bukitJauh = Color(0xFF1B4547),
    )
}

private val WarnaBulan = Color(0xFFF5ECD2)
private val WarnaLampu = Color(0xFFF6D58E)
private val DuaPi = (2 * PI).toFloat()

/** Cahaya lembut berbentuk lingkaran yang memudar ke tepi; gradasinya dibuat sekali. */
private class Cahaya(val pusat: Offset, val radius: Float, warna: Color, alpha: Float) {
    val brush = Brush.radialGradient(
        0f to warna.copy(alpha = alpha),
        1f to warna.copy(alpha = 0f),
        center = pusat,
        radius = radius,
    )
}

private fun DrawScope.cahaya(c: Cahaya, skala: Float = 1f) {
    scale(skala, pivot = c.pusat) { drawCircle(c.brush, radius = c.radius, center = c.pusat) }
}

private fun CacheDrawScope.matahariPagi(): Benda {
    val pusat = Offset(size.width * 0.78f, size.height - 78.dp.toPx())
    val luar = Cahaya(pusat, 96.dp.toPx(), Color(0xFFFFD98A), 0.35f)
    val dalam = Cahaya(pusat, 48.dp.toPx(), Color(0xFFFFEDB8), 0.8f)
    val r = 15.dp.toPx()
    return { nafas, _, _ ->
        val s = 1f + 0.05f * nafas
        cahaya(luar, s)
        cahaya(dalam, s)
        drawCircle(Color(0xFFFFF6D8), radius = r, center = pusat)
    }
}

private fun CacheDrawScope.matahariSiang(): Benda {
    val pusat = Offset(size.width * 0.78f, 32.dp.toPx())
    val luar = Cahaya(pusat, 110.dp.toPx(), Color(0xFFFFF4C2), 0.3f)
    val dalam = Cahaya(pusat, 56.dp.toPx(), Color(0xFFFFF8DA), 0.85f)
    val r = 17.dp.toPx()
    val pangkal = 24.dp.toPx()
    val panjang = 38.dp.toPx()
    val pendek = 31.dp.toPx()
    val tebal = 2.dp.toPx()
    val warnaSinar = Color(0xFFFFF8DA).copy(alpha = 0.7f)
    val arah = Array(12) { i ->
        val sudut = i * DuaPi / 12
        Offset(cos(sudut), sin(sudut))
    }
    return { nafas, putar, _ ->
        val s = 1f + 0.06f * nafas
        cahaya(luar, s)
        cahaya(dalam, s)
        // Sinar terik, berselang panjang-pendek, berputar sangat pelan.
        rotate(putar, pivot = pusat) {
            for (i in arah.indices) {
                drawLine(
                    warnaSinar,
                    start = pusat + arah[i] * pangkal,
                    end = pusat + arah[i] * (if (i % 2 == 0) panjang else pendek),
                    strokeWidth = tebal,
                    cap = StrokeCap.Round,
                )
            }
        }
        drawCircle(Color.White, radius = r, center = pusat)
    }
}

private fun CacheDrawScope.matahariPetang(): Benda {
    val pusat = Offset(size.width * 0.80f, size.height - 60.dp.toPx())
    val luar = Cahaya(pusat, 84.dp.toPx(), Color(0xFFF6A05A), 0.5f)
    val r = 22.dp.toPx()
    val bola = Brush.radialGradient(
        0f to Color(0xFFFFD08A),
        1f to Color(0xFFF08A4B),
        center = pusat,
        radius = r,
    )
    return { nafas, _, _ ->
        cahaya(luar, 1f + 0.04f * nafas)
        drawCircle(bola, radius = r, center = pusat)
    }
}

/** Posisi bintang (x terhadap lebar, y terhadap tinggi, jari-jari dp); dijauhkan dari bulan. */
private val Bintang = listOf(
    Triple(0.05f, 0.12f, 1.2f), Triple(0.12f, 0.40f, 0.9f), Triple(0.19f, 0.18f, 1.5f),
    Triple(0.27f, 0.46f, 1.0f), Triple(0.34f, 0.08f, 1.0f), Triple(0.41f, 0.30f, 1.4f),
    Triple(0.49f, 0.12f, 0.9f), Triple(0.55f, 0.44f, 1.1f), Triple(0.61f, 0.06f, 1.3f),
    Triple(0.93f, 0.10f, 1.0f), Triple(0.97f, 0.42f, 1.2f), Triple(0.88f, 0.50f, 0.9f),
    Triple(0.08f, 0.56f, 0.8f), Triple(0.45f, 0.54f, 0.8f), Triple(0.65f, 0.36f, 1.0f),
)

private fun CacheDrawScope.bulanDanBintang(): Benda {
    val pusat = Offset(size.width * 0.78f, 36.dp.toPx())
    val r = 14.dp.toPx()
    val sinar = Cahaya(pusat, 44.dp.toPx(), WarnaBulan, 0.22f)
    val sabit = Path().apply {
        op(
            Path().apply { addOval(Rect(pusat, r)) },
            Path().apply { addOval(Rect(pusat + Offset(r * 0.45f, -r * 0.25f), r * 0.92f)) },
            PathOperation.Difference,
        )
    }
    val titik = Array(Bintang.size) { Offset(size.width * Bintang[it].first, size.height * Bintang[it].second) }
    val jari = FloatArray(Bintang.size) { Bintang[it].third.dp.toPx() }
    return { nafas, _, kerlip ->
        for (i in titik.indices) {
            val fase = (i * 0.37f) % 1f
            val terang = 0.35f + 0.65f * (0.5f + 0.5f * sin(DuaPi * (kerlip + fase)))
            drawCircle(Color.White, radius = jari[i], center = titik[i], alpha = terang)
        }
        cahaya(sinar, 1f + 0.06f * nafas)
        drawPath(sabit, WarnaBulan)
    }
}

/** Bukit jauh: lebih tinggi dan bergelombang; menutupi separuh matahari petang. */
private fun CacheDrawScope.bukitJauh(): Path {
    val w = size.width
    val h = size.height
    fun y(naik: Float) = h - naik.dp.toPx()
    return Path().apply {
        moveTo(0f, y(40f))
        cubicTo(w * 0.12f, y(54f), w * 0.26f, y(58f), w * 0.40f, y(48f))
        cubicTo(w * 0.52f, y(40f), w * 0.62f, y(44f), w * 0.72f, y(54f))
        cubicTo(w * 0.82f, y(64f), w * 0.92f, y(60f), w, y(50f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
}

/** Bukit depan (warna tanah), tempat masjid berdiri. */
private fun CacheDrawScope.bukitDekat(): Path {
    val w = size.width
    val h = size.height
    fun y(naik: Float) = h - naik.dp.toPx()
    return Path().apply {
        moveTo(0f, y(26f))
        cubicTo(w * 0.15f, y(34f), w * 0.30f, y(36f), w * 0.45f, y(30f))
        cubicTo(w * 0.60f, y(24f), w * 0.78f, y(22f), w, y(30f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
}

/** Siluet masjid sederhana (kubah + dua menara) di bukit depan. */
private fun DrawScope.masjid(dasar: Offset, warna: Color) {
    fun d(v: Float) = v.dp.toPx()
    val cx = dasar.x
    val yb = dasar.y
    val bawah = size.height
    // Badan bangunan diteruskan sampai dasar ilustrasi agar menyatu dengan bukit.
    drawRect(warna, Offset(cx - d(13f), yb - d(10f)), Size(d(26f), bawah - yb + d(10f)))
    // Kubah + puncak.
    drawArc(
        warna,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - d(10f), yb - d(20f)),
        size = Size(d(20f), d(20f)),
    )
    drawLine(warna, Offset(cx, yb - d(19f)), Offset(cx, yb - d(26f)), strokeWidth = d(1.5f), cap = StrokeCap.Round)
    drawCircle(warna, radius = d(1.6f), center = Offset(cx, yb - d(27.5f)))
    // Dua menara.
    for (arah in intArrayOf(-1, 1)) {
        val mx = cx + arah * d(18f)
        drawRect(warna, Offset(mx - d(2.25f), yb - d(28f)), Size(d(4.5f), bawah - yb + d(28f)))
        drawArc(
            warna,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(mx - d(3.5f), yb - d(31.5f)),
            size = Size(d(7f), d(7f)),
        )
        drawLine(warna, Offset(mx, yb - d(31f)), Offset(mx, yb - d(36f)), strokeWidth = d(1.2f), cap = StrokeCap.Round)
    }
}

/** Malam: pintu masjid menyala hangat, supaya siluetnya tetap terbaca di langit gelap. */
private fun DrawScope.pintuMenyala(dasar: Offset, lampu: Cahaya, redup: Boolean) {
    fun d(v: Float) = v.dp.toPx()
    val alpha = if (redup) 0.75f else 1f
    cahaya(lampu)
    drawRect(WarnaLampu, Offset(dasar.x - d(2.5f), dasar.y - d(5.5f)), Size(d(5f), d(4.5f)), alpha = alpha)
    drawArc(
        WarnaLampu,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(dasar.x - d(2.5f), dasar.y - d(8f)),
        size = Size(d(5f), d(5f)),
        alpha = alpha,
    )
}

@Preview(widthDp = 360, name = "Pemandangan per waktu")
@Composable
private fun PratinjauPemandangan() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        WaktuHari.entries.forEach { w ->
            PemandanganWaktu(w, gelap = false, modifier = Modifier.fillMaxWidth().height(120.dp))
        }
    }
}
