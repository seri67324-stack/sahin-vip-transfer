package com.sahintaksi.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Yönlendirilen VIP turizm aracının anlık konum, hız, yön (bearing), mesafe ve ETA verisi.
 */
data class VehicleTrackingSnapshot(
    val vehicleId: String,
    val driverName: String,
    val vehicleModel: String,
    val plateNumber: String,
    val latitude: Double,
    val longitude: Double,
    val speedKmh: Double,
    val bearingDegrees: Float,
    val distanceMeters: Double,
    val etaMinutes: Int,
    val progressFraction: Float,
    val updatedAtTime: String,
    val isSimulated: Boolean,
    val usedFallbackFromApi: Boolean = false
) {
    val formattedCoordinates: String
        get() = String.format(Locale.US, "%.6f, %.6f", latitude, longitude)

    val googleMapsUrl: String
        get() = String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)
}

/**
 * Araç takip veri kaynağı arayüzü.
 */
interface VehicleTrackingRepository {
    fun observeAssignedVehicle(
        passengerLat: Double,
        passengerLng: Double,
        preferredVehicleModel: String = AppConfig.DEMO_VEHICLE_MODEL,
        endpointUrl: String = AppConfig.VEHICLE_TRACKING_API_URL,
        pollIntervalMs: Long = AppConfig.TRACKING_POLL_INTERVAL_MS
    ): Flow<VehicleTrackingSnapshot>
}

/**
 * Hemen test edilebilir gerçekçi Canlı Araç Yaklaşım Simülasyonu.
 * Seçilen VIP araç sınıfına (Vito / Sprinter / Executive Sedan) uygun model bilgisini de yansıtır.
 */
class SimulatedVehicleTrackingRepository : VehicleTrackingRepository {

    override fun observeAssignedVehicle(
        passengerLat: Double,
        passengerLng: Double,
        preferredVehicleModel: String,
        endpointUrl: String,
        pollIntervalMs: Long
    ): Flow<VehicleTrackingSnapshot> = flow {
        val startOffsetLat = 0.0165
        val startOffsetLng = 0.0145
        val startLat = passengerLat + startOffsetLat
        val startLng = passengerLng + startOffsetLng

        val initialDistance = max(
            1.0,
            LocationHelper.calculateDistanceMeters(startLat, startLng, passengerLat, passengerLng)
        )

        val totalSteps = 28
        var currentStep = 0
        var prevLat = startLat
        var prevLng = startLng

        while (currentCoroutineContext().isActive) {
            val fraction = (currentStep.toFloat() / totalSteps.toFloat()).coerceIn(0f, 1f)

            val curveOffset = sin(fraction * Math.PI) * 0.0014
            val currentLat = lerp(startLat, passengerLat, fraction) + curveOffset
            val currentLng = lerp(startLng, passengerLng, fraction) - (curveOffset * 0.6)

            val bearing = TrackingMath.computeBearingDegrees(
                prevLat,
                prevLng,
                passengerLat,
                passengerLng
            )
            prevLat = currentLat
            prevLng = currentLng

            val distanceMeters = if (currentStep >= totalSteps) {
                18.0
            } else {
                LocationHelper.calculateDistanceMeters(
                    currentLat,
                    currentLng,
                    passengerLat,
                    passengerLng
                )
            }

            val dynamicSpeedKmh = when {
                distanceMeters < 120 -> 18.0
                distanceMeters < 500 -> 28.0
                else -> AppConfig.DEFAULT_AVERAGE_SPEED_KMH + (cos(currentStep * 0.7) * 6.0)
            }

            val etaMinutes = TrackingMath.computeEtaMinutes(distanceMeters, dynamicSpeedKmh)
            val progress = (1.0 - (distanceMeters / initialDistance)).toFloat().coerceIn(0f, 1f)

            emit(
                VehicleTrackingSnapshot(
                    vehicleId = AppConfig.DEMO_VEHICLE_ID,
                    driverName = AppConfig.DEMO_DRIVER_NAME,
                    vehicleModel = preferredVehicleModel,
                    plateNumber = AppConfig.DEMO_VEHICLE_PLATE,
                    latitude = currentLat,
                    longitude = currentLng,
                    speedKmh = dynamicSpeedKmh,
                    bearingDegrees = bearing,
                    distanceMeters = distanceMeters,
                    etaMinutes = etaMinutes,
                    progressFraction = progress,
                    updatedAtTime = TrackingMath.currentTimeFormatted(),
                    isSimulated = true
                )
            )

            if (currentStep < totalSteps) {
                currentStep++
            }
            delay(pollIntervalMs)
        }
    }.flowOn(Dispatchers.IO)

    private fun lerp(start: Double, stop: Double, fraction: Float): Double {
        return start + (stop - start) * fraction.toDouble()
    }
}

/**
 * Dış kaynaktan (REST JSON Endpoint / Firebase REST / Özel Sunucu) şoför koordinatı çeken
 * gerçek ağ implementasyonu.
 */
class RemoteJsonVehicleTrackingRepository(
    private val fallbackSimulator: SimulatedVehicleTrackingRepository = SimulatedVehicleTrackingRepository()
) : VehicleTrackingRepository {

    override fun observeAssignedVehicle(
        passengerLat: Double,
        passengerLng: Double,
        preferredVehicleModel: String,
        endpointUrl: String,
        pollIntervalMs: Long
    ): Flow<VehicleTrackingSnapshot> = flow {
        var initialReferenceDistance: Double? = null
        var consecutiveFailures = 0

        while (currentCoroutineContext().isActive) {
            val remoteResult = fetchRemoteSnapshot(
                endpointUrl = endpointUrl,
                passengerLat = passengerLat,
                passengerLng = passengerLng,
                preferredVehicleModel = preferredVehicleModel,
                referenceDistance = initialReferenceDistance
            )

            if (remoteResult != null) {
                consecutiveFailures = 0
                if (initialReferenceDistance == null && remoteResult.distanceMeters > 50.0) {
                    initialReferenceDistance = remoteResult.distanceMeters
                }
                emit(remoteResult)
                delay(pollIntervalMs)
            } else {
                consecutiveFailures++
                if (consecutiveFailures >= 1) {
                    fallbackSimulator
                        .observeAssignedVehicle(
                            passengerLat = passengerLat,
                            passengerLng = passengerLng,
                            preferredVehicleModel = preferredVehicleModel,
                            endpointUrl = endpointUrl,
                            pollIntervalMs = pollIntervalMs
                        )
                        .collect { simulated ->
                            emit(simulated.copy(usedFallbackFromApi = true))
                        }
                    break
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun fetchRemoteSnapshot(
        endpointUrl: String,
        passengerLat: Double,
        passengerLng: Double,
        preferredVehicleModel: String,
        referenceDistance: Double?
    ): VehicleTrackingSnapshot? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(endpointUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }

            if (connection.responseCode !in 200..299) {
                return null
            }

            val rawJson = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(rawJson)

            val vehicleLat = json.getDouble("latitude")
            val vehicleLng = json.getDouble("longitude")
            val speedKmh = json.optDouble("speedKmh", AppConfig.DEFAULT_AVERAGE_SPEED_KMH)

            val distanceMeters = LocationHelper.calculateDistanceMeters(
                vehicleLat,
                vehicleLng,
                passengerLat,
                passengerLng
            )
            val baseDist = max(referenceDistance ?: distanceMeters, 100.0)
            val progress = (1.0 - (distanceMeters / baseDist)).toFloat().coerceIn(0f, 1f)
            val bearing = TrackingMath.computeBearingDegrees(
                vehicleLat,
                vehicleLng,
                passengerLat,
                passengerLng
            )

            VehicleTrackingSnapshot(
                vehicleId = json.optString("vehicleId", AppConfig.DEMO_VEHICLE_ID),
                driverName = json.optString("driverName", AppConfig.DEMO_DRIVER_NAME),
                vehicleModel = json.optString("vehicleModel", preferredVehicleModel),
                plateNumber = json.optString("plateNumber", AppConfig.DEMO_VEHICLE_PLATE),
                latitude = vehicleLat,
                longitude = vehicleLng,
                speedKmh = speedKmh,
                bearingDegrees = bearing,
                distanceMeters = distanceMeters,
                etaMinutes = TrackingMath.computeEtaMinutes(distanceMeters, speedKmh),
                progressFraction = progress,
                updatedAtTime = json.optString("updatedAt", TrackingMath.currentTimeFormatted()),
                isSimulated = false
            )
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }
}

/**
 * Hem Canlı Simülasyon hem de Gerçek REST API kaynağını çalışma zamanında değiştirebilen birleşik yapı.
 */
class HybridVehicleTrackingRepository(
    private val simulatedRepo: SimulatedVehicleTrackingRepository = SimulatedVehicleTrackingRepository(),
    private val remoteRepo: RemoteJsonVehicleTrackingRepository = RemoteJsonVehicleTrackingRepository()
) {
    fun observeVehicle(
        useSimulation: Boolean,
        passengerLat: Double,
        passengerLng: Double,
        preferredVehicleModel: String,
        endpointUrl: String
    ): Flow<VehicleTrackingSnapshot> {
        return if (useSimulation) {
            simulatedRepo.observeAssignedVehicle(
                passengerLat = passengerLat,
                passengerLng = passengerLng,
                preferredVehicleModel = preferredVehicleModel,
                endpointUrl = endpointUrl
            )
        } else {
            remoteRepo.observeAssignedVehicle(
                passengerLat = passengerLat,
                passengerLng = passengerLng,
                preferredVehicleModel = preferredVehicleModel,
                endpointUrl = endpointUrl
            )
        }
    }
}

internal object TrackingMath {
    fun computeEtaMinutes(distanceMeters: Double, speedKmh: Double): Int {
        if (distanceMeters <= AppConfig.ARRIVAL_THRESHOLD_METERS) return 0
        val effectiveSpeedMps = (speedKmh.coerceAtLeast(15.0) * 1000.0) / 3600.0
        val seconds = distanceMeters / effectiveSpeedMps
        return max(1, ceil(seconds / 60.0).toInt())
    }

    fun computeBearingDegrees(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): Float {
        val lat1 = Math.toRadians(startLat)
        val lat2 = Math.toRadians(endLat)
        val dLng = Math.toRadians(endLng - startLng)
        val y = sin(dLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        val brng = Math.toDegrees(atan2(y, x))
        return ((brng + 360.0) % 360.0).toFloat()
    }

    fun currentTimeFormatted(): String {
        val formatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return formatter.format(Date())
    }

    fun currentDateTimeFormatted(): String {
        val formatter = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        return formatter.format(Date())
    }
}
