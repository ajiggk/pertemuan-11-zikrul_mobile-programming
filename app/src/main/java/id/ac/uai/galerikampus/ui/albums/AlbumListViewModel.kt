package id.ac.uai.galerikampus.ui.albums

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.util.toUserMessage
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

/** Semua kemungkinan tampilan layar daftar album. */
sealed interface AlbumListUiState {
    data object Loading : AlbumListUiState
    data class Success(val albums: List<Album>) : AlbumListUiState
    data object Empty : AlbumListUiState
    data class Error(val message: String) : AlbumListUiState
}

class AlbumListViewModel(private val repository: AlbumRepository) : ViewModel() {

    /** UI state yang dibaca Composable. Hanya ViewModel yang boleh mengubahnya. */
    var uiState: AlbumListUiState by mutableStateOf(AlbumListUiState.Loading)
        private set

    init {
        loadAlbums()
    }

    /** Dipanggil saat layar dibuka dan saat tombol Coba Lagi ditekan. */
    fun loadAlbums() {
        viewModelScope.launch {
            uiState = AlbumListUiState.Loading
            uiState = try {
                val albums = repository.getAlbums()
                if (albums.isEmpty()) AlbumListUiState.Empty else AlbumListUiState.Success(albums)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AlbumListUiState.Error(e.toUserMessage())
            }
        }
    }

    companion object {
        fun factory(repository: AlbumRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlbumListViewModel(repository) }
        }
    }
}
