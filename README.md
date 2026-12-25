# Galeri Kampus — Tugas Pertemuan 8: REST API + Retrofit

**Mata kuliah:** Pemrograman Bergerak (Dosen: Dody)
**Nama / NIM:** Zikrul Naufal Aqil / 0112523044 (digit terakhir 4 → tema **Album / Photo Catalog**)
**Repository Git:** https://github.com/ajiggk/pertemuan-8-Zikrul_0112523044_mobileprograming

Aplikasi Android (Kotlin + Jetpack Compose) yang mengambil dan menampilkan data album dan foto
dari REST API **JSONPlaceholder** memakai Retrofit.

## Endpoint yang digunakan
Base URL: `https://jsonplaceholder.typicode.com/`

| Method | Endpoint | Dipakai untuk |
|---|---|---|
| GET | `albums` | Daftar album (100 item) |
| GET | `albums/{albumId}/photos` | Foto milik satu album (detail berdasarkan ID) |

Foto ditampilkan dari field `thumbnailUrl` (gambar picsum.photos) memakai library **Coil**.

## Fitur
- Daftar album (LazyColumn, 100 item) → tap album → detail berisi foto (LazyVerticalGrid).
- State UI: **Loading, Success, Empty, Error**, dan tombol **Coba Lagi (Retry)**.
- Pesan error yang jelas untuk tanpa internet, timeout, dan kode HTTP (mis. 404).
- Composable tidak pernah memanggil Retrofit; semua lewat ViewModel → Repository.

## Struktur package
Package: `id.ac.uai.galerikampus`
```
data/
  remote/JsonPlaceholderApi.kt      # Retrofit interface (@GET) + DTO
  remote/AlbumRemoteDataSource.kt   # membuat Retrofit, memetakan DTO -> model
  model/Models.kt                   # model domain Album, Photo
  AlbumRepository.kt                # boundary data untuk ViewModel
ui/
  albums/AlbumListViewModel.kt      # AlbumListUiState (Loading/Success/Empty/Error)
  albums/AlbumListScreen.kt
  detail/AlbumDetailViewModel.kt    # detail berdasarkan albumId dari navigasi
  detail/AlbumDetailScreen.kt
  common/StateViews.kt              # tampilan Loading / Error+Retry / Empty
  theme/Theme.kt
navigation/AppNavHost.kt            # albums -> album/{albumId}
util/ErrorMessages.kt               # exception -> pesan untuk pengguna
```
Alur: **Composable → ViewModel → Repository → RemoteDataSource → Retrofit**.

## Dependency utama
Kotlin 2.1, Jetpack Compose (BOM 2024.12.01) + Material 3, Navigation Compose 2.8,
Lifecycle ViewModel Compose 2.8, Retrofit 2.11 + Gson converter, Coil 2.7 (memuat gambar), Kotlin Coroutines 1.9.

## Cara menjalankan
1. Buka folder project di Android Studio, tunggu Gradle sync selesai.
2. Jalankan konfigurasi **app** di emulator/device (minSdk 24) yang terhubung internet.

## Bukti pengujian
| Skenario | Langkah | Hasil |
|---|---|---|
| Normal | Buka aplikasi | 100 album tampil; tap album → foto tampil |
| Offline | Mode pesawat di emulator lalu tekan ikon refresh | Layar error "Tidak ada koneksi internet", tidak crash |
| Endpoint salah | Ubah sementara `@GET("albums")` menjadi `@GET("albumz")` di `JsonPlaceholderApi.kt`, lalu Run | Layar error "Server merespons dengan kode 404", tidak crash |
| Retry | Kembalikan koneksi / endpoint, tekan **Coba Lagi** | Data dimuat kembali |

## Deklarasi penggunaan AI
Menggunakan AI.

- **Tool:** Claude (Anthropic).
- **Bagian yang dibantu AI:** pembuatan kode project (Retrofit API service, DTO, repository,
  ViewModel dan UI state, layar daftar dan detail, navigasi), README ini, serta pendampingan
  menyiapkan Android Studio, emulator dan Git (termasuk Claude mengoperasikan Android Studio
  dari jarak jauh untuk Gradle sync dan menjalankan aplikasi).
- **Yang saya lakukan sendiri:** membaca dan memahami setiap bagian kode sebelum di-commit,
  menjalankan pengujian skenario normal, offline, endpoint salah dan retry di emulator,
  membuat commit Git, serta menyusun laporan PDF.
