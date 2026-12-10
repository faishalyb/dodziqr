package com.faishalyb.dodziqr

import com.faishalyb.dodziqr.data.jadwal.Koordinat
import com.faishalyb.dodziqr.data.kiblat.arahKiblat
import com.faishalyb.dodziqr.data.kiblat.jarakKeKaabah
import com.faishalyb.dodziqr.data.kiblat.selisihSudut
import org.junit.Assert.assertEquals
import org.junit.Test

class KiblatTest {
    @Test
    fun `arah kiblat beberapa kota sesuai rujukan`() {
        // Rujukan umum: Jakarta ±295,1°, Surabaya ±294,0°, London ±119,0°, New York ±58,5°.
        assertEquals(295.1, arahKiblat(Koordinat(-6.1754, 106.8272)), 0.3)
        assertEquals(294.0, arahKiblat(Koordinat(-7.2575, 112.7521)), 0.5)
        assertEquals(119.0, arahKiblat(Koordinat(51.5074, -0.1278)), 0.5)
        assertEquals(58.5, arahKiblat(Koordinat(40.7128, -74.0060)), 0.5)
    }

    @Test
    fun `jarak Jakarta ke Kabah sekitar 7900 km`() {
        assertEquals(7920.0, jarakKeKaabah(Koordinat(-6.1754, 106.8272)), 60.0)
    }

    @Test
    fun `selisih sudut memilih putaran terpendek`() {
        assertEquals(10.0, selisihSudut(350.0, 0.0), 1e-9)
        assertEquals(-10.0, selisihSudut(0.0, 350.0), 1e-9)
        assertEquals(-65.0, selisihSudut(0.0, 295.0), 1e-9)
        assertEquals(180.0, selisihSudut(0.0, 180.0), 1e-9)
    }
}
