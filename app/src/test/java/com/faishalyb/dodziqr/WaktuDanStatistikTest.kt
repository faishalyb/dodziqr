package com.faishalyb.dodziqr

import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.Sesi
import com.faishalyb.dodziqr.data.Statistik
import com.faishalyb.dodziqr.data.WaktuHari
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.SaranBacaan
import com.faishalyb.dodziqr.data.epochDay
import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.saranBacaan
import com.faishalyb.dodziqr.data.tebakShalatTerakhir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WaktuDanStatistikTest {
    @Test
    fun `pembagian waktu per jam`() {
        assertEquals(WaktuHari.MALAM, WaktuHari.dariJam(3))
        assertEquals(WaktuHari.PAGI, WaktuHari.dariJam(4))
        assertEquals(WaktuHari.PAGI, WaktuHari.dariJam(10))
        assertEquals(WaktuHari.SIANG, WaktuHari.dariJam(11))
        assertEquals(WaktuHari.PETANG, WaktuHari.dariJam(15))
        assertEquals(WaktuHari.MALAM, WaktuHari.dariJam(18))
        assertEquals(WaktuShalat.MAGHRIB, tebakShalatTerakhir(18))
        assertEquals(WaktuShalat.ISYA, tebakShalatTerakhir(1))
    }

    @Test
    fun `saran bacaan mengikuti jadwal shalat`() {
        // Shubuh 04.08, Terbit 05.27, Dzuhur 11.48, Ashar 15.14, Maghrib 18.02, Isya 19.18
        val j = JadwalHarian("2026-12-09", 248, 327, 708, 914, 1082, 1158)
        val setelah = { s: WaktuShalat -> SaranBacaan(Kategori.SETELAH_SHALAT, s) }
        assertEquals(setelah(WaktuShalat.ISYA), saranBacaan(j, 3 * 60))
        assertEquals(setelah(WaktuShalat.SHUBUH), saranBacaan(j, 248))
        assertEquals(setelah(WaktuShalat.SHUBUH), saranBacaan(j, 248 + 59))
        assertEquals(SaranBacaan(Kategori.PAGI), saranBacaan(j, 248 + 60))
        assertEquals(SaranBacaan(Kategori.PAGI), saranBacaan(j, 707))
        assertEquals(setelah(WaktuShalat.DZUHUR), saranBacaan(j, 708))
        assertEquals(setelah(WaktuShalat.DZUHUR), saranBacaan(j, 900))
        assertEquals(setelah(WaktuShalat.ASHAR), saranBacaan(j, 914 + 59))
        assertEquals(SaranBacaan(Kategori.PETANG), saranBacaan(j, 914 + 60))
        assertEquals(SaranBacaan(Kategori.PETANG), saranBacaan(j, 1081))
        assertEquals(setelah(WaktuShalat.MAGHRIB), saranBacaan(j, 1082))
        assertEquals(setelah(WaktuShalat.ISYA), saranBacaan(j, 1200))
        assertEquals("Dzikir Setelah Shalat Shubuh", setelah(WaktuShalat.SHUBUH).judul)
    }

    @Test
    fun `saran bacaan tanpa jadwal memakai perkiraan jam`() {
        assertEquals(SaranBacaan(Kategori.SETELAH_SHALAT, WaktuShalat.SHUBUH), saranBacaan(null, 4 * 60 + 30))
        assertEquals(SaranBacaan(Kategori.PAGI), saranBacaan(null, 5 * 60))
        assertEquals(SaranBacaan(Kategori.SETELAH_SHALAT, WaktuShalat.ASHAR), saranBacaan(null, 15 * 60 + 59))
        assertEquals(SaranBacaan(Kategori.PETANG), saranBacaan(null, 16 * 60))
    }

    @Test
    fun `epochDay cocok dengan kalender`() {
        assertEquals(0L, epochDay("1970-01-01"))
        assertEquals(1L, epochDay("2024-03-01") - epochDay("2024-02-29"))
        assertEquals(1L, epochDay("2027-01-01") - epochDay("2026-12-31"))
        assertEquals(20796L, epochDay("2026-12-09"))
    }

    private fun s(t: String, k: Kategori = Kategori.SETELAH_SHALAT, w: WaktuShalat? = WaktuShalat.ISYA) = Sesi(t, k, w)

    @Test
    fun `runtun tetap tersambung jika hari ini belum membaca`() {
        val sesi = listOf(s("2026-12-06"), s("2026-12-07"), s("2026-12-08"))
        val st = Statistik.hitung(sesi, "2026-12-09")
        assertEquals(3, st.runtunSaatIni)
        assertEquals(3, st.runtunTerbaik)
        assertEquals(0, Statistik.hitung(sesi, "2026-12-10").runtunSaatIni)
    }

    @Test
    fun `runtun terbaik dan pencapaian harian`() {
        val sesi = listOf(
            s("2026-11-01"), s("2026-11-02"), s("2026-11-03"), s("2026-11-04"),
            s("2026-12-01", Kategori.PAGI, null), s("2026-12-01", Kategori.PETANG, null),
        ) + WaktuShalat.entries.map { s("2026-12-09", w = it) }
        val st = Statistik.hitung(sesi, "2026-12-09")
        assertEquals(4, st.runtunTerbaik)
        assertEquals(1, st.runtunSaatIni)
        assertEquals(6, st.hariAktif)
        assertTrue(st.pernahPagiPetangSehari)
        assertTrue(st.pernahLimaShalatSehari)
        assertFalse(Statistik.hitung(sesi.take(4), "2026-12-09").pernahLimaShalatSehari)
    }

    @Test
    fun `sesi encode decode`() {
        val x = Sesi("2026-12-09", Kategori.PAGI, null)
        assertEquals(x, Sesi.decode(x.encode()))
        assertEquals(s("2026-12-09"), Sesi.decode(s("2026-12-09").encode()))
    }
}
