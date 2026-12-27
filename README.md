# Galeri Kampus — Tugas Pertemuan 9: Reactive Data Pipeline

**Mata kuliah:** Pemrograman Bergerak (Dosen: Dody)
**Nama / NIM:** Zikrul Naufal Aqil / 0112523044 (digit terakhir 4 → tema **Album / Photo**)
**Repository Git:** https://github.com/ajiggk/pertemuan-9-zikrul

Aplikasi menampilkan album dan foto dari REST API publik **JSONPlaceholder** (fondasi P8),
lalu direfactor menjadi pipeline data asynchronous dan reactive.

## Package & struktur
Package: `id.ac.uai.galerikampus`

```
data/
  remote/JsonPlaceholderApi.kt        # Retrofit interface + DTO
  remote/AlbumRemoteDataSource.kt     # satu-satunya kelas yang tahu Retrofit
  local/AlbumLocalDataSource.kt       # cache memori (StateFlow) = single source of truth
  AlbumRepository.kt                  # kontrak suspend + Flow, DefaultAlbumRepository
ui/
  albums/AlbumListViewModel.kt        # StateFlow read-only, debounce + combine
  albums/AlbumListScreen.kt           # search tanpa tombol Submit, filter user, pull-to-refresh
  detail/AlbumDetailViewModel.kt      # foto per album + selection (SavedStateHandle)
  detail/AlbumDetailScreen.kt
  common/StateViews.kt                # Loading / Error+Retry / Empty
navigation/AppNavHost.kt
```

Arsitektur: **Compose UI → ViewModel → Repository → Remote/Local Data Source**.
Event naik ke ViewModel, state turun ke UI. Tidak ada Retrofit yang dipanggil dari Composable.

## Fitur teknis yang dinilai
| Ketentuan | Implementasi |
|---|---|
| suspend (one-shot) | `AlbumRepository.refreshAlbums()`, `refreshPhotos()` |
| Flow (stream) | `AlbumRepository.observeAlbums()`, `observePhotos()` |
| viewModelScope + StateFlow read-only | `AlbumListViewModel.uiState`, `query`; `AlbumDetailViewModel.uiState` |
| ≥ 3 operator Flow (wajib combine/debounce) | `map`, `debounce`, `distinctUntilChanged`, `combine`, `stateIn` |
| Search reaktif tanpa Submit | ketik di kolom cari → debounce 400 ms → daftar terfilter |
| Filter kedua | chip "User n" digabung dengan query memakai `combine` |
| collectAsStateWithLifecycle | `AlbumListRoute`, `AlbumDetailRoute` |
| Loading/Refreshing, Success, Empty, Error, Retry | `AlbumListContent`, `PhotosContent`, pull-to-refresh, tombol Coba Lagi |
| Cancellation tidak ditelan | `catch (e: CancellationException) { throw e }` sebelum `catch (e: Exception)` |
| Selection (tema Album/Photo) | tap foto untuk memilih; pilihan bertahan saat rotasi |

## Dependency utama
Kotlin 2.1, Jetpack Compose (BOM 2024.12.01) + Material 3, Navigation Compose 2.8,
Lifecycle 2.8 (viewmodel-compose, runtime-compose), Retrofit 2.11 + Gson converter, Coil 2.7 (memuat gambar),
Kotlin Coroutines 1.9. Uji: JUnit 4, kotlinx-coroutines-test.

## Cara menjalankan
1. Buka folder ini di Android Studio (Ladybug atau lebih baru), tunggu Gradle sync selesai.
2. Jalankan konfigurasi **app** di emulator/device (minSdk 24) yang terhubung internet.
3. Unit test: klik kanan `app/src/test` → *Run Tests*, atau `./gradlew testDebugUnitTest`.

## Skenario uji wajib
| # | Skenario | Langkah | Hasil yang diharapkan |
|---|---|---|---|
| 1 | Normal | Buka aplikasi | Loading lalu 100 album tampil |
| 2 | Rapid search | Ketik cepat ≥ 5 karakter, mis. `omnis` | Daftar baru berubah ±400 ms setelah berhenti mengetik |
| 3 | Offline | Matikan internet (mode pesawat) lalu tekan ikon refresh / tarik ke bawah | Tidak crash; data lama tetap tampil + snackbar "Tidak ada koneksi internet". Bila belum pernah ada data: layar error + tombol Coba Lagi |
| 4 | Rotation | Ketik query / pilih filter / pilih foto lalu putar layar | Query, filter, pilihan foto dan daftar tetap sama, tidak memuat ulang dari nol |
| 5 | Empty | Cari `zzzz` | Pesan "Tidak ada album dengan judul …" |
| 6 | Retry | Nyalakan internet lagi lalu tekan Coba Lagi / refresh | Data berhasil dimuat |

Unit test (`AlbumListViewModelTest`) juga mencakup: normal, rapid search (debounce),
empty, combine filter + query, offline → retry, dan offline dengan cache.

## Deklarasi penggunaan AI
- **Menggunakan AI:** Claude (Anthropic).
- **Dibantu AI:** refactor kode dari P8 (repository suspend + Flow, cache lokal, ViewModel StateFlow,
  search dengan debounce + combine, filter user, selection foto), unit test, README, serta pendampingan
  Android Studio dan Git.
- **Saya sendiri:** memahami setiap perubahan sebelum di-commit, membuat commit Git dan push ke GitHub,
  serta menjalankan skenario uji di emulator.
