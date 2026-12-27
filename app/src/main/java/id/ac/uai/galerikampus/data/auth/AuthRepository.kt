package id.ac.uai.galerikampus.data.auth

import kotlinx.coroutines.flow.StateFlow

/**
 * Boundary autentikasi/session. Hanya kelas ini (dan implementasinya) yang memegang token.
 * ViewModel/UI cukup tahu [sessionState] dan nama pengguna.
 */
interface AuthRepository {
    val sessionState: StateFlow<SessionState>

    suspend fun signIn(username: String, password: String): SignInResult

    suspend fun signOut()

    /**
     * Menjalankan [block] dengan access token yang valid.
     * Bila server menjawab 401: lakukan SATU kali refresh lalu ulangi [block] satu kali.
     * Bila refresh ditolak atau 401 lagi: session diakhiri (SignedOut) dan
     * [SessionExpiredException] dilempar. Tidak ada loop refresh.
     */
    suspend fun <T> withValidSession(block: suspend (accessToken: String) -> T): T

    // --- Simulasi untuk pengujian skenario expired session ---
    val refreshFailureSimulated: StateFlow<Boolean>

    fun setRefreshFailureSimulated(enabled: Boolean)

    /** Membuat access token saat ini ditolak server (seolah kedaluwarsa). */
    fun simulateExpiredAccessToken()
}
