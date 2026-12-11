package com.faishalyb.dodziqr

import android.app.Application
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import com.faishalyb.dodziqr.data.pengingat.NotifikasiPengingat
import com.faishalyb.dodziqr.data.pengingat.PengingatRepository
import com.faishalyb.dodziqr.data.pengingat.PenjadwalPengingat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** Wadah repository tunggal untuk seluruh aplikasi. */
class DodziqrApplication : Application() {
    val dzikirRepository by lazy { DzikirRepository(this) }
    val progressRepository by lazy { ProgressRepository(this) }
    val jadwalRepository by lazy { JadwalRepository(this) }
    val pengingatRepository by lazy { PengingatRepository(this) }
    val penjadwalPengingat by lazy { PenjadwalPengingat(this, jadwalRepository, pengingatRepository) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        NotifikasiPengingat.buatChannel(this)
        // Pasang ulang pengingat setiap kali jadwal (kota/lokasi/bulan) atau pengaturannya berubah.
        scope.launch {
            combine(
                jadwalRepository.state.map { it.info }.distinctUntilChanged(),
                pengingatRepository.pengaturan,
            ) { _, _ -> }.collect { penjadwalPengingat.jadwalkan() }
        }
    }
}
