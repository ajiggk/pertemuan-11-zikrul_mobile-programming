package id.ac.uai.galerikampus.ui.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.ac.uai.galerikampus.data.device.LocationRepository
import id.ac.uai.galerikampus.data.device.LocationResult
import id.ac.uai.galerikampus.data.event.EventRepository
import id.ac.uai.galerikampus.util.GeoUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Menghubungkan UI dengan [LocationRepository].
 * UI hanya membaca [uiState] (StateFlow read-only) dan memanggil fungsi event di bawah.
 */
class LocationViewModel(
    eventId: String,
    eventRepository: EventRepository,
    private val locationRepository: LocationRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LocationUiState(
            event = eventRepository.getEvent(eventId),
            sourceLabel = locationRepository.sourceLabel,
        )
    )
    val uiState: StateFlow<LocationUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    /** Dipakai UI untuk memutuskan: langsung ambil lokasi, atau minta izin dulu. */
    fun isPermissionGranted(): Boolean = locationRepository.hasLocationPermission()

    /**
     * Hasil dialog izin runtime.
     * @param shouldShowRationale nilai shouldShowRequestPermissionRationale() setelah ditolak;
     * false berarti sistem tidak akan menampilkan dialog lagi (ditolak permanen).
     */
    fun onPermissionResult(granted: Boolean, shouldShowRationale: Boolean) {
        if (granted) {
            fetchLocation()
        } else {
            setStatus(LocationStatus.PermissionDenied(permanentlyDenied = !shouldShowRationale))
        }
    }

    /** Membaca lokasi satu kali. Klik berulang saat loading diabaikan. */
    fun fetchLocation() {
        if (fetchJob?.isActive == true) return
        fetchJob = viewModelScope.launch {
            setStatus(LocationStatus.Loading)
            setStatus(locationRepository.getCurrentLocation().toStatus())
        }
    }

    /**
     * Dipanggil setiap layar kembali tampil (ON_RESUME), mis. setelah pengguna
     * membuka Pengaturan lalu kembali. Menangani skenario "permission changed".
     */
    fun onScreenResumed() {
        val granted = locationRepository.hasLocationPermission()
        when (_uiState.value.status) {
            is LocationStatus.Success, LocationStatus.Loading -> if (!granted) {
                // Izin dicabut saat layar terbuka: buang hasil lama, jangan tampilkan lagi.
                fetchJob?.cancel()
                setStatus(LocationStatus.PermissionDenied(permanentlyDenied = false, revokedWhileOpen = true))
            }
            is LocationStatus.PermissionDenied -> if (granted) {
                // Izin baru saja diberikan dari Pengaturan: kembali ke Idle, tunggu tombol ditekan.
                setStatus(LocationStatus.Idle)
            }
            else -> Unit
        }
    }

    private fun LocationResult.toStatus(): LocationStatus = when (this) {
        is LocationResult.Success -> {
            val event = _uiState.value.event
            LocationStatus.Success(
                latitude = GeoUtils.roundCoordinate(location.latitude),
                longitude = GeoUtils.roundCoordinate(location.longitude),
                accuracyMeters = location.accuracyMeters,
                distanceToEventKm = event?.let {
                    GeoUtils.distanceKm(
                        location.latitude, location.longitude,
                        it.pinLatitude, it.pinLongitude,
                    )
                },
            )
        }
        LocationResult.PermissionMissing -> LocationStatus.PermissionDenied(permanentlyDenied = false)
        LocationResult.ServicesDisabled -> LocationStatus.Unavailable(UnavailableReason.SERVICES_DISABLED)
        LocationResult.NoLocation -> LocationStatus.Unavailable(UnavailableReason.NO_LOCATION)
        is LocationResult.Error -> LocationStatus.Error(message)
    }

    private fun setStatus(status: LocationStatus) {
        _uiState.update { it.copy(status = status) }
    }

    companion object {
        fun factory(
            eventId: String,
            eventRepository: EventRepository,
            locationRepository: LocationRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { LocationViewModel(eventId, eventRepository, locationRepository) }
        }
    }
}
