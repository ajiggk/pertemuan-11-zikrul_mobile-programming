package id.ac.uai.galerikampus.data.auth

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private class InMemorySessionStore(var saved: Session? = null) : SessionStore {
    override suspend fun load(): Session? = saved
    override suspend fun save(session: Session) { saved = session }
    override suspend fun clear() { saved = null }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAuthRepositoryTest {

    private var online = true
    private var now = 1_000_000L
    private val provider = FakeAuthProvider(isOnline = { online }, clock = { now }, latencyMillis = 0)
    private val store = InMemorySessionStore()

    private fun TestScope.createRepository(): DefaultAuthRepository {
        val repository = DefaultAuthRepository(provider, store, backgroundScope)
        // restore berjalan di backgroundScope; advanceUntilIdle() tidak menunggu background work,
        // jadi runCurrent() dipanggil agar restore session selesai sebelum assert.
        runCurrent()
        advanceUntilIdle()
        return repository
    }

    @Test
    fun coldLaunchWithoutSession_isSignedOut() = runTest {
        val repository = createRepository()
        assertEquals(SessionState.SignedOut(), repository.sessionState.value)
    }

    @Test
    fun coldLaunchWithSavedSession_isActive() = runTest {
        store.saved = provider.signIn("zikrul", "rahasia1")
        val repository = createRepository()
        assertEquals(SessionState.Active("zikrul"), repository.sessionState.value)
    }

    @Test
    fun signInSuccess_activeAndSaved() = runTest {
        val repository = createRepository()
        val result = repository.signIn("zikrul", "rahasia1")

        assertEquals(SignInResult.Success, result)
        assertEquals(SessionState.Active("zikrul"), repository.sessionState.value)
        assertNotNull(store.saved)
    }

    @Test
    fun signInWrongPassword_staysSignedOut() = runTest {
        val repository = createRepository()
        val result = repository.signIn("zikrul", "123")

        assertTrue(result is SignInResult.Failure)
        assertEquals(SessionState.SignedOut(), repository.sessionState.value)
        assertNull(store.saved)
    }

    @Test
    fun signInOffline_returnsFailure() = runTest {
        val repository = createRepository()
        online = false
        val result = repository.signIn("zikrul", "rahasia1")

        assertTrue(result is SignInResult.Failure)
        assertTrue((result as SignInResult.Failure).message.contains("koneksi"))
    }

    @Test
    fun unauthorized_refreshesOnce_thenRetrySucceeds() = runTest {
        val repository = createRepository()
        repository.signIn("zikrul", "rahasia1")
        repository.simulateExpiredAccessToken()

        var attempts = 0
        repository.withValidSession { token ->
            attempts++
            provider.verifyAccess(token)
        }

        assertEquals(2, attempts) // percobaan awal (401) + satu ulangan setelah refresh
        assertEquals(SessionState.Active("zikrul"), repository.sessionState.value)
    }

    @Test
    fun naturallyExpiredAccessToken_isRecoveredByRefresh() = runTest {
        val repository = createRepository()
        repository.signIn("zikrul", "rahasia1")
        now += FakeAuthProvider.ACCESS_TOKEN_TTL_MILLIS + 1

        repository.withValidSession { token -> provider.verifyAccess(token) }
        assertEquals(SessionState.Active("zikrul"), repository.sessionState.value)
    }

    @Test
    fun refreshRejected_signsOutWithoutLoop() = runTest {
        val repository = createRepository()
        repository.signIn("zikrul", "rahasia1")
        repository.setRefreshFailureSimulated(true)
        repository.simulateExpiredAccessToken()

        var attempts = 0
        try {
            repository.withValidSession { token ->
                attempts++
                provider.verifyAccess(token)
            }
            fail("Seharusnya SessionExpiredException")
        } catch (e: SessionExpiredException) {
            // diharapkan
        }

        assertEquals(1, attempts) // tidak ada percobaan ulang setelah refresh ditolak
        assertEquals(SessionState.SignedOut(SignOutReason.SESSION_EXPIRED), repository.sessionState.value)
        assertNull(store.saved)
    }

    @Test
    fun logout_clearsSessionAndBlocksProtectedCalls() = runTest {
        val repository = createRepository()
        repository.signIn("zikrul", "rahasia1")
        repository.signOut()

        assertEquals(SessionState.SignedOut(SignOutReason.USER_LOGOUT), repository.sessionState.value)
        assertNull(store.saved)
        try {
            repository.withValidSession { token -> provider.verifyAccess(token) }
            fail("Seharusnya NotSignedInException")
        } catch (e: NotSignedInException) {
            // diharapkan
        }
    }

    @Test
    fun sessionToString_doesNotLeakTokens() = runTest {
        val session = provider.signIn("zikrul", "rahasia1")
        assertTrue(!session.toString().contains(session.accessToken))
        assertTrue(!session.toString().contains(session.refreshToken))
    }
}
