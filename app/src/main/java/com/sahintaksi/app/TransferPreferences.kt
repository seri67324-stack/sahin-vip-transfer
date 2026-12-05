package com.sahintaksi.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kullanıcının oluşturduğu geçmiş bir VIP Transfer çağrısının özeti.
 * Tek dokunuşla formu yeniden doldurmak ve son çağrıları görüntülemek için kullanılır.
 */
data class TransferHistoryItem(
    val id: Long,
    val createdAtFormatted: String,
    val vehicleClassName: String,
    val scenarioCode: String?,
    val guestName: String,
    val flightCode: String,
    val destination: String,
    val passengerCount: Int,
    val luggageCount: Int,
    val specialNote: String,
    val pickupAddress: String,
    val latitude: Double,
    val longitude: Double
)

/**
 * Harici ek kütüphane gerektirmeden (AIDE ve standart Gradle tam uyumlu)
 * SharedPreferences + org.json kullanarak:
 * - Seçili dili (TR / EN / AR),
 * - Özelleştirilebilir WhatsApp operasyon numarasını ve canlı API URL'sini,
 * - Son misafir adını ve geçmiş transfer taleplerini kalıcı olarak saklar.
 */
class TransferPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getSavedLanguageCode(): String? = prefs.getString(KEY_LANGUAGE, null)

    fun saveLanguageCode(code: String) {
        prefs.edit().putString(KEY_LANGUAGE, code).apply()
    }

    fun getWhatsAppNumber(): String =
        prefs.getString(KEY_WHATSAPP_NUMBER, AppConfig.DRIVER_WHATSAPP_NUMBER)
            ?.takeIf { it.isNotBlank() }
            ?: AppConfig.DRIVER_WHATSAPP_NUMBER

    fun getTrackingApiUrl(): String =
        prefs.getString(KEY_TRACKING_API_URL, AppConfig.VEHICLE_TRACKING_API_URL)
            ?.takeIf { it.isNotBlank() }
            ?: AppConfig.VEHICLE_TRACKING_API_URL

    fun saveDispatchSettings(whatsAppNumber: String, trackingApiUrl: String) {
        val cleanPhone = whatsAppNumber.filter { it.isDigit() }
            .ifBlank { AppConfig.DRIVER_WHATSAPP_NUMBER }
        val cleanUrl = trackingApiUrl.trim()
            .ifBlank { AppConfig.VEHICLE_TRACKING_API_URL }

        prefs.edit()
            .putString(KEY_WHATSAPP_NUMBER, cleanPhone)
            .putString(KEY_TRACKING_API_URL, cleanUrl)
            .apply()
    }

    fun resetDispatchSettings() {
        prefs.edit()
            .remove(KEY_WHATSAPP_NUMBER)
            .remove(KEY_TRACKING_API_URL)
            .apply()
    }

    fun getLastGuestName(): String = prefs.getString(KEY_LAST_GUEST_NAME, "") ?: ""

    fun saveLastGuestName(name: String) {
        prefs.edit().putString(KEY_LAST_GUEST_NAME, name.trim()).apply()
    }

    fun getHistoryItems(): List<TransferHistoryItem> {
        val raw = prefs.getString(KEY_HISTORY_JSON, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        TransferHistoryItem(
                            id = obj.optLong("id", System.currentTimeMillis()),
                            createdAtFormatted = obj.optString("createdAtFormatted", ""),
                            vehicleClassName = obj.optString("vehicleClassName", "VITO_VIP"),
                            scenarioCode = obj.optString("scenarioCode", "").takeIf { it.isNotBlank() },
                            guestName = obj.optString("guestName", ""),
                            flightCode = obj.optString("flightCode", ""),
                            destination = obj.optString("destination", ""),
                            passengerCount = obj.optInt("passengerCount", 2),
                            luggageCount = obj.optInt("luggageCount", 2),
                            specialNote = obj.optString("specialNote", ""),
                            pickupAddress = obj.optString("pickupAddress", ""),
                            latitude = obj.optDouble("latitude", AppConfig.DEFAULT_FALLBACK_LAT),
                            longitude = obj.optDouble("longitude", AppConfig.DEFAULT_FALLBACK_LNG)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun addHistoryItem(item: TransferHistoryItem): List<TransferHistoryItem> {
        val updated = (listOf(item) + getHistoryItems()).take(MAX_HISTORY_ITEMS)
        persistHistory(updated)
        return updated
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY_JSON).apply()
    }

    private fun persistHistory(items: List<TransferHistoryItem>) {
        val array = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("createdAtFormatted", item.createdAtFormatted)
                put("vehicleClassName", item.vehicleClassName)
                put("scenarioCode", item.scenarioCode ?: "")
                put("guestName", item.guestName)
                put("flightCode", item.flightCode)
                put("destination", item.destination)
                put("passengerCount", item.passengerCount)
                put("luggageCount", item.luggageCount)
                put("specialNote", item.specialNote)
                put("pickupAddress", item.pickupAddress)
                put("latitude", item.latitude)
                put("longitude", item.longitude)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_HISTORY_JSON, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "sahin_vip_transfer_prefs"
        private const val KEY_LANGUAGE = "selected_language"
        private const val KEY_WHATSAPP_NUMBER = "dispatch_whatsapp_number"
        private const val KEY_TRACKING_API_URL = "tracking_api_url"
        private const val KEY_LAST_GUEST_NAME = "last_guest_name"
        private const val KEY_HISTORY_JSON = "transfer_history_json"
        private const val MAX_HISTORY_ITEMS = 15
    }
}
