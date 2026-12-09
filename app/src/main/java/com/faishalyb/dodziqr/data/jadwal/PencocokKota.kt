package com.faishalyb.dodziqr.data.jadwal

/**
 * Mencocokkan nama wilayah dari Geocoder (mis. "Kota Jakarta Pusat",
 * "Kabupaten Bogor") dengan daftar kab/kota MyQuran (mis. "KOTA JAKARTA",
 * "KAB. BOGOR"). Mengembalikan null jika tidak ada yang cocok — pengguna lalu
 * diminta memilih kota sendiri.
 */
object PencocokKota {
    private enum class Jenis { KOTA, KAB }

    private fun normal(s: String) = s.lowercase()
        .replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /** Pisahkan jenis (kota/kab) dari nama inti. */
    private fun urai(nama: String): Pair<Jenis?, String> {
        var s = normal(nama)
        var jenis: Jenis? = null
        when {
            s.startsWith("kota ") -> { jenis = Jenis.KOTA; s = s.removePrefix("kota ") }
            s.startsWith("kabupaten ") -> { jenis = Jenis.KAB; s = s.removePrefix("kabupaten ") }
            s.startsWith("kab ") -> { jenis = Jenis.KAB; s = s.removePrefix("kab ") }
        }
        s = s.removePrefix("administrasi ").trim()
        return jenis to s
    }

    fun cocokkan(wilayah: Wilayah, daftar: List<KotaMyQuran>): KotaMyQuran? {
        if (daftar.isEmpty()) return null
        val indeks = daftar.groupBy { urai(it.nama).second }
        for (nama in listOfNotNull(wilayah.subAdminArea, wilayah.locality)) {
            val (jenis, inti) = urai(nama)
            val kata = inti.split(" ").filter { it.isNotBlank() }
            // Coba nama lengkap dulu, lalu buang kata dari belakang
            // ("jakarta pusat" -> "jakarta").
            for (n in kata.size downTo 1) {
                val calon = indeks[kata.take(n).joinToString(" ")] ?: continue
                return calon.firstOrNull { urai(it.nama).first == jenis }
                    ?: calon.firstOrNull { urai(it.nama).first == Jenis.KOTA }
                    ?: calon.first()
            }
        }
        return null
    }
}
