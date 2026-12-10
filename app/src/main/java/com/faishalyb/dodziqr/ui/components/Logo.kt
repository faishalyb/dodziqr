package com.faishalyb.dodziqr.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.R

/**
 * Logo aplikasi (bulan sabit + kompas) = lapisan depan ikon launcher, tanpa latar,
 * untuk ditaruh di atas latar hijau. Gambar sumbernya berukuran 108dp-ikon adaptif
 * dengan logo hanya mengisi ±50% di tengah; [size] adalah lebar logonya sendiri,
 * sisa gambar yang transparan dibiarkan meluber agar tidak menambah jarak tata letak.
 */
@Composable
fun Logo(modifier: Modifier = Modifier, size: Dp = 96.dp) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.requiredSize(size * LUAS_GAMBAR_PER_LOGO),
        )
    }
}

/** Lebar gambar 1024px dibanding lebar logo di dalamnya (±510px). */
private const val LUAS_GAMBAR_PER_LOGO = 2f
