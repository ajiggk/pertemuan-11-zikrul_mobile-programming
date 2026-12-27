package id.ac.uai.galerikampus.data.auth

import kotlinx.coroutines.delay
import java.net.UnknownHostException
import java.util.Collections
import java.util.UUID

/**
 * Simulasi server autentikasi. Tidak ada akun/password yang di-hardcode:
 * username bebas, password minimal [MIN_PASSWORD_LENGTH] karakter.
 *
 * Token palsu berformat "jenis.waktuKedaluwarsa.acak" sehingga "server" bisa
 * memeriksa masa berlakunya. Ini hanya simulasi; di aplikasi nyata validasi token
 * selalu dilakukan di backend, bukan dengan men-decode token di perangkat.
 */
class FakeAuthProvider(
    private val isOnline: () -> Boolean,
    private val clock: () -> Long = System::currentTimeMillis,
    private val latencyMillis: Long = 800L,
) : AuthProvider, ProtectedApi {

    private val revokedTokens: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    @Volatile
    override var simulateRefreshFailure: Boolean = false

    override suspend fun signIn(username: String, password: String): Session {
        simulateNetwork()
        if (username.isBlank() || password.length < MIN_PASSWORD_LENGTH) {
            throw InvalidCredentialsException()
        }
        return issueSession(username.trim())
    }

    override suspend fun refresh(session: Session): Session {
        simulateNetwork()
        if (simulateRefreshFailure || !isTokenValid(session.refreshToken)) {
            throw UnauthorizedException()
        }
        // Rotasi token: token lama tidak bisa dipakai lagi.
        revokedTokens += session.refreshToken
        revokedTokens += session.accessToken
        return issueSession(session.userName)
    }

    override suspend fun revoke(session: Session) {
        revokedTokens += session.accessToken
        revokedTokens += session.refreshToken
    }

    override fun simulateAccessTokenExpired(accessToken: String) {
        revokedTokens += accessToken
    }

    override suspend fun verifyAccess(accessToken: String) {
        simulateNetwork()
        if (!isTokenValid(accessToken)) throw UnauthorizedException()
    }

    private fun issueSession(userName: String) = Session(
        userName = userName,
        accessToken = newToken("at", ACCESS_TOKEN_TTL_MILLIS),
        refreshToken = newToken("rt", REFRESH_TOKEN_TTL_MILLIS),
    )

    private fun newToken(type: String, ttlMillis: Long): String =
        "$type.${clock() + ttlMillis}.${UUID.randomUUID()}"

    private fun isTokenValid(token: String): Boolean {
        if (token in revokedTokens) return false
        val expiresAt = token.split('.').getOrNull(1)?.toLongOrNull() ?: return false
        return clock() < expiresAt
    }

    private suspend fun simulateNetwork() {
        delay(latencyMillis)
        if (!isOnline()) throw UnknownHostException("Tidak ada koneksi")
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6

        /** Access token sengaja pendek (2 menit) agar expiry alami mudah diuji. */
        const val ACCESS_TOKEN_TTL_MILLIS = 2 * 60 * 1000L
        const val REFRESH_TOKEN_TTL_MILLIS = 7 * 24 * 60 * 60 * 1000L
    }
}
