package com.example.myapplication.data

import android.content.Context
import java.io.FileNotFoundException

/** Memuat konten dzikir yang dibundel di assets (offline). */
class DzikirRepository(private val context: Context) {
    private val cache = mutableMapOf<Kategori, DzikirDokumen?>()

    /** null jika dokumen kategori ini belum ditambahkan ke docs/. */
    @Synchronized
    fun load(kategori: Kategori): DzikirDokumen? = cache.getOrPut(kategori) {
        try {
            val json = context.assets.open(kategori.assetPath).bufferedReader().use { it.readText() }
            DzikirParser.parse(json)
        } catch (_: FileNotFoundException) {
            null
        }
    }
}
