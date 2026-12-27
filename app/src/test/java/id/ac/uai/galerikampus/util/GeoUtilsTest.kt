package id.ac.uai.galerikampus.util

import org.junit.Assert.assertEquals
import org.junit.Test

class GeoUtilsTest {
    @Test
    fun roundCoordinate_threeDecimals() {
        assertEquals(-6.236, GeoUtils.roundCoordinate(-6.23571), 0.0)
        assertEquals(106.8, GeoUtils.roundCoordinate(106.79998), 0.0)
    }

    @Test
    fun distanceKm_knownPoints() {
        // 0.01 derajat lintang ≈ 1.11 km
        assertEquals(1.11, GeoUtils.distanceKm(-6.23, 106.80, -6.24, 106.80), 0.01)
        assertEquals(0.0, GeoUtils.distanceKm(-6.23, 106.80, -6.23, 106.80), 0.0)
    }
}
