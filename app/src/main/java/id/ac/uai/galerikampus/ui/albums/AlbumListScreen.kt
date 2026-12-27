package id.ac.uai.galerikampus.ui.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.ui.common.EmptyView
import id.ac.uai.galerikampus.ui.common.ErrorView
import id.ac.uai.galerikampus.ui.common.LoadingView

@Composable
fun AlbumListRoute(
    viewModel: AlbumListViewModel,
    onAlbumClick: (Album) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenEvents: () -> Unit,
) {
    // Lifecycle-aware: berhenti mengoleksi saat aplikasi di background.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val favoriteError by viewModel.favoriteError.collectAsStateWithLifecycle()

    AlbumListScreen(
        uiState = uiState,
        query = query,
        onQueryChange = viewModel::onQueryChange,
        onUserFilterSelected = viewModel::onUserFilterSelected,
        onRefresh = viewModel::refresh,
        onRefreshErrorShown = viewModel::onRefreshErrorShown,
        onAlbumClick = onAlbumClick,
        message = favoriteError,
        onMessageShown = viewModel::onFavoriteErrorShown,
        topBarActions = {
            IconButton(onClick = onOpenEvents) {
                Icon(Icons.Outlined.Place, contentDescription = "Event Kampus & Lokasi Saya")
            }
            IconButton(onClick = onOpenAccount) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = "Akun & Sesi")
            }
        },
        albumTrailing = { album ->
            val isFavorite = album.id in favoriteIds
            IconButton(onClick = { viewModel.onToggleFavorite(album.id) }) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) "Hapus dari favorit" else "Tambah ke favorit",
                    tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumListScreen(
    uiState: AlbumListUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onUserFilterSelected: (Int?) -> Unit,
    onRefresh: () -> Unit,
    onRefreshErrorShown: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    message: String? = null,
    onMessageShown: () -> Unit = {},
    topBarActions: @Composable RowScope.() -> Unit = {},
    albumTrailing: @Composable (Album) -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Error refresh saat data lama masih ada -> snackbar, data tetap tampil.
    LaunchedEffect(uiState.refreshError) {
        val refreshMessage = uiState.refreshError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(refreshMessage)
        onRefreshErrorShown()
    }
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        onMessageShown()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galeri Kampus") },
                actions = {
                    IconButton(onClick = onRefresh, enabled = !uiState.isRefreshing) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
                    }
                    topBarActions()
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Cari judul album…") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (uiState.userIds.isNotEmpty()) {
                UserFilterRow(
                    userIds = uiState.userIds,
                    selectedUserId = uiState.selectedUserId,
                    onSelected = onUserFilterSelected,
                )
            }

            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                when (val content = uiState.content) {
                    AlbumListContent.Loading -> LoadingView("Memuat album…")
                    is AlbumListContent.Error -> ErrorView(content.message, onRetry = onRefresh)
                    is AlbumListContent.Empty -> EmptyView(
                        title = "Tidak ada album",
                        body = if (content.query.isBlank()) {
                            "Belum ada album untuk filter ini."
                        } else {
                            "Tidak ada album dengan judul \"${content.query}\"."
                        },
                    )
                    is AlbumListContent.Success -> AlbumList(
                        albums = content.albums,
                        onAlbumClick = onAlbumClick,
                        albumTrailing = albumTrailing,
                    )
                }
            }
        }
    }
}

@Composable
private fun UserFilterRow(
    userIds: List<Int>,
    selectedUserId: Int?,
    onSelected: (Int?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selectedUserId == null,
                onClick = { onSelected(null) },
                label = { Text("Semua") },
            )
        }
        items(userIds, key = { it }) { userId ->
            FilterChip(
                selected = selectedUserId == userId,
                onClick = { onSelected(if (selectedUserId == userId) null else userId) },
                label = { Text("User $userId") },
            )
        }
    }
}

@Composable
private fun AlbumList(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    albumTrailing: @Composable (Album) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                "${albums.size} album",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(albums, key = { it.id }) { album ->
            Card(onClick = { onAlbumClick(album) }, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PhotoAlbum, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(album.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Album #${album.id} • User ${album.userId}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    albumTrailing(album)
                }
            }
        }
    }
}
