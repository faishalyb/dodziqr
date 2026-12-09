package com.example.myapplication.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import kotlinx.coroutines.delay
import java.util.Calendar

/** Waktu sekarang, diperbarui setiap pergantian menit. */
@Composable
fun rememberSekarang(): State<Calendar> = produceState(Calendar.getInstance()) {
    while (true) {
        val now = Calendar.getInstance()
        value = now
        delay((60 - now.get(Calendar.SECOND)) * 1000L)
    }
}
