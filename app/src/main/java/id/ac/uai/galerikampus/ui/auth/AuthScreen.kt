package id.ac.uai.galerikampus.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import id.ac.uai.galerikampus.data.auth.FakeAuthProvider

@Composable
fun AuthScreen(
    authState: AuthState,
    isSigningIn: Boolean,
    blockedRoute: String?,
    onSignIn: (username: String, password: String) -> Unit,
    onCancel: () -> Unit,
    onSimulateProtectedAccess: () -> Unit,
) {
    var username by rememberSaveable { mutableStateOf("") }
    // Password sengaja TIDAK memakai rememberSaveable agar tidak ikut tersimpan di saved state.
    var password by remember { mutableStateOf("") }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
            Text("Masuk ke Galeri Kampus", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Login diperlukan untuk membuka galeri dan menyimpan album favorit.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (blockedRoute != null) {
                Banner(
                    icon = Icons.Outlined.Lock,
                    text = "Akses ditolak: halaman \"$blockedRoute\" dilindungi. Silakan masuk; " +
                        "setelah berhasil Anda akan diarahkan ke halaman tersebut.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            when (authState) {
                is AuthState.Error -> Banner(Icons.Outlined.ErrorOutline, authState.message, MaterialTheme.colorScheme.error)
                is AuthState.SignedOut -> authState.message?.let {
                    Banner(Icons.Outlined.Info, it, MaterialTheme.colorScheme.primary)
                }
                else -> Unit
            }

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username") },
                singleLine = true,
                enabled = !isSigningIn,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                enabled = !isSigningIn,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                supportingText = { Text("Minimal ${FakeAuthProvider.MIN_PASSWORD_LENGTH} karakter") },
                modifier = Modifier.fillMaxWidth(),
            )

            if (isSigningIn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Memproses…")
                    Spacer(Modifier.width(12.dp))
                    TextButton(onClick = onCancel) { Text("Batal") }
                }
            } else {
                Button(onClick = { onSignIn(username, password) }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (authState is AuthState.Error) "Coba Lagi" else "Masuk")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    "Mode demo (FakeAuthProvider): username bebas, password minimal " +
                        "${FakeAuthProvider.MIN_PASSWORD_LENGTH} karakter. Jangan memakai password akun asli.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }

            OutlinedButton(onClick = onSimulateProtectedAccess, modifier = Modifier.fillMaxWidth()) {
                Text("Uji: buka Detail Album #1 tanpa login")
            }
        }
    }
}

@Composable
private fun Banner(icon: ImageVector, text: String, color: Color) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
