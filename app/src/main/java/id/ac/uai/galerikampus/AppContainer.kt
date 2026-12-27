package id.ac.uai.galerikampus

import android.content.Context
import id.ac.uai.galerikampus.data.AlbumRepository
import id.ac.uai.galerikampus.data.DefaultAlbumRepository
import id.ac.uai.galerikampus.data.auth.AuthRepository
import id.ac.uai.galerikampus.data.auth.DefaultAuthRepository
import id.ac.uai.galerikampus.data.auth.EncryptedSessionStore
import id.ac.uai.galerikampus.data.auth.FakeAuthProvider
import id.ac.uai.galerikampus.data.device.FusedLocationRepository
import id.ac.uai.galerikampus.data.device.LocationRepository
import id.ac.uai.galerikampus.data.device.MockLocationRepository
import id.ac.uai.galerikampus.data.event.EventRepository
import id.ac.uai.galerikampus.data.event.StaticEventRepository
import id.ac.uai.galerikampus.data.favorite.DefaultFavoriteRepository
import id.ac.uai.galerikampus.data.favorite.FavoriteRepository
import id.ac.uai.galerikampus.data.local.AlbumLocalDataSource
import id.ac.uai.galerikampus.data.remote.AlbumRemoteDataSource
import id.ac.uai.galerikampus.util.NetworkChecker
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Dependency injection manual: semua repository dibuat di sini. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    /** Scope selama aplikasi hidup, untuk pekerjaan milik repository (bukan milik layar). */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val albumRepository: AlbumRepository by lazy {
        DefaultAlbumRepository(
            remote = AlbumRemoteDataSource.create(),
            local = AlbumLocalDataSource(),
        )
    }

    private val fakeAuthProvider by lazy {
        FakeAuthProvider(isOnline = NetworkChecker(appContext)::isOnline)
    }

    val authRepository: AuthRepository by lazy {
        DefaultAuthRepository(
            provider = fakeAuthProvider,
            store = EncryptedSessionStore(appContext),
            externalScope = applicationScope,
        )
    }

    val favoriteRepository: FavoriteRepository by lazy {
        DefaultFavoriteRepository(
            authRepository = authRepository,
            protectedApi = fakeAuthProvider,
            externalScope = applicationScope,
        )
    }

    // --- P11: Device Location ---
    val eventRepository: EventRepository by lazy { StaticEventRepository() }

    /**
     * FusedLocationProviderClient bila Google Play services tersedia; bila tidak
     * (emulator tanpa Google Play), pakai mock repository. Sumber data ditampilkan di layar.
     */
    val locationRepository: LocationRepository by lazy {
        val playServicesStatus = GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext)
        if (playServicesStatus == ConnectionResult.SUCCESS) {
            FusedLocationRepository(appContext)
        } else {
            MockLocationRepository(appContext)
        }
    }
}
