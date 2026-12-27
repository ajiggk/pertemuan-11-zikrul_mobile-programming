package id.ac.uai.galerikampus.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.data.model.Photo
import id.ac.uai.galerikampus.util.toUserMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class AlbumDetailUiState(
    val albumId: Int,
    val album: Album? = null,
    val isRefreshing: Boolean = false,
    val content: PhotosContent = PhotosContent.Loading,
    val selectedPhoto: Photo? = null,
    val refreshError: String? = null,
)

sealed interface PhotosContent {
    data object Loading : PhotosContent
    data class Success(val photos: List<Photo>) : PhotosContent
    data object Empty : PhotosContent
    data class Error(val message: String) : PhotosContent
}

private sealed interface LoadStatus {
    data object Idle : LoadStatus
    data object Loading : LoadStatus
    data class Failed(val message: String) : LoadStatus
}

class AlbumDetailViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: AlbumRepository,
) : ViewModel() {

    /** Diambil dari argumen navigasi; -1 bila tidak valid (tanpa !!). */
    val albumId: Int = savedStateHandle.get<Int>(ARG_ALBUM_ID) ?: -1

    // Disimpan di SavedStateHandle agar pilihan foto bertahan saat rotasi/process death.
    private val selectedPhotoId = savedStateHandle.getStateFlow<Int?>(KEY_SELECTED_PHOTO, null)
    private val loadStatus = MutableStateFlow<LoadStatus>(LoadStatus.Idle)
    private var loadJob: Job? = null

    private val album = repository.observeAlbums()
        .map { albums -> albums?.firstOrNull { it.id == albumId } }
        .distinctUntilChanged()

    val uiState: StateFlow<AlbumDetailUiState> = combine(
        album,
        repository.observePhotos(albumId),
        selectedPhotoId,
        loadStatus,
    ) { album, photos, selectedId, status ->
        AlbumDetailUiState(
            albumId = albumId,
            album = album,
            isRefreshing = status is LoadStatus.Loading && photos != null,
            content = when {
                photos == null && status is LoadStatus.Failed -> PhotosContent.Error(status.message)
                photos == null -> PhotosContent.Loading
                photos.isEmpty() -> PhotosContent.Empty
                else -> PhotosContent.Success(photos)
            },
            selectedPhoto = photos?.firstOrNull { it.id == selectedId },
            refreshError = (status as? LoadStatus.Failed)?.message?.takeIf { photos != null },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlbumDetailUiState(albumId = albumId),
    )

    init {
        loadPhotos()
    }

    fun loadPhotos() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            loadStatus.value = LoadStatus.Loading
            loadStatus.value = try {
                repository.refreshPhotos(albumId)
                LoadStatus.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadStatus.Failed(e.toUserMessage())
            }
        }
    }

    /** Selection: tap foto untuk memilih, tap lagi untuk batal memilih. */
    fun onPhotoClick(photoId: Int) {
        savedStateHandle[KEY_SELECTED_PHOTO] = if (selectedPhotoId.value == photoId) null else photoId
    }

    fun onRefreshErrorShown() {
        if (loadStatus.value is LoadStatus.Failed) loadStatus.value = LoadStatus.Idle
    }

    companion object {
        const val ARG_ALBUM_ID = "albumId"
        private const val KEY_SELECTED_PHOTO = "selectedPhotoId"

        fun factory(repository: AlbumRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlbumDetailViewModel(createSavedStateHandle(), repository) }
        }
    }
}
