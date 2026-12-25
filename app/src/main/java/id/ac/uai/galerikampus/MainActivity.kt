package id.ac.uai.galerikampus

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.ac.uai.galerikampus.navigation.AppNavHost
import id.ac.uai.galerikampus.ui.theme.GaleriKampusTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as GaleriKampusApp).container
        setContent {
            GaleriKampusTheme {
                AppNavHost(container = container)
            }
        }
    }
}
