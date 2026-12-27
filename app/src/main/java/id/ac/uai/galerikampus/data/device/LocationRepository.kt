package id.ac.uai.galerikampus.data.device

/** Koordinat hasil pembacaan lokasi (hanya disimpan di memori, tidak dikirim/di-log). */
data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
)

/**
 * Semua kemungkinan hasil pembacaan lokasi. Repository TIDAK melempar exception
 * ke ViewModel; setiap kondisi gagal dijadikan nilai yang jelas.
 */
sealed interface LocationResult {
    data class Success(val location: DeviceLocation) : LocationResult

    /** Izin lokasi belum/tidak lagi diberikan. */
    data object PermissionMissing : LocationResult

    /** Layanan lokasi (GPS/Location) di perangkat dimatikan. */
    data object ServicesDisabled : LocationResult

    /** Layanan aktif tetapi tidak ada lokasi yang didapat (hasil null). */
    data object NoLocation : LocationResult

    /** Kesalahan lain dari Play services. */
    data class Error(val message: String) : LocationResult
}

/**
 * Data boundary untuk fitur lokasi. ViewModel hanya mengenal interface ini,
 * sehingga implementasinya bisa diganti (Fused, Mock, atau Fake untuk unit test).
 */
interface LocationRepository {
    /** Label sumber data yang ditampilkan di layar (transparansi fallback). */
    val sourceLabel: String

    fun hasLocationPermission(): Boolean

    /** Membaca lokasi SATU KALI (bukan tracking kontinu). */
    suspend fun getCurrentLocation(): LocationResult
}
