package com.faishalyb.dodziqr

import com.faishalyb.dodziqr.data.WaktuHari
import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.jadwal.JadwalInfo
import com.faishalyb.dodziqr.data.jadwal.KalkulatorJadwal
import com.faishalyb.dodziqr.data.jadwal.Koordinat
import com.faishalyb.dodziqr.data.jadwal.KotaMyQuran
import com.faishalyb.dodziqr.data.jadwal.MyQuranApi
import com.faishalyb.dodziqr.data.jadwal.PencocokKota
import com.faishalyb.dodziqr.data.jadwal.SumberJadwal
import com.faishalyb.dodziqr.data.jadwal.Wilayah
import com.faishalyb.dodziqr.data.jadwal.shalatBerikut
import com.faishalyb.dodziqr.data.tebakShalatTerakhir
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class JadwalTest {
    /** Jadwal Kemenag Kota Jakarta Desember 2026, direkam dari MyQuran API. */
    private val kemenagJakarta: List<JadwalHarian> by lazy {
        MyQuranApi.parseBulanan(javaClass.getResource("/myquran-1301-2026-12.json")!!.readText())
    }

    @Test
    fun `parse jadwal bulanan MyQuran`() {
        assertEquals(31, kemenagJakarta.size)
        val h = kemenagJakarta.first { it.tanggal == "2026-12-09" }
        assertEquals(4 * 60 + 8, h.subuh)
        assertEquals(18 * 60 + 2, h.maghrib)
        assertEquals(kemenagJakarta, MyQuranApi.decodeCache(MyQuranApi.encodeCache(kemenagJakarta)))
    }

    @Test
    fun `hitungan offline mendekati Kemenag dan selalu di sisi aman`() {
        val jakarta = Koordinat(-6.2088, 106.8456)
        val wib = TimeZone.getTimeZone("Asia/Jakarta")
        for (k in kemenagJakarta) {
            val h = KalkulatorJadwal.hitung(jakarta, k.tanggal, wib)
            for (s in WaktuShalat.entries) {
                val selisih = h.waktu(s) - k.waktu(s)
                assertTrue("${k.tanggal} $s selisih $selisih", selisih in 0..1)
            }
            val terbit = h.terbit - k.terbit
            assertTrue("${k.tanggal} terbit selisih $terbit", terbit in -1..0)
        }
    }

    private val daftar = listOf(
        "1301" to "KOTA JAKARTA", "1204" to "KAB. BOGOR", "1222" to "KOTA BOGOR",
        "1107" to "KOTA TANGERANG", "1108" to "KOTA TANGERANG SELATAN", "1302" to "KAB. KEPULAUAN SERIBU",
    ).map { KotaMyQuran(it.first, it.second) }

    private fun cocok(sub: String?, loc: String? = null) = PencocokKota.cocokkan(Wilayah(sub, loc, null), daftar)?.nama

    @Test
    fun `cocokkan nama wilayah Geocoder dengan daftar MyQuran`() {
        assertEquals("KOTA JAKARTA", cocok("Kota Jakarta Pusat"))
        assertEquals("KOTA JAKARTA", cocok("Kota Administrasi Jakarta Selatan"))
        assertEquals("KAB. BOGOR", cocok("Kabupaten Bogor"))
        assertEquals("KOTA BOGOR", cocok("Kota Bogor"))
        assertEquals("KOTA BOGOR", cocok("Bogor"))
        assertEquals("KOTA TANGERANG SELATAN", cocok("Kota Tangerang Selatan"))
        assertEquals("KAB. KEPULAUAN SERIBU", cocok("Kabupaten Administrasi Kepulauan Seribu"))
        assertEquals("KOTA BOGOR", cocok(null, "Kota Bogor"))
        assertNull(cocok("Santa Clara County", "Mountain View"))
        assertEquals("Kab. Kepulauan Seribu", daftar.last().namaTampil)
    }

    private val j = JadwalHarian("2026-12-09", 248, 327, 708, 914, 1082, 1158)

    @Test
    fun `periode dan tebakan shalat mengikuti jadwal`() {
        assertEquals(WaktuHari.MALAM, WaktuHari.dari(j, 247))
        assertEquals(WaktuHari.PAGI, WaktuHari.dari(j, 248))
        assertEquals(WaktuHari.SIANG, WaktuHari.dari(j, 708))
        assertEquals(WaktuHari.PETANG, WaktuHari.dari(j, 914))
        assertEquals(WaktuHari.MALAM, WaktuHari.dari(j, 1082))
        assertEquals(WaktuShalat.ISYA, tebakShalatTerakhir(j, 100))
        assertEquals(WaktuShalat.SHUBUH, tebakShalatTerakhir(j, 600))
        assertEquals(WaktuShalat.MAGHRIB, tebakShalatTerakhir(j, 1100))
        assertEquals(WaktuShalat.ISYA, tebakShalatTerakhir(j, 1300))
    }

    @Test
    fun `shalat berikutnya termasuk lewat tengah malam`() {
        val besok = j.copy(tanggal = "2026-12-10", subuh = 249)
        val info = JadwalInfo(j, besok, SumberJadwal.KEMENAG, "Kota Jakarta")
        info.shalatBerikut(900).let {
            assertEquals(WaktuShalat.ASHAR, it.shalat)
            assertEquals(14, it.sisaMenit)
        }
        info.shalatBerikut(1200).let {
            assertEquals(WaktuShalat.SHUBUH, it.shalat)
            assertEquals(249 + 1440 - 1200, it.sisaMenit)
        }
    }

    @Test
    fun `jadwal tidak wajar jika zona waktu tidak cocok dengan lokasi`() {
        val wib = TimeZone.getTimeZone("Asia/Jakarta")
        assertTrue(KalkulatorJadwal.hitung(Koordinat(-6.2088, 106.8456), "2026-12-09", wib).wajar)
        // Mountain View (AS) dihitung dengan jam WIB -> urutan waktu kacau.
        assertTrue(!KalkulatorJadwal.hitung(Koordinat(37.42, -122.08), "2026-12-09", wib).wajar)
    }

    @Test
    fun `jarak koordinat`() {
        val d = Koordinat(-6.2088, 106.8456).jarakKm(Koordinat(-6.5950, 106.8166))
        assertTrue("$d", d in 40.0..46.0)
    }
}
