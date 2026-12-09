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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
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
        bottomBar = { Column {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                Tab.entries.forEach {
                    val selected = it == tab
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onTab(it) },
                        icon = { Icon(if (selected) it.selected else it.unselected, contentDescription = null) },
                        label = { Text(it.label) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        } },
    ) { padding ->
        val modifier = Modifier.padding(padding)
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
            )
            Tab.ACHIEVE -> AchieveScreen(
                sesi = sesi,
                onMulai = { onTab(Tab.HOME) },
                modifier = modifier,
            )
        }
    }
}
