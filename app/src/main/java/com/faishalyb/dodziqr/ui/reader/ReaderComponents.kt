package com.faishalyb.dodziqr.ui.reader

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.Bacaan
import com.faishalyb.dodziqr.data.DzikirItem
import com.faishalyb.dodziqr.data.Hitungan
import com.faishalyb.dodziqr.data.Penjelasan
import com.faishalyb.dodziqr.data.Segmen
import com.faishalyb.dodziqr.data.Surah
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.hitungan
import com.faishalyb.dodziqr.ui.components.AngkaTetap
import com.faishalyb.dodziqr.ui.components.ArabicText
import com.faishalyb.dodziqr.ui.components.angkaTerlebar
import com.faishalyb.dodziqr.ui.components.HtmlText
import com.faishalyb.dodziqr.ui.components.BentukSedang
import com.faishalyb.dodziqr.ui.components.Kartu
import com.faishalyb.dodziqr.ui.components.Nada
import com.faishalyb.dodziqr.ui.components.Pil
import com.faishalyb.dodziqr.ui.theme.DzikirTheme
import com.faishalyb.dodziqr.ui.theme.angka
import androidx.compose.material.icons.filled.Check

/** State penghitung untuk satu sesi baca. */
class Penghitung(
    private val get: (String) -> Int,
    private val set: (String, Int) -> Unit,
) {
    fun nilai(h: Hitungan) = get(h.key)
    fun tambah(h: Hitungan): Boolean {
        val v = get(h.key)
        if (v >= h.target) return false
        set(h.key, v + 1)
        return v + 1 == h.target
    }
    fun reset(h: Hitungan) = set(h.key, 0)
}

@Composable
fun DzikirItemCard(
    item: DzikirItem,
    shalat: WaktuShalat?,
    ukuranArab: Int,
    penghitung: Penghitung,
) {
    val berlaku = item.berlakuUntuk(shalat)
    Kartu(padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    item.nomor.toString(),
                    style = MaterialTheme.typography.labelMedium.angka(),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (item.label != null) {
                Spacer(Modifier.width(12.dp))
                Text(
                    item.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (!berlaku && shalat != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Tidak dibaca setelah shalat ${shalat.nama} — boleh dilewati.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.alpha(if (berlaku) 1f else 0.5f)) {
            item.bacaan.forEachIndexed { i, b ->
                Spacer(Modifier.height(16.dp))
                BacaanBlock(b, b.hitungan(item.nomor, i), ukuranArab, penghitung)
            }
        }
        item.catatanHtml?.let {
            Spacer(Modifier.height(16.dp))
            CatatanBlock(it)
        }
    }
}

@Composable
private fun BacaanBlock(b: Bacaan, h: Hitungan, ukuranArab: Int, penghitung: Penghitung) {
    val haptic = LocalHapticFeedback.current
    ArabBox(
        text = b.arab,
        ukuranArab = ukuranArab,
        basmalah = b.basmalah,
        onTap = { if (penghitung.tambah(h)) haptic.performHapticFeedback(HapticFeedbackType.LongPress) },
    )
    b.terjemah?.let {
        Spacer(Modifier.height(12.dp))
        Text(
            it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
        )
    }
    Spacer(Modifier.height(12.dp))
    CounterRow(keterangan = b.keteranganJumlah, h = h, penghitung = penghitung, adaJumlah = b.jumlah != null)
}

@Composable
private fun ArabBox(text: String, ukuranArab: Int, onTap: () -> Unit, basmalah: String? = null) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(BentukSedang)
            .background(DzikirTheme.colors.arabBackground)
            .clickable(onClick = onTap)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        basmalah?.let { ArabicText(it, ukuranArab, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
        ArabicText(text, ukuranArab, Modifier.fillMaxWidth())
    }
}

@Composable
fun SurahCard(surah: Surah, index: Int, ukuranArab: Int, penghitung: Penghitung) {
    val h = surah.hitungan(index)
    val haptic = LocalHapticFeedback.current
    Kartu(padding = 16.dp) {
        Text(surah.judul, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(BentukSedang)
                .background(DzikirTheme.colors.arabBackground)
                .clickable { if (penghitung.tambah(h)) haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            surah.basmalah?.let {
                ArabicText(it, ukuranArab, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            ArabicText(surah.arab, ukuranArab, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(12.dp))
        CounterRow(
            keterangan = surah.jumlah?.let { "${it}x" },
            h = h,
            penghitung = penghitung,
            adaJumlah = surah.jumlah != null,
        )
    }
}

/** Keterangan jumlah lebih panjang dari ini dipindah ke baris sendiri di atas tombol. */
private const val PANJANG_KETERANGAN_SEBARIS = 18

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CounterRow(keterangan: String?, h: Hitungan, penghitung: Penghitung, adaJumlah: Boolean) {
    val haptic = LocalHapticFeedback.current
    val nilai = penghitung.nilai(h)
    val selesai = nilai >= h.target
    val scale by animateFloatAsState(
        if (selesai) 1.06f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "counterScale",
    )

    // Keterangan panjang dari dokumen (mis. "Dibaca 1x atau 10x, dan boleh juga …") tampil utuh
    // di baris sendiri; yang pendek tetap sebaris dengan tombol hitungan.
    val keteranganPanjang = keterangan != null && keterangan.length > PANJANG_KETERANGAN_SEBARIS
    if (keteranganPanjang) {
        Pil(keterangan!!, nada = Nada.EMAS, maxLines = Int.MAX_VALUE)
        Spacer(Modifier.height(8.dp))
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (keteranganPanjang) Arrangement.End else Arrangement.SpaceBetween,
    ) {
        if (keterangan != null && !keteranganPanjang) {
            Pil(keterangan, Modifier.weight(1f, fill = false), nada = Nada.EMAS)
        }
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .scale(scale)
                .heightIn(min = 48.dp)
                .clip(BentukSedang)
                .background(
                    if (selesai) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                )
                .combinedClickable(
                    onClick = {
                        if (penghitung.tambah(h)) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (!selesai) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onLongClick = {
                        penghitung.reset(h)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onClickLabel = "Tambah hitungan",
                    onLongClickLabel = "Ulangi hitungan",
                )
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val warna = if (selesai) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer
            if (!adaJumlah || h.target == 1) {
                if (selesai) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = warna, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    if (selesai) "Sudah dibaca" else "Tandai dibaca",
                    style = MaterialTheme.typography.labelLarge,
                    color = warna,
                )
            } else {
                if (selesai) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = warna, modifier = Modifier.size(20.dp))
                } else {
                    CircularProgressIndicator(
                        progress = { nilai.toFloat() / h.target },
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 3.dp,
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surface,
                        gapSize = 0.dp,
                    )
                }
                Spacer(Modifier.width(12.dp))
                AngkaTetap(
                    teks = "$nilai / ${h.target}",
                    terlebar = "${angkaTerlebar(h.target.toString().length)} / ${h.target}",
                    style = MaterialTheme.typography.labelLarge.angka(),
                    color = warna,
                )
            }
        }
    }
}

@Composable
fun CatatanBlock(html: String, judul: String = "Takhrij & keterangan") {
    var terbuka by rememberSaveable(html) { mutableStateOf(false) }
    val rotasi by animateFloatAsState(if (terbuka) 180f else 0f, label = "panah")
    Column(
        Modifier
            .fillMaxWidth()
            .clip(BentukSedang)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, BentukSedang)
            .clickable { terbuka = !terbuka }
            .padding(12.dp)
            .animateContentSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                judul,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = if (terbuka) "Tutup" else "Buka",
                modifier = Modifier.rotate(rotasi),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(4.dp))
        HtmlText(
            html,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (terbuka) Int.MAX_VALUE else 2,
        )
    }
}

@Composable
fun PenjelasanCard(p: Penjelasan, ukuranArab: Int) {
    Kartu(padding = 16.dp) {
        Text(
            "Keterangan",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.tertiary,
        )
        p.segmen.forEach { s ->
            Spacer(Modifier.height(8.dp))
            when (s) {
                is Segmen.Teks -> HtmlText(s.html, style = MaterialTheme.typography.bodySmall)
                // Teks Arab di penjelasan sedikit lebih kecil dari bacaan utama.
                is Segmen.Arab -> ArabicText(s.teks, (ukuranArab * 0.8f).toInt(), Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun ParagrafText(html: String) {
    HtmlText(
        html,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 8.dp),
    )
}

