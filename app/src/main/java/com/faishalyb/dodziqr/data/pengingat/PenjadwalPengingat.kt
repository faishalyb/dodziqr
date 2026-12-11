package com.faishalyb.dodziqr.data.pengingat

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

/**
 * Memasang satu alarm untuk pengingat shalat terdekat. Saat alarm berbunyi,
 * [PengingatReceiver] menampilkan notifikasi lalu memanggil [jadwalkan] lagi untuk
 * shalat berikutnya. Dijadwalkan ulang juga saat jadwal/kota/pengaturan berubah,
 * setelah perangkat dinyalakan ulang, dan saat jam/zona waktu diubah.
 *
 * Alarm tepat waktu dipakai bila diizinkan (izin "Alarm & pengingat"); jika tidak,
 * alarm biasa dengan jendela [JENDELA_MENIT] yang bisa terlambat saat ponsel diam lama.
 */
class PenjadwalPengingat(
    private val context: Context,
    private val jadwalRepository: JadwalRepository,
    private val pengingatRepository: PengingatRepository,
) {
    private val alarm = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences("pengingat_alarm", Context.MODE_PRIVATE)

    private val _berikutnya = MutableStateFlow<PengingatShalat?>(null)

    /** Pengingat yang sedang terpasang; null jika mati atau belum ada jadwal. */
    val berikutnya: StateFlow<PengingatShalat?> = _berikutnya.asStateFlow()

    /** Android mengizinkan alarm tepat waktu (selalu ya di bawah Android 12). */
    fun bisaTepatWaktu(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()

    /** Catat alarm yang baru berbunyi agar pengingat itu tidak pernah dipasang lagi. */
    fun catatDipicu(waktuAlarm: Long) {
        // commit: proses receiver bisa dihentikan segera setelah onReceive selesai.
        prefs.edit().putLong(KEY_DIPICU, waktuAlarm).commit()
    }

    /** Pasang (atau batalkan) alarm untuk pengingat setelah [sekarang]. */
    @Synchronized
    fun jadwalkan(sekarang: Long = System.currentTimeMillis()): PengingatShalat? {
        val p = pengingatRepository.pengaturan.value
        // Alarm bisa berbunyi sedikit lebih awal; jangan pilih pengingat yang baru saja tampil.
        // Hanya dalam selisih 1 menit, agar jam yang dimundurkan pengguna tidak melewatkan pengingat.
        val dipicu = prefs.getLong(KEY_DIPICU, 0L)
        val mulai = if (dipicu >= sekarang && dipicu - sekarang < 60_000L) dipicu + 1 else sekarang
        val cal = Calendar.getInstance().apply { timeInMillis = mulai }
        val berikut = if (p.aktif) {
            pengingatShalatBerikutnya(jadwalRepository::jadwalOffline, cal, p.shalat)
        } else {
            null
        }

        if (berikut == null) {
            PendingIntent.getBroadcast(context, KODE, intentDasar(), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let {
                    alarm.cancel(it)
                    it.cancel()
                }
        } else {
            val pi = PendingIntent.getBroadcast(
                context,
                KODE,
                intentDasar().isiDengan(berikut),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            pasang(berikut.waktuAlarm, pi)
        }
        _berikutnya.value = berikut
        return berikut
    }

    private fun pasang(waktu: Long, pi: PendingIntent) {
        if (bisaTepatWaktu()) {
            try {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, waktu, pi)
                return
            } catch (_: SecurityException) {
                // Izin dicabut tepat di antara pengecekan dan pemasangan: pakai alarm biasa.
            }
        }
        alarm.setWindow(AlarmManager.RTC_WAKEUP, waktu, JENDELA_MENIT * 60_000L, pi)
    }

    private fun intentDasar() = Intent(context, PengingatReceiver::class.java).setAction(AKSI_PENGINGAT)

    companion object {
        const val AKSI_PENGINGAT = "com.faishalyb.dodziqr.action.PENGINGAT_SHALAT"
        private const val KODE = 1
        private const val JENDELA_MENIT = 10
        private const val KEY_DIPICU = "dipicu"

        private const val EXTRA_SHALAT = "shalat"
        private const val EXTRA_TANGGAL = "tanggal"
        private const val EXTRA_MENIT = "menit"
        private const val EXTRA_WAKTU_SHALAT = "waktu_shalat"
        private const val EXTRA_WAKTU_ALARM = "waktu_alarm"
        private const val EXTRA_JUMAT = "jumat"
        private const val EXTRA_LOKASI = "lokasi"

        private fun Intent.isiDengan(p: PengingatShalat): Intent = apply {
            putExtra(EXTRA_SHALAT, p.shalat.id)
            putExtra(EXTRA_TANGGAL, p.tanggal)
            putExtra(EXTRA_MENIT, p.menitShalat)
            putExtra(EXTRA_WAKTU_SHALAT, p.waktuShalat)
            putExtra(EXTRA_WAKTU_ALARM, p.waktuAlarm)
            putExtra(EXTRA_JUMAT, p.jumat)
            putExtra(EXTRA_LOKASI, p.lokasi)
        }

        fun pengingatDari(intent: Intent): PengingatShalat? {
            val shalat = intent.getStringExtra(EXTRA_SHALAT)?.let(WaktuShalat::fromId) ?: return null
            return PengingatShalat(
                shalat = shalat,
                tanggal = intent.getStringExtra(EXTRA_TANGGAL) ?: return null,
                menitShalat = intent.getIntExtra(EXTRA_MENIT, -1).takeIf { it >= 0 } ?: return null,
                waktuShalat = intent.getLongExtra(EXTRA_WAKTU_SHALAT, 0L).takeIf { it > 0 } ?: return null,
                waktuAlarm = intent.getLongExtra(EXTRA_WAKTU_ALARM, 0L),
                jumat = intent.getBooleanExtra(EXTRA_JUMAT, false),
                lokasi = intent.getStringExtra(EXTRA_LOKASI),
            )
        }
    }
}
