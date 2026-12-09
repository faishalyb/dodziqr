package com.example.myapplication.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import com.example.myapplication.ui.theme.ARABIC_SIZE_DEFAULT
import com.example.myapplication.ui.theme.ARABIC_SIZE_MAX
import com.example.myapplication.ui.theme.ARABIC_SIZE_MIN

/** Satu sesi dzikir yang diselesaikan. */
data class Sesi(val tanggal: String, val kategori: Kategori, val shalat: WaktuShalat?) {
    fun encode() = "$tanggal|${kategori.id}|${shalat?.id ?: "-"}"

    companion object {
        fun decode(s: String): Sesi? {
            val p = s.split("|")
            if (p.size != 3) return null
            val kategori = Kategori.fromId(p[1]) ?: return null
            return Sesi(p[0], kategori, WaktuShalat.fromId(p[2]))
        }
    }
}

/** Riwayat sesi & pengaturan, disimpan lokal di SharedPreferences. */
class ProgressRepository(context: Context) {
    private val prefs = context.getSharedPreferences("dodziqr", Context.MODE_PRIVATE)

    private val _sesi = MutableStateFlow(readSesi())
    val sesi: StateFlow<List<Sesi>> = _sesi.asStateFlow()

    private val _ukuranArab = MutableStateFlow(
        prefs.getInt(KEY_ARAB_SIZE, ARABIC_SIZE_DEFAULT).coerceIn(ARABIC_SIZE_MIN, ARABIC_SIZE_MAX),
    )
    val ukuranArab: StateFlow<Int> = _ukuranArab.asStateFlow()

    /** Catat sesi hari ini. Sesi yang sama di hari yang sama hanya dihitung sekali. */
    fun catat(kategori: Kategori, shalat: WaktuShalat?, now: Calendar = Calendar.getInstance()) {
        val baru = Sesi(tanggalKey(now), kategori, if (kategori == Kategori.SETELAH_SHALAT) shalat else null)
        val set = prefs.getStringSet(KEY_SESI, emptySet()).orEmpty() + baru.encode()
        prefs.edit().putStringSet(KEY_SESI, set).apply()
        _sesi.value = decodeAll(set)
    }

    fun setUkuranArab(sp: Int) {
        val v = sp.coerceIn(ARABIC_SIZE_MIN, ARABIC_SIZE_MAX)
        prefs.edit().putInt(KEY_ARAB_SIZE, v).apply()
        _ukuranArab.value = v
    }

    private fun readSesi() = decodeAll(prefs.getStringSet(KEY_SESI, emptySet()).orEmpty())

    private fun decodeAll(set: Set<String>) = set.mapNotNull(Sesi::decode).sortedBy { it.tanggal }

    private companion object {
        const val KEY_SESI = "sesi"
        const val KEY_ARAB_SIZE = "ukuran_arab"
    }
}
