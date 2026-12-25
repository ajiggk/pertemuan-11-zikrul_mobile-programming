package id.ac.uai.galerikampus.ui.detail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.model.Photo
import id.ac.uai.galerikampus.util.toUserMessage
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

sealed interface AlbumDetailUiState {
    data object Loading : AlbumDetailUiState
    data class Success(val photos: List<Photo>) : AlbumDetailUiState
    data object Empty : AlbumDetailUiState
    data class Error(val message: String) : AlbumDetailUiState
}

/** Detail album berdasarkan ID yang dipilih di layar daftar. */
class AlbumDetailViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: AlbumRepository,
) : ViewModel() {

    /** Diambil dari argumen navigasi; -1 bila tidak valid (tanpa !!). */
    val albumId: Int = savedStateHandle.get<Int>(ARG_ALBUM_ID) ?: -1

    var uiState: AlbumDetailUiState by mutableStateOf(AlbumDetailUiState.Loading)
        private set

    init {
        loadPhotos()
    }

    fun loadPhotos() {
        viewModelScope.launch {
            uiState = AlbumDetailUiState.Loading
            uiState = try {
                val photos = repository.getPhotos(albumId)
                if (photos.isEmpty()) AlbumDetailUiState.Empty else AlbumDetailUiState.Success(photos)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AlbumDetailUiState.Error(e.toUserMessage())
            }
        }
    }

    companion object {
        const val ARG_ALBUM_ID = "albumId"

        fun factory(repository: AlbumRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlbumDetailViewModel(createSavedStateHandle(), repository) }
        }
    }
}
