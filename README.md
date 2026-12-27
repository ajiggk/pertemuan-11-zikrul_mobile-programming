# Galeri Kampus — Tugas Pertemuan 11: Device Location Challenge

**Mata kuliah:** Pemrograman Bergerak (Dosen: Dody)
**Nama / NIM:** Zikrul Naufal Aqil / 0112523044 (digit 4 → **Event Kampus: nama event + pin lokasi event**)
**Repository Git:** https://github.com/ajiggk/pertemuan-11-zikrul_mobile-programming

Kelanjutan project P10. Alur navigation dan session P10 dipertahankan; layar **Lokasi Saya**
ditambahkan di dalam MainGraph (protected). Buka dari ikon 📍 di halaman galeri → pilih event.

## Package & struktur (tambahan dari P10)
Package: `id.ac.uai.galerikampus`
```
data/device/LocationRepository.kt        # kontrak + LocationResult (data boundary)
data/device/FusedLocationRepository.kt   # FusedLocationProviderClient.getCurrentLocation() sekali
data/device/MockLocationRepository.kt    # fallback bila Google Play services tidak ada
data/event/EventRepository.kt            # data non-sensitif: nama event + pin lokasi (dummy)
ui/event/EventListScreen.kt
ui/location/LocationUiState.kt           # Idle, Loading, Success, PermissionDenied, Unavailable, Error
ui/location/LocationViewModel.kt         # StateFlow read-only
ui/location/LocationScreen.kt            # launcher izin dipicu tombol, cek ulang izin saat ON_RESUME
util/GeoUtils.kt                         # pembulatan koordinat + jarak (haversine)
navigation/MainGraph.kt                  # + route events, location/{eventId}
```

## Prinsip privasi
- Manifest hanya `ACCESS_COARSE_LOCATION`. **Tidak ada** FINE maupun BACKGROUND location.
- Dialog izin muncul **hanya setelah tombol "Tampilkan Lokasi Saya" ditekan**.
- Lokasi dibaca **satu kali** (`getCurrentLocation`, prioritas balanced, granularity coarse), bukan tracking.
- Koordinat dibulatkan 3 desimal (±110 m) sebelum masuk state; tidak disimpan, tidak di-log, tidak dikirim ke server.
- Tidak ada `!!`; hasil `null`, layanan lokasi mati, `SecurityException` dan exception lain menjadi state yang jelas.

## Dependency utama
Seperti P10 + `play-services-location` 21.3 + `kotlinx-coroutines-play-services` 1.9.

## Cara menjalankan
1. Buka di Android Studio, Gradle sync, jalankan **app** di emulator **dengan Google Play**
   (atau device). Tanpa Google Play, aplikasi otomatis memakai mock repository (tertulis di layar).
2. Set lokasi dummy emulator: Extended Controls (⋯) → **Location** → pilih titik → *Set location*.
   Jangan memakai lokasi rumah untuk screenshot laporan.
3. Unit test: `./gradlew testDebugUnitTest` (lihat `LocationViewModelTest`, `GeoUtilsTest`).

## Skenario uji wajib
| # | Skenario | Langkah | Hasil |
|---|---|---|---|
| 1 | Grant | Login → 📍 → pilih event → Tampilkan Lokasi Saya → *While using the app* | Loading lalu lat/long perkiraan + jarak ke pin event |
| 2 | Deny | Hapus izin dulu (Settings → Apps → Galeri Kampus → Permissions), ulangi → *Don't allow* | Pesan izin ditolak, aplikasi tetap jalan. Tolak 2× → tombol "Buka Pengaturan Izin Aplikasi" |
| 3 | Lokasi mati / null | Matikan Location di quick settings lalu tekan tombol | "Lokasi tidak tersedia" + tombol "Buka Pengaturan Lokasi", tidak crash. Emulator tanpa lokasi yang di-set → hasil null → pesan yang sama (NO_LOCATION) |
| 4 | Reopen / permission changed | Setelah sukses, cabut izin dari Settings lalu kembali ke aplikasi | Hasil lama dihapus, status "Izin lokasi dicabut". Beri izin dari Settings → kembali → status Idle, siap ditekan lagi |

Catatan: saat izin dicabut dari Settings, Android biasanya menghentikan proses aplikasi. Saat dibuka
lagi, layar kembali ke status Idle dan izin diminta ulang saat tombol ditekan; itu perilaku yang benar.

## Deklarasi penggunaan AI
- **Tool:** Claude (Anthropic).
- **Contoh bantuan:** rancangan dan kode layar Event Kampus/Lokasi Saya, `LocationRepository` (FusedLocationProviderClient + fallback mock), `LocationViewModel` dan state-nya, unit test, README, serta pendampingan Android Studio dan Git.
- **Diperiksa/diperbaiki sendiri:** memahami alur permission dan pengecekan ulang izin saat `ON_RESUME` sebelum commit, membuat commit Git dan push ke GitHub, menjalankan skenario uji di emulator, dan memastikan tidak ada koordinat asli di screenshot.
