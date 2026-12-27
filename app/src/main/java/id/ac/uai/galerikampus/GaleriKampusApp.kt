package id.ac.uai.galerikampus

import android.app.Application

class GaleriKampusApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
