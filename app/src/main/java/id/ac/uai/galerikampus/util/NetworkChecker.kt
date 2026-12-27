package id.ac.uai.galerikampus.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Cek koneksi internet perangkat (dipakai FakeAuthProvider untuk simulasi offline). */
class NetworkChecker(context: Context) {
    private val connectivityManager = context.applicationContext
        .getSystemService(ConnectivityManager::class.java)

    fun isOnline(): Boolean {
        val manager = connectivityManager ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
