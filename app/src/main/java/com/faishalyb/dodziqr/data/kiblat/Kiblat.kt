package com.faishalyb.dodziqr.data.kiblat

import com.faishalyb.dodziqr.data.jadwal.Koordinat
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Koordinat Ka'bah, Masjidil Haram, Makkah. */
val KAABAH = Koordinat(21.422487, 39.826206)

/**
 * Arah kiblat dalam derajat dari utara sejati (0–360, searah jarum jam),
 * yaitu arah awal lingkaran besar (great circle) dari [dari] ke Ka'bah.
 */
fun arahKiblat(dari: Koordinat): Double {
    val lat1 = Math.toRadians(dari.lat)
    val lat2 = Math.toRadians(KAABAH.lat)
    val dLon = Math.toRadians(KAABAH.lon - dari.lon)
    val y = sin(dLon) * cos(lat2)
    val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
    return normalDerajat(Math.toDegrees(atan2(y, x)))
}

/** Jarak ke Ka'bah dalam km. */
fun jarakKeKaabah(dari: Koordinat): Double = dari.jarakKm(KAABAH)

/** Sudut ke rentang 0 sampai <360. */
fun normalDerajat(d: Double): Double = ((d % 360) + 360) % 360

/**
 * Selisih terpendek dari [dari] ke [ke] dalam derajat, -180..180.
 * Positif = putar ke kanan (searah jarum jam).
 */
fun selisihSudut(dari: Double, ke: Double): Double {
    val s = normalDerajat(ke - dari)
    return if (s > 180) s - 360 else s
}
