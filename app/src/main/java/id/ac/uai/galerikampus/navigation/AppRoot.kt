package id.ac.uai.galerikampus.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ac.uai.galerikampus.AppContainer
import id.ac.uai.galerikampus.ui.auth.AuthState
import id.ac.uai.galerikampus.ui.auth.AuthViewModel

/**
 * AUTH GATE. Satu-satunya tempat yang memutuskan graph mana yang boleh tampil:
 * - Loading   -> splash (membaca session tersimpan)
 * - SignedIn  -> MainGraph (semua layar protected)
 * - SignedOut/Error -> AuthGraph
 * Karena MainGraph tidak pernah dibuat saat SignedOut, route protected tidak mungkin terbuka.
 */
@Composable
fun AppRoot(
    container: AppContainer,
    authViewModel: AuthViewModel,
    deepLinkViewModel: DeepLinkViewModel,
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val pendingDeepLink by deepLinkViewModel.pendingDeepLink.collectAsStateWithLifecycle()

    when (val state = authState) {
        AuthState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is AuthState.SignedIn -> MainGraph(
            container = container,
            userName = state.userName,
            authViewModel = authViewModel,
            pendingDeepLink = pendingDeepLink,
            onDeepLinkConsumed = deepLinkViewModel::onDeepLinkConsumed,
        )

        is AuthState.SignedOut, is AuthState.Error -> AuthGraph(
            authState = state,
            authViewModel = authViewModel,
            blockedDeepLink = pendingDeepLink,
            onSimulateProtectedAccess = deepLinkViewModel::onDeepLinkReceived,
        )
    }
}
