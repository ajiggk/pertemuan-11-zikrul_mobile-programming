package id.ac.uai.galerikampus.ui.albums

import id.ac.uai.galerikampus.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeAlbumRepository()
    private val favoriteRepository = FakeFavoriteRepository()

    /** uiState memakai WhileSubscribed, jadi perlu kolektor selama test. */
    private fun TestScope.createViewModel(): AlbumListViewModel {
        val viewModel = AlbumListViewModel(repository, favoriteRepository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun normal_loadingThenSuccess() = runTest {
        val viewModel = createViewModel()
        runCurrent()
        assertEquals(AlbumListContent.Loading, viewModel.uiState.value.content)

        advanceUntilIdle()
        val content = viewModel.uiState.value.content
        assertTrue(content is AlbumListContent.Success)
        assertEquals(3, (content as AlbumListContent.Success).albums.size)
    }

    @Test
    fun rapidSearch_onlyAppliedAfterDebounce() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        // Ketik 5 karakter dengan jeda 50 ms (lebih cepat dari debounce 400 ms).
        "omnis".forEachIndexed { index, _ ->
            viewModel.onQueryChange("omnis".substring(0, index + 1))
            advanceTimeBy(50)
        }
        // Belum lewat 400 ms sejak ketikan terakhir -> daftar belum terfilter.
        assertEquals(3, (viewModel.uiState.value.content as AlbumListContent.Success).albums.size)

        advanceTimeBy(AlbumListViewModel.SEARCH_DEBOUNCE_MS)
        runCurrent()
        val albums = (viewModel.uiState.value.content as AlbumListContent.Success).albums
        assertEquals(listOf(3), albums.map { it.id })
    }

    @Test
    fun queryWithoutResult_showsEmpty() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onQueryChange("tidak-ada")
        advanceUntilIdle()

        assertEquals(AlbumListContent.Empty("tidak-ada"), viewModel.uiState.value.content)
    }

    @Test
    fun userFilterCombinedWithQuery() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onUserFilterSelected(1)
        viewModel.onQueryChange("sunt")
        advanceUntilIdle()

        val albums = (viewModel.uiState.value.content as AlbumListContent.Success).albums
        assertEquals(listOf(2), albums.map { it.id })
        assertEquals(listOf(1, 2), viewModel.uiState.value.userIds)
    }

    @Test
    fun offlineFirstLoad_showsError_thenRetrySucceeds() = runTest {
        repository.refreshError = UnknownHostException("offline")
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is AlbumListContent.Error)

        // Koneksi pulih -> Retry
        repository.refreshError = null
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.content is AlbumListContent.Success)
        assertEquals(2, repository.refreshCount)
    }

    @Test
    fun offlineRefreshWithCache_keepsDataAndShowsMessage() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        repository.refreshError = UnknownHostException("offline")
        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.content is AlbumListContent.Success) // data lama tetap tampil
        assertTrue(state.refreshError != null)

        viewModel.onRefreshErrorShown()
        runCurrent()
        assertNull(viewModel.uiState.value.refreshError)
    }
}

class FakeFavoriteRepository : id.ac.uai.galerikampus.data.favorite.FavoriteRepository {
    private val state = kotlinx.coroutines.flow.MutableStateFlow<Set<Int>>(emptySet())
    override val favorites: kotlinx.coroutines.flow.StateFlow<Set<Int>> = state
    override suspend fun toggleFavorite(albumId: Int) {
        state.value = if (albumId in state.value) state.value - albumId else state.value + albumId
    }
}
