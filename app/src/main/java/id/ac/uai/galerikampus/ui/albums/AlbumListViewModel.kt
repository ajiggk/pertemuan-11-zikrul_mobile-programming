package id.ac.uai.galerikampus.ui.albums

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.util.toUserMessage
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

data class AlbumListUiState(
    val selectedUserId: Int? = null,
    val userIds: List<Int> = emptyList(),
    val isRefreshing: Boolean = false,
    val content: AlbumListContent = AlbumListContent.Loading,
    /** Error refresh saat data lama masih ada (ditampilkan sebagai snackbar). */
    val refreshError: String? = null,
)

sealed interface AlbumListContent {
    data object Loading : AlbumListContent
    data class Success(val albums: List<Album>) : AlbumListContent
    data class Empty(val query: String) : AlbumListContent
    data class Error(val message: String) : AlbumListContent
}

private sealed interface RefreshStatus {
    data object Idle : RefreshStatus
    data object Refreshing : RefreshStatus
    data class Failed(val message: String) : RefreshStatus
}

@OptIn(FlowPreview::class)
class AlbumListViewModel(private val repository: AlbumRepository) : ViewModel() {

    // Teks search mentah, langsung dipakai TextField (tidak di-debounce).
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val selectedUserId = MutableStateFlow<Int?>(null)
    private val refreshStatus = MutableStateFlow<RefreshStatus>(RefreshStatus.Idle)
    private var refreshJob: Job? = null

    /**
     * Pipeline search reaktif (tanpa tombol Submit):
     * map (normalisasi) -> debounce (tunggu user berhenti mengetik) -> distinctUntilChanged.
     * Query kosong tidak ditunda agar daftar langsung kembali utuh.
     */
    private val debouncedQuery = _query
        .map { it.trim().lowercase() }
        .debounce { text -> if (text.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }
        .distinctUntilChanged()

    /** combine: gabungkan data album + query + filter user menjadi hasil terfilter. */
    private val filteredAlbums = combine(
        repository.observeAlbums(),
        debouncedQuery,
        selectedUserId,
    ) { albums, query, userId ->
        albums?.filter { album ->
            (userId == null || album.userId == userId) &&
                (query.isEmpty() || album.title.lowercase().contains(query))
        }
    }

    val uiState: StateFlow<AlbumListUiState> = combine(
        repository.observeAlbums(),
        filteredAlbums,
        debouncedQuery,
        selectedUserId,
        refreshStatus,
    ) { albums, filtered, query, userId, status ->
        val content = when {
            albums == null && status is RefreshStatus.Failed -> AlbumListContent.Error(status.message)
            albums == null || filtered == null -> AlbumListContent.Loading
            filtered.isEmpty() -> AlbumListContent.Empty(query)
            else -> AlbumListContent.Success(filtered)
        }
        AlbumListUiState(
            selectedUserId = userId,
            userIds = albums.orEmpty().map { it.userId }.distinct().sorted(),
            isRefreshing = status is RefreshStatus.Refreshing && albums != null,
            content = content,
            refreshError = (status as? RefreshStatus.Failed)?.message?.takeIf { albums != null },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AlbumListUiState(),
    )

    init {
        refresh()
    }

    fun onQueryChange(text: String) {
        _query.value = text
    }

    fun onUserFilterSelected(userId: Int?) {
        selectedUserId.value = userId
    }

    /** Dipakai untuk refresh, pull-to-refresh, dan tombol Retry. */
    fun refresh() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            refreshStatus.value = RefreshStatus.Refreshing
            refreshStatus.value = try {
                repository.refreshAlbums()
                RefreshStatus.Idle
            } catch (e: CancellationException) {
                throw e // jangan menelan pembatalan coroutine
            } catch (e: Exception) {
                RefreshStatus.Failed(e.toUserMessage())
            }
        }
    }

    fun onRefreshErrorShown() {
        if (refreshStatus.value is RefreshStatus.Failed) refreshStatus.value = RefreshStatus.Idle
    }

    companion object {
        const val SEARCH_DEBOUNCE_MS = 400L

        fun factory(repository: AlbumRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AlbumListViewModel(repository) }
        }
    }
}
