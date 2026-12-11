package com.faishalyb.dodziqr.data.pengingat

import android.content.Context
import com.faishalyb.dodziqr.data.WaktuShalat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pengaturan pengingat shalat, disimpan lokal di SharedPreferences. */
class PengingatRepository(context: Context) {
    private val prefs = context.getSharedPreferences("pengingat", Context.MODE_PRIVATE)

    private val _pengaturan = MutableStateFlow(baca())
    val pengaturan: StateFlow<PengaturanPengingat> = _pengaturan.asStateFlow()

    fun setAktif(aktif: Boolean) = simpan(_pengaturan.value.copy(aktif = aktif))

    fun setShalat(shalat: WaktuShalat, aktif: Boolean) {
        val p = _pengaturan.value
        simpan(p.copy(shalat = if (aktif) p.shalat + shalat else p.shalat - shalat))
    }

    private fun simpan(p: PengaturanPengingat) {
        prefs.edit()
            .putBoolean(KEY_AKTIF, p.aktif)
            .putStringSet(KEY_SHALAT, p.shalat.map { it.id }.toSet())
            .apply()
        _pengaturan.value = p
    }

    private fun baca(): PengaturanPengingat {
        val bawaan = PengaturanPengingat()
        return PengaturanPengingat(
            aktif = prefs.getBoolean(KEY_AKTIF, bawaan.aktif),
            shalat = prefs.getStringSet(KEY_SHALAT, null)
                ?.mapNotNull(WaktuShalat::fromId)?.toSet()
                ?: bawaan.shalat,
        )
    }

    private companion object {
        const val KEY_AKTIF = "aktif"
        const val KEY_SHALAT = "shalat"
    }
}
