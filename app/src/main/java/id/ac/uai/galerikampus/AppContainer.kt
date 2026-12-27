package id.ac.uai.galerikampus

import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.DefaultAlbumRepository
import id.ac.uai.galerikampus.data.local.AlbumLocalDataSource
import id.ac.uai.galerikampus.data.remote.AlbumRemoteDataSource

/** Dependency injection manual: semua repository dibuat di sini. */
class AppContainer {
    val albumRepository: AlbumRepository by lazy {
        DefaultAlbumRepository(
            remote = AlbumRemoteDataSource.create(),
            local = AlbumLocalDataSource(),
        )
    }
}
