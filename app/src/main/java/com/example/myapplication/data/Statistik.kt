package com.example.myapplication.data

/** Statistik pencapaian, dihitung dari riwayat sesi. */
data class Statistik(
    val totalSesi: Int,
    val hariAktif: Int,
    val runtunSaatIni: Int,
    val runtunTerbaik: Int,
    val sesiPagi: Int,
    val sesiPetang: Int,
    val sesiShalat: Int,
    /** Ada hari ketika dzikir pagi dan petang sama-sama dibaca. */
    val pernahPagiPetangSehari: Boolean,
    /** Ada hari ketika dzikir setelah kelima shalat dibaca. */
    val pernahLimaShalatSehari: Boolean,
) {
    companion object {
        fun hitung(sesi: List<Sesi>, hariIni: String): Statistik {
            val hari = sesi.map { epochDay(it.tanggal) }.toSortedSet()
            val today = epochDay(hariIni)

            // Runtun saat ini: boleh belum membaca hari ini, asal kemarin masih tersambung.
            var cursor = if (today in hari) today else today - 1
            var runtun = 0
            while (cursor in hari) {
                runtun++
                cursor--
            }

            var terbaik = 0
            var jalan = 0
            var sebelumnya: Long? = null
            for (d in hari) {
                jalan = if (sebelumnya != null && d == sebelumnya + 1) jalan + 1 else 1
                terbaik = maxOf(terbaik, jalan)
                sebelumnya = d
            }

            val perHari = sesi.groupBy { it.tanggal }
            return Statistik(
                totalSesi = sesi.size,
                hariAktif = hari.size,
                runtunSaatIni = runtun,
                runtunTerbaik = terbaik,
                sesiPagi = sesi.count { it.kategori == Kategori.PAGI },
                sesiPetang = sesi.count { it.kategori == Kategori.PETANG },
                sesiShalat = sesi.count { it.kategori == Kategori.SETELAH_SHALAT },
                pernahPagiPetangSehari = perHari.values.any { s ->
                    s.any { it.kategori == Kategori.PAGI } && s.any { it.kategori == Kategori.PETANG }
                },
                pernahLimaShalatSehari = perHari.values.any { s ->
                    s.mapNotNull { it.shalat }.toSet().size == WaktuShalat.entries.size
                },
            )
        }
    }
}

data class Lencana(
    val emoji: String,
    val judul: String,
    val syarat: String,
    val progres: Int,
    val target: Int,
) {
    val terbuka: Boolean get() = progres >= target
}

fun Statistik.lencana(): List<Lencana> = listOf(
    Lencana("🌱", "Langkah Pertama", "Selesaikan 1 sesi dzikir", totalSesi, 1),
    Lencana("🔥", "Istiqamah 3 Hari", "Berdzikir 3 hari berturut-turut", runtunTerbaik, 3),
    Lencana("📿", "Sepekan Penuh", "Berdzikir 7 hari berturut-turut", runtunTerbaik, 7),
    Lencana("🕌", "Lima Waktu", "Dzikir setelah kelima shalat dalam sehari", if (pernahLimaShalatSehari) 1 else 0, 1),
    Lencana("🌗", "Pagi & Petang", "Dzikir pagi dan petang di hari yang sama", if (pernahPagiPetangSehari) 1 else 0, 1),
    Lencana("⭐", "30 Sesi", "Selesaikan 30 sesi dzikir", totalSesi, 30),
    Lencana("🏆", "Sebulan Istiqamah", "Berdzikir 30 hari berturut-turut", runtunTerbaik, 30),
)
