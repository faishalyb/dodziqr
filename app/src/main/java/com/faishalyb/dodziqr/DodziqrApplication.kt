package com.faishalyb.dodziqr

import android.app.Application
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository

/** Wadah repository tunggal untuk seluruh aplikasi. */
class DodziqrApplication : Application() {
    val dzikirRepository by lazy { DzikirRepository(this) }
    val progressRepository by lazy { ProgressRepository(this) }
    val jadwalRepository by lazy { JadwalRepository(this) }
}
