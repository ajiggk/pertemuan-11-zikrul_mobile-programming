package id.ac.uai.galerikampus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import id.ac.uai.galerikampus.navigation.AppRoot
import id.ac.uai.galerikampus.navigation.DeepLinkViewModel
import id.ac.uai.galerikampus.ui.auth.AuthViewModel
import id.ac.uai.galerikampus.ui.theme.GaleriKampusTheme

class MainActivity : ComponentActivity() {

    private val container by lazy { (application as GaleriKampusApp).container }

    // Di-scope ke Activity: AuthState tetap konsisten saat rotasi.
    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModel.factory(container.authRepository)
    }
    private val deepLinkViewModel: DeepLinkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Saat Activity dibuat ulang (rotasi), sistem mengirim ulang intent awal:
        // jangan proses deep link yang sama dua kali.
        if (savedInstanceState == null) {
            consumeDeepLink(intent)
        } else {
            intent?.data = null
        }
        setContent {
            GaleriKampusTheme {
                AppRoot(
                    container = container,
                    authViewModel = authViewModel,
                    deepLinkViewModel = deepLinkViewModel,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeDeepLink(intent)
    }

    /**
     * Deep link TIDAK langsung diberikan ke NavHost. Disimpan dulu, lalu AppRoot yang
     * memutuskan: dibuka (SignedIn) atau ditolak dan diarahkan ke login (SignedOut).
     */
    private fun consumeDeepLink(intent: Intent?) {
        if (intent == null) return
        val uri = intent.data ?: return
        deepLinkViewModel.onDeepLinkReceived(uri)
        intent.data = null // cegah NavHost memproses intent ini secara otomatis
    }
}
