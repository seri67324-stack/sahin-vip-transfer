package com.sahintaksi.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Place(val lat: Double, val lon: Double, val label: String)

data class RouteResult(
    val points: List<Pair<Double, Double>>, // (lat, lon)
    val distanceMeters: Double,
    val durationSeconds: Double,
)

/**
 * Anahtarsız, ücretsiz OpenStreetMap servisleri:
 *  - Nominatim: adres arama + ters geocode
 *  - OSRM: sürüş rotası, mesafe, süre
 */
object GeoApi {

    private const val USER_AGENT = "SahinTaksi/3.0 (Android)"

    private fun httpGet(url: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun JSONObject.firstOf(vararg keys: String): String? =
        keys.firstNotNullOfOrNull { k -> optString(k).takeIf { it.isNotBlank() } }

    private fun formatLabel(item: JSONObject, includeName: Boolean): String {
        val addr = item.optJSONObject("address")
        val fallback = item.optString("display_name").split(",").take(3)
            .joinToString(",") { it.trim() }
        if (addr == null) return fallback

        val name = if (includeName) item.optString("name").takeIf { it.isNotBlank() } else null
        val area = addr.firstOf("suburb", "neighbourhood", "quarter", "village", "hamlet")
            ?: addr.firstOf("road")
        val district = addr.firstOf("town", "city_district", "county", "municipality", "city")
        val province = addr.firstOf("province", "state", "city")

        val parts = listOfNotNull(name, area, district, province).distinct()
        return if (parts.isEmpty()) fallback else parts.joinToString(", ")
    }

    suspend fun search(query: String, lang: String): List<Place> = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&addressdetails=1&limit=6" +
            "&countrycodes=tr&accept-language=$lang&viewbox=${AppConfig.SEARCH_VIEWBOX}&q=${enc(query)}"
        val body = httpGet(url) ?: return@withContext emptyList()
        try {
            val arr = JSONArray(body)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val lat = o.optString("lat").toDoubleOrNull()
                val lon = o.optString("lon").toDoubleOrNull()
                if (lat == null || lon == null) null
                else Place(lat, lon, formatLabel(o, includeName = true))
            }.distinctBy { it.label }
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun reverse(lat: Double, lon: Double, lang: String): String? = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&zoom=18" +
            "&accept-language=$lang&lat=$lat&lon=$lon"
        val body = httpGet(url) ?: return@withContext null
        try {
            val o = JSONObject(body)
            if (o.has("error")) null else formatLabel(o, includeName = false)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun route(
        fromLat: Double, fromLon: Double, toLat: Double, toLon: Double,
    ): RouteResult? = withContext(Dispatchers.IO) {
        val url = "https://router.project-osrm.org/route/v1/driving/" +
            "$fromLon,$fromLat;$toLon,$toLat?overview=full&geometries=geojson"
        val body = httpGet(url)
        if (body != null) {
            try {
                val route = JSONObject(body).getJSONArray("routes").getJSONObject(0)
                val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
                val pts = (0 until coords.length()).map { i ->
                    val c = coords.getJSONArray(i)
                    Pair(c.getDouble(1), c.getDouble(0))
                }
                return@withContext RouteResult(
                    pts, route.getDouble("distance"), route.getDouble("duration")
                )
            } catch (_: Exception) {
            }
        }
        // Rota servisine ulaşılamazsa kuş uçuşu tahmin (≈ 30 km/s)
        val d = haversine(fromLat, fromLon, toLat, toLon) * 1.3
        RouteResult(listOf(Pair(fromLat, fromLon), Pair(toLat, toLon)), d, d / (30.0 / 3.6))
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
