package com.faishalyb.dodziqr.data.pengingat

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.faishalyb.dodziqr.DodziqrApplication

/**
 * Menerima alarm pengingat (tampilkan notifikasi, lalu pasang alarm berikutnya) dan
 * siaran sistem yang membatalkan atau menggeser alarm: perangkat dinyalakan ulang,
 * aplikasi diperbarui, jam/zona waktu diubah, izin alarm tepat waktu diberikan.
 */
class PengingatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as DodziqrApplication
        val penjadwal = app.penjadwalPengingat
        if (intent.action != PenjadwalPengingat.AKSI_PENGINGAT) {
            penjadwal.jadwalkan()
            return
        }

        val sekarang = System.currentTimeMillis()
        val pengingat = PenjadwalPengingat.pengingatDari(intent)
        val pengaturan = app.pengingatRepository.pengaturan.value
        if (pengingat != null &&
            pengaturan.aktif &&
            pengingat.shalat in pengaturan.shalat &&
            !pengingat.kedaluwarsa(sekarang)
        ) {
            NotifikasiPengingat.tampilkan(context, pengingat, sekarang)
        }
        pengingat?.let { penjadwal.catatDipicu(it.waktuAlarm) }
        penjadwal.jadwalkan()
    }
}
