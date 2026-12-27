package id.ac.uai.galerikampus.ui.location

import id.ac.uai.galerikampus.MainDispatcherRule
import id.ac.uai.galerikampus.data.device.DeviceLocation
import id.ac.uai.galerikampus.data.device.LocationRepository
import id.ac.uai.galerikampus.data.device.LocationResult
import id.ac.uai.galerikampus.data.event.StaticEventRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeLocationRepository : LocationRepository {
    var permissionGranted = false
    var nextResult: LocationResult = LocationResult.Success(DeviceLocation(-6.23571, 106.79998, 2000f))
    var callCount = 0
        private set

    override val sourceLabel = "Fake"
    override fun hasLocationPermission() = permissionGranted
    override suspend fun getCurrentLocation(): LocationResult {
        callCount++
        delay(100)
        return if (!permissionGranted) LocationResult.PermissionMissing else nextResult
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LocationViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val locationRepository = FakeLocationRepository()
    private fun createViewModel() =
        LocationViewModel("seminar-informatika", StaticEventRepository(), locationRepository)

    @Test
    fun initialState_isIdle_andNoLocationRequested() = runTest {
        val viewModel = createViewModel()
        assertEquals(LocationStatus.Idle, viewModel.uiState.value.status)
        assertEquals("Seminar Nasional Informatika", viewModel.uiState.value.event?.name)
        assertEquals(0, locationRepository.callCount) // tidak ada akses lokasi sebelum tombol ditekan
    }

    @Test
    fun grant_showsLoadingThenRoundedSuccess() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        viewModel.onPermissionResult(granted = true, shouldShowRationale = false)

        runCurrent()
        assertEquals(LocationStatus.Loading, viewModel.uiState.value.status)

        advanceUntilIdle()
        val status = viewModel.uiState.value.status as LocationStatus.Success
        assertEquals(-6.236, status.latitude, 0.0)
        assertEquals(106.8, status.longitude, 0.0)
        assertTrue((status.distanceToEventKm ?: -1.0) >= 0.0)
    }

    @Test
    fun deny_withRationale_isNotPermanent() = runTest {
        val viewModel = createViewModel()
        viewModel.onPermissionResult(granted = false, shouldShowRationale = true)

        assertEquals(LocationStatus.PermissionDenied(permanentlyDenied = false), viewModel.uiState.value.status)
        assertEquals(0, locationRepository.callCount)
    }

    @Test
    fun deny_withoutRationale_isPermanent() = runTest {
        val viewModel = createViewModel()
        viewModel.onPermissionResult(granted = false, shouldShowRationale = false)

        assertEquals(LocationStatus.PermissionDenied(permanentlyDenied = true), viewModel.uiState.value.status)
    }

    @Test
    fun locationServicesOff_showsUnavailable() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        locationRepository.nextResult = LocationResult.ServicesDisabled
        viewModel.fetchLocation()
        advanceUntilIdle()

        assertEquals(
            LocationStatus.Unavailable(UnavailableReason.SERVICES_DISABLED),
            viewModel.uiState.value.status,
        )
    }

    @Test
    fun nullLocation_showsUnavailable_noCrash() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        locationRepository.nextResult = LocationResult.NoLocation
        viewModel.fetchLocation()
        advanceUntilIdle()

        assertEquals(LocationStatus.Unavailable(UnavailableReason.NO_LOCATION), viewModel.uiState.value.status)
    }

    @Test
    fun repositoryError_showsError() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        locationRepository.nextResult = LocationResult.Error("Play services error")
        viewModel.fetchLocation()
        advanceUntilIdle()

        assertEquals(LocationStatus.Error("Play services error"), viewModel.uiState.value.status)
    }

    @Test
    fun permissionRevokedWhileOpen_onResume_hidesOldResult() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        viewModel.fetchLocation()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.status is LocationStatus.Success)

        // Pengguna mencabut izin dari Pengaturan lalu kembali ke aplikasi.
        locationRepository.permissionGranted = false
        viewModel.onScreenResumed()

        assertEquals(
            LocationStatus.PermissionDenied(permanentlyDenied = false, revokedWhileOpen = true),
            viewModel.uiState.value.status,
        )
    }

    @Test
    fun permissionGrantedFromSettings_onResume_backToIdle() = runTest {
        val viewModel = createViewModel()
        viewModel.onPermissionResult(granted = false, shouldShowRationale = false)

        locationRepository.permissionGranted = true
        viewModel.onScreenResumed()

        assertEquals(LocationStatus.Idle, viewModel.uiState.value.status)
    }

    @Test
    fun doubleClickWhileLoading_requestsOnlyOnce() = runTest {
        val viewModel = createViewModel()
        locationRepository.permissionGranted = true
        viewModel.fetchLocation()
        runCurrent()
        viewModel.fetchLocation()
        advanceUntilIdle()

        assertEquals(1, locationRepository.callCount)
    }
}
