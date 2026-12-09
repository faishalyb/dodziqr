package com.example.myapplication.data

/** Kategori bacaan. File JSON-nya dihasilkan oleh tools/extract_dzikir.py dari docs/. */
enum class Kategori(
    val id: String,
    val judul: String,
    val deskripsi: String,
    val emoji: String,
) {
    SETELAH_SHALAT("setelah-shalat", "Setelah Shalat", "Dzikir sesudah shalat fardhu", "🕌"),
    PAGI("pagi", "Dzikir Pagi", "Dibaca di waktu pagi", "🌅"),
    PETANG("petang", "Dzikir Petang", "Dibaca di waktu petang", "🌇");

    val assetPath: String get() = "dzikir/$id.json"

    companion object {
        fun fromId(id: String): Kategori? = entries.firstOrNull { it.id == id }
    }
}

enum class WaktuShalat(val id: String, val nama: String) {
    SHUBUH("shubuh", "Shubuh"),
    DZUHUR("dzuhur", "Dzuhur"),
    ASHAR("ashar", "Ashar"),
    MAGHRIB("maghrib", "Maghrib"),
    ISYA("isya", "Isya");

    companion object {
        fun fromId(id: String): WaktuShalat? = entries.firstOrNull { it.id == id }
    }
}

data class DzikirDokumen(
    val id: String,
    val judul: String,
    val sumber: String?,
    val konten: List<Konten>,
)

sealed interface Konten

data class DzikirItem(
    val nomor: Int,
    val label: String?,
    /** Kosong = dibaca setelah semua shalat. */
    val waktuShalat: List<WaktuShalat>,
    val bacaan: List<Bacaan>,
    val catatanHtml: String?,
) : Konten {
    fun berlakuUntuk(shalat: WaktuShalat?): Boolean =
        waktuShalat.isEmpty() || shalat == null || shalat in waktuShalat
}

data class Bacaan(
    val arab: String,
    val terjemah: String?,
    /** null jika dokumen tidak menyebut jumlah bacaan. */
    val jumlah: Int?,
    val keteranganJumlah: String?,
)

data class Penjelasan(val segmen: List<Segmen>) : Konten

sealed interface Segmen {
    data class Teks(val html: String) : Segmen
    data class Arab(val teks: String) : Segmen
}

data class Paragraf(val html: String) : Konten

data class SurahGroup(
    val petunjukHtml: String?,
    val catatanHtml: String?,
    val surah: List<Surah>,
) : Konten

data class Surah(
    val judul: String,
    val basmalah: String?,
    val arab: String,
    val jumlah: Int?,
)

/** Satu bacaan yang punya penghitung di layar baca. */
data class Hitungan(
    val key: String,
    /** Target hitungan; bacaan tanpa jumlah di dokumen cukup ditandai sekali. */
    val target: Int,
)

fun Bacaan.hitungan(nomor: Int, index: Int) = Hitungan("d$nomor-$index", jumlah ?: 1)

fun Surah.hitungan(index: Int) = Hitungan("s$index", jumlah ?: 1)

/** Semua penghitung yang wajib diselesaikan untuk shalat [shalat]. */
fun DzikirDokumen.hitunganUntuk(shalat: WaktuShalat?): List<Hitungan> = buildList {
    for (k in konten) {
        when (k) {
            is DzikirItem -> if (k.berlakuUntuk(shalat)) {
                k.bacaan.forEachIndexed { i, b -> add(b.hitungan(k.nomor, i)) }
            }
            is SurahGroup -> k.surah.forEachIndexed { i, s -> add(s.hitungan(i)) }
            else -> Unit
        }
    }
}

val DzikirDokumen.jumlahDzikir: Int get() = konten.count { it is DzikirItem }
val DzikirDokumen.jumlahSurah: Int get() = konten.filterIsInstance<SurahGroup>().sumOf { it.surah.size }
val DzikirDokumen.punyaBacaanKhususShalat: Boolean
    get() = konten.any { it is DzikirItem && it.waktuShalat.isNotEmpty() }
