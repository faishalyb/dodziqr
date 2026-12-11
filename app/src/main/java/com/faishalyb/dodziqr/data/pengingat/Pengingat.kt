package com.faishalyb.dodziqr.data.pengingat

import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalLokal
import com.faishalyb.dodziqr.data.jadwal.formatMenit
import com.faishalyb.dodziqr.data.tanggalKey
import java.util.Calendar

/** Pengingat dikirim sekian menit sebelum masuk waktu shalat. */
const val MENIT_SEBELUM_SHALAT = 10

/** Pengingat yang sudah lewat lebih dari ini sejak masuk waktu tidak ditampilkan lagi. */
const val MENIT_KEDALUWARSA = 15

/** Pilihan pengguna. Mati secara default; begitu dinyalakan, kelima shalat aktif. */
data class PengaturanPengingat(
    val aktif: Boolean = false,
    val shalat: Set<WaktuShalat> = WaktuShalat.entries.toSet(),
)

/** Satu pengingat shalat yang dijadwalkan. Waktu dalam epoch millis. */
data class PengingatShalat(
    val shalat: WaktuShalat,
    val tanggal: String,
    /** Menit sejak 00.00 saat masuk waktu shalat, untuk ditampilkan. */
    val menitShalat: Int,
    val waktuShalat: Long,
    val waktuAlarm: Long,
    /** Dzuhur di hari Jumat. */
    val jumat: Boolean,
    val lokasi: String?,
) {
    /** "Ashar", atau "shalat Jumat" untuk Dzuhur di hari Jumat. */
    val namaWaktu: String
        get() = if (shalat == WaktuShalat.DZUHUR && jumat) "shalat Jumat" else shalat.nama

    /** Mis. "10 menit lagi masuk waktu Ashar"; dihitung saat notifikasi muncul. */
    fun judul(sekarang: Long): String {
        val sisa = sisaMenit(sekarang)
        return if (sisa > 0) "$sisa menit lagi masuk waktu $namaWaktu" else "Sudah masuk waktu $namaWaktu"
    }

    /** Mis. "Ashar pukul 15.12 · Kota Bandung". */
    val keterangan: String
        get() {
            val nama = if (shalat == WaktuShalat.DZUHUR && jumat) "Jumat" else shalat.nama
            return listOfNotNull("$nama pukul ${formatMenit(menitShalat)}", lokasi).joinToString(" · ")
        }

    /** Menit tersisa sampai masuk waktu, dibulatkan ke atas (0 jika sudah masuk). */
    fun sisaMenit(sekarang: Long): Int =
        if (sekarang >= waktuShalat) 0 else ((waktuShalat - sekarang + 59_999) / 60_000).toInt()

    /** Sudah terlalu lama lewat (mis. alarm sangat terlambat) — tidak perlu ditampilkan. */
    fun kedaluwarsa(sekarang: Long): Boolean = sekarang > waktuShalat + MENIT_KEDALUWARSA * 60_000L
}

/**
 * Pengingat shalat terdekat setelah [sekarang], dari shalat yang aktif. Pengingat yang
 * waktunya sudah lewat (mis. aplikasi dibuka 5 menit sebelum Ashar) dilewati dan diganti
 * shalat berikutnya. Mencari sampai [jumlahHari] ke depan; null jika tidak ada jadwal.
 */
fun pengingatShalatBerikutnya(
    jadwalUntuk: (String) -> JadwalLokal?,
    sekarang: Calendar,
    shalatAktif: Set<WaktuShalat>,
    menitSebelum: Int = MENIT_SEBELUM_SHALAT,
    jumlahHari: Int = 3,
): PengingatShalat? {
    if (shalatAktif.isEmpty()) return null
    val now = sekarang.timeInMillis
    for (d in 0 until jumlahHari) {
        val hari = (sekarang.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, d)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tanggal = tanggalKey(hari)
        val lokal = jadwalUntuk(tanggal) ?: continue
        for (s in WaktuShalat.entries) {
            if (s !in shalatAktif) continue
            val menit = lokal.jadwal.waktu(s)
            val waktu = (hari.clone() as Calendar).apply { add(Calendar.MINUTE, menit) }.timeInMillis
            val alarm = waktu - menitSebelum * 60_000L
            if (alarm > now) {
                return PengingatShalat(
                    shalat = s,
                    tanggal = tanggal,
                    menitShalat = menit,
                    waktuShalat = waktu,
                    waktuAlarm = alarm,
                    jumat = hari.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY,
                    lokasi = lokal.lokasi,
                )
            }
        }
    }
    return null
}
