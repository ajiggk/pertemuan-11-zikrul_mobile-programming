package id.ac.uai.galerikampus.data.auth

/**
 * Penyedia autentikasi (Opsi A: FakeAuthProvider). Bisa diganti implementasi
 * Credential Manager tanpa mengubah AuthRepository/ViewModel/UI.
 */
interface AuthProvider {
    suspend fun signIn(username: String, password: String): Session

    /** Tukar refresh token dengan session baru. Melempar [UnauthorizedException] bila ditolak. */
    suspend fun refresh(session: Session): Session

    suspend fun revoke(session: Session)

    // --- Kontrol simulasi untuk pengujian (hanya berefek pada provider palsu) ---
    var simulateRefreshFailure: Boolean

    fun simulateAccessTokenExpired(accessToken: String)
}

/** API "backend" yang butuh access token valid (contoh: aksi favorit). */
interface ProtectedApi {
    /** Melempar [UnauthorizedException] bila token tidak valid (HTTP 401). */
    suspend fun verifyAccess(accessToken: String)
}
