package com.example.myapplication

import com.example.myapplication.data.DzikirItem
import com.example.myapplication.data.DzikirParser
import com.example.myapplication.data.Kategori
import com.example.myapplication.data.SurahGroup
import com.example.myapplication.data.WaktuShalat
import com.example.myapplication.data.hitunganUntuk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DzikirParserTest {
    private fun load(k: Kategori) = DzikirParser.parse(File("src/main/assets/${k.assetPath}").readText())

    @Test
    fun `semua aset dzikir yang ada bisa dibaca`() {
        val ada = Kategori.entries.filter { File("src/main/assets/${it.assetPath}").exists() }
        assertTrue(Kategori.SETELAH_SHALAT in ada)
        ada.forEach { assertEquals(it.id, load(it).id) }
    }

    @Test
    fun `setelah shalat - struktur sesuai dokumen`() {
        val d = load(Kategori.SETELAH_SHALAT)
        val items = d.konten.filterIsInstance<DzikirItem>()
        assertEquals((1..8).toList(), items.map { it.nomor })
        assertEquals(listOf(WaktuShalat.MAGHRIB, WaktuShalat.SHUBUH), items[3].waktuShalat)
        assertEquals(listOf(33, 33, 33), items[5].bacaan.map { it.jumlah })
        assertEquals(4, d.konten.filterIsInstance<SurahGroup>().single().surah.size)
        // Teks Arab dibaca apa adanya dari JSON, termasuk harakat.
        assertEquals("أَسْتَغْفِرُ اللهَ", items[0].bacaan[0].arab)
    }

    @Test
    fun `bacaan khusus waktu hanya wajib untuk shalatnya`() {
        val d = load(Kategori.SETELAH_SHALAT)
        val dzuhur = d.hitunganUntuk(WaktuShalat.DZUHUR).map { it.key }
        val maghrib = d.hitunganUntuk(WaktuShalat.MAGHRIB).map { it.key }
        val shubuh = d.hitunganUntuk(WaktuShalat.SHUBUH).map { it.key }
        assertTrue("d4-0" !in dzuhur && "d8-0" !in dzuhur)
        assertTrue("d4-0" in maghrib && "d8-0" !in maghrib)
        assertTrue("d4-0" in shubuh && "d8-0" in shubuh)
    }
}
