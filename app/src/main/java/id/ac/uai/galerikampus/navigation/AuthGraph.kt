package id.ac.uai.galerikampus.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import id.ac.uai.galerikampus.ui.auth.AuthScreen
import id.ac.uai.galerikampus.ui.auth.AuthState
import id.ac.uai.galerikampus.ui.auth.AuthViewModel

/** Graph untuk pengguna yang belum masuk. Tidak berisi satu pun route protected. */
@Composable
fun AuthGraph(
    authState: AuthState,
    authViewModel: AuthViewModel,
    blockedDeepLink: Uri?,
    onSimulateProtectedAccess: (Uri) -> Unit,
) {
    val navController = rememberNavController()
    val isSigningIn by authViewModel.isSigningIn.collectAsStateWithLifecycle()

    NavHost(navController = navController, startDestination = Routes.SIGN_IN) {
        composable(Routes.SIGN_IN) {
            AuthScreen(
                authState = authState,
                isSigningIn = isSigningIn,
                blockedRoute = blockedDeepLink?.toString(),
                onSignIn = authViewModel::signIn,
                onCancel = authViewModel::cancelSignIn,
                onSimulateProtectedAccess = {
                    onSimulateProtectedAccess(Uri.parse(Routes.DEEP_LINK_ALBUM.replace("{albumId}", "1")))
                },
            )
        }
    }
}
