package id.ac.uai.galerikampus.data

import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import id.ac.uai.galerikampus.data.remote.AlbumRemoteDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository = pintu masuk data untuk ViewModel.
 * ViewModel tidak tahu bahwa datanya berasal dari Retrofit.
 */
interface AlbumRepository {
    suspend fun getAlbums(): List<Album>
    suspend fun getPhotos(albumId: Int): List<Photo>
}

class DefaultAlbumRepository(
    private val remote: AlbumRemoteDataSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AlbumRepository {

    override suspend fun getAlbums(): List<Album> = withContext(ioDispatcher) {
        remote.fetchAlbums()
    }

    override suspend fun getPhotos(albumId: Int): List<Photo> = withContext(ioDispatcher) {
        remote.fetchPhotos(albumId)
    }
}
