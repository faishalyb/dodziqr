package com.faishalyb.dodziqr.data.jadwal

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/**
 * Menghitung jadwal shalat di perangkat (offline) dengan parameter Kemenag RI:
 * sudut Subuh 20°, Isya 18°, Ashar mazhab Syafi'i.
 *
 * Koreksi menit (ihtiyat) dikalibrasi terhadap jadwal Kemenag dari MyQuran
 * untuk 6 kota (Banda Aceh, Medan, Jakarta, Surabaya, Makassar, Jayapura) pada
 * Juni & Desember 2026: selisihnya tetap, hanya ±1 menit karena pembulatan.
 * Koreksi dipilih ke sisi aman — awal waktu shalat tidak pernah lebih awal
 * dari Kemenag, dan waktu terbit tidak pernah lebih lambat.
 */
object KalkulatorJadwal {
    private val koreksi = PrayerAdjustments(
        /* fajr = */ 3,
        /* sunrise = */ -4,
        /* dhuhr = */ 4,
        /* asr = */ 3,
        /* maghrib = */ 4,
        /* isha = */ 3,
    )

    private fun parameter() = CalculationParameters(20.0, 18.0, CalculationMethod.OTHER).apply {
        madhab = Madhab.SHAFI
        adjustments = koreksi
    }

    /** [tanggal] "yyyy-MM-dd"; waktu dikembalikan dalam zona [zona]. */
    fun hitung(k: Koordinat, tanggal: String, zona: TimeZone = TimeZone.getDefault()): JadwalHarian {
        val (y, m, d) = tanggal.split("-").map { it.toInt() }
        val t = PrayerTimes(Coordinates(k.lat, k.lon), DateComponents(y, m, d), parameter())
        fun menit(date: Date): Int {
            val c = Calendar.getInstance(zona).apply { time = date }
            return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        }
        return JadwalHarian(
            tanggal = tanggal,
            subuh = menit(t.fajr),
            terbit = menit(t.sunrise),
            dzuhur = menit(t.dhuhr),
            ashar = menit(t.asr),
            maghrib = menit(t.maghrib),
            isya = menit(t.isha),
        )
    }
}
