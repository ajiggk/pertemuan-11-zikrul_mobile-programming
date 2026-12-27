package id.ac.uai.galerikampus.data.auth

/**
 * Session milik pengguna yang sedang masuk. Token hanya dipakai di data layer:
 * tidak pernah ditampilkan di UI dan tidak pernah di-log.
 */
data class Session(
    val userName: String,
    val accessToken: String,
    val refreshToken: String,
) {
    // Mencegah token ikut tercetak bila objek ini tidak sengaja di-log/di-print.
    override fun toString(): String = "Session(userName=$userName, accessToken=***, refreshToken=***)"
}

/** Status session di data layer (sumber kebenaran untuk AuthState di UI). */
sealed interface SessionState {
    /** Sedang membaca session tersimpan saat cold launch. */
    data object Restoring : SessionState
    data class SignedOut(val reason: SignOutReason? = null) : SessionState
    data class Active(val userName: String) : SessionState
}

enum class SignOutReason { USER_LOGOUT, SESSION_EXPIRED }

sealed interface SignInResult {
    data object Success : SignInResult
    data class Failure(val message: String) : SignInResult
}

/** Server menjawab 401: access token tidak valid/kedaluwarsa. */
class UnauthorizedException : Exception("401 Unauthorized")

class InvalidCredentialsException : Exception("Kredensial tidak valid")

/** Refresh gagal: session diakhiri dan pengguna harus masuk lagi. */
class SessionExpiredException : Exception("Sesi berakhir")

class NotSignedInException : Exception("Belum masuk")
