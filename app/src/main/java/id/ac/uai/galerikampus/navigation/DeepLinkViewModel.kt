package id.ac.uai.galerikampus.navigation

import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Menyimpan deep link yang belum boleh dibuka (karena SignedOut).
 * Disimpan di ViewModel agar tidak hilang saat rotasi.
 */
class DeepLinkViewModel : ViewModel() {
    private val _pendingDeepLink = MutableStateFlow<Uri?>(null)
    val pendingDeepLink: StateFlow<Uri?> = _pendingDeepLink.asStateFlow()

    fun onDeepLinkReceived(uri: Uri) {
        _pendingDeepLink.value = uri
    }

    fun onDeepLinkConsumed() {
        _pendingDeepLink.value = null
    }
}
