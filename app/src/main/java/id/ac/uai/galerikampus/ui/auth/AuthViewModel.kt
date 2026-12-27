package id.ac.uai.galerikampus.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.auth.AuthRepository
import id.ac.uai.galerikampus.data.auth.SessionState
import id.ac.uai.galerikampus.data.auth.SignInResult
import id.ac.uai.galerikampus.data.auth.SignOutReason
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** State autentikasi yang dibaca root navigation (auth gate). */
sealed interface AuthState {
    data object Loading : AuthState
    data class SignedOut(val message: String? = null) : AuthState
    data class SignedIn(val userName: String) : AuthState
    data class Error(val message: String) : AuthState
}

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val signInError = MutableStateFlow<String?>(null)
    private val infoMessage = MutableStateFlow<String?>(null)

    private val _isSigningIn = MutableStateFlow(false)
    val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

    val refreshFailureSimulated: StateFlow<Boolean> = repository.refreshFailureSimulated

    private var signInJob: Job? = null

    val authState: StateFlow<AuthState> = combine(
        repository.sessionState,
        signInError,
        infoMessage,
    ) { session, error, info ->
        when (session) {
            SessionState.Restoring -> AuthState.Loading
            is SessionState.Active -> AuthState.SignedIn(session.userName)
            is SessionState.SignedOut -> when {
                error != null -> AuthState.Error(error)
                info != null -> AuthState.SignedOut(info)
                session.reason == SignOutReason.SESSION_EXPIRED ->
                    AuthState.SignedOut("Sesi Anda berakhir. Silakan masuk lagi.")
                session.reason == SignOutReason.USER_LOGOUT ->
                    AuthState.SignedOut("Anda sudah keluar.")
                else -> AuthState.SignedOut()
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthState.Loading,
    )

    fun signIn(username: String, password: String) {
        if (signInJob?.isActive == true) return
        clearMessages()
        signInJob = viewModelScope.launch {
            _isSigningIn.value = true
            try {
                val result = repository.signIn(username, password)
                if (result is SignInResult.Failure) signInError.value = result.message
            } finally {
                _isSigningIn.value = false
            }
        }
    }

    /** Skenario "sign-in cancel": batalkan proses, tetap SignedOut. */
    fun cancelSignIn() {
        if (signInJob?.isActive != true) return
        signInJob?.cancel()
        infoMessage.value = "Proses masuk dibatalkan."
    }

    fun signOut() {
        clearMessages()
        viewModelScope.launch { repository.signOut() }
    }

    fun clearMessages() {
        signInError.value = null
        infoMessage.value = null
    }

    // --- Simulasi pengujian ---
    fun simulateExpiredAccessToken() = repository.simulateExpiredAccessToken()

    fun setRefreshFailureSimulated(enabled: Boolean) = repository.setRefreshFailureSimulated(enabled)

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { AuthViewModel(repository) }
        }
    }
}
