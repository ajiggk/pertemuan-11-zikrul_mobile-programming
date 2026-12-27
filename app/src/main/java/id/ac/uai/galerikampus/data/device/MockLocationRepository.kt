package id.ac.uai.galerikampus.data.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

/**
 * Fallback bila perangkat TIDAK punya Google Play services (lihat AppContainer).
 * Mengembalikan koordinat dummy area Jakarta Selatan, tetapi alur izin tetap
 * sama persis: tanpa izin, hasilnya PermissionMissing.
 */
class MockLocationRepository(context: Context) : LocationRepository {

    private val appContext = context.applicationContext

    override val sourceLabel: String = "Mock repository (Google Play services tidak tersedia)"

    override fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    override suspend fun getCurrentLocation(): LocationResult {
        if (!hasLocationPermission()) return LocationResult.PermissionMissing
        delay(800) // simulasi waktu pembacaan agar state Loading terlihat
        return LocationResult.Success(
            DeviceLocation(latitude = -6.24, longitude = 106.80, accuracyMeters = 2000f)
        )
    }
}
