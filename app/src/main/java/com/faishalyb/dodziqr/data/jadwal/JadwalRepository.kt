package com.faishalyb.dodziqr.data.jadwal

import android.content.Context
import android.content.SharedPreferences
import com.faishalyb.dodziqr.data.tanggalKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Sumber jadwal shalat, berurutan:
 * 1. Jadwal Kemenag (MyQuran) yang sudah tersimpan untuk hari ini — tanpa internet.
 * 2. Ada internet: unduh jadwal sebulan dari MyQuran, simpan, lalu pakai.
 * 3. Offline & belum ada simpanan: hitung dari koordinat GPS terakhir (Adhan).
 * 4. Belum pernah dapat lokasi: null (UI memakai perkiraan berdasarkan jam).
 */
class JadwalRepository(
    context: Context,
    private val lokasi: LokasiProvider = LokasiProvider(context),
    private val api: MyQuranApi = MyQuranApi(),
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("jadwal", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var terakhirDiperbarui = 0L
    private var tanggalTerakhir = ""

    private val _state = MutableStateFlow(JadwalState(izinLokasi = lokasi.punyaIzin(), kotaManual = kotaManual() != null))
    val state: StateFlow<JadwalState> = _state.asStateFlow()

    init {
        // Tampilkan jadwal tersimpan secepatnya, sebelum lokasi/jaringan diperiksa.
        scope.launch { mutex.withLock { _state.update { it.copy(info = susunInfo(online = false, lokasiBaru = null)) } } }
    }

    /**
     * Perbarui jadwal di latar belakang. Panggilan beruntun di hari yang sama dalam
     * 1 menit diabaikan, kecuali [paksa] (yang juga memaksa penentuan ulang kota).
     */
    fun perbarui(paksa: Boolean = false) {
        scope.launch {
            mutex.withLock {
                val now = System.currentTimeMillis()
                val tanggal = tanggalKey(Calendar.getInstance())
                if (!paksa && tanggal == tanggalTerakhir && now - terakhirDiperbarui < 60_000) return@withLock
                terakhirDiperbarui = now
                tanggalTerakhir = tanggal
                _state.update { it.copy(memuat = true, izinLokasi = lokasi.punyaIzin()) }
                val info = runCatching {
                    val online = lokasi.online()
                    val koordinat = lokasi.lokasiTerkini()?.also { simpanKoordinat(it) }
                    if (online) perbaruiKotaOtomatis(koordinat, paksa)
                    susunInfo(online, koordinat)
                }.getOrNull()
                _state.update {
                    it.copy(
                        info = info ?: it.info,
                        memuat = false,
                        izinLokasi = lokasi.punyaIzin(),
                        kotaManual = kotaManual() != null,
                    )
                }
            }
        }
    }

    /** Ada izin lokasi (perkiraan atau tepat). */
    fun punyaIzinLokasi(): Boolean = lokasi.punyaIzin()

    /**
     * Koordinat untuk arah kiblat: lokasi terkini bila ada izin (lalu disimpan),
     * jika tidak, koordinat terakhir yang tersimpan. null bila belum pernah ada lokasi.
     */
    suspend fun koordinatKiblat(): Koordinat? {
        val baru = runCatching { lokasi.lokasiTerkini() }.getOrNull()
        if (baru != null) {
            simpanKoordinat(baru)
            return baru
        }
        return koordinatTersimpan()
    }

    /**
     * Jadwal untuk [tanggal] ("yyyy-MM-dd") tanpa internet dan tanpa membaca GPS, untuk
     * pengingat yang berjalan di latar: jadwal Kemenag tersimpan, jika tidak ada dihitung
     * dari koordinat terakhir. null jika belum pernah ada lokasi/kota.
     */
    fun jadwalOffline(tanggal: String): JadwalLokal? {
        val kota = kotaManual() ?: kotaOtomatisBerlaku(null)
        if (kota != null) dariCache(kota, tanggal)?.let { return JadwalLokal(it, kota.namaTampil) }
        val k = koordinatTersimpan() ?: return null
        val j = KalkulatorJadwal.hitung(k, tanggal).takeIf { it.wajar } ?: return null
        return JadwalLokal(j, namaWilayahUntuk(k))
    }

    /** Daftar kab/kota MyQuran (tersimpan; diunduh jika belum ada). null jika offline & belum tersimpan. */
    suspend fun daftarKota(): List<KotaMyQuran>? = withContext(Dispatchers.IO) {
        val simpan = prefs.getString(KEY_DAFTAR_KOTA, null)?.let { MyQuranApi.decodeKota(it) }
        val umur = System.currentTimeMillis() - prefs.getLong(KEY_DAFTAR_KOTA_WAKTU, 0)
        if (simpan != null && umur < 30L * 24 * 60 * 60_000) return@withContext simpan
        if (!lokasi.online()) return@withContext simpan
        runCatching { api.semuaKota() }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?.sortedBy { it.namaTampil }
            ?.also {
                prefs.edit()
                    .putString(KEY_DAFTAR_KOTA, MyQuranApi.encodeKota(it))
                    .putLong(KEY_DAFTAR_KOTA_WAKTU, System.currentTimeMillis())
                    .apply()
            } ?: simpan
    }

    fun pilihKota(kota: KotaMyQuran) {
        prefs.edit().putString(KEY_KOTA_MANUAL, MyQuranApi.encodeKota(listOf(kota))).apply()
        _state.update { it.copy(kotaManual = true) }
        perbarui(paksa = true)
    }

    fun gunakanLokasiOtomatis() {
        prefs.edit().remove(KEY_KOTA_MANUAL).apply()
        _state.update { it.copy(kotaManual = false) }
        perbarui(paksa = true)
    }

    // --- internal -----------------------------------------------------------

    private fun kotaManual(): KotaMyQuran? =
        prefs.getString(KEY_KOTA_MANUAL, null)?.let { MyQuranApi.decodeKota(it).firstOrNull() }

    private fun kotaOtomatis(): Pair<KotaMyQuran, Koordinat>? {
        val kota = prefs.getString(KEY_KOTA_OTOMATIS, null)?.let { MyQuranApi.decodeKota(it).firstOrNull() } ?: return null
        val k = Koordinat(
            prefs.getFloat(KEY_KOTA_OTOMATIS_LAT, 0f).toDouble(),
            prefs.getFloat(KEY_KOTA_OTOMATIS_LON, 0f).toDouble(),
        )
        return kota to k
    }

    private fun koordinatTersimpan(): Koordinat? {
        if (!prefs.contains(KEY_LAT)) return null
        return Koordinat(prefs.getFloat(KEY_LAT, 0f).toDouble(), prefs.getFloat(KEY_LON, 0f).toDouble())
    }

    private fun simpanKoordinat(k: Koordinat) {
        prefs.edit().putFloat(KEY_LAT, k.lat.toFloat()).putFloat(KEY_LON, k.lon.toFloat()).apply()
    }

    /** Kota otomatis dianggap berlaku selama pengguna masih dalam radius ini dari titik penentuannya. */
    private fun kotaOtomatisBerlaku(koordinat: Koordinat?): KotaMyQuran? {
        val (kota, titik) = kotaOtomatis() ?: return null
        val posisi = koordinat ?: koordinatTersimpan() ?: return kota
        return kota.takeIf { posisi.jarakKm(titik) <= RADIUS_KOTA_KM }
    }

    private suspend fun perbaruiKotaOtomatis(koordinat: Koordinat?, paksa: Boolean) {
        if (kotaManual() != null || koordinat == null) return
        if (!paksa && kotaOtomatisBerlaku(koordinat) != null) return
        val wilayah = lokasi.wilayah(koordinat) ?: return
        prefs.edit()
            .putString(KEY_NAMA_WILAYAH, wilayah.subAdminArea ?: wilayah.locality)
            .putFloat(KEY_NAMA_WILAYAH_LAT, koordinat.lat.toFloat())
            .putFloat(KEY_NAMA_WILAYAH_LON, koordinat.lon.toFloat())
            .apply()
        val daftar = daftarKota() ?: return
        val cocok = PencocokKota.cocokkan(wilayah, daftar)
        val edit = prefs.edit()
        if (cocok != null) {
            edit.putString(KEY_KOTA_OTOMATIS, MyQuranApi.encodeKota(listOf(cocok)))
                .putFloat(KEY_KOTA_OTOMATIS_LAT, koordinat.lat.toFloat())
                .putFloat(KEY_KOTA_OTOMATIS_LON, koordinat.lon.toFloat())
        } else {
            edit.remove(KEY_KOTA_OTOMATIS)
        }
        edit.apply()
    }

    private fun susunInfo(online: Boolean, lokasiBaru: Koordinat?): JadwalInfo? {
        val cal = Calendar.getInstance()
        val hariIni = tanggalKey(cal)
        val besok = tanggalKey((cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) })

        val kota = kotaManual() ?: kotaOtomatisBerlaku(lokasiBaru)
        if (kota != null) {
            var jHari = dariCache(kota, hariIni)
            var jBesok = dariCache(kota, besok)
            if (online && (jHari == null || jBesok == null)) {
                unduhBulan(kota, hariIni)
                if (besok.take(7) != hariIni.take(7)) unduhBulan(kota, besok)
                jHari = dariCache(kota, hariIni)
                jBesok = dariCache(kota, besok)
            }
            // Siapkan jadwal bulan depan sejak sepekan sebelum ganti bulan, agar pengingat
            // shalat tetap memakai jadwal Kemenag walau awal bulan nanti sedang offline.
            val sepekan = tanggalKey((cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 7) })
            if (online && sepekan.take(7) != hariIni.take(7) && dariCache(kota, sepekan) == null) {
                unduhBulan(kota, sepekan)
            }
            if (jHari != null) return JadwalInfo(jHari, jBesok, SumberJadwal.KEMENAG, kota.namaTampil)
        }

        val k = lokasiBaru ?: koordinatTersimpan() ?: return null
        val jHari = KalkulatorJadwal.hitung(k, hariIni)
        // Zona waktu perangkat tidak cocok dengan lokasi -> jangan tampilkan jadwal yang menyesatkan.
        if (!jHari.wajar) return null
        return JadwalInfo(
            hariIni = jHari,
            besok = KalkulatorJadwal.hitung(k, besok).takeIf { it.wajar },
            sumber = SumberJadwal.HITUNGAN,
            lokasi = namaWilayahUntuk(k),
        )
    }

    /** Nama wilayah dari Geocoder, hanya jika masih dekat dengan titik saat nama itu didapat. */
    private fun namaWilayahUntuk(k: Koordinat): String? {
        val nama = prefs.getString(KEY_NAMA_WILAYAH, null) ?: return null
        val titik = Koordinat(
            prefs.getFloat(KEY_NAMA_WILAYAH_LAT, 0f).toDouble(),
            prefs.getFloat(KEY_NAMA_WILAYAH_LON, 0f).toDouble(),
        )
        return nama.takeIf { k.jarakKm(titik) <= RADIUS_KOTA_KM }
    }

    private fun kunciCache(kota: KotaMyQuran, tanggal: String) = "kemenag:${kota.id}:${tanggal.take(7)}"

    private fun dariCache(kota: KotaMyQuran, tanggal: String): JadwalHarian? =
        prefs.getString(kunciCache(kota, tanggal), null)
            ?.let { runCatching { MyQuranApi.decodeCache(it) }.getOrNull() }
            ?.firstOrNull { it.tanggal == tanggal }

    private fun unduhBulan(kota: KotaMyQuran, tanggal: String) {
        val (y, m) = tanggal.split("-").map { it.toInt() }
        val data = runCatching { api.jadwalBulanan(kota.id, y, m) }.getOrNull() ?: return
        val kunci = kunciCache(kota, tanggal)
        val edit = prefs.edit().putString(kunci, MyQuranApi.encodeCache(data))
        // Simpan paling banyak 3 bulan jadwal.
        prefs.all.keys.filter { it.startsWith("kemenag:") && it != kunci }
            .sortedBy { it.substringAfterLast(":") }
            .dropLast(2)
            .forEach { edit.remove(it) }
        edit.apply()
    }

    private companion object {
        const val RADIUS_KOTA_KM = 30.0
        const val KEY_LAT = "lat"
        const val KEY_LON = "lon"
        const val KEY_NAMA_WILAYAH = "nama_wilayah"
        const val KEY_NAMA_WILAYAH_LAT = "nama_wilayah_lat"
        const val KEY_NAMA_WILAYAH_LON = "nama_wilayah_lon"
        const val KEY_KOTA_MANUAL = "kota_manual"
        const val KEY_KOTA_OTOMATIS = "kota_otomatis"
        const val KEY_KOTA_OTOMATIS_LAT = "kota_otomatis_lat"
        const val KEY_KOTA_OTOMATIS_LON = "kota_otomatis_lon"
        const val KEY_DAFTAR_KOTA = "daftar_kota"
        const val KEY_DAFTAR_KOTA_WAKTU = "daftar_kota_waktu"
    }
}
