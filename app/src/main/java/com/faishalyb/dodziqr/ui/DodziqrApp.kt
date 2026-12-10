package com.faishalyb.dodziqr.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import com.faishalyb.dodziqr.ui.components.temaGelap
import com.faishalyb.dodziqr.ui.home.PengaturanSheet
import com.faishalyb.dodziqr.ui.home.PilihKotaSheet
import com.faishalyb.dodziqr.ui.achieve.AchieveScreen
import com.faishalyb.dodziqr.ui.home.HomeScreen
import com.faishalyb.dodziqr.ui.reader.ReaderScreen
import com.faishalyb.dodziqr.ui.splash.SplashScreen
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val selected: ImageVector, val unselected: ImageVector) {
    HOME("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
    ACHIEVE("Pencapaian", Icons.Filled.Star, Icons.Outlined.Star),
}

private sealed interface Layar {
    data object Splash : Layar
    data object Utama : Layar
    data class Baca(val kategori: Kategori) : Layar
}

@Composable
fun DodziqrApp(
    dzikirRepository: DzikirRepository,
    progressRepository: ProgressRepository,
    jadwalRepository: JadwalRepository,
) {
    var splashSelesai by rememberSaveable { mutableStateOf(false) }
    var bacaId by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }

    val layar: Layar = when {
        !splashSelesai -> Layar.Splash
        bacaId != null -> Layar.Baca(Kategori.fromId(bacaId!!)!!)
        else -> Layar.Utama
    }

    AnimatedContent(
        targetState = layar,
        transitionSpec = {
            if (targetState is Layar.Baca) {
                (slideInVertically(tween(300)) { it / 8 } + fadeIn(tween(300))) togetherWith fadeOut(tween(200))
            } else if (initialState is Layar.Baca) {
                fadeIn(tween(250)) togetherWith (slideOutVertically(tween(250)) { it / 8 } + fadeOut(tween(250)))
            } else {
                fadeIn(tween(400)) togetherWith fadeOut(tween(400))
            }
        },
        label = "layar",
    ) { target ->
        when (target) {
            Layar.Splash -> SplashScreen(onFinished = { splashSelesai = true })
            Layar.Utama -> MainScaffold(
                tab = tab,
                onTab = { tab = it },
                dzikirRepository = dzikirRepository,
                progressRepository = progressRepository,
                jadwalRepository = jadwalRepository,
                onBaca = { bacaId = it.id },
            )
            is Layar.Baca -> {
                BackHandler { bacaId = null }
                val dokumen = remember(target.kategori) { dzikirRepository.load(target.kategori) }
                if (dokumen == null) {
                    LaunchedEffect(Unit) { bacaId = null }
                } else {
                    val jadwal by jadwalRepository.state.collectAsState()
                    ReaderScreen(
                        kategori = target.kategori,
                        dokumen = dokumen,
                        jadwal = jadwal.info?.hariIni,
                        progressRepository = progressRepository,
                        onBack = { bacaId = null },
                    )
                }
            }
        }
    }
}

@Composable
private fun MainScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    dzikirRepository: DzikirRepository,
    progressRepository: ProgressRepository,
    jadwalRepository: JadwalRepository,
    onBaca: (Kategori) -> Unit,
) {
    val sesi by progressRepository.sesi.collectAsState()
    val jadwal by jadwalRepository.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tampilPilihKota by rememberSaveable { mutableStateOf(false) }
    var tampilPengaturan by rememberSaveable { mutableStateOf(false) }
    val tema by progressRepository.tema.collectAsState()

    val izinLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { diizinkan ->
        jadwalRepository.perbarui(paksa = true)
        if (!diizinkan) {
            scope.launch {
                snackbar.showSnackbar("Izin lokasi tidak diberikan. Kamu tetap bisa memilih kota secara manual.")
            }
        }
    }
    val mintaIzin = { izinLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }

    if (tampilPengaturan) {
        PengaturanSheet(
            tema = tema,
            onPilihTema = progressRepository::setTema,
            onDismiss = { tampilPengaturan = false },
        )
    }

    if (tampilPilihKota) {
        PilihKotaSheet(
            jadwalRepository = jadwalRepository,
            state = jadwal,
            onMintaIzin = mintaIzin,
            onDismiss = { tampilPilihKota = false },
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { NavigasiMelayang(tab, onTab) },
    ) { padding ->
        // Konten tetap bergulir di belakang navigasi melayang; ruang bawah cukup untuk item terakhir.
        val modifier = Modifier.padding(top = padding.calculateTopPadding())
        val ruangBawah = padding.calculateBottomPadding()
        when (tab) {
            Tab.HOME -> HomeScreen(
                dzikirRepository = dzikirRepository,
                sesi = sesi,
                jadwal = jadwal,
                onPerbaruiJadwal = { jadwalRepository.perbarui() },
                onMintaIzinLokasi = mintaIzin,
                onPilihKota = { tampilPilihKota = true },
                onPengaturan = { tampilPengaturan = true },
                onBaca = { kategori ->
                    if (dzikirRepository.load(kategori) != null) {
                        onBaca(kategori)
                    } else {
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar("${kategori.judul} belum tersedia. Dokumennya sedang disiapkan.")
                        }
                    }
                },
                modifier = modifier,
                ruangBawah = ruangBawah,
            )
            Tab.ACHIEVE -> AchieveScreen(
                sesi = sesi,
                onMulai = { onTab(Tab.HOME) },
                modifier = modifier,
                ruangBawah = ruangBawah,
            )
        }
    }
}

/** Navigasi bawah berbentuk pil yang melayang di atas konten. */
@Composable
private fun NavigasiMelayang(tab: Tab, onTab: (Tab) -> Unit) {
    val c = MaterialTheme.colorScheme
    val gelap = temaGelap()
    val bayangan = (if (gelap) Color.Black else c.primary).copy(alpha = 0.3f)
    Box(
        Modifier
            .fillMaxWidth()
            // Pudaran ke warna latar agar konten yang bergulir di bawah pil tidak ramai.
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.5f to c.background.copy(alpha = 0.85f), 1f to c.background))
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .shadow(16.dp, CircleShape, ambientColor = bayangan, spotColor = bayangan)
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.outlineVariant, CircleShape)
                .selectableGroup()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Tab.entries.forEach { t ->
                val dipilih = t == tab
                val latar by animateColorAsState(if (dipilih) c.primaryContainer else Color.Transparent, label = "latar")
                // Mode gelap: teks & ikon putih; kapsul tab terpilih tetap hijau.
                val isi by animateColorAsState(
                    when {
                        gelap -> Color.White
                        dipilih -> c.onPrimaryContainer
                        else -> c.onSurfaceVariant
                    },
                    label = "isi",
                )
                Row(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(latar)
                        .selectable(selected = dipilih, onClick = { onTab(t) }, role = Role.Tab),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (dipilih) t.selected else t.unselected, contentDescription = null, tint = isi, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(t.label, style = MaterialTheme.typography.labelMedium, color = isi)
                }
            }
        }
    }
}
