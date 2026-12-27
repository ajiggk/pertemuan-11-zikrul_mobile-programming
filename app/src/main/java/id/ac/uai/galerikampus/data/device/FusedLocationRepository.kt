package id.ac.uai.galerikampus.data.device

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

/**
 * Implementasi nyata memakai FusedLocationProviderClient dari Google Play services.
 */
class FusedLocationRepository(context: Context) : LocationRepository {

    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)

    override val sourceLabel: String = "Google Play services (FusedLocationProviderClient)"

    override fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    // Izin sudah dicek di baris pertama fungsi dan SecurityException tetap ditangkap.
    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): LocationResult {
        // 1. Titik pengecekan izin di data layer (tidak percaya begitu saja pada UI).
        if (!hasLocationPermission()) return LocationResult.PermissionMissing

        // 2. Layanan lokasi perangkat mati -> jangan menunggu hasil yang pasti null.
        if (!isLocationServiceEnabled()) return LocationResult.ServicesDisabled

        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY) // cukup akurasi kasar
            .setGranularity(Granularity.GRANULARITY_COARSE)
            .setDurationMillis(TIMEOUT_MILLIS)
            .setMaxUpdateAgeMillis(MAX_CACHED_AGE_MILLIS)
            .build()
        val cancellationSource = CancellationTokenSource()

        return try {
            // 3. getCurrentLocation() dipanggil SEKALI; hasilnya boleh null.
            val location: Location? = fusedClient
                .getCurrentLocation(request, cancellationSource.token)
                .await()

            if (location == null) {
                LocationResult.NoLocation
            } else {
                LocationResult.Success(
                    DeviceLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e // coroutine dibatalkan (mis. layar ditutup): teruskan pembatalan
        } catch (e: SecurityException) {
            LocationResult.PermissionMissing // izin dicabut di tengah proses
        } catch (e: Exception) {
            LocationResult.Error(e.message ?: "Gagal membaca lokasi")
        } finally {
            cancellationSource.cancel() // hentikan request bila belum selesai
        }
    }

    private fun isLocationServiceEnabled(): Boolean {
        val locationManager = ContextCompat.getSystemService(appContext, LocationManager::class.java)
            ?: return false
        return LocationManagerCompat.isLocationEnabled(locationManager)
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val MAX_CACHED_AGE_MILLIS = 60_000L
    }
}
