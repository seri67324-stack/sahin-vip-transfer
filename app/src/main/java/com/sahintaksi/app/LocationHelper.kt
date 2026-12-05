package com.sahintaksi.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Yolcunun anlık GPS konumunu ve çözümlenmiş açık adresini temsil eden model.
 */
data class PassengerLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val readableAddress: String?,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    /** Google Haritalar doğrudan pin bağlantısı */
    val googleMapsUrl: String
        get() = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)

    /** Ekranda ve mesajda gösterilecek düzenli koordinat metni */
    val formattedCoordinates: String
        get() = String.format(Locale.US, "%.6f, %.6f", latitude, longitude)
}

/**
 * FusedLocationProviderClient ile yüksek doğruluklu (PRIORITY_HIGH_ACCURACY) GPS koordinatı alan
 * ve Geocoder ile seçili dile uygun okunabilir açık adres üreten yardımcı sınıf.
 */
class LocationHelper(private val context: Context) {

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    /**
     * Konum izinlerinin (Fine veya Coarse) verilmiş olup olmadığını kontrol eder.
     */
    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    /**
     * Yüksek doğrulukla anlık GPS konumunu alır ve açık adresi çözümler.
     * Güncel GPS sinyali gecikirse son bilinen geçerli konuma (lastLocation) güvenli geçiş yapar.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentPassengerLocation(locale: Locale = Locale.getDefault()): Result<PassengerLocation> =
        withContext(Dispatchers.IO) {
            if (!hasLocationPermission()) {
                return@withContext Result.failure(SecurityException("Location permission missing"))
            }

            try {
                val cancellationTokenSource = CancellationTokenSource()

                // Önce taze ve yüksek doğruluklu GPS koordinatı iste (en fazla 10 saniye bekle)
                val freshLocation: Location? = withTimeoutOrNull(10_000L) {
                    fusedLocationClient
                        .getCurrentLocation(
                            Priority.PRIORITY_HIGH_ACCURACY,
                            cancellationTokenSource.token
                        )
                        .await()
                } ?: run {
                    cancellationTokenSource.cancel()
                    null
                }

                // Taze sinyal alınamazsa cihazın önbelleğindeki son konumu dene
                val finalLocation: Location? = freshLocation ?: try {
                    fusedLocationClient.lastLocation.await()
                } catch (_: Exception) {
                    null
                }

                if (finalLocation == null) {
                    return@withContext Result.failure(
                        IllegalStateException("GPS location unavailable")
                    )
                }

                val addressText = resolveAddress(
                    latitude = finalLocation.latitude,
                    longitude = finalLocation.longitude,
                    locale = locale
                )

                Result.success(
                    PassengerLocation(
                        latitude = finalLocation.latitude,
                        longitude = finalLocation.longitude,
                        accuracyMeters = if (finalLocation.hasAccuracy()) finalLocation.accuracy else null,
                        readableAddress = addressText
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Koordinattan okunabilir sokak / mahalle / ilçe / şehir adresini çıkarır.
     * Android 13+ (API 33) asenkron Geocoder.GeocodeListener ve daha eski sürümlerle tam uyumludur.
     */
    suspend fun resolveAddress(
        latitude: Double,
        longitude: Double,
        locale: Locale
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null

        try {
            val geocoder = Geocoder(context, locale)
            val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_500L) {
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (continuation.isActive) {
                                        continuation.resume(addresses.firstOrNull())
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    if (continuation.isActive) {
                                        continuation.resume(null)
                                    }
                                }
                            }
                        )
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }

            formatAddressLine(address)
        } catch (_: Exception) {
            null
        }
    }

    private fun formatAddressLine(address: Address?): String? {
        if (address == null) return null
        val fullLine = address.getAddressLine(0)
        if (!fullLine.isNullOrBlank()) return fullLine

        val parts = listOfNotNull(
            address.thoroughfare,
            address.subLocality,
            address.locality ?: address.subAdminArea,
            address.adminArea
        ).filter { it.isNotBlank() }

        return parts.takeIf { it.isNotEmpty() }?.joinToString(", ")
    }

    companion object {
        /**
         * İki koordinat arasındaki kuş uçuşu / yol yaklaşım mesafesini metre cinsinden hesaplar.
         */
        fun calculateDistanceMeters(
            startLat: Double,
            startLng: Double,
            endLat: Double,
            endLng: Double
        ): Double {
            val results = FloatArray(1)
            Location.distanceBetween(startLat, startLng, endLat, endLng, results)
            return results[0].toDouble()
        }

        /**
         * Mesafeyi kullanıcı dostu "450 m" veya "3.4 km" formatına çevirir.
         */
        fun formatDistance(distanceMeters: Double, locale: Locale = Locale.getDefault()): String {
            return if (distanceMeters < 1000.0) {
                String.format(locale, "%.0f m", distanceMeters.coerceAtLeast(0.0))
            } else {
                String.format(locale, "%.1f km", distanceMeters / 1000.0)
            }
        }
    }
}
