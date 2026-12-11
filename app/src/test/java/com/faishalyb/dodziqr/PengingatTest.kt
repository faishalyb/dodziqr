package com.faishalyb.dodziqr

import com.faishalyb.dodziqr.data.WaktuShalat
import com.faishalyb.dodziqr.data.jadwal.JadwalHarian
import com.faishalyb.dodziqr.data.jadwal.JadwalLokal
import com.faishalyb.dodziqr.data.jadwal.MyQuranApi
import com.faishalyb.dodziqr.data.pengingat.pengingatShalatBerikutnya
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class PengingatTest {
    private val wib = TimeZone.getTimeZone("Asia/Jakarta")

    /** Jadwal Kemenag Kota Jakarta Desember 2026, direkam dari MyQuran API. */
    private val kemenagJakarta: Map<String, JadwalHarian> by lazy {
        MyQuranApi.parseBulanan(javaClass.getResource("/myquran-1301-2026-12.json")!!.readText())
            .associateBy { it.tanggal }
    }

    private val jadwalUntuk: (String) -> JadwalLokal? = { t -> kemenagJakarta[t]?.let { JadwalLokal(it, "Kota Jakarta") } }

    private fun waktu(tanggal: String, jam: Int, menit: Int): Calendar {
        val (y, m, d) = tanggal.split("-").map { it.toInt() }
        return Calendar.getInstance(wib).apply {
            clear()
            set(y, m - 1, d, jam, menit, 0)
        }
    }

    private fun berikut(sekarang: Calendar, aktif: Set<WaktuShalat> = WaktuShalat.entries.toSet()) =
        pengingatShalatBerikutnya(jadwalUntuk, sekarang, aktif)

    @Test
    fun `pengingat 10 menit sebelum shalat berikutnya`() {
        // Rabu 9 Des 2026: Ashar 15.14.
        val p = berikut(waktu("2026-12-09", 12, 0))!!
        assertEquals(WaktuShalat.ASHAR, p.shalat)
        assertEquals("2026-12-09", p.tanggal)
        assertEquals(15 * 60 + 14, p.menitShalat)
        assertEquals(waktu("2026-12-09", 15, 14).timeInMillis, p.waktuShalat)
        assertEquals(waktu("2026-12-09", 15, 4).timeInMillis, p.waktuAlarm)
        assertEquals("Kota Jakarta", p.lokasi)
    }

    @Test
    fun `pengingat yang sudah lewat dilewati`() {
        // 15.10: pengingat Ashar (15.04) sudah lewat walau Ashar belum masuk -> Maghrib 18.02.
        val p = berikut(waktu("2026-12-09", 15, 10))!!
        assertEquals(WaktuShalat.MAGHRIB, p.shalat)
        assertEquals(waktu("2026-12-09", 17, 52).timeInMillis, p.waktuAlarm)

        // Tepat di waktu alarm juga sudah dianggap lewat.
        assertEquals(WaktuShalat.MAGHRIB, berikut(waktu("2026-12-09", 15, 4))!!.shalat)
    }

    @Test
    fun `setelah Isya lanjut ke Shubuh besok`() {
        val p = berikut(waktu("2026-12-09", 21, 0))!!
        assertEquals(WaktuShalat.SHUBUH, p.shalat)
        assertEquals("2026-12-10", p.tanggal)
        assertEquals(waktu("2026-12-10", 3, 59).timeInMillis, p.waktuAlarm)
    }

    @Test
    fun `hanya shalat yang dipilih`() {
        val p = berikut(waktu("2026-12-09", 6, 0), setOf(WaktuShalat.MAGHRIB))!!
        assertEquals(WaktuShalat.MAGHRIB, p.shalat)
        assertEquals("2026-12-09", p.tanggal)

        // Maghrib hari ini sudah lewat -> Maghrib besok.
        assertEquals("2026-12-10", berikut(waktu("2026-12-09", 18, 30), setOf(WaktuShalat.MAGHRIB))!!.tanggal)

        assertNull(berikut(waktu("2026-12-09", 6, 0), emptySet()))
    }

    @Test
    fun `tanpa jadwal tidak ada pengingat`() {
        assertNull(pengingatShalatBerikutnya({ null }, waktu("2026-12-09", 6, 0), WaktuShalat.entries.toSet()))
        // Jadwal hari ini belum ada, besok ada -> pakai besok.
        val hanyaBesok: (String) -> JadwalLokal? = { t -> if (t == "2026-12-10") jadwalUntuk(t) else null }
        val p = pengingatShalatBerikutnya(hanyaBesok, waktu("2026-12-09", 6, 0), WaktuShalat.entries.toSet())!!
        assertEquals(WaktuShalat.SHUBUH, p.shalat)
        assertEquals("2026-12-10", p.tanggal)
    }

    @Test
    fun `Dzuhur hari Jumat disebut shalat Jumat`() {
        val jumat = berikut(waktu("2026-12-11", 9, 0))!!
        assertEquals(WaktuShalat.DZUHUR, jumat.shalat)
        assertTrue(jumat.jumat)
        assertEquals("10 menit lagi masuk waktu shalat Jumat", jumat.judul(jumat.waktuAlarm))
        assertEquals("Jumat pukul 11.49 · Kota Jakarta", jumat.keterangan)

        val kamis = berikut(waktu("2026-12-10", 9, 0))!!
        assertFalse(kamis.jumat)
        assertEquals("10 menit lagi masuk waktu Dzuhur", kamis.judul(kamis.waktuAlarm))
    }

    @Test
    fun `judul mengikuti waktu notifikasi muncul`() {
        val p = berikut(waktu("2026-12-09", 12, 0))!!
        assertEquals("10 menit lagi masuk waktu Ashar", p.judul(p.waktuAlarm))
        // Alarm terlambat 3 menit.
        assertEquals("7 menit lagi masuk waktu Ashar", p.judul(p.waktuAlarm + 3 * 60_000))
        assertEquals("Sudah masuk waktu Ashar", p.judul(p.waktuShalat + 60_000))
        assertEquals("Ashar pukul 15.14 · Kota Jakarta", p.keterangan)

        assertFalse(p.kedaluwarsa(p.waktuShalat + 15 * 60_000))
        assertTrue(p.kedaluwarsa(p.waktuShalat + 16 * 60_000))
        assertNotNull(p)
    }
}
