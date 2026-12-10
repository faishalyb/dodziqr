package com.faishalyb.dodziqr.data

import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pembagian waktu harian berdasarkan jam. Ini perkiraan sederhana — belum
 * memakai jadwal shalat sesuai lokasi.
 */
enum class WaktuHari(
    val nama: String,
    val rentang: String,
) {
    PAGI("Pagi", "04.00 – 10.59"),
    SIANG("Siang", "11.00 – 14.59"),
    PETANG("Petang", "15.00 – 17.59"),
    MALAM("Malam", "18.00 – 03.59");

    companion object {
        fun dariJam(jam: Int): WaktuHari = when (jam) {
            in 4..10 -> PAGI
            in 11..14 -> SIANG
            in 15..17 -> PETANG
            else -> MALAM
        }

        /**
         * Periode berdasarkan jadwal shalat: Pagi = Subuh–Dzuhur, Siang = Dzuhur–Ashar,
         * Petang = Ashar–Maghrib, Malam = Maghrib–Subuh. Tanpa jadwal, pakai perkiraan jam.
         */
        fun dari(jadwal: JadwalHarian?, menit: Int): WaktuHari = when {
            jadwal == null -> dariJam(menit / 60)
            menit < jadwal.subuh -> MALAM
            menit < jadwal.dzuhur -> PAGI
            menit < jadwal.ashar -> SIANG
            menit < jadwal.maghrib -> PETANG
            else -> MALAM
        }
    }
}

/** Rentang periode untuk ditampilkan, mis. "Subuh 04.08 – Dzuhur 11.48". */
fun WaktuHari.rentang(jadwal: JadwalHarian?): String {
    if (jadwal == null) return rentang
    return when (this) {
        WaktuHari.PAGI -> "Subuh ${formatMenit(jadwal.subuh)} – Dzuhur ${formatMenit(jadwal.dzuhur)}"
        WaktuHari.SIANG -> "Dzuhur ${formatMenit(jadwal.dzuhur)} – Ashar ${formatMenit(jadwal.ashar)}"
        WaktuHari.PETANG -> "Ashar ${formatMenit(jadwal.ashar)} – Maghrib ${formatMenit(jadwal.maghrib)}"
        WaktuHari.MALAM -> "Maghrib ${formatMenit(jadwal.maghrib)} – Subuh ${formatMenit(jadwal.subuh)}"
    }
}

/** Bacaan yang disarankan sekarang; [shalat] terisi bila sarannya dzikir setelah shalat. */
data class SaranBacaan(val kategori: Kategori, val shalat: WaktuShalat? = null) {
    /** Mis. "Dzikir Setelah Shalat Shubuh" atau "Dzikir Pagi". */
    val judul: String
        get() = if (shalat != null) "Dzikir Setelah Shalat ${shalat.nama}" else kategori.judul
}

/** Lama (menit) sejak masuk waktu Shubuh/Ashar yang masih disarankan dzikir setelah shalat. */
const val MENIT_DZIKIR_SETELAH_SHALAT = 60

/**
 * Saran bacaan mengikuti jadwal shalat:
 * - 1 jam pertama sejak masuk Shubuh -> dzikir setelah shalat Shubuh, sesudahnya (sampai Dzuhur) dzikir pagi
 * - 1 jam pertama sejak masuk Ashar -> dzikir setelah shalat Ashar, sesudahnya (sampai Maghrib) dzikir petang
 * - waktu lain -> dzikir setelah shalat terakhir (Dzuhur, Maghrib, Isya; sebelum Shubuh = Isya)
 * Tanpa jadwal, waktu masuk shalat diperkirakan per jam ([tebakShalatTerakhir]).
 */
fun saranBacaan(jadwal: JadwalHarian?, menit: Int): SaranBacaan {
    val shalat = tebakShalatTerakhir(jadwal, menit)
    val sejakMasuk = if (jadwal != null) {
        menit - jadwal.waktu(shalat)
    } else {
        when (shalat) {
            WaktuShalat.SHUBUH -> menit - 4 * 60
            WaktuShalat.ASHAR -> menit - 15 * 60
            else -> 0
        }
    }
    val lewat = sejakMasuk >= MENIT_DZIKIR_SETELAH_SHALAT
    return when {
        shalat == WaktuShalat.SHUBUH && lewat -> SaranBacaan(Kategori.PAGI)
        shalat == WaktuShalat.ASHAR && lewat -> SaranBacaan(Kategori.PETANG)
        else -> SaranBacaan(Kategori.SETELAH_SHALAT, shalat)
    }
}

/** Shalat terakhir yang waktunya sudah masuk; sebelum Subuh dianggap Isya. */
fun tebakShalatTerakhir(jadwal: JadwalHarian?, menit: Int): WaktuShalat =
    if (jadwal == null) {
        tebakShalatTerakhir(menit / 60)
    } else {
        WaktuShalat.entries.lastOrNull { menit >= jadwal.waktu(it) } ?: WaktuShalat.ISYA
    }

fun menitDariCalendar(cal: Calendar): Int = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

/** Tebakan awal shalat yang baru saja dikerjakan, bisa diganti pengguna. */
fun tebakShalatTerakhir(jam: Int): WaktuShalat = when (jam) {
    in 4..11 -> WaktuShalat.SHUBUH
    in 12..14 -> WaktuShalat.DZUHUR
    in 15..17 -> WaktuShalat.ASHAR
    18 -> WaktuShalat.MAGHRIB
    else -> WaktuShalat.ISYA
}

private val localeId = Locale("id", "ID")

fun formatTanggal(date: Date): String = SimpleDateFormat("EEEE, d MMMM yyyy", localeId).format(date)

fun formatJam(date: Date): String = SimpleDateFormat("HH.mm", localeId).format(date)

fun formatHariSingkat(date: Date): String = SimpleDateFormat("EEE", localeId).format(date)

/** Kunci tanggal lokal "yyyy-MM-dd". */
fun tanggalKey(cal: Calendar): String = "%04d-%02d-%02d".format(
    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
)

/** Jumlah hari sejak 1970-01-01 untuk tanggal "yyyy-MM-dd" (tanpa java.time, aman untuk minSdk 24). */
fun epochDay(tanggal: String): Long {
    val (y0, m, d) = tanggal.split("-").map { it.toLong() }
    // Algoritma days_from_civil (Howard Hinnant).
    val y = if (m <= 2) y0 - 1 else y0
    val era = (if (y >= 0) y else y - 399) / 400
    val yoe = y - era * 400
    val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097 + doe - 719468
}
