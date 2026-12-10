package com.faishalyb.dodziqr.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Membaca JSON hasil tools/extract_dzikir.py. Teks diambil apa adanya — tidak
 * ada normalisasi atau perubahan harakat.
 */
object DzikirParser {
    const val SCHEMA_VERSION = 1

    fun parse(json: String): DzikirDokumen {
        val root = JSONObject(json)
        val versi = root.getInt("skemaVersi")
        require(versi == SCHEMA_VERSION) { "Versi skema $versi tidak didukung" }
        return DzikirDokumen(
            id = root.getString("id"),
            judul = root.getString("judul"),
            sumber = root.str("sumber"),
            konten = root.getJSONArray("konten").objects().map(::parseKonten),
        )
    }

    private fun parseKonten(o: JSONObject): Konten = when (val jenis = o.getString("jenis")) {
        "dzikir" -> DzikirItem(
            nomor = o.getInt("nomor"),
            label = o.str("label"),
            waktuShalat = o.getJSONArray("waktuShalat").strings().mapNotNull(WaktuShalat::fromId),
            bacaan = o.getJSONArray("bacaan").objects().map {
                Bacaan(
                    arab = it.getString("arab"),
                    terjemah = it.str("terjemah"),
                    jumlah = it.int("jumlah"),
                    keteranganJumlah = it.str("keteranganJumlah"),
                    basmalah = it.str("basmalah"),
                )
            },
            catatanHtml = o.str("catatanHtml"),
        )
        "penjelasan" -> Penjelasan(
            o.getJSONArray("segmen").objects().map {
                when (val tipe = it.getString("tipe")) {
                    "teks" -> Segmen.Teks(it.getString("html"))
                    "arab" -> Segmen.Arab(it.getString("teks"))
                    else -> error("Tipe segmen tidak dikenal: $tipe")
                }
            },
        )
        "paragraf" -> Paragraf(o.getString("html"))
        "surah" -> SurahGroup(
            petunjukHtml = o.str("petunjukHtml"),
            catatanHtml = o.str("catatanHtml"),
            surah = o.getJSONArray("surah").objects().map {
                Surah(
                    judul = it.getString("judul"),
                    basmalah = it.str("basmalah"),
                    arab = it.getString("arab"),
                    jumlah = it.int("jumlah"),
                )
            },
        )
        else -> error("Jenis konten tidak dikenal: $jenis")
    }

    private fun JSONObject.str(key: String): String? =
        if (!has(key) || isNull(key)) null else getString(key)

    private fun JSONObject.int(key: String): Int? =
        if (!has(key) || isNull(key)) null else getInt(key)

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
}
