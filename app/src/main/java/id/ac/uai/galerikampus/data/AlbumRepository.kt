package id.ac.uai.galerikampus.data

import id.ac.uai.galerikampus.data.local.AlbumLocalDataSource
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import id.ac.uai.galerikampus.data.remote.AlbumRemoteDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Kontrak repository:
 * - Flow  -> untuk OBSERVE data yang bisa berubah terus (stream).
 * - suspend -> untuk operasi SEKALI JALAN (refresh dari jaringan).
 */
interface AlbumRepository {
    /** Stream daftar album dari cache; null bila belum pernah dimuat. */
    fun observeAlbums(): Flow<List<Album>?>

    /** Ambil ulang album dari API lalu simpan ke cache. Melempar exception bila gagal. */
    suspend fun refreshAlbums()

    fun observePhotos(albumId: Int): Flow<List<Photo>?>

    suspend fun refreshPhotos(albumId: Int)
}

class DefaultAlbumRepository(
    private val remote: AlbumRemoteDataSource,
    private val local: AlbumLocalDataSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AlbumRepository {

    override fun observeAlbums(): Flow<List<Album>?> = local.albums

    override suspend fun refreshAlbums() = withContext(ioDispatcher) {
        local.saveAlbums(remote.fetchAlbums())
    }

    override fun observePhotos(albumId: Int): Flow<List<Photo>?> = local.photosByAlbum
        .map { photosByAlbum -> photosByAlbum[albumId] }
        .distinctUntilChanged()

    override suspend fun refreshPhotos(albumId: Int) = withContext(ioDispatcher) {
        local.savePhotos(albumId, remote.fetchPhotos(albumId))
    }
}
