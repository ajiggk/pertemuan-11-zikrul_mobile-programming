package id.ac.uai.galerikampus.data.remote

import retrofit2.http.GET
import retrofit2.http.Path

/** Endpoint REST yang dipakai (https://jsonplaceholder.typicode.com). */
interface JsonPlaceholderApi {
    @GET("albums")
    suspend fun getAlbums(): List<AlbumDto>

    @GET("albums/{albumId}/photos")
    suspend fun getPhotos(@Path("albumId") albumId: Int): List<PhotoDto>
}

/** DTO dibuat nullable karena Gson tidak menjamin field non-null dari JSON. */
data class AlbumDto(
    val userId: Int?,
    val id: Int?,
    val title: String?,
)

data class PhotoDto(
    val albumId: Int?,
    val id: Int?,
    val title: String?,
    val url: String?,
    val thumbnailUrl: String?,
)
