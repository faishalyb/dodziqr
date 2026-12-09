package com.faishalyb.dodziqr.data.jadwal

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Klien MyQuran API v2 (https://api.myquran.com) — jadwal shalat Kemenag per
 * kab/kota. Hanya ID kota yang dikirim, bukan koordinat pengguna.
 */
class MyQuranApi(private val baseUrl: String = "https://api.myquran.com/v2/sholat") {

    fun semuaKota(): List<KotaMyQuran> = parseKota(get("$baseUrl/kota/semua"))

    fun jadwalBulanan(idKota: String, tahun: Int, bulan: Int): List<JadwalHarian> =
        parseBulanan(get("$baseUrl/jadwal/$idKota/$tahun/${"%02d".format(bulan)}"))

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", "Dodziqr-Android")
            val code = conn.responseCode
            if (code !in 200..299) throw java.io.IOException("HTTP $code")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        fun parseKota(json: String): List<KotaMyQuran> {
            val root = JSONObject(json)
            if (!root.optBoolean("status")) return emptyList()
            val arr = root.getJSONArray("data")
            return List(arr.length()) {
                val o = arr.getJSONObject(it)
                KotaMyQuran(o.getString("id"), o.getString("lokasi"))
            }
        }

        fun parseBulanan(json: String): List<JadwalHarian> {
            val root = JSONObject(json)
            if (!root.optBoolean("status")) throw java.io.IOException(root.optString("message", "gagal"))
            val arr = root.getJSONObject("data").getJSONArray("jadwal")
            return List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                JadwalHarian(
                    tanggal = o.getString("date"),
                    subuh = menit(o.getString("subuh")),
                    terbit = menit(o.getString("terbit")),
                    dzuhur = menit(o.getString("dzuhur")),
                    ashar = menit(o.getString("ashar")),
                    maghrib = menit(o.getString("maghrib")),
                    isya = menit(o.getString("isya")),
                )
            }
        }

        private fun menit(hhmm: String): Int {
            val (h, m) = hhmm.trim().split(":").map { it.toInt() }
            return h * 60 + m
        }

        // Format cache lokal (lebih ringkas dari respons API).
        fun encodeCache(list: List<JadwalHarian>): String = JSONArray().apply {
            list.forEach {
                put(JSONArray(listOf(it.tanggal, it.subuh, it.terbit, it.dzuhur, it.ashar, it.maghrib, it.isya)))
            }
        }.toString()

        fun decodeCache(s: String): List<JadwalHarian> {
            val arr = JSONArray(s)
            return List(arr.length()) {
                val a = arr.getJSONArray(it)
                JadwalHarian(a.getString(0), a.getInt(1), a.getInt(2), a.getInt(3), a.getInt(4), a.getInt(5), a.getInt(6))
            }
        }

        fun encodeKota(list: List<KotaMyQuran>): String = JSONArray().apply {
            list.forEach { put(JSONArray(listOf(it.id, it.nama))) }
        }.toString()

        fun decodeKota(s: String): List<KotaMyQuran> {
            val arr = JSONArray(s)
            return List(arr.length()) { arr.getJSONArray(it).let { a -> KotaMyQuran(a.getString(0), a.getString(1)) } }
        }
    }
}
