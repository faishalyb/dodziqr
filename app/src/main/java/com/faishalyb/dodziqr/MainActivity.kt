package com.faishalyb.dodziqr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.faishalyb.dodziqr.ui.DodziqrApp
import com.faishalyb.dodziqr.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val app get() = application as DodziqrApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                DodziqrApp(app.dzikirRepository, app.progressRepository, app.jadwalRepository)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Jadwal tersimpan dipakai dulu; lokasi & jaringan diperiksa di latar belakang.
        app.jadwalRepository.perbarui()
    }
}
