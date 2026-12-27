package id.ac.uai.galerikampus.ui.location

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.ac.uai.galerikampus.data.event.CampusEvent
import id.ac.uai.galerikampus.ui.theme.GaleriKampusTheme
import java.util.Locale

/**
 * Layar "Lokasi Saya" (stateful): mengurus izin runtime dan lifecycle,
 * lalu meneruskan state ke [LocationContent] yang hanya menggambar UI.
 */
@Composable
fun LocationScreen(
    viewModel: LocationViewModel,
    onBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Launcher izin runtime. Dialog sistem HANYA muncul saat launch() dipanggil dari tombol.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val activity = context.findActivity()
        val shouldShowRationale = activity != null &&
            ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        viewModel.onPermissionResult(granted, shouldShowRationale)
    }

    // Skenario reopen / permission changed: cek ulang izin setiap layar kembali tampil.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenResumed()
    }

    LocationContent(
        state = uiState,
        onBack = onBack,
        onRequestLocation = {
            if (viewModel.isPermissionGranted()) {
                viewModel.fetchLocation()
            } else {
                permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        },
        onOpenAppSettings = { context.openAppSettings() },
        onOpenLocationSettings = { context.openLocationSettings() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationContent(
    state: LocationUiState,
    onBack: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lokasi Saya") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EventInfoCard(state.event)
            PrivacyNoteCard()
            StatusCard(state.status)

            Button(
                onClick = onRequestLocation,
                enabled = state.status != LocationStatus.Loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.status is LocationStatus.Idle || state.status is LocationStatus.Loading) {
                        "Tampilkan Lokasi Saya"
                    } else {
                        "Coba Lagi"
                    }
                )
            }

            val status = state.status
            if (status is LocationStatus.PermissionDenied && status.permanentlyDenied) {
                OutlinedButton(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka Pengaturan Izin Aplikasi")
                }
            }
            if (status is LocationStatus.Unavailable &&
                status.reason == UnavailableReason.SERVICES_DISABLED
            ) {
                OutlinedButton(onClick = onOpenLocationSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka Pengaturan Lokasi")
                }
            }

            Text(
                "Sumber data: ${state.sourceLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EventInfoCard(event: CampusEvent?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Event", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.size(8.dp))
            if (event == null) {
                Text("Event tidak ditemukan.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text(event.name, style = MaterialTheme.typography.titleMedium)
                Text("${event.venue} • ${event.schedule}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Pin lokasi event (perkiraan): ${formatCoordinate(event.pinLatitude)}, " +
                        formatCoordinate(event.pinLongitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrivacyNoteCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(Icons.Outlined.Shield, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                "Aplikasi hanya meminta lokasi PERKIRAAN, satu kali, setelah Anda menekan tombol. " +
                    "Koordinat tidak disimpan, tidak dicatat di log, dan tidak dikirim ke server.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StatusCard(status: LocationStatus) {
    when (status) {
        LocationStatus.Idle -> StatusMessage(
            icon = Icons.Outlined.MyLocation,
            title = "Belum ada lokasi",
            body = "Tekan tombol di bawah untuk melihat estimasi lokasi Anda terhadap pin event.",
        )

        LocationStatus.Loading -> Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                Spacer(Modifier.width(16.dp))
                Text("Membaca lokasi perkiraan…", style = MaterialTheme.typography.bodyLarge)
            }
        }

        is LocationStatus.Success -> StatusMessage(
            icon = Icons.Outlined.CheckCircle,
            title = "Lokasi perkiraan ditemukan",
            body = buildString {
                append("Latitude: ${formatCoordinate(status.latitude)}\n")
                append("Longitude: ${formatCoordinate(status.longitude)}")
                status.accuracyMeters?.let { append("\nAkurasi: ±${it.toInt()} m") }
                status.distanceToEventKm?.let {
                    append("\nPerkiraan jarak ke lokasi event: ${String.format(Locale.US, "%.1f", it)} km")
                }
            },
            accent = MaterialTheme.colorScheme.primary,
        )

        is LocationStatus.PermissionDenied -> StatusMessage(
            icon = Icons.Outlined.LocationOff,
            title = if (status.revokedWhileOpen) "Izin lokasi dicabut" else "Izin lokasi ditolak",
            body = when {
                status.revokedWhileOpen ->
                    "Izin dicabut dari Pengaturan, jadi hasil lokasi sebelumnya dihapus dari layar."
                status.permanentlyDenied ->
                    "Izin ditolak dan dialog tidak akan muncul lagi. Aktifkan izin Lokasi lewat Pengaturan bila ingin memakai fitur ini."
                else ->
                    "Tidak masalah, aplikasi tetap bisa dipakai. Fitur Lokasi Saya butuh izin lokasi perkiraan; tekan Coba Lagi bila berubah pikiran."
            },
            accent = MaterialTheme.colorScheme.error,
        )

        is LocationStatus.Unavailable -> StatusMessage(
            icon = Icons.Outlined.LocationOff,
            title = "Lokasi tidak tersedia",
            body = when (status.reason) {
                UnavailableReason.SERVICES_DISABLED ->
                    "Layanan lokasi di perangkat sedang mati. Nyalakan Lokasi lalu tekan Coba Lagi."
                UnavailableReason.NO_LOCATION ->
                    "Perangkat belum mendapat lokasi (hasil kosong). Coba lagi beberapa saat, atau di emulator set lokasi lewat Extended Controls."
            },
            accent = MaterialTheme.colorScheme.error,
        )

        is LocationStatus.Error -> StatusMessage(
            icon = Icons.Outlined.ErrorOutline,
            title = "Terjadi kesalahan",
            body = "Lokasi gagal dibaca: ${status.message}",
            accent = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
private fun StatusMessage(
    icon: ImageVector,
    title: String,
    body: String,
    accent: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp)) {
            Icon(icon, contentDescription = null, tint = accent)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = accent)
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun formatCoordinate(value: Double): String = String.format(Locale.US, "%.3f", value)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        .setData(Uri.fromParts("package", packageName, null))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}

private fun Context.openLocationSettings() {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { startActivity(intent) }
}

@Preview(showBackground = true)
@Composable
private fun LocationContentPreview() {
    GaleriKampusTheme {
        LocationContent(
            state = LocationUiState(
                event = CampusEvent("demo", "Seminar Nasional Informatika", "Auditorium Kampus UAI", "Sabtu, 09.00", -6.2355, 106.7996),
                sourceLabel = "Preview",
                status = LocationStatus.Success(-6.24, 106.8, 2000f, 0.6),
            ),
            onBack = {},
            onRequestLocation = {},
            onOpenAppSettings = {},
            onOpenLocationSettings = {},
        )
    }
}
