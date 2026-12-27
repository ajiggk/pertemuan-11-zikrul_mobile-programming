package id.ac.uai.galerikampus.data.remote

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** API palsu: menguji pemetaan DTO -> model tanpa jaringan. */
private class FakeApi : JsonPlaceholderApi {
    override suspend fun getAlbums() = listOf(
        AlbumDto(userId = 1, id = 1, title = "album satu"),
        AlbumDto(userId = 1, id = null, title = "tanpa id"), // data rusak, harus dibuang
        AlbumDto(userId = null, id = 3, title = null),
    )

    override suspend fun getPhotos(albumId: Int) = listOf(
        PhotoDto(albumId = albumId, id = 10, title = "foto", url = "https://picsum.photos/seed/10/600", thumbnailUrl = null),
    )
}

class RemoteMappingTest {
    private val dataSource = AlbumRemoteDataSource(FakeApi())

    @Test
    fun albumsWithoutId_areDropped_andNullFieldsGetDefaults() = runTest {
        val albums = dataSource.fetchAlbums()
        assertEquals(listOf(1, 3), albums.map { it.id })
        assertEquals("", albums[1].title)
        assertEquals(0, albums[1].userId)
    }

    @Test
    fun missingThumbnail_fallsBackToUrl() = runTest {
        val photo = dataSource.fetchPhotos(albumId = 1).single()
        assertEquals("https://picsum.photos/seed/10/600", photo.thumbnailUrl)
        assertEquals(1, photo.albumId)
    }
}
