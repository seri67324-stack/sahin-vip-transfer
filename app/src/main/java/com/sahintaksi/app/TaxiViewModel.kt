package com.sahintaksi.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class TaxiViewModel : ViewModel() {

    var lang by mutableStateOf(Lang.TR)
    var pickup by mutableStateOf<Place?>(null)
    var accuracyMeters by mutableStateOf<Int?>(null)
    var destQuery by mutableStateOf("")
    var destination by mutableStateOf<Place?>(null)
    var suggestions by mutableStateOf<List<Place>>(emptyList())
    var passengers by mutableIntStateOf(1)
    var note by mutableStateOf("")
    var route by mutableStateOf<RouteResult?>(null)

    private var searchJob: Job? = null
    private var reverseJob: Job? = null
    private var routeJob: Job? = null

    fun toggleLanguage() {
        lang = if (lang == Lang.TR) Lang.AR else Lang.TR
    }

    /** GPS veya harita dokunuşuyla alış noktası belirle. */
    fun setPickup(lat: Double, lon: Double, accuracy: Float?, fallbackAddress: String? = null) {
        accuracyMeters = accuracy?.toInt()
        // Önce koordinatı göster (videodaki gibi), adres çözülünce güncelle.
        pickup = Place(lat, lon, String.format(Locale.US, "%.4f, %.4f", lat, lon))
        reverseJob?.cancel()
        reverseJob = viewModelScope.launch {
            val label = GeoApi.reverse(lat, lon, lang.code) ?: fallbackAddress
            if (label != null) pickup = Place(lat, lon, label)
        }
        recalcRoute()
    }

    fun onMapTap(lat: Double, lon: Double) {
        setPickup(lat, lon, accuracy = null)
    }

    fun onDestQueryChange(q: String) {
        destQuery = q
        destination = null
        route = null
        routeJob?.cancel()
        searchJob?.cancel()
        if (q.trim().length < 3) {
            suggestions = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(650) // Nominatim: saniyede en fazla 1 istek
            suggestions = GeoApi.search(q.trim(), lang.code)
        }
    }

    fun selectSuggestion(p: Place) {
        searchJob?.cancel()
        destination = p
        destQuery = p.label
        suggestions = emptyList()
        recalcRoute()
    }

    fun clearDestination() {
        searchJob?.cancel()
        routeJob?.cancel()
        destQuery = ""
        destination = null
        suggestions = emptyList()
        route = null
    }

    fun changePassengers(delta: Int) {
        passengers = (passengers + delta).coerceIn(1, 8)
    }

    private fun recalcRoute() {
        val p = pickup ?: return
        val d = destination ?: return
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            route = GeoApi.route(p.lat, p.lon, d.lat, d.lon)
        }
    }
}
