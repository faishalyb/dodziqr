package com.faishalyb.dodziqr.ui.kiblat

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.faishalyb.dodziqr.data.jadwal.Koordinat
import com.faishalyb.dodziqr.data.kiblat.normalDerajat
import com.faishalyb.dodziqr.data.kiblat.selisihSudut

/**
 * Keadaan kompas perangkat.
 * @property arah arah hadap bagian atas ponsel, derajat dari utara sejati (null sebelum ada data)
 * @property akurasiRendah sensor magnet perlu dikalibrasi (gerakan angka 8)
 */
@Immutable
data class Kompas(
    val tersedia: Boolean,
    val arah: Float? = null,
    val akurasiRendah: Boolean = false,
)

/**
 * Membaca arah hadap ponsel dari sensor (rotation vector, cadangan: akselerometer +
 * magnetometer). Sensor kompas tidak memerlukan izin runtime di Android. Arah magnet
 * dikoreksi ke utara sejati memakai deklinasi magnet di [lokasi]. Sensor hanya aktif
 * selama composable ini tampil.
 */
@Composable
fun rememberKompas(lokasi: Koordinat?): State<Kompas> {
    val context = LocalContext.current
    val sm = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val rotasi = remember { sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }
    val akselero = remember { sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) }
    val magnet = remember { sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) }
    val tersedia = magnet != null && (rotasi != null || akselero != null)
    val state = remember { mutableStateOf(Kompas(tersedia)) }

    DisposableEffect(sm, lokasi) {
        if (!tersedia) return@DisposableEffect onDispose { }
        val deklinasi = lokasi?.let {
            GeomagneticField(it.lat.toFloat(), it.lon.toFloat(), 0f, System.currentTimeMillis()).declination
        } ?: 0f
        val matriks = FloatArray(9)
        val matriksLayar = FloatArray(9)
        val orientasi = FloatArray(3)
        val gravitasi = FloatArray(3)
        val medan = FloatArray(3)
        var adaGravitasi = false
        var adaMedan = false
        var halus: Float? = null

        fun terbitkan() {
            // Sesuaikan dengan rotasi layar agar "atas" = bagian atas tampilan.
            val (sumbuX, sumbuY) = when (rotasiLayar(context)) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(matriks, sumbuX, sumbuY, matriksLayar)
            SensorManager.getOrientation(matriksLayar, orientasi)
            val mentah = normalDerajat(Math.toDegrees(orientasi[0].toDouble()) + deklinasi).toFloat()
            // Penghalusan melingkar agar jarum tidak bergetar, tetap benar di sekitar 0°/360°.
            val baru = halus?.let { normalDerajat(it + 0.15 * selisihSudut(it.toDouble(), mentah.toDouble())).toFloat() } ?: mentah
            halus = baru
            state.value = state.value.copy(arah = baru)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(matriks, e.values)
                        terbitkan()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(e.values, 0, gravitasi, 0, 3); adaGravitasi = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(e.values, 0, medan, 0, 3); adaMedan = true
                        if (rotasi == null && adaGravitasi &&
                            SensorManager.getRotationMatrix(matriks, null, gravitasi, medan)
                        ) {
                            terbitkan()
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                    state.value = state.value.copy(
                        akurasiRendah = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                            accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW,
                    )
                }
            }
        }
        // Magnetometer selalu didaftarkan: untuk status akurasi (dan cadangan bila tak ada rotation vector).
        sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        if (rotasi != null) {
            sm.registerListener(listener, rotasi, SensorManager.SENSOR_DELAY_UI)
        } else {
            sm.registerListener(listener, akselero, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { sm.unregisterListener(listener) }
    }
    return state
}

@Suppress("DEPRECATION")
private fun rotasiLayar(context: Context): Int =
    (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
