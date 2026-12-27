package id.ac.uai.galerikampus.ui.albums

import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeAlbumRepository : AlbumRepository {
    private val cache = MutableStateFlow<List<Album>?>(null)
    private val photoCache = MutableStateFlow<Map<Int, List<Photo>>>(emptyMap())

    var serverAlbums = listOf(
        Album(id = 1, userId = 1, title = "quidem molestiae enim"),
        Album(id = 2, userId = 1, title = "sunt qui excepturi"),
        Album(id = 3, userId = 2, title = "omnis laborum odio"),
    )

    /** Bila diisi, refresh berikutnya akan gagal dengan exception ini (simulasi offline). */
    var refreshError: Exception? = null
    var refreshCount = 0
        private set

    override fun observeAlbums(): Flow<List<Album>?> = cache

    override suspend fun refreshAlbums() {
        refreshCount++
        delay(100)
        refreshError?.let { throw it }
        cache.value = serverAlbums
    }

    override fun observePhotos(albumId: Int): Flow<List<Photo>?> = photoCache.map { it[albumId] }

    override suspend fun refreshPhotos(albumId: Int) {
        delay(100)
        photoCache.value = photoCache.value + (albumId to emptyList())
    }
}
