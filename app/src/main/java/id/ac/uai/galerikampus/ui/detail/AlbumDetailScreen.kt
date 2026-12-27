package id.ac.uai.galerikampus.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ac.uai.galerikampus.data.model.Photo
import id.ac.uai.galerikampus.ui.common.EmptyView
import id.ac.uai.galerikampus.ui.common.ErrorView
import id.ac.uai.galerikampus.ui.common.LoadingView

@Composable
fun AlbumDetailRoute(
    viewModel: AlbumDetailViewModel,
    onBack: () -> Unit,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AlbumDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onRetry = viewModel::loadPhotos,
        onPhotoClick = viewModel::onPhotoClick,
        onRefreshErrorShown = viewModel::onRefreshErrorShown,
        topBarActions = topBarActions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    uiState: AlbumDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onPhotoClick: (Int) -> Unit,
    onRefreshErrorShown: () -> Unit,
    topBarActions: @Composable RowScope.() -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.refreshError) {
        val message = uiState.refreshError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onRefreshErrorShown()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        uiState.album?.title ?: "Album #${uiState.albumId}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = topBarActions,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRetry,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (val content = uiState.content) {
                PhotosContent.Loading -> LoadingView("Memuat foto…")
                is PhotosContent.Error -> ErrorView(content.message, onRetry = onRetry)
                PhotosContent.Empty -> EmptyView("Album kosong", "Album ini belum memiliki foto.")
                is PhotosContent.Success -> PhotoGrid(
                    photos = content.photos,
                    selectedPhoto = uiState.selectedPhoto,
                    onPhotoClick = onPhotoClick,
                )
            }
        }
    }
}

@Composable
private fun PhotoGrid(
    photos: List<Photo>,
    selectedPhoto: Photo?,
    onPhotoClick: (Int) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 96.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SelectedPhotoCard(selectedPhoto = selectedPhoto, totalPhotos = photos.size)
        }
        items(photos, key = { it.id }) { photo ->
            val isSelected = photo.id == selectedPhoto?.id
            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .then(
                        if (isSelected) {
                            Modifier.border(4.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onPhotoClick(photo.id) },
                contentAlignment = Alignment.BottomStart,
            ) {
                AsyncImage(
                    model = photo.thumbnailUrl,
                    contentDescription = photo.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    "#${photo.id}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .padding(6.dp)
                        .background(Color(0x66000000), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SelectedPhotoCard(selectedPhoto: Photo?, totalPhotos: Int) {
    Card(modifier = Modifier.fillMaxWidth()) {
        if (selectedPhoto == null) {
            Text(
                "$totalPhotos foto • tap foto untuk memilih",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = selectedPhoto.thumbnailUrl,
                    contentDescription = selectedPhoto.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Foto dipilih: #${selectedPhoto.id}", style = MaterialTheme.typography.labelLarge)
                    Text(selectedPhoto.title, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}
