package id.ac.uai.galerikampus.data.favorite

import id.ac.uai.galerikampus.data.auth.AuthRepository
import id.ac.uai.galerikampus.data.auth.ProtectedApi
import id.ac.uai.galerikampus.data.auth.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Aksi favorit album = protected action (NIM digit 4: Book/Library, favorite memerlukan login).
 */
interface FavoriteRepository {
    val favorites: StateFlow<Set<Int>>

    /** Butuh session valid. Bisa melempar SessionExpiredException atau error jaringan. */
    suspend fun toggleFavorite(albumId: Int)
}

class DefaultFavoriteRepository(
    private val authRepository: AuthRepository,
    private val protectedApi: ProtectedApi,
    externalScope: CoroutineScope,
) : FavoriteRepository {

    private val _favorites = MutableStateFlow<Set<Int>>(emptySet())
    override val favorites: StateFlow<Set<Int>> = _favorites.asStateFlow()

    init {
        // Cleanup: favorit milik session lama dihapus saat logout/expired.
        externalScope.launch {
            authRepository.sessionState.collect { state ->
                if (state !is SessionState.Active) _favorites.value = emptySet()
            }
        }
    }

    override suspend fun toggleFavorite(albumId: Int) {
        // Server memeriksa access token; 401 ditangani (refresh sekali) oleh AuthRepository.
        authRepository.withValidSession { accessToken -> protectedApi.verifyAccess(accessToken) }
        _favorites.update { current -> if (albumId in current) current - albumId else current + albumId }
    }
}
