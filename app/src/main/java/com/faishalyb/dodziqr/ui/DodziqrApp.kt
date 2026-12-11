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
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.ripple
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.faishalyb.dodziqr.data.DzikirRepository
import com.faishalyb.dodziqr.data.Kategori
import com.faishalyb.dodziqr.data.ProgressRepository
import com.faishalyb.dodziqr.data.jadwal.JadwalRepository
import com.faishalyb.dodziqr.ui.components.Ikon
import com.faishalyb.dodziqr.ui.components.temaGelap
import com.faishalyb.dodziqr.ui.kiblat.KiblatScreen
import com.faishalyb.dodziqr.ui.theme.DzikirGreen
import com.faishalyb.dodziqr.ui.home.PengaturanSheet
import com.faishalyb.dodziqr.ui.home.PengingatUi
import com.faishalyb.dodziqr.data.pengingat.PengingatRepository
import com.faishalyb.dodziqr.data.pengingat.PenjadwalPengingat
import kotlinx.coroutines.Dispatchers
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
    data object Kiblat : Layar
}

@Composable
fun DodziqrApp(
    dzikirRepository: DzikirRepository,
    progressRepository: ProgressRepository,
    jadwalRepository: JadwalRepository,
    pengingatRepository: PengingatRepository,
    penjadwalPengingat: PenjadwalPengingat,
) {
    var splashSelesai by rememberSaveable { mutableStateOf(false) }
    var bacaId by rememberSaveable { mutableStateOf<String?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var bukaKiblat by rememberSaveable { mutableStateOf(false) }

    val layar: Layar = when {
        !splashSelesai -> Layar.Splash
        bacaId != null -> Layar.Baca(Kategori.fromId(bacaId!!)!!)
        bukaKiblat -> Layar.Kiblat
        else -> Layar.Utama
    }

    AnimatedContent(
        targetState = layar,
        transitionSpec = {
            if (targetState is Layar.Baca || targetState == Layar.Kiblat) {
                (slideInVertically(tween(300)) { it / 8 } + fadeIn(tween(300))) togetherWith fadeOut(tween(200))
            } else if (initialState is Layar.Baca || initialState == Layar.Kiblat) {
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
                pengingatRepository = pengingatRepository,
                penjadwalPengingat = penjadwalPengingat,
                onBaca = { bacaId = it.id },
                onKiblat = { bukaKiblat = true },
            )
            Layar.Kiblat -> {
                BackHandler { bukaKiblat = false }
                KiblatScreen(jadwalRepository = jadwalRepository, onBack = { bukaKiblat = false })
            }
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
    pengingatRepository: PengingatRepository,
    penjadwalPengingat: PenjadwalPengingat,
    onBaca: (Kategori) -> Unit,
    onKiblat: () -> Unit,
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
        val pengaturanPengingat by pengingatRepository.pengaturan.collectAsState()
        val pengingatBerikutnya by penjadwalPengingat.berikutnya.collectAsState()
        PengaturanSheet(
            tema = tema,
            onPilihTema = progressRepository::setTema,
            pengingat = PengingatUi(
                pengaturan = pengaturanPengingat,
                berikutnya = pengingatBerikutnya,
                jadwalHariIni = jadwal.info?.hariIni,
                bisaTepatWaktu = penjadwalPengingat::bisaTepatWaktu,
                onAktif = pengingatRepository::setAktif,
                onShalat = pengingatRepository::setShalat,
                onPeriksaUlang = { scope.launch(Dispatchers.Default) { penjadwalPengingat.jadwalkan() } },
            ),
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
        bottomBar = { NavigasiMelayang(tab, onTab, onKiblat) },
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

/** Ukuran navigasi bawah: tinggi bar, tombol Kiblat, dan lekukan di tengah atas bar. */
private val TinggiBar = 60.dp
private val UkuranTombolKiblat = 56.dp
private val JarakLekukan = 6.dp
private val BahuLekukan = 14.dp

/**
 * Bayangan lembut yang menyebar ke segala arah dan sedikit naik ke atas, sehingga
 * terlihat juga di tepi atas bar (bayangan elevasi bawaan hanya jatuh ke bawah).
 * Butuh API 28+ untuk `setShadowLayer` dengan akselerasi perangkat keras; versi lama
 * memakai bayangan elevasi biasa.
 */
private fun Modifier.bayanganAtas(bentuk: Shape, warna: Color, blur: Dp = 20.dp, naik: Dp = 4.dp): Modifier =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
        shadow(12.dp, bentuk, ambientColor = warna, spotColor = warna)
    } else {
        drawBehind {
            val jalur = Path().apply { addOutline(bentuk.createOutline(size, layoutDirection, this@drawBehind)) }
            val cat = Paint().asFrameworkPaint().apply {
                isAntiAlias = true
                color = android.graphics.Color.TRANSPARENT
                setShadowLayer(blur.toPx(), 0f, -naik.toPx(), warna.toArgb())
            }
            drawIntoCanvas { it.nativeCanvas.drawPath(jalur.asAndroidPath(), cat) }
        }
    }

/**
 * Bar bersudut bulat dengan lekukan cekung di tengah atas, tempat tombol Kiblat duduk
 * dengan sedikit jarak. [radius] = jari-jari lekukan, [bahu] = lebar lengkung peralihan.
 */
private class BentukBarBerlekuk(
    private val radius: Dp,
    private val bahu: Dp,
    private val sudut: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val s = with(density) { bahu.toPx() }
        val k = with(density) { sudut.toPx() }
        val w = size.width
        val h = size.height
        val cx = w / 2
        val path = Path().apply {
            moveTo(0f, k)
            arcTo(Rect(0f, 0f, 2 * k, 2 * k), 180f, 90f, false)
            lineTo(cx - r - s, 0f)
            // Lengkung turun ke dasar lekukan, lalu naik lagi (garis singgung mendatar di ujung-ujungnya).
            cubicTo(cx - r, 0f, cx - r, r, cx, r)
            cubicTo(cx + r, r, cx + r, 0f, cx + r + s, 0f)
            lineTo(w - k, 0f)
            arcTo(Rect(w - 2 * k, 0f, w, 2 * k), 270f, 90f, false)
            lineTo(w, h - k)
            arcTo(Rect(w - 2 * k, h - 2 * k, w, h), 0f, 90f, false)
            lineTo(k, h)
            arcTo(Rect(0f, h - 2 * k, 2 * k, h), 90f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Navigasi bawah melayang: satu bar berlekuk dengan tab ikon saja (Beranda, Pencapaian)
 * dan tombol Kiblat bulat di lekukan tengah, tidak menempel ke bar.
 */
@Composable
private fun NavigasiMelayang(tab: Tab, onTab: (Tab) -> Unit, onKiblat: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val gelap = temaGelap()
    // Bayangan bernuansa hijau di tema terang, hitam pekat di tema gelap.
    val bayangan = if (gelap) Color.Black.copy(alpha = 0.6f) else c.primary.copy(alpha = 0.16f)
    val radiusLekukan = UkuranTombolKiblat / 2 + JarakLekukan
    val bentuk = remember(radiusLekukan) { BentukBarBerlekuk(radiusLekukan, BahuLekukan, 24.dp) }
    Box(
        Modifier
            .fillMaxWidth()
            // Pudaran ke warna latar agar konten yang bergulir di bawah navigasi tidak ramai.
            .background(Brush.verticalGradient(0f to Color.Transparent, 0.35f to c.background.copy(alpha = 0.92f), 1f to c.background))
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
            .height(TinggiBar + UkuranTombolKiblat / 2),
    ) {
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(TinggiBar)
                .bayanganAtas(bentuk, bayangan)
                .clip(bentuk)
                .background(c.surface)
                .then(if (gelap) Modifier.border(1.dp, c.outlineVariant, bentuk) else Modifier)
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabIkon(Tab.HOME, tab, onTab, Modifier.weight(1f))
            Spacer(Modifier.width((radiusLekukan + BahuLekukan) * 2))
            TabIkon(Tab.ACHIEVE, tab, onTab, Modifier.weight(1f))
        }
        // Pusat tombol tepat di tepi atas bar, di tengah lekukan.
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size(UkuranTombolKiblat)
                .bayanganAtas(CircleShape, bayangan, blur = 16.dp, naik = 2.dp)
                .clip(CircleShape)
                // Hijau tua berikon putih di kedua tema, senada dengan kartu utama.
                .background(DzikirGreen)
                .clickable(onClickLabel = "Buka arah kiblat", role = Role.Button, onClick = onKiblat),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Ikon.Kiblat, contentDescription = "Arah kiblat", tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

/** Tab ikon saja: terpilih = ikon hijau + titik kecil di bawahnya, lainnya abu-abu. */
@Composable
private fun TabIkon(t: Tab, tab: Tab, onTab: (Tab) -> Unit, modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val dipilih = t == tab
    val warna by animateColorAsState(
        if (dipilih) c.primary else c.onSurfaceVariant.copy(alpha = 0.6f),
        label = "ikon",
    )
    val titik by animateFloatAsState(if (dipilih) 1f else 0f, label = "titik")
    Column(
        modifier
            .fillMaxHeight()
            .selectable(
                selected = dipilih,
                onClick = { onTab(t) },
                role = Role.Tab,
                interactionSource = null,
                indication = ripple(bounded = false, radius = 26.dp),
            )
            .semantics { contentDescription = t.label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Ruang atas = titik + jaraknya, agar ikon tetap di tengah bar.
        Spacer(Modifier.height(9.dp))
        Icon(if (dipilih) t.selected else t.unselected, contentDescription = null, tint = warna, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .size(5.dp)
                .graphicsLayer { scaleX = titik; scaleY = titik; alpha = titik }
                .background(c.primary, CircleShape),
        )
    }
}
