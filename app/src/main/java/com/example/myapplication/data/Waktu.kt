package com.example.myapplication.data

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
    val emoji: String,
    val rentang: String,
    val ajakan: String,
    val saran: Kategori,
) {
    PAGI("Pagi", "🌅", "04.00 – 10.59", "Saatnya membaca dzikir pagi", Kategori.PAGI),
    SIANG("Siang", "☀️", "11.00 – 14.59", "Jangan lupa dzikir setelah shalat", Kategori.SETELAH_SHALAT),
    PETANG("Petang", "🌇", "15.00 – 17.59", "Saatnya membaca dzikir petang", Kategori.PETANG),
    MALAM("Malam", "🌙", "18.00 – 03.59", "Jangan lupa dzikir setelah shalat", Kategori.SETELAH_SHALAT);

    companion object {
        fun dariJam(jam: Int): WaktuHari = when (jam) {
            in 4..10 -> PAGI
            in 11..14 -> SIANG
            in 15..17 -> PETANG
            else -> MALAM
        }
    }
}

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
