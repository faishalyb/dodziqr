package com.faishalyb.dodziqr

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.faishalyb.dodziqr.data.Tema
import com.faishalyb.dodziqr.ui.DodziqrApp
import com.faishalyb.dodziqr.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as DodziqrApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val tema by app.progressRepository.tema.collectAsState()
            val gelap = when (tema) {
                Tema.SISTEM -> isSystemInDarkTheme()
                Tema.TERANG -> false
                Tema.GELAP -> true
            }
            // Ikon status bar & navigasi mengikuti tema aplikasi, bukan tema sistem.
            DisposableEffect(gelap) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { gelap },
                    navigationBarStyle = SystemBarStyle.auto(SCRIM_TERANG, SCRIM_GELAP) { gelap },
                )
                onDispose {}
            }
            MyApplicationTheme(darkTheme = gelap) {
                DodziqrApp(
                    app.dzikirRepository,
                    app.progressRepository,
                    app.jadwalRepository,
                    app.pengingatRepository,
                    app.penjadwalPengingat,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Jadwal tersimpan dipakai dulu; lokasi & jaringan diperiksa di latar belakang.
        app.jadwalRepository.perbarui()
    }

    private companion object {
        // Scrim bawaan enableEdgeToEdge untuk navigasi 3 tombol.
        val SCRIM_TERANG = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val SCRIM_GELAP = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
