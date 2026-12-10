package com.faishalyb.dodziqr.data.jadwal

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/** Akses lokasi (cukup perkiraan/kasar), Geocoder, dan status jaringan. */
class LokasiProvider(private val context: Context) {
    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    fun punyaIzin(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun online(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Lokasi terakhir yang masih segar, atau minta lokasi baru (maks. 10 detik per penyedia).
     * Penyedia jaringan dicoba dulu karena cepat; jika gagal (mis. offline), lanjut ke GPS
     * yang tidak butuh internet.
     */
    @SuppressLint("MissingPermission")
    suspend fun lokasiTerkini(): Koordinat? = withContext(Dispatchers.Main) {
        if (!punyaIzin()) return@withContext null
        val providers = runCatching { lm.getProviders(true) }.getOrDefault(emptyList())
        val terakhir = providers
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (terakhir != null && System.currentTimeMillis() - terakhir.time < 30 * 60_000L) {
            return@withContext terakhir.koordinat()
        }
        var baru: Location? = null
        for (provider in listOf(LocationManager.NETWORK_PROVIDER, "fused", LocationManager.GPS_PROVIDER)) {
            if (provider !in providers) continue
            baru = withTimeoutOrNull(10_000) { mintaSekali(provider) }
            if (baru != null) break
        }
        (baru ?: terakhir)?.koordinat()
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private suspend fun mintaSekali(provider: String): Location? = suspendCancellableCoroutine { cont ->
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                lm.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context)) {
                    if (cont.isActive) cont.resume(it)
                }
            } else {
                val listener = LocationListener { if (cont.isActive) cont.resume(it) }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
                lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    /** Nama wilayah (butuh internet di sebagian besar perangkat). */
    @Suppress("DEPRECATION")
    suspend fun wilayah(k: Koordinat): Wilayah? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("id", "ID"))
        val alamat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(10_000) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(k.lat, k.lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<android.location.Address>) {
                            if (cont.isActive) cont.resume(addresses.firstOrNull())
                        }

                        override fun onError(errorMessage: String?) {
                            if (cont.isActive) cont.resume(null)
                        }
                    })
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                runCatching { geocoder.getFromLocation(k.lat, k.lon, 1)?.firstOrNull() }.getOrNull()
            }
        } ?: return null
        return Wilayah(alamat.subAdminArea, alamat.locality, alamat.adminArea)
    }

    private fun Location.koordinat() = Koordinat(latitude, longitude)
}
