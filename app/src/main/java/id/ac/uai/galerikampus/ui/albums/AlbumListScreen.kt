package id.ac.uai.galerikampus.ui.albums

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.ac.uai.galerikampus.data.model.Album
import id.ac.uai.galerikampus.ui.common.EmptyView
import id.ac.uai.galerikampus.ui.common.ErrorView
import id.ac.uai.galerikampus.ui.common.LoadingView

@Composable
fun AlbumListRoute(
    viewModel: AlbumListViewModel,
    onAlbumClick: (Album) -> Unit,
) {
    AlbumListScreen(
        uiState = viewModel.uiState,
        onRetry = viewModel::loadAlbums,
        onAlbumClick = onAlbumClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumListScreen(
    uiState: AlbumListUiState,
    onRetry: () -> Unit,
    onAlbumClick: (Album) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galeri Kampus") },
                actions = {
                    IconButton(onClick = onRetry, enabled = uiState !is AlbumListUiState.Loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState) {
                AlbumListUiState.Loading -> LoadingView("Memuat album…")
                is AlbumListUiState.Error -> ErrorView(uiState.message, onRetry = onRetry)
                AlbumListUiState.Empty -> EmptyView("Tidak ada album", "Server tidak mengembalikan album.")
                is AlbumListUiState.Success -> AlbumList(uiState.albums, onAlbumClick)
            }
        }
    }
}

@Composable
private fun AlbumList(albums: List<Album>, onAlbumClick: (Album) -> Unit) {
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
                    modifier = Modifier.padding(16.dp),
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
                }
            }
        }
    }
}
