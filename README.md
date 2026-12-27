# Galeri Kampus — Tugas Pertemuan 10: Secure Session

**Mata kuliah:** Pemrograman Bergerak (Dosen: Dody)
**Nama / NIM:** Zikrul Naufal Aqil / 0112523044 (digit 4 → **Book/Library: aksi favorit memerlukan login**)
**Repository Git:** https://github.com/ajiggk/pertemuan-10-zikrul_mobile-programming

Kelanjutan project P9 (Galeri Kampus). Ditambahkan authentication gate dan arsitektur secure session.

## Provider yang dipilih
**Opsi A — FakeAuthProvider (mock session).** Tidak ada akun/password yang di-hardcode:
username bebas, password minimal 6 karakter. Jangan memakai password akun asli.

## Package & struktur (tambahan dari P9)
Package: `id.ac.uai.galerikampus`
```
data/auth/
  Session.kt               # Session (toString menyamarkan token), SessionState, exception
  AuthProvider.kt          # kontrak provider + ProtectedApi
  FakeAuthProvider.kt      # simulasi server: sign-in, refresh (rotasi token), revoke, 401
  AuthRepository.kt        # boundary session/auth
  DefaultAuthRepository.kt # restore session, sign-in/out, 401 → refresh SATU kali
  SessionStore.kt          # DataStore terenkripsi
  KeystoreCipher.kt        # AES-256-GCM, kunci di Android Keystore
data/favorite/FavoriteRepository.kt   # aksi favorit = protected action
ui/auth/AuthViewModel.kt  # AuthState: Loading, SignedOut, SignedIn, Error (StateFlow read-only)
ui/auth/AuthScreen.kt
ui/account/AccountScreen.kt          # info akun, panel simulasi 401, logout
navigation/AppRoot.kt     # AUTH GATE: SignedOut/Error → AuthGraph, SignedIn → MainGraph
navigation/AuthGraph.kt
navigation/MainGraph.kt   # album, detail (deep link), akun
```

## Alur & trust boundary (ringkas)
- **Token hanya ada di data layer** (`DefaultAuthRepository` + `SessionStore`). UI hanya menerima
  `AuthState` dan nama pengguna. Token tidak ditampilkan di UI dan tidak di-log.
- Session disimpan **terenkripsi** (AES-GCM, kunci Android Keystore) agar tetap masuk setelah
  aplikasi ditutup. `allowBackup=false`.
- Aksi favorit memanggil `withValidSession { token -> ... }`. Bila server menjawab **401**:
  refresh **satu kali** lalu ulangi satu kali. Bila refresh ditolak → session dihapus,
  `SignedOut(SESSION_EXPIRED)`, kembali ke layar login. Tidak ada loop.
- Offline saat refresh **tidak** membuat logout; pengguna mendapat pesan error dan bisa mencoba lagi.
- Validasi token yang sebenarnya adalah tugas **backend**. FakeAuthProvider hanya mensimulasikan
  server; aplikasi tidak menganggap token valid hanya karena bisa dibaca di perangkat.

## Dependency utama
Seperti P9 + DataStore Preferences 1.1.

## Cara menjalankan
1. Buka di Android Studio, Gradle sync, jalankan **app** (minSdk 24).
2. Unit test: `./gradlew testDebugUnitTest` (lihat `DefaultAuthRepositoryTest`).

## Skenario uji wajib
| # | Skenario | Langkah | Hasil |
|---|---|---|---|
| 1 | Cold launch tanpa session | Install baru / Clear storage lalu buka | Layar login |
| 2 | Sign-in sukses | Username bebas, password ≥ 6 karakter | Masuk ke galeri (MainGraph) |
| 3 | Sign-in cancel/error | (a) password < 6 karakter, (b) tekan **Batal** saat memproses | Tetap di login + pesan, tidak crash |
| 4 | Protected route saat SignedOut | Tekan **"Uji: buka Detail Album #1 tanpa login"** atau `adb shell am start -a android.intent.action.VIEW -d "galerikampus://album/1"` | Ditolak + banner; setelah login diarahkan ke detail album |
| 5 | Expired session / 401 | Akun & Sesi → *Simulasikan access token kedaluwarsa* → kembali → tap ♥ | Refresh sekali, favorit tersimpan. Nyalakan *Refresh token gagal* lalu ulangi → kembali ke login "Sesi Anda berakhir" |
| 6 | Logout | Akun & Sesi → Keluar | Kembali ke login; favorit dibersihkan; token dicabut |
| 7 | Rotation setelah login | Putar layar di galeri/akun | Tetap SignedIn, layar tidak berubah |
| 8 | Offline/error | Mode pesawat lalu coba login atau tap ♥ | Pesan "Tidak ada koneksi internet" + bisa Coba Lagi |

Access token sengaja berumur 2 menit, sehingga expiry alami juga bisa diuji dengan menunggu
2 menit lalu tap ♥ (terjadi refresh otomatis).

## Deklarasi penggunaan AI
- **Menggunakan AI:** Claude (Anthropic).
- **Dibantu AI:** arsitektur dan kode auth (AuthState, AuthRepository, FakeAuthProvider, penyimpanan
  session terenkripsi, auth gate, penanganan 401/expired, logout), unit test, README, serta pendampingan
  Android Studio dan Git.
- **Saya sendiri:** memahami setiap perubahan sebelum di-commit, membuat commit Git dan push ke GitHub,
  serta menjalankan skenario uji di emulator.
