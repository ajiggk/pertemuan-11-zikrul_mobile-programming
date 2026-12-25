package id.ac.uai.galerikampus.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import id.ac.uai.galerikampus.AppContainer
import id.ac.uai.galerikampus.ui.albums.AlbumListRoute
import id.ac.uai.galerikampus.ui.albums.AlbumListViewModel
import id.ac.uai.galerikampus.ui.detail.AlbumDetailRoute
import id.ac.uai.galerikampus.ui.detail.AlbumDetailViewModel

object Routes {
    const val ALBUMS = "albums"
    const val ALBUM_DETAIL = "album/{${AlbumDetailViewModel.ARG_ALBUM_ID}}"

    fun albumDetail(albumId: Int) = "album/$albumId"
}

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Routes.ALBUMS) {
        composable(Routes.ALBUMS) {
            val viewModel: AlbumListViewModel =
                viewModel(factory = AlbumListViewModel.factory(container.albumRepository))
            AlbumListRoute(
                viewModel = viewModel,
                onAlbumClick = { album -> navController.navigate(Routes.albumDetail(album.id)) },
            )
        }

        composable(
            route = Routes.ALBUM_DETAIL,
            arguments = listOf(navArgument(AlbumDetailViewModel.ARG_ALBUM_ID) { type = NavType.IntType }),
        ) {
            val viewModel: AlbumDetailViewModel =
                viewModel(factory = AlbumDetailViewModel.factory(container.albumRepository))
            AlbumDetailRoute(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
    }
}
