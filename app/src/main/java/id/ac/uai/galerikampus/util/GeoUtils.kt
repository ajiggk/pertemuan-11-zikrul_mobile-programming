package id.ac.uai.galerikampus.util

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Fungsi geografi murni Kotlin (tanpa API Android) agar bisa diuji dengan unit test. */
object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    /** Jarak garis lurus (haversine) dalam kilometer. */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /**
     * Membulatkan koordinat ke [decimals] angka di belakang koma.
     * 3 desimal ≈ 110 m, cukup untuk "estimasi" dan tidak menampilkan titik persis.
     */
    fun roundCoordinate(value: Double, decimals: Int = 3): Double {
        val factor = 10.0.pow(decimals)
        return (value * factor).roundToLong() / factor
    }
}
