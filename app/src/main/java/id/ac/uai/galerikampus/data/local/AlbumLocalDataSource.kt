package id.ac.uai.galerikampus.data.local

import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Cache lokal di memori. Menjadi "single source of truth" yang di-observe UI:
 * data lama tetap tampil saat refresh gagal (offline).
 */
class AlbumLocalDataSource {

    /** null = belum pernah berhasil dimuat. */
    private val _albums = MutableStateFlow<List<Album>?>(null)
    val albums: StateFlow<List<Album>?> = _albums.asStateFlow()

    private val _photosByAlbum = MutableStateFlow<Map<Int, List<Photo>>>(emptyMap())
    val photosByAlbum: StateFlow<Map<Int, List<Photo>>> = _photosByAlbum.asStateFlow()

    fun saveAlbums(albums: List<Album>) {
        _albums.value = albums
    }

    fun savePhotos(albumId: Int, photos: List<Photo>) {
        _photosByAlbum.update { current -> current + (albumId to photos) }
    }
}
