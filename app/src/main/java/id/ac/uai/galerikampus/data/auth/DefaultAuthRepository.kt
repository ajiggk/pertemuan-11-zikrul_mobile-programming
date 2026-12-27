package id.ac.uai.galerikampus.data.auth

import id.ac.uai.galerikampus.util.toUserMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

class DefaultAuthRepository(
    private val provider: AuthProvider,
    private val store: SessionStore,
    externalScope: CoroutineScope,
) : AuthRepository {

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Restoring)
    override val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()

    /** Session aktif (berisi token). Private: tidak pernah keluar dari repository. */
    @Volatile
    private var currentSession: Session? = null

    /** Mencegah beberapa refresh berjalan bersamaan. */
    private val mutex = Mutex()

    private val _refreshFailureSimulated = MutableStateFlow(provider.simulateRefreshFailure)
    override val refreshFailureSimulated: StateFlow<Boolean> = _refreshFailureSimulated.asStateFlow()

    init {
        externalScope.launch { restoreSession() }
    }

    private suspend fun restoreSession() {
        val saved = try {
            store.load()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null // session tersimpan tidak bisa dibaca -> mulai dari SignedOut
        }
        mutex.withLock {
            // Hanya pakai hasil restore bila belum ada sign-in baru selama proses membaca.
            if (_sessionState.value == SessionState.Restoring) {
                currentSession = saved
                _sessionState.value = if (saved != null) {
                    SessionState.Active(saved.userName)
                } else {
                    SessionState.SignedOut()
                }
            }
        }
    }

    override suspend fun signIn(username: String, password: String): SignInResult = try {
        val session = provider.signIn(username, password)
        mutex.withLock {
            store.save(session)
            currentSession = session
            _sessionState.value = SessionState.Active(session.userName)
        }
        SignInResult.Success
    } catch (e: CancellationException) {
        throw e // sign-in dibatalkan: tidak ada yang disimpan, tetap SignedOut
    } catch (e: InvalidCredentialsException) {
        SignInResult.Failure(
            "Username atau password tidak valid (password minimal ${FakeAuthProvider.MIN_PASSWORD_LENGTH} karakter)."
        )
    } catch (e: Exception) {
        SignInResult.Failure(e.toUserMessage())
    }

    override suspend fun signOut() {
        endSession(SignOutReason.USER_LOGOUT)
    }

    override suspend fun <T> withValidSession(block: suspend (accessToken: String) -> T): T {
        val session = currentSession ?: throw NotSignedInException()

        // Percobaan pertama dengan access token saat ini.
        try {
            return block(session.accessToken)
        } catch (e: UnauthorizedException) {
            // 401 -> lanjut ke satu kali refresh di bawah
        }

        val refreshed = refreshOnce(session)

        // Percobaan kedua (terakhir) dengan token baru.
        try {
            return block(refreshed.accessToken)
        } catch (e: UnauthorizedException) {
            endSession(SignOutReason.SESSION_EXPIRED)
            throw SessionExpiredException()
        }
    }

    /**
     * Refresh satu kali. Bila coroutine lain sudah me-refresh duluan, pakai hasilnya.
     * Error jaringan (offline) diteruskan apa adanya: session TIDAK diakhiri hanya karena offline.
     */
    private suspend fun refreshOnce(staleSession: Session): Session = mutex.withLock {
        val latest = currentSession ?: throw SessionExpiredException()
        if (latest.accessToken != staleSession.accessToken) return@withLock latest

        try {
            val fresh = provider.refresh(latest)
            store.save(fresh)
            currentSession = fresh
            fresh
        } catch (e: UnauthorizedException) {
            currentSession = null
            store.clear()
            _sessionState.value = SessionState.SignedOut(SignOutReason.SESSION_EXPIRED)
            throw SessionExpiredException()
        }
    }

    private suspend fun endSession(reason: SignOutReason) {
        val oldSession = mutex.withLock {
            val old = currentSession
            currentSession = null
            store.clear()
            _sessionState.value = SessionState.SignedOut(reason)
            old
        }
        // Cabut token di "server" supaya session lama benar-benar tidak bisa dipakai lagi.
        if (oldSession != null) {
            try {
                provider.revoke(oldSession)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Gagal revoke (mis. offline) tidak menghalangi logout lokal.
            }
        }
    }

    override fun setRefreshFailureSimulated(enabled: Boolean) {
        provider.simulateRefreshFailure = enabled
        _refreshFailureSimulated.value = enabled
    }

    override fun simulateExpiredAccessToken() {
        currentSession?.let { provider.simulateAccessTokenExpired(it.accessToken) }
    }
}
