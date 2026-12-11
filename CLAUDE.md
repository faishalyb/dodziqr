# CLAUDE.md — dodziqr

Aplikasi sunnah Islam (Android) untuk membaca **dzikir setelah shalat fardhu**, **dzikir pagi**, dan **dzikir petang**.

## Aturan wajib

1. **Selalu gunakan skill `mobile-app-ui-design`** (`/mobile-app-ui-design`) setiap kali mengerjakan apa pun yang berhubungan dengan tampilan: membuat/mengubah layar, komponen, alur navigasi, tema, warna, tipografi, atau mockup. Panggil skill ini *sebelum* menulis kode UI.
2. **Sumber bacaan dzikir hanya dari folder `docs/`.** Teks Arab, terjemahan, jumlah bacaan, dan takhrij hadits harus disalin persis dari dokumen di `docs/`. **Jangan pernah** menulis, melengkapi, atau "memperbaiki" teks Arab/terjemahan dari ingatan — satu harakat yang salah mengubah makna.
3. Jika bacaan yang dibutuhkan belum ada di `docs/` (mis. dzikir pagi/petang), **berhenti dan minta pengguna menambahkan dokumennya**, jangan mengarang isinya.
4. Pertahankan harakat, tanda baca, dan simbol (ﷺ, ٰ, dsb.) apa adanya. Jangan menormalisasi atau menghapus diakritik.

## Sumber konten (`docs/`)

| File | Isi |
|------|-----|
| `docs/dzikir-setelah-shalat-fardhu.html` | Dzikir setelah shalat fardhu — sumber utama untuk ekstraksi teks (lebih mudah di-parse daripada PDF) |
| `docs/dzikir-setelah-shalat-fardhu.pdf` | Versi PDF dari dokumen yang sama, untuk rujukan visual |
| `docs/dzikir-pagi.html` | Dzikir pagi (hlm. 47–71, 19 dzikir + Keutamaan Shalat Isyraq) — sumber ekstraksi |
| `docs/dzikir-pagi.pdf` | Versi PDF dzikir pagi |
| `docs/dzikir-petang.html` | Dzikir petang (hlm. 75–97, 17 dzikir) — sumber ekstraksi |
| `docs/dzikir-petang.pdf` | Versi PDF dzikir petang |

Dokumen disalin dari buku *Dzikir Pagi Petang dan Sesudah Shalat Fardhu*.

Struktur tiap bacaan di dokumen (gunakan sebagai model data):
- nomor urut
- catatan waktu khusus (mis. "Setelah shalat Maghrib & Shubuh") — opsional
- teks Arab (RTL) — basmalah pembuka surah (`<div class="basmalah">`) disimpan terpisah di field `basmalah` dan ditampilkan rata tengah di atas ayat
- terjemahan Bahasa Indonesia
- jumlah bacaan (mis. "Dibaca 3x", "Dibaca 10x")
- takhrij/derajat hadits (mis. "Shahih: HR. Muslim …")
- penjelasan/catatan tambahan — opsional

## Tech stack

- Android native, **Kotlin + Jetpack Compose + Material 3** (single module `:app`)
- AGP 9.0.1, Kotlin 2.0.21, Compose BOM 2025.07.00
- `minSdk` 24, `targetSdk`/`compileSdk` 36, Java 11
- Versi dependensi dikelola di `gradle/libs.versions.toml` — tambahkan dependensi lewat version catalog, bukan hard-code di `build.gradle.kts`
- Package / applicationId: `com.faishalyb.dodziqr`

## Perintah

```bash
./gradlew assembleDebug        # build APK debug
./gradlew installDebug         # pasang ke emulator/perangkat
./gradlew test                 # unit test
./gradlew connectedAndroidTest # instrumented test
python3 tools/extract_dzikir.py         # docs/*.html -> app/src/main/assets/dzikir/*.json
python3 tools/extract_dzikir.py --check # gagal jika JSON belum sinkron dengan docs/
```

Aplikasi membaca konten dari `app/src/main/assets/dzikir/*.json`, **bukan** dari HTML/PDF. JSON tersebut hasil skrip — jangan diedit manual; ubah dokumen di `docs/` lalu jalankan ulang skripnya. Skrip memverifikasi bahwa setiap karakter Arab dan setiap teks di JSON identik dengan sumbernya, dan berhenti dengan error jika struktur HTML tidak dikenali.

## Jadwal shalat

Kode di `app/src/main/java/com/faishalyb/dodziqr/data/jadwal/`. Urutan sumber (`JadwalRepository`):

1. Jadwal Kemenag yang sudah tersimpan untuk hari ini (tanpa internet)
2. Online → unduh jadwal sebulan dari **MyQuran API** (`api.myquran.com/v2/sholat`, per ID kab/kota), simpan
3. Offline & belum ada simpanan → hitung di perangkat dengan library **Adhan** (`KalkulatorJadwal`, kriteria Kemenag 20°/18°, Syafi'i, koreksi menit hasil kalibrasi — jangan diubah tanpa kalibrasi ulang)
4. Tanpa lokasi sama sekali → periode waktu memakai perkiraan jam

Kota otomatis: GPS (izin lokasi perkiraan) → Geocoder → `PencocokKota` ke daftar MyQuran; pengguna juga bisa memilih kota manual. Periode: Pagi = Subuh–Dzuhur, Siang = Dzuhur–Ashar, Petang = Ashar–Maghrib, Malam = Maghrib–Subuh.

## Pengingat shalat

Kode di `data/pengingat/`. Notifikasi lokal **10 menit sebelum** masuk waktu tiap shalat fardhu (`MENIT_SEBELUM_SHALAT`), mati secara default; dinyalakan dan dipilih per shalat di `PengaturanSheet` (ikon pengaturan Beranda).

- Jadwal diambil **tanpa internet** lewat `JadwalRepository.jadwalOffline(tanggal)`: Kemenag tersimpan → hitungan Adhan dari koordinat terakhir → tidak ada pengingat (perkiraan jam tidak dipakai). Lokasi tidak dipantau di latar; jadwal mengikuti lokasi/kota terakhir saat aplikasi dibuka. Jadwal Kemenag bulan depan diunduh sejak sepekan sebelum ganti bulan
- `PenjadwalPengingat` memasang **satu alarm** (pengingat terdekat, logika murni `pengingatShalatBerikutnya` + `PengingatTest`); `PengingatReceiver` menampilkan notifikasi lalu memasang alarm berikutnya. Dipasang ulang saat jadwal/kota/pengaturan berubah (`DodziqrApplication`), setelah boot, update aplikasi, ubah jam/zona waktu, dan izin alarm tepat waktu diberikan
- Alarm tepat waktu (`setExactAndAllowWhileIdle`) bila izin `SCHEDULE_EXACT_ALARM` diberikan pengguna; jika tidak, `setWindow` 10 menit (bisa terlambat). Jangan pakai `USE_EXACT_ALARM` (dibatasi kebijakan Play)
- Teks notifikasi tanpa teks Arab; suara bawaan sistem (bukan adzan); Dzuhur hari Jumat disebut "shalat Jumat"
- Uji di emulator: `adb shell cmd alarm set-time <ms>` untuk memajukan jam, `adb shell dumpsys alarm | grep PENGINGAT` untuk melihat alarm terpasang

## Arah kiblat

Kode di `data/kiblat/Kiblat.kt` (rumus arah lingkaran besar ke Ka'bah 21.422487, 39.826206; ada unit test) dan `ui/kiblat/` (`KiblatScreen`, `rememberKompas`). Kompas memakai sensor rotation vector (cadangan: akselerometer + magnetometer), dikoreksi ke utara sejati dengan deklinasi `GeomagneticField`; sensor tidak butuh izin runtime, cukup `uses-feature` opsional di manifest. Lokasi memakai izin lokasi perkiraan yang sama dengan jadwal shalat (`JadwalRepository.koordinatKiblat()`). Dianggap menghadap kiblat bila selisih ≤ 3°. Fitur ini harus jalan offline: tampilkan koordinat (bukan nama kota hasil Geocoder yang butuh internet); `LokasiProvider.lokasiTerkini()` mencoba penyedia jaringan lalu GPS.

## Fitur inti

- Tiga kategori: **Setelah Shalat**, **Pagi**, **Petang**
- Tampilan bacaan: teks Arab besar (RTL), terjemahan, jumlah bacaan, sumber hadits
- Penghitung (counter) per bacaan sesuai jumlah yang ditetapkan
- Penanda bacaan khusus waktu tertentu (mis. hanya setelah Maghrib & Shubuh)
- Tombol kartu utama Beranda menyarankan bacaan sesuai jadwal shalat (`saranBacaan` di `data/Waktu.kt`): 1 jam pertama sejak masuk Shubuh/Ashar = dzikir setelah shalat tersebut, sesudahnya dzikir pagi/petang; waktu lain = dzikir setelah shalat terakhir. Halaman bacaan otomatis memilih shalat yang sama
- Bekerja **offline** — konten dibundel di dalam aplikasi

## Panduan UI

- Font Arab: **Scheherazade New** (SIL, lisensi OFL) di `app/src/main/assets/fonts/` — selalu tampilkan teks Arab lewat komponen `ArabicText` agar font ini terpakai; ukuran teks Arab bisa diperbesar oleh pengguna
- Font antarmuka (teks Latin): **Poppins** (OFL) di `app/src/main/res/font/` (Regular, Medium, SemiBold; lisensi di `assets/fonts/Poppins-OFL.txt`), dipasang ke seluruh `Typography` di `ui/theme/Type.kt`. Jangan pakai Poppins untuk teks Arab
- Teks Arab selalu `TextDirection.Rtl` dan rata kanan; terjemahan LTR
- Dukung mode gelap. Tema dipilih pengguna (Ikuti sistem / Terang / Gelap) lewat ikon pengaturan di Beranda, disimpan di `ProgressRepository.tema` dan diterapkan di `MainActivity` (termasuk warna ikon status bar)
- Nuansa warna mengikuti dokumen sumber: hijau tua (`#1E6B52`) sebagai aksen, latar teks Arab hijau muda (`#F4F8F5`), badge emas (`#B07A1E`)
- Bahasa antarmuka: Bahasa Indonesia
- **Satu template** (`ui/components/Template.kt`): `KartuSorot` (hijau, maks. satu per layar) untuk info terpenting, `Kartu` putih bergaris tipis untuk isi lain, daftar = `Kartu(padding = 0.dp)` + `BarisKartu` + `PemisahBaris`, status = `Pil`. Jangan membuat gaya kartu baru per layar
- Ikon sedikit dan satu warna: ikon garis di `ui/components/Ikon.kt` atau Material, selalu di-`tint` hijau/abu (emas hanya untuk lencana & jumlah bacaan). Jangan pakai emoji di UI
- Navigasi bawah = `NavigasiMelayang` (`ui/DodziqrApp.kt`): satu bar melayang berlekuk (`BentukBarBerlekuk`) dengan tab ikon saja tanpa teks (Beranda, Pencapaian; terpilih = ikon hijau + titik), dan tombol Kiblat bulat hijau duduk di lekukan tengah tanpa menempel. Konten bergulir di belakangnya: layar tab baru wajib menambahkan `ruangBawah` ke `contentPadding` bawah agar item terakhir tidak tertutup
- Kartu utama Beranda memakai ilustrasi `PemandanganWaktu` (`ui/components/PemandanganWaktu.kt`, Canvas) yang berganti per periode: Pagi matahari cerah, Siang matahari terik, Petang matahari senja, Malam bulan sabit & bintang. Hanya di sini warna bebas (langit, matahari); bagian bawahnya menyatu dengan latar kartu lewat `WaktuHari.warnaTanah()`. Cuaca, musim, dan fase bulan belum ada
- Angka (jam, hitungan) pakai `TextStyle.angka()`, bukan font monospace. Poppins tidak punya angka tabular, jadi angka yang berubah di tempat (penghitung) pakai `AngkaTetap` (`ui/components/Teks.kt`) agar lebarnya tidak bergeser
