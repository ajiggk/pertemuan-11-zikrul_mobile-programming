package id.ac.uai.galerikampus.ui.location

import id.ac.uai.galerikampus.data.event.CampusEvent

/** State lengkap layar Lokasi Saya yang dibaca UI (read-only). */
data class LocationUiState(
    val event: CampusEvent?,
    val sourceLabel: String,
    val status: LocationStatus = LocationStatus.Idle,
)

/** Status minimal yang diwajibkan tugas: idle, loading, success, denied, unavailable/error. */
sealed interface LocationStatus {

    /** Belum ada permintaan; menunggu pengguna menekan tombol. */
    data object Idle : LocationStatus

    data object Loading : LocationStatus

    /** Koordinat sudah dibulatkan (estimasi), jarak ke pin event dalam km. */
    data class Success(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Float?,
        val distanceToEventKm: Double?,
    ) : LocationStatus

    /**
     * @param permanentlyDenied sistem tidak akan menampilkan dialog lagi -> arahkan ke Pengaturan.
     * @param revokedWhileOpen izin dicabut dari Pengaturan saat layar masih terbuka.
     */
    data class PermissionDenied(
        val permanentlyDenied: Boolean,
        val revokedWhileOpen: Boolean = false,
    ) : LocationStatus

    data class Unavailable(val reason: UnavailableReason) : LocationStatus

    data class Error(val message: String) : LocationStatus
}

enum class UnavailableReason {
    /** Layanan lokasi perangkat dimatikan. */
    SERVICES_DISABLED,

    /** Layanan aktif tetapi getCurrentLocation() mengembalikan null. */
    NO_LOCATION,
}
