package com.sahintaksi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Şahin VIP Transfer - Turizm, Özel Karşılama ve Canlı Araç Takip Uygulaması.
 * Reklamsız, modern Material 3 ve MVVM mimarisiyle kurgulanmış giriş noktası.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color(0xFF152036).toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color(0xFF0B1120).toArgb())
        )

        setContent {
            val vipColorScheme = darkColorScheme(
                primary = Color(0xFFF59E0B),
                onPrimary = Color(0xFF0B1120),
                secondary = Color(0xFF10B981),
                onSecondary = Color(0xFF0B1120),
                background = Color(0xFF0B1120),
                onBackground = Color(0xFFF8FAFC),
                surface = Color(0xFF152036),
                onSurface = Color(0xFFF8FAFC)
            )

            MaterialTheme(colorScheme = vipColorScheme) {
                val trackingViewModel: TrackingViewModel = viewModel()
                CallAndTrackScreen(viewModel = trackingViewModel)
            }
        }
    }
}
