package com.faishalyb.dodziqr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.ui.DodziqrApp
import com.faishalyb.dodziqr.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dzikirRepository = DzikirRepository(applicationContext)
        val progressRepository = ProgressRepository(applicationContext)
        setContent {
            MyApplicationTheme {
                DodziqrApp(dzikirRepository, progressRepository)
            }
        }
    }
}
