package id.ac.uai.galerikampus.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import id.ac.uai.galerikampus.AppContainer
import id.ac.uai.galerikampus.ui.account.AccountScreen
import id.ac.uai.galerikampus.ui.albums.AlbumListRoute
import id.ac.uai.galerikampus.ui.albums.AlbumListViewModel
import id.ac.uai.galerikampus.ui.auth.AuthViewModel
import id.ac.uai.galerikampus.ui.detail.AlbumDetailRoute
import id.ac.uai.galerikampus.ui.detail.AlbumDetailViewModel

/** Graph protected: hanya dibuat oleh AppRoot saat AuthState.SignedIn. */
@Composable
fun MainGraph(
    container: AppContainer,
    userName: String,
    authViewModel: AuthViewModel,
    pendingDeepLink: Uri?,
    onDeepLinkConsumed: () -> Unit,
) {
    val navController = rememberNavController()

    // Deep link yang tadi ditolak saat SignedOut dibuka setelah berhasil masuk.
    LaunchedEffect(pendingDeepLink) {
        val uri = pendingDeepLink ?: return@LaunchedEffect
        onDeepLinkConsumed()
        runCatching { navController.navigate(uri) }
    }

    NavHost(navController = navController, startDestination = Routes.ALBUMS) {
        composable(Routes.ALBUMS) {
            val viewModel: AlbumListViewModel = viewModel(
                factory = AlbumListViewModel.factory(container.albumRepository, container.favoriteRepository),
            )
            AlbumListRoute(
                viewModel = viewModel,
                onAlbumClick = { album -> navController.navigate(Routes.albumDetail(album.id)) },
                onOpenAccount = { navController.navigate(Routes.ACCOUNT) },
            )
        }

        composable(
            route = Routes.ALBUM_DETAIL,
            arguments = listOf(navArgument(AlbumDetailViewModel.ARG_ALBUM_ID) { type = NavType.IntType }),
            deepLinks = listOf(navDeepLink { uriPattern = Routes.DEEP_LINK_ALBUM }),
        ) {
            val viewModel: AlbumDetailViewModel =
                viewModel(factory = AlbumDetailViewModel.factory(container.albumRepository))
            AlbumDetailRoute(viewModel = viewModel, onBack = { navController.popBackStack() })
        }

        composable(Routes.ACCOUNT) {
            val refreshFailureSimulated by authViewModel.refreshFailureSimulated.collectAsStateWithLifecycle()
            AccountScreen(
                userName = userName,
                refreshFailureSimulated = refreshFailureSimulated,
                onBack = { navController.popBackStack() },
                onSimulateExpiredToken = authViewModel::simulateExpiredAccessToken,
                onRefreshFailureSimulatedChange = authViewModel::setRefreshFailureSimulated,
                onSignOut = authViewModel::signOut,
            )
        }
    }
}
