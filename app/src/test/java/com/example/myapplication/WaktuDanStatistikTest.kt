package com.example.myapplication

import com.example.myapplication.data.Kategori
import com.example.myapplication.data.Sesi
import com.example.myapplication.data.Statistik
import com.example.myapplication.data.WaktuHari
import com.example.myapplication.data.WaktuShalat
import com.example.myapplication.data.epochDay
import com.example.myapplication.data.tebakShalatTerakhir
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
