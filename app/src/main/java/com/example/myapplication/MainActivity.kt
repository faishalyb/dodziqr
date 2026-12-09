package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.myapplication.data.DzikirRepository
import com.example.myapplication.data.ProgressRepository
import com.example.myapplication.ui.DodziqrApp
import com.example.myapplication.ui.theme.MyApplicationTheme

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
