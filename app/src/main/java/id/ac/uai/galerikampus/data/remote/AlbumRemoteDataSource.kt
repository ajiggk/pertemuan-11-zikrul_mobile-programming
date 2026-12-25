package id.ac.uai.galerikampus.data.remote

import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Satu-satunya kelas yang tahu soal Retrofit. Mengubah DTO menjadi model domain
 * dan membuang item yang datanya tidak lengkap.
 */
class AlbumRemoteDataSource(private val api: JsonPlaceholderApi) {

    suspend fun fetchAlbums(): List<Album> = api.getAlbums().mapNotNull { dto ->
        val id = dto.id ?: return@mapNotNull null
        Album(id = id, userId = dto.userId ?: 0, title = dto.title.orEmpty())
    }

    suspend fun fetchPhotos(albumId: Int): List<Photo> = api.getPhotos(albumId).mapNotNull { dto ->
        val id = dto.id ?: return@mapNotNull null
        Photo(
            id = id,
            albumId = dto.albumId ?: albumId,
            title = dto.title.orEmpty(),
            thumbnailUrl = dto.thumbnailUrl ?: dto.url.orEmpty(),
            url = dto.url ?: dto.thumbnailUrl.orEmpty(),
        )
    }

    companion object {
        private const val BASE_URL = "https://jsonplaceholder.typicode.com/"

        fun create(): AlbumRemoteDataSource {
            val api = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(JsonPlaceholderApi::class.java)
            return AlbumRemoteDataSource(api)
        }
    }
}
