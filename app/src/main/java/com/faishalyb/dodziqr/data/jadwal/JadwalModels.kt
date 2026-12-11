package com.faishalyb.dodziqr.data.jadwal

import com.faishalyb.dodziqr.data.WaktuShalat

/** Jadwal satu hari. Semua waktu dalam menit sejak 00.00 waktu setempat. */
data class JadwalHarian(
    val tanggal: String,
    val subuh: Int,
    val terbit: Int,
    val dzuhur: Int,
    val ashar: Int,
    val maghrib: Int,
    val isya: Int,
) {
    /**
     * Urutan waktu wajar dalam satu hari. Bisa salah jika zona waktu perangkat
     * tidak sesuai lokasi (mis. perangkat WIB tapi lokasi di luar negeri).
     */
    val wajar: Boolean
        get() = listOf(subuh, terbit, dzuhur, ashar, maghrib, isya).zipWithNext().all { (a, b) -> a < b }

    fun waktu(s: WaktuShalat): Int = when (s) {
        WaktuShalat.SHUBUH -> subuh
        WaktuShalat.DZUHUR -> dzuhur
        WaktuShalat.ASHAR -> ashar
        WaktuShalat.MAGHRIB -> maghrib
        WaktuShalat.ISYA -> isya
    }
}

enum class SumberJadwal {
    /** Jadwal resmi Kemenag RI, diambil lewat MyQuran API (online, lalu disimpan). */
    KEMENAG,

    /** Dihitung di perangkat dari koordinat lokasi (offline). */
    HITUNGAN,
}

data class JadwalInfo(
    val hariIni: JadwalHarian,
    val besok: JadwalHarian?,
    val sumber: SumberJadwal,
    /** Nama lokasi untuk ditampilkan, mis. "Kota Jakarta". */
    val lokasi: String?,
)

/** Jadwal satu tanggal beserta nama lokasinya (jika diketahui). */
data class JadwalLokal(val jadwal: JadwalHarian, val lokasi: String?)

data class JadwalState(
    val info: JadwalInfo? = null,
    val memuat: Boolean = false,
    val izinLokasi: Boolean = false,
    /** Pengguna memilih kota sendiri (bukan otomatis dari GPS). */
    val kotaManual: Boolean = false,
)

/** Kab/kota dalam daftar MyQuran, mis. id "1301", nama "KOTA JAKARTA". */
data class KotaMyQuran(val id: String, val nama: String) {
    /** "KOTA JAKARTA" -> "Kota Jakarta", "KAB. BOGOR" -> "Kab. Bogor". */
    val namaTampil: String
        get() = nama.lowercase().split(" ").joinToString(" ") { w ->
            w.replaceFirstChar { it.titlecase() }
        }
}

data class Koordinat(val lat: Double, val lon: Double) {
    /** Jarak dalam km (haversine). */
    fun jarakKm(o: Koordinat): Double {
        val r = 6371.0
        val dLat = Math.toRadians(o.lat - lat)
        val dLon = Math.toRadians(o.lon - lon)
        val a = Math.sin(dLat / 2).let { it * it } +
            Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(o.lat)) * Math.sin(dLon / 2).let { it * it }
        return 2 * r * Math.asin(Math.sqrt(a))
    }
}

/** Nama wilayah dari Geocoder. */
data class Wilayah(val subAdminArea: String?, val locality: String?, val adminArea: String?)

/** Shalat berikutnya relatif terhadap [menit] hari ini; menit bisa > 1440 jika jatuh besok. */
data class ShalatBerikut(val shalat: WaktuShalat, val menit: Int, val sisaMenit: Int)

fun JadwalInfo.shalatBerikut(menitSekarang: Int): ShalatBerikut {
    val hari = WaktuShalat.entries.firstOrNull { hariIni.waktu(it) > menitSekarang }
    if (hari != null) {
        val m = hariIni.waktu(hari)
        return ShalatBerikut(hari, m, m - menitSekarang)
    }
    val subuhBesok = (besok ?: hariIni).subuh + 24 * 60
    return ShalatBerikut(WaktuShalat.SHUBUH, subuhBesok, subuhBesok - menitSekarang)
}

fun formatMenit(m: Int): String = "%02d.%02d".format((m / 60) % 24, m % 60)
